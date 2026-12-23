-- =====================================================
-- V7: Widen numeric columns & convert legacy USD-scale seed data to VND
-- Safe & idempotent: only converts rows below 100,000 (USD-scale seed values)
-- =====================================================

-- 1. Widen numeric(10,2) and numeric(12,2) columns to numeric(15,2) to hold VND values safely
ALTER TABLE parts ALTER COLUMN price TYPE NUMERIC(15, 2);
ALTER TABLE warranty_claims ALTER COLUMN labor_cost TYPE NUMERIC(15, 2);
ALTER TABLE warranty_claims ALTER COLUMN parts_cost TYPE NUMERIC(15, 2);
ALTER TABLE warranty_claims ALTER COLUMN total_cost TYPE NUMERIC(15, 2);
ALTER TABLE service_history ALTER COLUMN cost TYPE NUMERIC(15, 2);
ALTER TABLE invoices ALTER COLUMN amount TYPE NUMERIC(15, 2);
ALTER TABLE expenses ALTER COLUMN amount TYPE NUMERIC(15, 2);
ALTER TABLE client_profiles ALTER COLUMN total_spent TYPE NUMERIC(15, 2);
ALTER TABLE warranty_policies ALTER COLUMN deductible TYPE NUMERIC(15, 2);

-- 2. Convert legacy USD-scale seed values to realistic VND scale (x 25,000)
UPDATE parts SET price = price * 25000 WHERE price IS NOT NULL AND price > 0 AND price < 100000;
UPDATE warranty_claims SET labor_cost = labor_cost * 25000 WHERE labor_cost IS NOT NULL AND labor_cost > 0 AND labor_cost < 100000;
UPDATE warranty_claims SET parts_cost = parts_cost * 25000 WHERE parts_cost IS NOT NULL AND parts_cost > 0 AND parts_cost < 100000;
UPDATE warranty_claims SET total_cost = total_cost * 25000 WHERE total_cost IS NOT NULL AND total_cost > 0 AND total_cost < 100000;
UPDATE service_history SET cost = cost * 25000 WHERE cost IS NOT NULL AND cost > 0 AND cost < 100000;
UPDATE invoices SET amount = amount * 25000 WHERE amount IS NOT NULL AND amount > 0 AND amount < 100000;
UPDATE expenses SET amount = amount * 25000 WHERE amount IS NOT NULL AND amount > 0 AND amount < 100000;
UPDATE bookings SET total_amount = total_amount * 25000 WHERE total_amount IS NOT NULL AND total_amount > 0 AND total_amount < 100000;
UPDATE vehicles SET daily_price = daily_price * 25000 WHERE daily_price IS NOT NULL AND daily_price > 0 AND daily_price < 100000;
UPDATE client_profiles SET total_spent = total_spent * 25000 WHERE total_spent IS NOT NULL AND total_spent > 0 AND total_spent < 100000;
