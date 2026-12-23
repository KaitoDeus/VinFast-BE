-- V10: Clean test-polluted duplicate seed rows, add PENDING VND demo invoices, and diversify booking clients/vehicles

-- 1. Remove duplicate VF 7 Plus vehicles created before @Transactional test rollback (only if unreferenced)
DELETE FROM vehicles v
WHERE v.id BETWEEN 6 AND 12
  AND v.vin LIKE 'VF179%'
  AND NOT EXISTS (SELECT 1 FROM warranty_claims wc WHERE wc.vehicle_id = v.id)
  AND NOT EXISTS (SELECT 1 FROM appointments a WHERE a.vehicle_id = v.id)
  AND NOT EXISTS (SELECT 1 FROM bookings b WHERE b.vehicle_id = v.id);

-- 2. Remove 350 VND test-polluted invoices
DELETE FROM invoices
WHERE invoice_number IN ('INV-2026-0007', 'INV-2026-0008', 'INV-2026-0009')
  AND amount < 1000;

-- 3. Diversify BK-2028-001..004 (and remaining) across existing users & vehicles safely
UPDATE bookings SET
  client_id = CASE WHEN EXISTS (SELECT 1 FROM users WHERE id = 10) THEN 10 ELSE client_id END,
  vehicle_id = CASE WHEN EXISTS (SELECT 1 FROM vehicles WHERE id = 1) THEN 1 ELSE vehicle_id END
WHERE booking_code = 'BK-2028-001';

UPDATE bookings SET
  client_id = CASE WHEN EXISTS (SELECT 1 FROM users WHERE id = 11) THEN 11 ELSE client_id END,
  vehicle_id = CASE WHEN EXISTS (SELECT 1 FROM vehicles WHERE id = 2) THEN 2 ELSE vehicle_id END
WHERE booking_code = 'BK-2028-002';

UPDATE bookings SET
  client_id = CASE WHEN EXISTS (SELECT 1 FROM users WHERE id = 12) THEN 12 ELSE client_id END,
  vehicle_id = CASE WHEN EXISTS (SELECT 1 FROM vehicles WHERE id = 3) THEN 3 ELSE vehicle_id END
WHERE booking_code = 'BK-2028-003';

UPDATE bookings SET
  client_id = CASE WHEN EXISTS (SELECT 1 FROM users WHERE id = 4) THEN 4 ELSE client_id END,
  vehicle_id = CASE WHEN EXISTS (SELECT 1 FROM vehicles WHERE id = 4) THEN 4 ELSE vehicle_id END
WHERE booking_code = 'BK-2028-004';

UPDATE bookings SET
  client_id = CASE WHEN EXISTS (SELECT 1 FROM users WHERE id = 5) THEN 5 ELSE client_id END,
  vehicle_id = CASE WHEN EXISTS (SELECT 1 FROM vehicles WHERE id = 5) THEN 5 ELSE vehicle_id END
WHERE booking_code = 'BK-2028-005';

UPDATE bookings SET
  client_id = CASE WHEN EXISTS (SELECT 1 FROM users WHERE id = 6) THEN 6 ELSE client_id END,
  vehicle_id = CASE WHEN EXISTS (SELECT 1 FROM vehicles WHERE id = 2) THEN 2 ELSE vehicle_id END
WHERE booking_code = 'BK-2028-006';

-- 4. Seed 2 realistic PENDING VND invoices so VNPay/MoMo/Stripe checkout buttons are ready to demo immediately
INSERT INTO invoices (invoice_number, booking_id, client_id, amount, due_date, status, payment_method, created_at)
SELECT 'INV-2026-DEMO-01',
       (SELECT id FROM bookings WHERE booking_code = 'BK-2028-001' LIMIT 1),
       (SELECT COALESCE((SELECT id FROM users WHERE id = 10), (SELECT id FROM users ORDER BY id LIMIT 1))),
       3500000.00,
       CURRENT_DATE + 7,
       'PENDING',
       'VNPAY',
       CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM invoices WHERE invoice_number = 'INV-2026-DEMO-01');

INSERT INTO invoices (invoice_number, booking_id, client_id, amount, due_date, status, payment_method, created_at)
SELECT 'INV-2026-DEMO-02',
       (SELECT id FROM bookings WHERE booking_code = 'BK-2028-002' LIMIT 1),
       (SELECT COALESCE((SELECT id FROM users WHERE id = 11), (SELECT id FROM users ORDER BY id LIMIT 1))),
       5250000.00,
       CURRENT_DATE + 10,
       'PENDING',
       'MOMO',
       CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM invoices WHERE invoice_number = 'INV-2026-DEMO-02');
