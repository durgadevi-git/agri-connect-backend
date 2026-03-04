package com.agriconnect.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "vehicles")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "number_plate", length = 20)
    private String numberPlate;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private VehicleType type = VehicleType.Tractor;

    /** Price per day */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    /** Optional hourly rate */
    @Column(name = "price_per_hour", precision = 10, scale = 2)
    private BigDecimal pricePerHour;

    @Column(length = 100)
    private String capacity;

    @Column(length = 150)
    private String location;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private VehicleStatus status = VehicleStatus.available;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public enum VehicleType { Tractor, Mini_Truck, Heavy_Truck, Harvester, Trailer }
    public enum VehicleStatus { available, booked, unavailable }
}
