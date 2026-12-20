-- ============================================================================
-- AgriNexus-AI Manual Rollback SQL for Flyway Migrations V5, V6, V7
-- ============================================================================
-- WARNING: DESTRUCTIVE OPERATION!
-- Running these statements will PERMANENTLY DELETE all Phase G, H, and I data
-- (alert dismissals, low-literacy preferences, schemes, MSP records, loss
-- reports, loss evidence photos, equipment listings, bookings, moderation
-- reports/bans, harvest pools, and pool members).
--
-- Take a full mysqldump backup BEFORE executing any rollback statements.
-- Execute only if rolling back production code to pre-V5 (`70a63d2` or earlier)
-- so Hibernate `ddl-auto=validate` and Flyway history remain consistent.
-- ============================================================================

SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------------------------------------------------------
-- Rollback V7: Equipment Marketplace, Bookings, Moderation & Harvest Pooling
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS harvest_pool_members;
DROP TABLE IF EXISTS harvest_pools;
DROP TABLE IF EXISTS equipment_reports;
DROP TABLE IF EXISTS equipment_bookings;
DROP TABLE IF EXISTS equipment_listings;
DROP TABLE IF EXISTS marketplace_bans;

-- ----------------------------------------------------------------------------
-- Rollback V6: Government Schemes, MSP Records & Crop Loss Documentation
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS loss_photos;
DROP TABLE IF EXISTS loss_reports;
DROP TABLE IF EXISTS msp_prices;
DROP TABLE IF EXISTS schemes;

-- ----------------------------------------------------------------------------
-- Rollback V5: Alert Dismissals & Farmer Low-Literacy Preference
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS alert_dismissals;
ALTER TABLE farmer_profiles DROP COLUMN low_literacy_mode;

-- ----------------------------------------------------------------------------
-- Clean Flyway Schema History for Rolled-Back Versions
-- ----------------------------------------------------------------------------
DELETE FROM flyway_schema_history WHERE version IN ('5', '6', '7');

SET FOREIGN_KEY_CHECKS = 1;
