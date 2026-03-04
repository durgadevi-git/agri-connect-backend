package com.agriconnect.dto;

import com.agriconnect.entity.CropListing;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class CropDto {

    @Data
    public static class CreateRequest {
        private String cropName;
        private String category;
        private BigDecimal quantity;
        private String unit;
        private BigDecimal pricePerUnit;
        private String description;
        private String location;
        private LocalDate harvestDate;
        private String imageUrl;
    }

    @Data
    public static class UpdateRequest extends CreateRequest {
        private String status;
    }

    @Data @Builder
    public static class Response {
        private Long id;
        private Long farmerId;
        private String farmerName;
        private String farmerLocation;
        private String farmerPhone;
        private Boolean farmerOnline;
        private String cropName;
        private String category;
        private BigDecimal quantity;
        private String unit;
        private BigDecimal pricePerUnit;
        private String description;
        private String location;
        private LocalDate harvestDate;
        private String status;
        private String imageUrl;
        private Integer views;
        private LocalDateTime createdAt;

        public static Response from(CropListing c) {
            return Response.builder()
                    .id(c.getId())
                    .farmerId(c.getFarmer().getId())
                    .farmerName(c.getFarmer().getName())
                    .farmerLocation(c.getFarmer().getLocation())
                    .farmerPhone(c.getFarmer().getPhone())
                    .farmerOnline(c.getFarmer().getIsOnline())
                    .cropName(c.getCropName()).category(c.getCategory())
                    .quantity(c.getQuantity()).unit(c.getUnit())
                    .pricePerUnit(c.getPricePerUnit())
                    .description(c.getDescription()).location(c.getLocation())
                    .harvestDate(c.getHarvestDate())
                    .imageUrl(c.getImageUrl())
                    .status(c.getStatus().name()).views(c.getViews())
                    .createdAt(c.getCreatedAt()).build();
        }
    }
}
