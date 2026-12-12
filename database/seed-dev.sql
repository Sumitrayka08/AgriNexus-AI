-- AgriNexus AI Local Development Sample Data Reference (Optional SQL)
-- User accounts (admin@agrinexus.com, expert@agrinexus.com, farmer@agrinexus.com)
-- are seeded automatically on startup by DataInitializer when ADMIN_PASSWORD,
-- EXPERT_PASSWORD, and FARMER_PASSWORD environment variables are set.
-- In the Spring `dev` profile, DevSampleDataSeeder automatically populates sample
-- farms, crops, soil metrics, irrigation records, and disease scan history
-- once farmer@agrinexus.com exists.

INSERT INTO farms (farm_name, location, area, soil_type, irrigation_method, latitude, longitude, user_id)
SELECT 'Sahyadri Valley Plot', 'Pune, Maharashtra', 4.5, 'Loamy', 'Drip Irrigation', 18.5204, 73.8567, u.id
FROM users u
WHERE u.email = 'farmer@agrinexus.com'
  AND NOT EXISTS (SELECT 1 FROM farms f WHERE f.user_id = u.id);
