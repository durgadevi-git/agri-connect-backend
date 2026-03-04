package com.agriconnect.controller;

import com.agriconnect.dto.CropDto;
import com.agriconnect.entity.CropListing;
import com.agriconnect.entity.User;
import com.agriconnect.repository.CropListingRepository;
import com.agriconnect.repository.MarketPriceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/crops")
@RequiredArgsConstructor
public class CropController {

    private final CropListingRepository cropRepo;
    private final MarketPriceRepository marketPriceRepo;

    @GetMapping
    public ResponseEntity<?> getAll(@RequestParam(required = false) String search,
                                    @RequestParam(required = false) String category,
                                    @RequestParam(required = false) String location,
                                    @RequestParam(required = false) String sort) {
        var listings = cropRepo.findAllAvailable().stream()
                .filter(c -> search == null || c.getCropName().toLowerCase().contains(search.toLowerCase())
                        || (c.getDescription() != null && c.getDescription().toLowerCase().contains(search.toLowerCase())))
                .filter(c -> category == null || category.equals(c.getCategory()))
                .filter(c -> location == null || (c.getLocation() != null && c.getLocation().toLowerCase().contains(location.toLowerCase())))
                .collect(Collectors.toList());

        return ResponseEntity.ok(listings.stream().map(CropDto.Response::from).collect(Collectors.toList()));
    }

    @GetMapping("/market/prices")
    public ResponseEntity<?> getMarketPrices() {
        return ResponseEntity.ok(marketPriceRepo.findAllByOrderByIdAsc());
    }

    @GetMapping("/my/listings")
    public ResponseEntity<?> myListings(@AuthenticationPrincipal User user) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        return ResponseEntity.ok(cropRepo.findByFarmerOrderByCreatedAtDesc(user)
                .stream().map(CropDto.Response::from).collect(Collectors.toList()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getOne(@PathVariable Long id) {
        return cropRepo.findById(id).map(c -> {
            c.setViews(c.getViews() + 1);
            cropRepo.save(c);
            return ResponseEntity.ok((Object) CropDto.Response.from(c));
        }).orElse(ResponseEntity.status(404).body(Map.of("error", "Not found")));
    }

    @PostMapping
    public ResponseEntity<?> create(@AuthenticationPrincipal User user,
                                    @RequestBody CropDto.CreateRequest req) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        if (!user.getRole().equals(User.Role.farmer))
            return ResponseEntity.status(403).body(Map.of("error", "Farmers only"));
        if (req.getCropName() == null || req.getQuantity() == null || req.getPricePerUnit() == null)
            return ResponseEntity.badRequest().body(Map.of("error", "Crop name, quantity, and price are required"));

        CropListing crop = CropListing.builder()
                .farmer(user).cropName(req.getCropName()).category(req.getCategory())
                .quantity(req.getQuantity()).unit(req.getUnit() != null ? req.getUnit() : "kg")
                .pricePerUnit(req.getPricePerUnit()).description(req.getDescription())
                .location(req.getLocation()).harvestDate(req.getHarvestDate())
                .imageUrl(req.getImageUrl()).build();

        crop = cropRepo.save(crop);
        return ResponseEntity.status(201).body(Map.of("message", "Listing created", "id", crop.getId()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@AuthenticationPrincipal User user,
                                    @PathVariable Long id,
                                    @RequestBody CropDto.UpdateRequest req) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        return cropRepo.findByIdAndFarmer(id, user).map(c -> {
            c.setCropName(req.getCropName()); c.setCategory(req.getCategory());
            c.setQuantity(req.getQuantity()); c.setUnit(req.getUnit() != null ? req.getUnit() : "kg");
            c.setPricePerUnit(req.getPricePerUnit()); c.setDescription(req.getDescription());
            c.setLocation(req.getLocation()); c.setHarvestDate(req.getHarvestDate());
            if (req.getImageUrl() != null) c.setImageUrl(req.getImageUrl());
            if (req.getStatus() != null) c.setStatus(CropListing.Status.valueOf(req.getStatus()));
            cropRepo.save(c);
            return ResponseEntity.ok((Object) Map.of("message", "Updated"));
        }).orElse(ResponseEntity.status(404).body(Map.of("error", "Not found or unauthorized")));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@AuthenticationPrincipal User user, @PathVariable Long id) {
        if (user == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        cropRepo.findByIdAndFarmer(id, user).ifPresent(cropRepo::delete);
        return ResponseEntity.ok(Map.of("message", "Deleted"));
    }
}
