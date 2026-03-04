-- PostgreSQL Schema for Agri Connect Hub
-- This file is for reference; JPA auto-creates tables via ddl-auto=update

-- Insert default market prices (run once after first startup)
INSERT INTO market_prices (crop_name, price, unit, market, price_change)
SELECT 'Rice', 28.50, 'kg', 'Chennai Koyambedu', 2.5
WHERE NOT EXISTS (SELECT 1 FROM market_prices WHERE crop_name = 'Rice');

INSERT INTO market_prices (crop_name, price, unit, market, price_change)
SELECT 'Wheat', 22.00, 'kg', 'Chennai Koyambedu', -1.2
WHERE NOT EXISTS (SELECT 1 FROM market_prices WHERE crop_name = 'Wheat');

INSERT INTO market_prices (crop_name, price, unit, market, price_change)
SELECT 'Tomato', 35.00, 'kg', 'Hosur Market', 8.3
WHERE NOT EXISTS (SELECT 1 FROM market_prices WHERE crop_name = 'Tomato');

INSERT INTO market_prices (crop_name, price, unit, market, price_change)
SELECT 'Onion', 18.50, 'kg', 'Nashik Market', -3.1
WHERE NOT EXISTS (SELECT 1 FROM market_prices WHERE crop_name = 'Onion');

INSERT INTO market_prices (crop_name, price, unit, market, price_change)
SELECT 'Potato', 15.00, 'kg', 'Agra Market', 0.5
WHERE NOT EXISTS (SELECT 1 FROM market_prices WHERE crop_name = 'Potato');

INSERT INTO market_prices (crop_name, price, unit, market, price_change)
SELECT 'Sugarcane', 3.50, 'kg', 'Coimbatore', 1.2
WHERE NOT EXISTS (SELECT 1 FROM market_prices WHERE crop_name = 'Sugarcane');

INSERT INTO market_prices (crop_name, price, unit, market, price_change)
SELECT 'Mango', 60.00, 'kg', 'Salem Market', 5.0
WHERE NOT EXISTS (SELECT 1 FROM market_prices WHERE crop_name = 'Mango');

INSERT INTO market_prices (crop_name, price, unit, market, price_change)
SELECT 'Banana', 25.00, 'dozen', 'Trichy Market', -2.0
WHERE NOT EXISTS (SELECT 1 FROM market_prices WHERE crop_name = 'Banana');

INSERT INTO market_prices (crop_name, price, unit, market, price_change)
SELECT 'Cotton', 65.00, 'kg', 'Tirupur Market', 3.8
WHERE NOT EXISTS (SELECT 1 FROM market_prices WHERE crop_name = 'Cotton');

INSERT INTO market_prices (crop_name, price, unit, market, price_change)
SELECT 'Groundnut', 55.00, 'kg', 'Tirunelveli', 1.5
WHERE NOT EXISTS (SELECT 1 FROM market_prices WHERE crop_name = 'Groundnut');
