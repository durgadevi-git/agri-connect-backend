package com.agriconnect.repository;

import com.agriconnect.entity.User;
import com.agriconnect.entity.Vehicle;
import com.agriconnect.entity.VehicleBooking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface VehicleBookingRepository extends JpaRepository<VehicleBooking, Long> {

    @Query("SELECT vb FROM VehicleBooking vb JOIN FETCH vb.vehicle JOIN FETCH vb.booker WHERE vb.owner = :owner ORDER BY vb.createdAt DESC")
    List<VehicleBooking> findByOwnerWithDetails(@Param("owner") User owner);

    @Query("SELECT vb FROM VehicleBooking vb JOIN FETCH vb.vehicle JOIN FETCH vb.owner WHERE vb.booker = :booker ORDER BY vb.createdAt DESC")
    List<VehicleBooking> findByBookerWithDetails(@Param("booker") User booker);

    // Hibernate 6 fix: use string literals instead of fully-qualified enum paths
    @Query("SELECT vb FROM VehicleBooking vb WHERE vb.vehicle = :vehicle AND vb.hireDate = :date AND vb.bookingMode = 'hourly' AND vb.status NOT IN ('rejected', 'completed')")
    List<VehicleBooking> findActiveHourlyBookings(@Param("vehicle") Vehicle vehicle, @Param("date") LocalDate date);

    @Query("SELECT vb FROM VehicleBooking vb WHERE vb.vehicle = :vehicle AND vb.hireDate = :date AND vb.bookingMode = 'daily' AND vb.status NOT IN ('rejected', 'completed')")
    List<VehicleBooking> findActiveDailyBookings(@Param("vehicle") Vehicle vehicle, @Param("date") LocalDate date);
}
