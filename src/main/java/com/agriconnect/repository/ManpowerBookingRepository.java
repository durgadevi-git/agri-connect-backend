package com.agriconnect.repository;

import com.agriconnect.entity.ManpowerBooking;
import com.agriconnect.entity.ManpowerListing;
import com.agriconnect.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ManpowerBookingRepository extends JpaRepository<ManpowerBooking, Long> {

    @Query("SELECT mb FROM ManpowerBooking mb JOIN FETCH mb.listing JOIN FETCH mb.hirer WHERE mb.worker = :worker ORDER BY mb.createdAt DESC")
    List<ManpowerBooking> findByWorkerWithDetails(@Param("worker") User worker);

    @Query("SELECT mb FROM ManpowerBooking mb JOIN FETCH mb.listing JOIN FETCH mb.worker WHERE mb.hirer = :hirer ORDER BY mb.createdAt DESC")
    List<ManpowerBooking> findByHirerWithDetails(@Param("hirer") User hirer);

    // Hibernate 6 fix: use string literals for enum values in NOT IN
    @Query("SELECT mb FROM ManpowerBooking mb WHERE mb.listing = :listing AND mb.workDate = :date AND mb.bookingMode = 'hourly' AND mb.status NOT IN ('rejected', 'completed')")
    List<ManpowerBooking> findActiveHourlyBookings(@Param("listing") ManpowerListing listing, @Param("date") LocalDate date);

    @Query("SELECT mb FROM ManpowerBooking mb WHERE mb.listing = :listing AND mb.workDate = :date AND mb.bookingMode = 'daily' AND mb.status NOT IN ('rejected', 'completed')")
    List<ManpowerBooking> findActiveDailyBookings(@Param("listing") ManpowerListing listing, @Param("date") LocalDate date);
}
