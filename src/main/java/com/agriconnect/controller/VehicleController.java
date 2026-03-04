package com.agriconnect.controller;

import com.agriconnect.dto.VehicleDto;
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
@RequestMapping("/api/vehicles")
@RequiredArgsConstructor
public class VehicleController {

    private final VehicleRepository vehicleRepo;
    private final VehicleBookingRepository bookingRepo;
    private final NotificationRepository notifRepo;

    @GetMapping
    public ResponseEntity<?> getAll(@RequestParam(required = false) String type,
                                    @RequestParam(required = false) String location) {
        var vehicles = (type != null && !type.equals("All"))
                ? vehicleRepo.findAvailableByType(Vehicle.VehicleType.valueOf(type.replace(" ", "_")))
                : vehicleRepo.findAllAvailable();
        var result = vehicles.stream()
                .filter(v -> location == null || (v.getLocation() != null && v.getLocation().toLowerCase().contains(location.toLowerCase())))
                .map(VehicleDto.Response::from).collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/my")
    public ResponseEntity<?> myVehicles(@AuthenticationPrincipal User user) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        return ResponseEntity.ok(vehicleRepo.findByOwnerOrderByCreatedAtDesc(user)
                .stream().map(VehicleDto.Response::from).collect(Collectors.toList()));
    }

