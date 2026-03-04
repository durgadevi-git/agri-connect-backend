package com.agriconnect.dto;

import com.agriconnect.entity.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class OrderDto {

    @Data
    public static class CreateRequest {
        private Long cropListingId;  // frontend sends cropListingId
        private Long listingId;      // fallback
        private BigDecimal quantity;
        private String message;
        private BigDecimal productAmount;
        private BigDecimal vehicleAmount;
        private Long vehicleId;
        private String vehicleName;
        private String paymentMethod;
        private BigDecimal totalPrice;  // optional override

        public Long resolvedListingId() {
            return cropListingId != null ? cropListingId : listingId;
        }
    }

    @Data
    public static class StatusRequest { private String status; }

    @Data @Builder
    public static class Response {
        private Long id;
        private Long listingId;
        private String cropName;
        private String unit;
        private Long buyerId;
        private String buyerName;
        private String buyerPhone;
        private Long farmerId;
        private String farmerName;
        private String farmerPhone;
        private String farmerLocation;
        private BigDecimal quantity;
        private BigDecimal productAmount;
        private BigDecimal vehicleAmount;
        private Long vehicleId;
        private String vehicleName;
        private String paymentMethod;
        private BigDecimal totalPrice;
        private String status;
        private String message;
        private LocalDateTime createdAt;

        public static Response from(Order o) {
            return Response.builder()
                    .id(o.getId())
                    .listingId(o.getListing().getId())
                    .cropName(o.getListing().getCropName())
                    .unit(o.getListing().getUnit())
                    .buyerId(o.getBuyer().getId())
                    .buyerName(o.getBuyer().getName())
                    .buyerPhone(o.getBuyer().getPhone())
                    .farmerId(o.getFarmer().getId())
                    .farmerName(o.getFarmer().getName())
                    .farmerPhone(o.getFarmer().getPhone())
                    .farmerLocation(o.getFarmer().getLocation())
                    .quantity(o.getQuantity())
                    .productAmount(o.getProductAmount())
                    .vehicleAmount(o.getVehicleAmount())
                    .vehicleId(o.getVehicleId())
                    .vehicleName(o.getVehicleName())
                    .paymentMethod(o.getPaymentMethod())
                    .totalPrice(o.getTotalPrice())
                    .status(o.getStatus().name())
                    .message(o.getMessage())
                    .createdAt(o.getCreatedAt()).build();
        }
    }
}
