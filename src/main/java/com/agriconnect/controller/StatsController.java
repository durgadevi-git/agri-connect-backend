package com.agriconnect.controller;

import com.agriconnect.entity.User;
import com.agriconnect.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class StatsController {

    private final UserRepository userRepo;
    private final CropListingRepository cropRepo;
    private final OrderRepository orderRepo;
    private final VehicleRepository vehicleRepo;

    @GetMapping("/health")
    public ResponseEntity<?> health() {
        return ResponseEntity.ok(Map.of("status", "OK", "message", "🌾 Agri Connect Hub API"));
    }

    @GetMapping("/stats")
    public ResponseEntity<?> stats() {
        long totalFarmers = userRepo.findAll().stream().filter(u -> u.getRole() == User.Role.farmer).count();
        long totalBuyers = userRepo.findAll().stream().filter(u -> u.getRole() == User.Role.buyer).count();
        long activeListings = cropRepo.countActive();
        long totalOrders = orderRepo.count();
        long totalVehicles = vehicleRepo.count();

        return ResponseEntity.ok(Map.of(
                "total_farmers", totalFarmers,
                "total_buyers", totalBuyers,
                "active_listings", activeListings,
                "total_orders", totalOrders,
                "total_vehicles", totalVehicles
        ));
    }
}
