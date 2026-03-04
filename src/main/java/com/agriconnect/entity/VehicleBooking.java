package com.agriconnect.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "vehicle_bookings")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class VehicleBooking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booker_id", nullable = false)
    private User booker;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(name = "hire_date", nullable = false)
    private LocalDate hireDate;

    @Builder.Default
    private Integer days = 1;

    /** Booking mode: "hourly" or "daily" */
    @Column(name = "booking_mode", length = 10)
    @Builder.Default
    private String bookingMode = "daily";

    /** Start hour (0-23) for hourly bookings */
    @Column(name = "start_hour")
    private Integer startHour;

    /** Duration in hours for hourly bookings */
    @Column(name = "num_hours")
    private Integer numHours;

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
