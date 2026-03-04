package com.agriconnect.controller;

import com.agriconnect.entity.*;
import com.agriconnect.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final MessageRepository messageRepo;
    private final UserRepository userRepo;
    private final NotificationRepository notifRepo;

    @GetMapping("/conversations")
    public ResponseEntity<?> getConversations(@AuthenticationPrincipal User user) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));

        // Java-side union to avoid Hibernate 6 CASE WHEN entity bug
        Set<Long> partnerIds = new HashSet<>();
        messageRepo.findReceiversOf(user).forEach(u -> partnerIds.add(u.getId()));
        messageRepo.findSendersTo(user).forEach(u -> partnerIds.add(u.getId()));

        List<Map<String, Object>> result = new ArrayList<>();
        for (Long pid : partnerIds) {
            userRepo.findById(pid).ifPresent(u -> {
                var msgs = messageRepo.findConversation(user, u);
                if (msgs.isEmpty()) return;
                String last = msgs.get(msgs.size() - 1).getMessage();
                long unread = msgs.stream()
                        .filter(m -> m.getReceiver().getId().equals(user.getId()) && !m.getIsRead())
                        .count();
                result.add(Map.of(
                    "userId", u.getId(), "userName", u.getName(),
                    "userRole", u.getRole().name(),
                    "isOnline", u.getIsOnline() != null && u.getIsOnline(),
                    "lastMessage", last, "unread", unread
                ));
            });
        }
        result.sort((a, b) -> Long.compare((Long) b.get("userId"), (Long) a.get("userId")));
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{userId}")
    public ResponseEntity<?> getMessages(@AuthenticationPrincipal User user, @PathVariable Long userId) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        var other = userRepo.findById(userId).orElse(null);
        if (other == null) return ResponseEntity.status(404).body(Map.of("error", "User not found"));
        var messages = messageRepo.findConversation(user, other);
        messages.stream().filter(m -> m.getReceiver().getId().equals(user.getId()) && !m.getIsRead())
                .forEach(m -> { m.setIsRead(true); messageRepo.save(m); });
        return ResponseEntity.ok(messages.stream().map(m -> Map.of(
                "id", m.getId(), "senderId", m.getSender().getId(),
                "receiverId", m.getReceiver().getId(), "message", m.getMessage(),
                "isRead", m.getIsRead(), "createdAt", m.getCreatedAt().toString()
        )).collect(Collectors.toList()));
    }

    @PostMapping("/send")
    public ResponseEntity<?> sendMessage(@AuthenticationPrincipal User user, @RequestBody Map<String, Object> body) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        Long receiverId = Long.valueOf(body.get("receiverId").toString());
        String text = (String) body.get("message");
        var receiver = userRepo.findById(receiverId).orElse(null);
        if (receiver == null) return ResponseEntity.status(404).body(Map.of("error", "User not found"));
        Message msg = Message.builder().sender(user).receiver(receiver).message(text).build();
        msg = messageRepo.save(msg);
        String preview = text.length() > 60 ? text.substring(0, 60) + "…" : text;
        notifRepo.save(Notification.builder().user(receiver)
                .title("💬 New message from " + user.getName())
                .message(user.getName() + ": " + preview)
                .type(Notification.NotifType.general).build());
        return ResponseEntity.status(201).body(Map.of(
                "id", msg.getId(), "senderId", user.getId(),
                "receiverId", receiverId, "message", text,
                "createdAt", msg.getCreatedAt().toString()
        ));
    }
}
