package com.agriconnect.dto;

import com.agriconnect.entity.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class VehicleDto {

    @Data
    public static class CreateRequest {
        private String name;
        private String numberPlate;
        private String type;
        private BigDecimal price;         // price per day
        private BigDecimal pricePerHour;  // optional: if owner sets hourly rate
        private String capacity;
        private String location;
        private String description;
    }

    @Data @Builder
    public static class Response {
        private Long id;
        private Long ownerId;
        private String ownerName;
        private String ownerPhone;
        private String ownerLocation;
        private String name;
        private String numberPlate;
        private String type;
        private BigDecimal price;
        private BigDecimal pricePerHour;
        private String capacity;
        private String location;
        private String description;
        private String status;
        private LocalDateTime createdAt;

        public static Response from(Vehicle v) {
            return Response.builder()
                    .id(v.getId()).ownerId(v.getOwner().getId())
                    .ownerName(v.getOwner().getName()).ownerPhone(v.getOwner().getPhone())
                    .ownerLocation(v.getOwner().getLocation())
                    .name(v.getName()).numberPlate(v.getNumberPlate())
                    .type(v.getType().name()).price(v.getPrice())
                    .pricePerHour(v.getPricePerHour())
                    .capacity(v.getCapacity()).location(v.getLocation())
                    .description(v.getDescription()).status(v.getStatus().name())
                    .createdAt(v.getCreatedAt()).build();
        }
    }

    @Data
    public static class BookingRequest {
        private Long vehicleId;
        private LocalDate hireDate;
        private String hireDateStr;     // fallback raw string
        private Integer days;
        private String bookingMode;     // "daily" or "hourly"
        private Integer startHour;      // 0-23 for hourly
        private Integer numHours;       // hours for hourly
        private String message;

        public LocalDate resolvedHireDate() {
            if (hireDate != null) return hireDate;
            if (hireDateStr != null && !hireDateStr.isBlank()) {
                try { return LocalDate.parse(hireDateStr.trim()); } catch (Exception ignored) {}
            }
            return LocalDate.now();
        }

        public String resolvedMode() {
            return "hourly".equalsIgnoreCase(bookingMode) ? "hourly" : "daily";
        }
    }

    @Data @Builder
    public static class BookingResponse {
        private Long id;
        private Long vehicleId;
        private String vehicleName;
        private String vehicleType;
        private BigDecimal vehiclePrice;
        private Long bookerId;
        private String bookerName;
        private String bookerPhone;
        private Long ownerId;
        private String ownerName;
        private String ownerPhone;
        private LocalDate hireDate;
        private Integer days;
        private String bookingMode;
        private Integer startHour;
        private Integer numHours;
        private BigDecimal totalPrice;
        private String status;
        private String message;
        private LocalDateTime createdAt;

        public static BookingResponse from(VehicleBooking vb) {
            return BookingResponse.builder()
                    .id(vb.getId()).vehicleId(vb.getVehicle().getId())
                    .vehicleName(vb.getVehicle().getName()).vehicleType(vb.getVehicle().getType().name())
                    .vehiclePrice(vb.getVehicle().getPrice())
                    .bookerId(vb.getBooker().getId()).bookerName(vb.getBooker().getName())
                    .bookerPhone(vb.getBooker().getPhone())
                    .ownerId(vb.getOwner().getId()).ownerName(vb.getOwner().getName())
                    .ownerPhone(vb.getOwner().getPhone())
                    .hireDate(vb.getHireDate()).days(vb.getDays())
                    .bookingMode(vb.getBookingMode())
                    .startHour(vb.getStartHour()).numHours(vb.getNumHours())
                    .totalPrice(vb.getTotalPrice()).status(vb.getStatus().name())
                    .message(vb.getMessage()).createdAt(vb.getCreatedAt()).build();
        }
    }

    /** Availability response: which hours are taken on a specific date */
    @Data @Builder
    public static class AvailabilityResponse {
        private Long vehicleId;
        private LocalDate date;
        private boolean fullyBooked;      // true if daily booking exists
        private List<Integer> bookedHours; // list of taken hour slots
    }
}
