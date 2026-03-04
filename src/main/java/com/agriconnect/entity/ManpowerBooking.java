package com.agriconnect.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Hour-based manpower bookings.
 * Tracks which worker, which date, start hour and duration so
 * the UI can show real-time slot availability.
 */
@Entity
@Table(name = "manpower_bookings")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class ManpowerBooking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "listing_id", nullable = false)
    private ManpowerListing listing;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hirer_id", nullable = false)
    private User hirer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "worker_id", nullable = false)
    private User worker;

    @Column(name = "work_date", nullable = false)
    private LocalDate workDate;

    /** Booking mode: "hourly" or "daily" */
    @Column(name = "booking_mode", length = 10)
    @Builder.Default
    private String bookingMode = "daily";

    /** Start hour (0-23) for hourly mode */
    @Column(name = "start_hour")
    private Integer startHour;

    /** Duration in hours for hourly mode */
    @Column(name = "num_hours")
    private Integer numHours;

    @Builder.Default
    private Integer days = 1;

    @Column(name = "total_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalPrice;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private BookingStatus status = BookingStatus.pending;

    @Column(columnDefinition = "TEXT")
    private String message;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public enum BookingStatus { pending, accepted, rejected, completed }
}
