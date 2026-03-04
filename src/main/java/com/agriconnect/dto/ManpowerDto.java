package com.agriconnect.dto;

import com.agriconnect.entity.ManpowerBooking;
import com.agriconnect.entity.ManpowerListing;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class ManpowerDto {

    @Data
    public static class CreateRequest {
        private String title;
        private String skills;
        private BigDecimal dailyRate;
        private BigDecimal hourlyRate;   // optional
        private String location;
        private String experience;
        private String description;
    }

    @Data
    public static class UpdateRequest extends CreateRequest {
        private String availability;
    }

    @Data
    public static class HireRequest {
        private Long workerId;
        private Long listingId;
        private String message;
        private String workDate;
        private Integer days;
        private String bookingMode;   // "daily" or "hourly"
        private Integer startHour;
        private Integer numHours;
    }

    @Data @Builder
    public static class Response {
        private Long id;
        private Long workerId;
        private String workerName;
        private String workerPhone;
        private String workerLocation;
        private String workerProfileImg;
        private Boolean workerOnline;
        private String title;
        private String skills;
        private BigDecimal dailyRate;
        private BigDecimal hourlyRate;
        private String location;
        private String experience;
        private String availability;
        private String description;
        private LocalDateTime createdAt;

        public static Response from(ManpowerListing m) {
            return Response.builder()
                    .id(m.getId()).workerId(m.getWorker().getId())
                    .workerName(m.getWorker().getName()).workerPhone(m.getWorker().getPhone())
                    .workerLocation(m.getWorker().getLocation()).workerProfileImg(m.getWorker().getProfileImg())
                    .workerOnline(m.getWorker().getIsOnline())
                    .title(m.getTitle()).skills(m.getSkills()).dailyRate(m.getDailyRate())
                    .hourlyRate(m.getHourlyRate())
                    .location(m.getLocation()).experience(m.getExperience())
                    .availability(m.getAvailability().name()).description(m.getDescription())
                    .createdAt(m.getCreatedAt()).build();
        }
    }

    @Data @Builder
    public static class BookingResponse {
        private Long id;
        private Long listingId;
        private String listingTitle;
        private Long hirerId;
        private String hirerName;
        private Long workerId;
        private String workerName;
        private LocalDate workDate;
        private String bookingMode;
        private Integer startHour;
        private Integer numHours;
        private Integer days;
        private BigDecimal totalPrice;
        private String status;
        private String message;
        private LocalDateTime createdAt;

        public static BookingResponse from(ManpowerBooking mb) {
            return BookingResponse.builder()
                    .id(mb.getId()).listingId(mb.getListing().getId())
                    .listingTitle(mb.getListing().getTitle())
                    .hirerId(mb.getHirer().getId()).hirerName(mb.getHirer().getName())
                    .workerId(mb.getWorker().getId()).workerName(mb.getWorker().getName())
                    .workDate(mb.getWorkDate())
                    .bookingMode(mb.getBookingMode())
                    .startHour(mb.getStartHour()).numHours(mb.getNumHours())
                    .days(mb.getDays()).totalPrice(mb.getTotalPrice())
                    .status(mb.getStatus().name()).message(mb.getMessage())
                    .createdAt(mb.getCreatedAt()).build();
        }
    }

    @Data @Builder
    public static class AvailabilityResponse {
        private Long listingId;
        private LocalDate date;
        private boolean fullyBooked;
        private List<Integer> bookedHours;
    }
}
