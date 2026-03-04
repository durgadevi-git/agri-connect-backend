package com.agriconnect.repository;

import com.agriconnect.entity.Order;
import com.agriconnect.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query("SELECT o FROM Order o JOIN FETCH o.listing JOIN FETCH o.farmer WHERE o.buyer = :buyer ORDER BY o.createdAt DESC")
    List<Order> findByBuyerWithDetails(@Param("buyer") User buyer);

    @Query("SELECT o FROM Order o JOIN FETCH o.listing JOIN FETCH o.buyer WHERE o.farmer = :farmer ORDER BY o.createdAt DESC")
    List<Order> findByFarmerWithDetails(@Param("farmer") User farmer);
}
