-- V11: Clean remaining test-polluted bookings (BK-2028-007..011) with diverse clients, vehicles, and realistic VND amounts

UPDATE bookings SET
  client_id = CASE WHEN EXISTS (SELECT 1 FROM users WHERE id = 2) THEN 2 ELSE client_id END,
  vehicle_id = CASE WHEN EXISTS (SELECT 1 FROM vehicles WHERE id = 2) THEN 2 ELSE vehicle_id END,
  total_amount = 15000000.00
WHERE booking_code = 'BK-2028-007' AND total_amount < 10000;

UPDATE bookings SET
  client_id = CASE WHEN EXISTS (SELECT 1 FROM users WHERE id = 4) THEN 4 ELSE client_id END,
  vehicle_id = CASE WHEN EXISTS (SELECT 1 FROM vehicles WHERE id = 3) THEN 3 ELSE vehicle_id END,
  total_amount = 9500000.00
WHERE booking_code = 'BK-2028-008' AND total_amount < 10000;

UPDATE bookings SET
  client_id = CASE WHEN EXISTS (SELECT 1 FROM users WHERE id = 5) THEN 5 ELSE client_id END,
  vehicle_id = CASE WHEN EXISTS (SELECT 1 FROM vehicles WHERE id = 4) THEN 4 ELSE vehicle_id END,
  total_amount = 13200000.00
WHERE booking_code = 'BK-2028-009' AND total_amount < 10000;

UPDATE bookings SET
  client_id = CASE WHEN EXISTS (SELECT 1 FROM users WHERE id = 6) THEN 6 ELSE client_id END,
  vehicle_id = CASE WHEN EXISTS (SELECT 1 FROM vehicles WHERE id = 5) THEN 5 ELSE vehicle_id END,
  total_amount = 11800000.00
WHERE booking_code = 'BK-2028-010' AND total_amount < 10000;

UPDATE bookings SET
  client_id = CASE WHEN EXISTS (SELECT 1 FROM users WHERE id = 10) THEN 10 ELSE client_id END,
  vehicle_id = CASE WHEN EXISTS (SELECT 1 FROM vehicles WHERE id = 1) THEN 1 ELSE vehicle_id END,
  total_amount = 10500000.00
WHERE booking_code = 'BK-2028-011' AND total_amount < 10000;
