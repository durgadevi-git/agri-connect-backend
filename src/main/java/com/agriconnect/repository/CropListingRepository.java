package com.agriconnect.repository;

import com.agriconnect.entity.CropListing;
import com.agriconnect.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CropListingRepository extends JpaRepository<CropListing, Long>, JpaSpecificationExecutor<CropListing> {
    List<CropListing> findByFarmerOrderByCreatedAtDesc(User farmer);

    @Query("SELECT cl FROM CropListing cl JOIN FETCH cl.farmer WHERE cl.status = 'available' ORDER BY cl.createdAt DESC")
    List<CropListing> findAllAvailable();

    Optional<CropListing> findByIdAndFarmer(Long id, User farmer);

    @Query("SELECT COUNT(cl) FROM CropListing cl WHERE cl.status = 'available'")
    long countActive();
}
