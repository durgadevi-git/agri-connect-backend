package com.agriconnect.controller;

import com.agriconnect.dto.ManpowerDto;
import com.agriconnect.entity.*;
import com.agriconnect.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/manpower")
@RequiredArgsConstructor
public class ManpowerController {

    private final ManpowerListingRepository manpowerRepo;
    private final ManpowerBookingRepository bookingRepo;
    private final UserRepository userRepo;
    private final NotificationRepository notifRepo;
    private final MessageRepository messageRepo;

    @GetMapping
    public ResponseEntity<?> getAll(@RequestParam(required = false) String location,
                                    @RequestParam(required = false) String skill) {
        var listings = manpowerRepo.findAllAvailable().stream()
                .filter(m -> location == null || (m.getLocation() != null && m.getLocation().toLowerCase().contains(location.toLowerCase())))
                .filter(m -> skill == null || (m.getSkills() != null && m.getSkills().toLowerCase().contains(skill.toLowerCase())))
                .map(ManpowerDto.Response::from).collect(Collectors.toList());
        return ResponseEntity.ok(listings);
    }

    @GetMapping("/my")
    public ResponseEntity<?> myListings(@AuthenticationPrincipal User user) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        return ResponseEntity.ok(manpowerRepo.findByWorkerOrderByCreatedAtDesc(user)
                .stream().map(ManpowerDto.Response::from).collect(Collectors.toList()));
    }

    @GetMapping("/bookings")
    public ResponseEntity<?> getBookings(@AuthenticationPrincipal User user) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        var bookings = user.getRole().equals(User.Role.manpower)
                ? bookingRepo.findByWorkerWithDetails(user)
                : bookingRepo.findByHirerWithDetails(user);
        return ResponseEntity.ok(bookings.stream().map(ManpowerDto.BookingResponse::from).collect(Collectors.toList()));
    }

    /**
     * GET /api/manpower/{id}/availability?date=2026-03-05
     * Returns booked hours for a manpower listing on a specific date.
     */
    @GetMapping("/{id}/availability")
    public ResponseEntity<?> getAvailability(@PathVariable Long id,
                                             @RequestParam(required = false) String date) {
        var mOpt = manpowerRepo.findById(id);
        if (mOpt.isEmpty()) return ResponseEntity.status(404).body(Map.of("error", "Listing not found"));

        ManpowerListing listing = mOpt.get();
        LocalDate checkDate = LocalDate.now();
        if (date != null && !date.isBlank()) {
            try { checkDate = LocalDate.parse(date); } catch (Exception ignored) {}
        }

        var dailyBookings = bookingRepo.findActiveDailyBookings(listing, checkDate);
        if (!dailyBookings.isEmpty()) {
            return ResponseEntity.ok(ManpowerDto.AvailabilityResponse.builder()
                    .listingId(id).date(checkDate).fullyBooked(true)
                    .bookedHours(Collections.emptyList()).build());
        }

        var hourlyBookings = bookingRepo.findActiveHourlyBookings(listing, checkDate);
        List<Integer> bookedHours = new ArrayList<>();
        for (ManpowerBooking b : hourlyBookings) {
            if (b.getStartHour() != null && b.getNumHours() != null) {
                for (int h = b.getStartHour(); h < b.getStartHour() + b.getNumHours() && h < 24; h++) {
                    if (!bookedHours.contains(h)) bookedHours.add(h);
                }
            }
        }

        return ResponseEntity.ok(ManpowerDto.AvailabilityResponse.builder()
                .listingId(id).date(checkDate).fullyBooked(false).bookedHours(bookedHours).build());
    }

    @PostMapping
    public ResponseEntity<?> create(@AuthenticationPrincipal User user,
                                    @RequestBody ManpowerDto.CreateRequest req) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        if (!user.getRole().equals(User.Role.manpower))
            return ResponseEntity.status(403).body(Map.of("error", "Manpower workers only"));
        if (req.getTitle() == null || req.getDailyRate() == null)
            return ResponseEntity.badRequest().body(Map.of("error", "Title and daily rate required"));

        ManpowerListing m = ManpowerListing.builder()
                .worker(user).title(req.getTitle()).skills(req.getSkills())
                .dailyRate(req.getDailyRate()).hourlyRate(req.getHourlyRate())
                .location(req.getLocation()).experience(req.getExperience())
                .description(req.getDescription()).build();
        m = manpowerRepo.save(m);
        return ResponseEntity.status(201).body(Map.of("message", "Profile listed!", "id", m.getId()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@AuthenticationPrincipal User user,
                                    @PathVariable Long id,
                                    @RequestBody ManpowerDto.UpdateRequest req) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        return manpowerRepo.findById(id).map(m -> {
            if (!m.getWorker().getId().equals(user.getId()))
                return ResponseEntity.status(403).body((Object) Map.of("error", "Unauthorized"));
            m.setTitle(req.getTitle()); m.setSkills(req.getSkills());
            m.setDailyRate(req.getDailyRate()); m.setHourlyRate(req.getHourlyRate());
            m.setLocation(req.getLocation()); m.setExperience(req.getExperience());
            m.setDescription(req.getDescription());
            if (req.getAvailability() != null)
                m.setAvailability(ManpowerListing.Availability.valueOf(req.getAvailability()));
            manpowerRepo.save(m);
            return ResponseEntity.ok((Object) Map.of("message", "Updated"));
        }).orElse(ResponseEntity.status(404).body(Map.of("error", "Not found")));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@AuthenticationPrincipal User user, @PathVariable Long id) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        manpowerRepo.findById(id).ifPresent(m -> {
            if (m.getWorker().getId().equals(user.getId())) manpowerRepo.delete(m);
        });
        return ResponseEntity.ok(Map.of("message", "Deleted"));
    }

    @PostMapping("/hire")
    public ResponseEntity<?> hire(@AuthenticationPrincipal User user,
                                  @RequestBody ManpowerDto.HireRequest req) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));

        var workerOpt = userRepo.findById(req.getWorkerId());
        if (workerOpt.isEmpty() || !workerOpt.get().getRole().equals(User.Role.manpower))
            return ResponseEntity.status(404).body(Map.of("error", "Worker not found"));

        User worker = workerOpt.get();
        String mode = "hourly".equalsIgnoreCase(req.getBookingMode()) ? "hourly" : "daily";

        // Resolve listing
        ManpowerListing listing = null;
        if (req.getListingId() != null) {
            listing = manpowerRepo.findById(req.getListingId()).orElse(null);
        }
        if (listing == null) {
            var workerListings = manpowerRepo.findByWorkerOrderByCreatedAtDesc(worker);
            if (workerListings.isEmpty())
                return ResponseEntity.status(404).body(Map.of("error", "Worker has no active listings"));
            listing = workerListings.get(0);
        }

        LocalDate workDate = LocalDate.now();
        if (req.getWorkDate() != null && !req.getWorkDate().isBlank()) {
            try { workDate = LocalDate.parse(req.getWorkDate()); } catch (Exception ignored) {}
        }

        BigDecimal total;
        ManpowerBooking booking;

        if ("hourly".equals(mode)) {
            int numHours = (req.getNumHours() != null && req.getNumHours() > 0) ? req.getNumHours() : 1;
            int startHour = (req.getStartHour() != null) ? req.getStartHour() : 8;

            // Conflict check
            var dailyConflict = bookingRepo.findActiveDailyBookings(listing, workDate);
            if (!dailyConflict.isEmpty())
                return ResponseEntity.status(409).body(Map.of("error", "Worker is fully booked for this day"));

            var existingHourly = bookingRepo.findActiveHourlyBookings(listing, workDate);
            Set<Integer> takenHours = new HashSet<>();
            for (ManpowerBooking b : existingHourly) {
                if (b.getStartHour() != null && b.getNumHours() != null) {
                    for (int h = b.getStartHour(); h < b.getStartHour() + b.getNumHours() && h < 24; h++)
                        takenHours.add(h);
                }
            }
            for (int h = startHour; h < startHour + numHours && h < 24; h++) {
                if (takenHours.contains(h))
                    return ResponseEntity.status(409).body(Map.of("error",
                            "Slot conflict: hour " + h + ":00 is already booked"));
            }

            BigDecimal hourRate = (listing.getHourlyRate() != null && listing.getHourlyRate().compareTo(BigDecimal.ZERO) > 0)
                    ? listing.getHourlyRate()
                    : listing.getDailyRate().divide(BigDecimal.valueOf(8));
            total = hourRate.multiply(BigDecimal.valueOf(numHours));

            booking = ManpowerBooking.builder()
                    .listing(listing).hirer(user).worker(worker)
                    .workDate(workDate).bookingMode("hourly")
                    .startHour(startHour).numHours(numHours).days(1)
                    .totalPrice(total).message(req.getMessage()).build();

            notifRepo.save(Notification.builder()
                    .user(worker)
                    .title("👷 Hourly Hire Request!")
                    .message(user.getName() + " wants to hire you on " + workDate
                            + " from " + startHour + ":00 for " + numHours + " hour(s)")
                    .type(Notification.NotifType.manpower).build());

        } else {
            int days = req.getDays() != null ? req.getDays() : 1;

            var dailyConflict = bookingRepo.findActiveDailyBookings(listing, workDate);
            if (!dailyConflict.isEmpty())
                return ResponseEntity.status(409).body(Map.of("error", "Worker is already booked for this day"));

            total = listing.getDailyRate().multiply(BigDecimal.valueOf(days));

            booking = ManpowerBooking.builder()
                    .listing(listing).hirer(user).worker(worker)
                    .workDate(workDate).bookingMode("daily").days(days)
                    .totalPrice(total).message(req.getMessage()).build();

            notifRepo.save(Notification.builder()
                    .user(worker)
                    .title("👷 Hire Request!")
                    .message(user.getName() + " wants to hire you for " + days + " day(s) from " + workDate
                            + ". Message: " + (req.getMessage() != null ? req.getMessage() : "No message"))
                    .type(Notification.NotifType.manpower).build());
        }

        bookingRepo.save(booking);

        messageRepo.save(Message.builder()
                .sender(user).receiver(worker)
                .message("Hire Request: " + (req.getMessage() != null ? req.getMessage() : "I want to hire you"))
                .build());

        return ResponseEntity.ok(Map.of("message", "Hire request sent!", "total", total));
    }

    @PatchMapping("/bookings/{id}")
    public ResponseEntity<?> updateBooking(@AuthenticationPrincipal User user,
                                           @PathVariable Long id,
                                           @RequestBody Map<String, String> body) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        var bOpt = bookingRepo.findById(id);
        if (bOpt.isEmpty()) return ResponseEntity.status(404).body(Map.of("error", "Not found"));

        ManpowerBooking b = bOpt.get();
        String status = body.get("status");
        b.setStatus(ManpowerBooking.BookingStatus.valueOf(status));
        bookingRepo.save(b);

        notifRepo.save(Notification.builder()
                .user(b.getHirer())
                .title("Booking " + status + "!")
                .message("Your manpower booking has been " + status)
                .type(Notification.NotifType.manpower).build());

        return ResponseEntity.ok(Map.of("message", "Booking " + status));
    }
}
