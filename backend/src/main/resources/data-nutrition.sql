-- Module 4 (Nutrition): starter food catalogue.
-- Values are per ONE serving and are approximate.
-- ON CONFLICT DO NOTHING means this file is safe to run on every startup:
-- foods that already exist (same name) are skipped.

INSERT INTO foods (name, serving_size, serving_unit, calories, protein, carbs, fat, allergens, halal, vegetarian, category) VALUES
-- Breakfast
('Oatmeal',               40,  'g',     150,  5,   27,  3,   'GLUTEN',        true,  true,  'BREAKFAST'),
('Boiled Egg',            1,   'piece', 78,   6,   0.6, 5,   'EGG',           true,  true,  'BREAKFAST'),
('Wholemeal Bread',       2,   'slice', 160,  8,   28,  2,   'GLUTEN',        true,  true,  'BREAKFAST'),
('Roti Canai',            1,   'piece', 300,  6,   38,  14,  'GLUTEN,DAIRY',  true,  true,  'BREAKFAST'),
('Nasi Lemak',            1,   'plate', 400,  10,  55,  16,  'PEANUT,FISH,EGG', true, false, 'BREAKFAST'),
('Greek Yogurt',          150, 'g',     130,  15,  6,   5,   'DAIRY',         true,  true,  'BREAKFAST'),
-- Lunch
('Chicken Rice',          1,   'plate', 600,  30,  75,  18,  'SOY',           true,  false, 'LUNCH'),
('Nasi Goreng Kampung',   1,   'plate', 650,  20,  80,  25,  'FISH,EGG',      true,  false, 'LUNCH'),
('Grilled Chicken Breast',100, 'g',     165,  31,  0,   3.6, '',              true,  false, 'LUNCH'),
('White Rice',            1,   'cup',   205,  4,   45,  0.4, '',              true,  true,  'LUNCH'),
('Mixed Vegetable Stir Fry',1, 'plate', 180,  5,   20,  9,   'SOY',           true,  true,  'LUNCH'),
-- Dinner
('Grilled Salmon',        100, 'g',     208,  20,  0,   13,  'FISH',          true,  false, 'DINNER'),
('Tofu with Vegetables',  1,   'plate', 220,  14,  12,  13,  'SOY',           true,  true,  'DINNER'),
('Pork Fried Rice',       1,   'plate', 620,  22,  78,  24,  'EGG,SOY',       false, false, 'DINNER'),
('Prawn Noodle Soup',     1,   'bowl',  450,  22,  60,  12,  'SHELLFISH,GLUTEN', true, false, 'DINNER'),
('Brown Rice',            1,   'cup',   215,  5,   45,  1.8, '',              true,  true,  'DINNER'),
-- Snacks
('Banana',                1,   'piece', 105,  1.3, 27,  0.4, '',              true,  true,  'SNACK'),
('Apple',                 1,   'piece', 95,   0.5, 25,  0.3, '',              true,  true,  'SNACK'),
('Peanuts',               30,  'g',     170,  7,   5,   14,  'PEANUT',        true,  true,  'SNACK'),
('Low Fat Milk',          250, 'ml',    120,  9,   12,  4,   'DAIRY',         true,  true,  'SNACK')
ON CONFLICT (name) DO NOTHING;
