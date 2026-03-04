package com.agriconnect.controller;

import com.agriconnect.dto.OrderDto;
import com.agriconnect.entity.*;
import com.agriconnect.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderRepository orderRepo;
    private final CropListingRepository cropRepo;
    private final NotificationRepository notifRepo;

    @PostMapping
    public ResponseEntity<?> placeOrder(@AuthenticationPrincipal User user,
                                        @RequestBody OrderDto.CreateRequest req) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        if (!user.getRole().equals(User.Role.buyer))
            return ResponseEntity.status(403).body(Map.of("error", "Buyers only"));
        Long listingId = req.resolvedListingId();
        if (listingId == null || req.getQuantity() == null)
            return ResponseEntity.badRequest().body(Map.of("error", "cropListingId and quantity required"));
        var listingOpt = cropRepo.findById(listingId);
        if (listingOpt.isEmpty() || !listingOpt.get().getStatus().equals(CropListing.Status.available))
            return ResponseEntity.status(404).body(Map.of("error", "Listing not found or unavailable"));
        CropListing listing = listingOpt.get();
        if (req.getQuantity().compareTo(listing.getQuantity()) > 0)
            return ResponseEntity.badRequest().body(Map.of("error", "Requested quantity exceeds available stock"));
        BigDecimal productAmount = req.getProductAmount() != null
                ? req.getProductAmount() : req.getQuantity().multiply(listing.getPricePerUnit());
        BigDecimal vehicleAmount = req.getVehicleAmount() != null ? req.getVehicleAmount() : BigDecimal.ZERO;
        BigDecimal totalPrice = req.getTotalPrice() != null ? req.getTotalPrice() : productAmount.add(vehicleAmount);
        Order order = Order.builder().listing(listing).buyer(user).farmer(listing.getFarmer())
                .quantity(req.getQuantity()).productAmount(productAmount)
                .vehicleAmount(vehicleAmount.compareTo(BigDecimal.ZERO) > 0 ? vehicleAmount : null)
                .vehicleId(req.getVehicleId()).vehicleName(req.getVehicleName())
                .paymentMethod(req.getPaymentMethod()).totalPrice(totalPrice).message(req.getMessage()).build();
        order = orderRepo.save(order);
        String msg = user.getName() + " placed an order for " + req.getQuantity()
                + " " + listing.getUnit() + " of " + listing.getCropName() + " — ₹" + productAmount;
        if (vehicleAmount.compareTo(BigDecimal.ZERO) > 0)
            msg += " + Vehicle ₹" + vehicleAmount + " = Total ₹" + totalPrice;
        notifRepo.save(Notification.builder().user(listing.getFarmer())
                .title("🛒 New Order Received!").message(msg).type(Notification.NotifType.order).build());
        return ResponseEntity.status(201).body(Map.of(
                "message", "Order placed successfully", "id", order.getId(), "order_id", order.getId(),
                "total_price", totalPrice, "product_amount", productAmount, "vehicle_amount", vehicleAmount));
    }

    @GetMapping("/my")
    public ResponseEntity<?> myOrders(@AuthenticationPrincipal User user) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        List<Order> orders = user.getRole().equals(User.Role.buyer)
                ? orderRepo.findByBuyerWithDetails(user) : orderRepo.findByFarmerWithDetails(user);
        return ResponseEntity.ok(orders.stream().map(OrderDto.Response::from).collect(Collectors.toList()));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(@AuthenticationPrincipal User user,
                                          @PathVariable Long id, @RequestBody OrderDto.StatusRequest req) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        var orderOpt = orderRepo.findById(id);
        if (orderOpt.isEmpty()) return ResponseEntity.status(404).body(Map.of("error", "Order not found"));
        Order order = orderOpt.get();
        if (user.getRole().equals(User.Role.farmer) && !order.getFarmer().getId().equals(user.getId()))
            return ResponseEntity.status(403).body(Map.of("error", "Unauthorized"));
        if (user.getRole().equals(User.Role.buyer) && !order.getBuyer().getId().equals(user.getId()))
            return ResponseEntity.status(403).body(Map.of("error", "Unauthorized"));
        Order.Status status = Order.Status.valueOf(req.getStatus());
        order.setStatus(status);
        orderRepo.save(order);
        if (status.equals(Order.Status.accepted)) {
            CropListing l = order.getListing();
            l.setQuantity(l.getQuantity().subtract(order.getQuantity()));
            cropRepo.save(l);
        }
        User notifyUser = user.getRole().equals(User.Role.farmer) ? order.getBuyer() : order.getFarmer();
        notifRepo.save(Notification.builder().user(notifyUser)
                .title("📦 Order " + capitalize(req.getStatus()))
                .message("Your order #" + order.getId() + " for " + order.getListing().getCropName() + " has been " + req.getStatus())
                .type(Notification.NotifType.order).build());
        return ResponseEntity.ok(Map.of("message", "Order " + req.getStatus()));
    }

    @GetMapping("/notifications")
    public ResponseEntity<?> getNotifications(@AuthenticationPrincipal User user) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        return ResponseEntity.ok(notifRepo.findTop20ByUserOrderByCreatedAtDesc(user).stream().map(n -> Map.of(
                "id", n.getId(), "title", n.getTitle(), "message", n.getMessage(),
                "type", n.getType().name(), "isRead", n.getIsRead(), "createdAt", n.getCreatedAt().toString()
        )).collect(Collectors.toList()));
    }

    @PatchMapping("/notifications/{id}/read")
    public ResponseEntity<?> markRead(@AuthenticationPrincipal User user, @PathVariable Long id) {
        notifRepo.findById(id).ifPresent(n -> { n.setIsRead(true); notifRepo.save(n); });
        return ResponseEntity.ok(Map.of("message", "Marked as read"));
    }

    private String capitalize(String s) {
        return s == null || s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1).toLowerCase();
    }
}
