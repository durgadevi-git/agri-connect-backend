package com.agriconnect.repository;

import com.agriconnect.entity.ManpowerListing;
import com.agriconnect.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface ManpowerListingRepository extends JpaRepository<ManpowerListing, Long> {
    List<ManpowerListing> findByWorkerOrderByCreatedAtDesc(User worker);

    @Query("SELECT m FROM ManpowerListing m JOIN FETCH m.worker WHERE m.availability = 'available' ORDER BY m.createdAt DESC")
    List<ManpowerListing> findAllAvailable();
}
