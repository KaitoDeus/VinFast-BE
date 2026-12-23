-- V8: Assign real local vehicle photos (/cars/*.jpg), distinct license plates, and accurate brands/categories

UPDATE vehicles
SET hero_image_url = '/cars/vf8.jpg',
    brand = 'VinFast',
    make = 'VinFast',
    model_name = COALESCE(NULLIF(model_name, ''), 'VF8 Plus'),
    license_plate = COALESCE(NULLIF(license_plate, ''), '30K-888.88')
WHERE vin = 'VF8E3400123456789';

UPDATE vehicles
SET hero_image_url = '/cars/vf9.jpg',
    brand = 'VinFast',
    make = 'VinFast',
    model_name = COALESCE(NULLIF(model_name, ''), 'VF9 Eco'),
    license_plate = COALESCE(NULLIF(license_plate, ''), '30K-999.99')
WHERE vin = 'VF9P0000987654321';

UPDATE vehicles
SET hero_image_url = '/cars/tesla-model-3.jpg',
    brand = 'Tesla',
    make = 'Tesla',
    model_name = COALESCE(NULLIF(model_name, ''), 'Model 3 Long Range'),
    car_type = 'SEDAN',
    license_plate = COALESCE(NULLIF(license_plate, ''), '51K-333.33')
WHERE vin = '5YJ3E1EA1NF123456';

UPDATE vehicles
SET hero_image_url = '/cars/tesla-model-y.jpg',
    brand = 'Tesla',
    make = 'Tesla',
    model_name = COALESCE(NULLIF(model_name, ''), 'Model Y Performance'),
    license_plate = COALESCE(NULLIF(license_plate, ''), '51K-666.88')
WHERE vin = '7SAYGDEF5PA654321';

UPDATE vehicles
SET hero_image_url = '/cars/hyundai-ioniq-5.jpg',
    brand = 'Hyundai',
    make = 'Hyundai',
    model_name = COALESCE(NULLIF(model_name, ''), 'Ioniq 5 AWD'),
    car_type = 'CROSSOVER',
    license_plate = COALESCE(NULLIF(license_plate, ''), '43A-555.66')
WHERE vin = 'KM8KR4AE3NU112233';

UPDATE vehicles SET hero_image_url = '/cars/vf7.jpg' WHERE hero_image_url = '/cars/vf7.png' OR (hero_image_url IS NULL AND (LOWER(model) LIKE '%vf 7%' OR LOWER(model) LIKE '%vf7%'));
UPDATE vehicles SET hero_image_url = '/cars/vf8.jpg' WHERE hero_image_url = '/cars/vf8.png';
UPDATE vehicles SET hero_image_url = '/cars/vf9.jpg' WHERE hero_image_url = '/cars/vf9.png';