    @GetMapping("/bookings")
    public ResponseEntity<?> getBookings(@AuthenticationPrincipal User user) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        var bookings = user.getRole().equals(User.Role.vehicle_owner)
                ? bookingRepo.findByOwnerWithDetails(user)
                : bookingRepo.findByBookerWithDetails(user);
        return ResponseEntity.ok(bookings.stream().map(VehicleDto.BookingResponse::from).collect(Collectors.toList()));
    }

    /**
     * GET /api/vehicles/{id}/availability?date=2026-03-05
     * Returns which hours are already booked on that date so the UI
     * can render a live slot picker and block unavailable slots.
     */
    @GetMapping("/{id}/availability")
    public ResponseEntity<?> getAvailability(@PathVariable Long id,
                                             @RequestParam(required = false) String date) {
        var vOpt = vehicleRepo.findById(id);
        if (vOpt.isEmpty()) return ResponseEntity.status(404).body(Map.of("error", "Vehicle not found"));

        Vehicle v = vOpt.get();
        LocalDate checkDate = LocalDate.now();
        if (date != null && !date.isBlank()) {
            try { checkDate = LocalDate.parse(date); } catch (Exception ignored) {}
        }

        // Check if a daily booking blocks the whole day
        var dailyBookings = bookingRepo.findActiveDailyBookings(v, checkDate);
        if (!dailyBookings.isEmpty()) {
            return ResponseEntity.ok(VehicleDto.AvailabilityResponse.builder()
                    .vehicleId(id).date(checkDate)
                    .fullyBooked(true)
                    .bookedHours(Collections.emptyList())
                    .build());
        }

        // Collect booked hourly slots
        var hourlyBookings = bookingRepo.findActiveHourlyBookings(v, checkDate);
        List<Integer> bookedHours = new ArrayList<>();
        for (VehicleBooking b : hourlyBookings) {
            if (b.getStartHour() != null && b.getNumHours() != null) {
                for (int h = b.getStartHour(); h < b.getStartHour() + b.getNumHours() && h < 24; h++) {
                    if (!bookedHours.contains(h)) bookedHours.add(h);
                }
            }
        }

        return ResponseEntity.ok(VehicleDto.AvailabilityResponse.builder()
                .vehicleId(id).date(checkDate)
                .fullyBooked(false)
                .bookedHours(bookedHours)
                .build());
    }

    @PostMapping
    public ResponseEntity<?> createVehicle(@AuthenticationPrincipal User user,
                                           @RequestBody VehicleDto.CreateRequest req) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        if (!user.getRole().equals(User.Role.vehicle_owner))
            return ResponseEntity.status(403).body(Map.of("error", "Vehicle owners only"));
        if (req.getName() == null || req.getPrice() == null)
            return ResponseEntity.badRequest().body(Map.of("error", "Name and price required"));

        Vehicle.VehicleType vtype = Vehicle.VehicleType.Tractor;
        try { if (req.getType() != null) vtype = Vehicle.VehicleType.valueOf(req.getType().replace(" ", "_")); }
        catch (Exception ignored) {}

        Vehicle v = Vehicle.builder()
                .owner(user).name(req.getName()).numberPlate(req.getNumberPlate())
                .type(vtype).price(req.getPrice()).pricePerHour(req.getPricePerHour())
                .capacity(req.getCapacity()).location(req.getLocation())
                .description(req.getDescription()).build();
        v = vehicleRepo.save(v);
        return ResponseEntity.status(201).body(Map.of("message", "Vehicle listed!", "id", v.getId()));
    }

    @PostMapping("/book")
    public ResponseEntity<?> book(@AuthenticationPrincipal User user,
                                  @RequestBody VehicleDto.BookingRequest req) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        if (user.getRole().equals(User.Role.vehicle_owner))
            return ResponseEntity.status(403).body(Map.of("error", "Owners cannot book vehicles"));

        var vOpt = vehicleRepo.findById(req.getVehicleId());
        if (vOpt.isEmpty() || !vOpt.get().getStatus().equals(Vehicle.VehicleStatus.available))
            return ResponseEntity.status(404).body(Map.of("error", "Vehicle not available"));

        Vehicle v = vOpt.get();
        LocalDate hireDate = req.resolvedHireDate();
        String mode = req.resolvedMode();

        BigDecimal total;

        if ("hourly".equals(mode)) {
            int numHours = (req.getNumHours() != null && req.getNumHours() > 0) ? req.getNumHours() : 1;
            int startHour = (req.getStartHour() != null) ? req.getStartHour() : 6;

            // Validate slot availability
            var dailyConflict = bookingRepo.findActiveDailyBookings(v, hireDate);
            if (!dailyConflict.isEmpty())
                return ResponseEntity.status(409).body(Map.of("error", "Vehicle is fully booked for this day"));

            var existingHourly = bookingRepo.findActiveHourlyBookings(v, hireDate);
            Set<Integer> takenHours = new HashSet<>();
            for (VehicleBooking b : existingHourly) {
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

            // Calculate price: use pricePerHour if set, else derive from daily rate
            BigDecimal hourRate = (v.getPricePerHour() != null && v.getPricePerHour().compareTo(BigDecimal.ZERO) > 0)
                    ? v.getPricePerHour()
                    : v.getPrice().divide(BigDecimal.valueOf(8)); // assume 8hr work day
            total = hourRate.multiply(BigDecimal.valueOf(numHours));

            VehicleBooking booking = VehicleBooking.builder()
                    .vehicle(v).booker(user).owner(v.getOwner())
                    .hireDate(hireDate).days(1)
                    .bookingMode("hourly").startHour(startHour).numHours(numHours)
                    .totalPrice(total).message(req.getMessage()).build();
            booking = bookingRepo.save(booking);

            notifRepo.save(Notification.builder()
                    .user(v.getOwner())
                    .title("🚜 New Hourly Booking!")
                    .message(user.getName() + " wants to hire " + v.getName()
                            + " on " + hireDate + " from " + startHour + ":00 for " + numHours + " hour(s)")
                    .type(Notification.NotifType.vehicle).build());

            return ResponseEntity.status(201).body(Map.of(
                    "message", "Hourly booking request sent!",
                    "id", booking.getId(),
                    "total", total,
                    "hireDate", hireDate.toString(),
                    "startHour", startHour,
                    "numHours", numHours
            ));
        } else {
            // Daily booking
            int numDays = req.getDays() != null ? req.getDays() : 1;

            // Check daily conflict
            var dailyConflict = bookingRepo.findActiveDailyBookings(v, hireDate);
            if (!dailyConflict.isEmpty())
                return ResponseEntity.status(409).body(Map.of("error", "Vehicle is already booked for this day"));

            total = v.getPrice().multiply(BigDecimal.valueOf(numDays));

            VehicleBooking booking = VehicleBooking.builder()
                    .vehicle(v).booker(user).owner(v.getOwner())
                    .hireDate(hireDate).days(numDays)
                    .bookingMode("daily")
                    .totalPrice(total).message(req.getMessage()).build();
            booking = bookingRepo.save(booking);

            notifRepo.save(Notification.builder()
                    .user(v.getOwner())
                    .title("🚜 New Booking Request!")
                    .message(user.getName() + " wants to hire " + v.getName()
                            + " from " + hireDate + " for " + numDays + " day(s)")
                    .type(Notification.NotifType.vehicle).build());

            return ResponseEntity.status(201).body(Map.of(
                    "message", "Booking request sent!",
                    "id", booking.getId(),
                    "total", total,
                    "hireDate", hireDate.toString()
            ));
        }
    }

    @PatchMapping("/bookings/{id}")
    public ResponseEntity<?> updateBooking(@AuthenticationPrincipal User user,
                                           @PathVariable Long id,
                                           @RequestBody Map<String, String> body) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        var bOpt = bookingRepo.findById(id);
        if (bOpt.isEmpty()) return ResponseEntity.status(404).body(Map.of("error", "Not found"));

        VehicleBooking b = bOpt.get();
        String status = body.get("status");
        b.setStatus(VehicleBooking.BookingStatus.valueOf(status));
        bookingRepo.save(b);

        // For daily bookings, update vehicle status
        if ("daily".equals(b.getBookingMode())) {
            if ("accepted".equals(status)) {
                b.getVehicle().setStatus(Vehicle.VehicleStatus.booked);
                vehicleRepo.save(b.getVehicle());
            } else if ("completed".equals(status) || "rejected".equals(status)) {
                b.getVehicle().setStatus(Vehicle.VehicleStatus.available);
                vehicleRepo.save(b.getVehicle());
            }
        }

        notifRepo.save(Notification.builder()
                .user(b.getBooker())
                .title("Booking " + status + "!")
                .message("Your vehicle booking has been " + status)
                .type(Notification.NotifType.vehicle).build());

        return ResponseEntity.ok(Map.of("message", "Booking " + status));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(@AuthenticationPrincipal User user,
                                          @PathVariable Long id,
                                          @RequestBody Map<String, String> body) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        vehicleRepo.findById(id).ifPresent(v -> {
            if (v.getOwner().getId().equals(user.getId())) {
                v.setStatus(Vehicle.VehicleStatus.valueOf(body.get("status")));
                vehicleRepo.save(v);
            }
        });
        return ResponseEntity.ok(Map.of("message", "Updated"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@AuthenticationPrincipal User user, @PathVariable Long id) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        vehicleRepo.findById(id).ifPresent(v -> {
            if (v.getOwner().getId().equals(user.getId())) vehicleRepo.delete(v);
        });
        return ResponseEntity.ok(Map.of("message", "Deleted"));
    }
}
