package com.agriconnect.config;

import com.agriconnect.entity.MarketPrice;
import com.agriconnect.entity.User;
import com.agriconnect.repository.MarketPriceRepository;
import com.agriconnect.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final MarketPriceRepository marketPriceRepo;
    private final UserRepository userRepo;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        // Seed default admin user
        if (!userRepo.existsByEmail("admin@gmail.com")) {
            User admin = User.builder()
                    .name("Admin")
                    .email("admin@gmail.com")
                    .password(passwordEncoder.encode("12345"))
                    .role(User.Role.admin)
                    .phone("0000000000")
                    .location("HQ")
                    .kycVerified(true)
                    .build();
            userRepo.save(admin);
        }

        if (marketPriceRepo.count() == 0) {
            marketPriceRepo.saveAll(List.of(
                new MarketPrice(null, "Rice",       new BigDecimal("28.50"), "kg",     "Chennai Koyambedu", new BigDecimal("2.5"),  null),
                new MarketPrice(null, "Wheat",      new BigDecimal("22.00"), "kg",     "Chennai Koyambedu", new BigDecimal("-1.2"), null),
                new MarketPrice(null, "Tomato",     new BigDecimal("35.00"), "kg",     "Hosur Market",      new BigDecimal("8.3"),  null),
                new MarketPrice(null, "Onion",      new BigDecimal("18.50"), "kg",     "Nashik Market",     new BigDecimal("-3.1"), null),
                new MarketPrice(null, "Potato",     new BigDecimal("15.00"), "kg",     "Agra Market",       new BigDecimal("0.5"),  null),
                new MarketPrice(null, "Sugarcane",  new BigDecimal("3.50"),  "kg",     "Coimbatore",        new BigDecimal("1.2"),  null),
                new MarketPrice(null, "Mango",      new BigDecimal("60.00"), "kg",     "Salem Market",      new BigDecimal("5.0"),  null),
                new MarketPrice(null, "Banana",     new BigDecimal("25.00"), "dozen",  "Trichy Market",     new BigDecimal("-2.0"), null),
                new MarketPrice(null, "Cotton",     new BigDecimal("65.00"), "kg",     "Tirupur Market",    new BigDecimal("3.8"),  null),
                new MarketPrice(null, "Groundnut",  new BigDecimal("55.00"), "kg",     "Tirunelveli",       new BigDecimal("1.5"),  null)
            ));
        }
    }
}
