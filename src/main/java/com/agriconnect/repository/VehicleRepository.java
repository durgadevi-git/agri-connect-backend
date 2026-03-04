package com.agriconnect.repository;

import com.agriconnect.entity.User;
import com.agriconnect.entity.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
    List<Vehicle> findByOwnerOrderByCreatedAtDesc(User owner);

    @Query("SELECT v FROM Vehicle v JOIN FETCH v.owner WHERE v.status = 'available' ORDER BY v.createdAt DESC")
    List<Vehicle> findAllAvailable();

    @Query("SELECT v FROM Vehicle v JOIN FETCH v.owner WHERE v.status = 'available' AND v.type = :type ORDER BY v.createdAt DESC")
    List<Vehicle> findAvailableByType(@Param("type") Vehicle.VehicleType type);
}
