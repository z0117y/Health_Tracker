-- Module 3 (Workout): exercise catalogue and starter routines.
-- This file runs on every startup. WHERE NOT EXISTS skips the rows that are already there, so it is safe to repeat.
-- It uses only standard SQL, because the app runs it on PostgreSQL and the tests run it on H2.

-- UC3.1: exercises. MET values: 2024 Adult Compendium of Physical Activities, Conditioning Exercise.
INSERT INTO exercises (name, muscle_group, difficulty, equipment, met)
SELECT v.name, v.muscle_group, v.difficulty, v.equipment, v.met
FROM (VALUES
    ('Push Up'            , 'CHEST'    , 'BEGINNER'    , 'BODYWEIGHT', 3.8),
    ('Bench Press'        , 'CHEST'    , 'INTERMEDIATE', 'BARBELL'   , 3.5),
    ('Dumbbell Fly'       , 'CHEST'    , 'INTERMEDIATE', 'DUMBBELL'  , 3.5),
    ('Machine Chest Press', 'CHEST'    , 'BEGINNER'    , 'MACHINE'   , 3.5),
    ('Pull Up'            , 'BACK'     , 'ADVANCED'    , 'BODYWEIGHT', 3.8),
    ('Lat Pulldown'       , 'BACK'     , 'BEGINNER'    , 'MACHINE'   , 3.5),
    ('Barbell Row'        , 'BACK'     , 'INTERMEDIATE', 'BARBELL'   , 3.5),
    ('Deadlift'           , 'BACK'     , 'ADVANCED'    , 'BARBELL'   , 5.0),
    ('Bodyweight Squat'   , 'LEGS'     , 'BEGINNER'    , 'BODYWEIGHT', 3.0),
    ('Barbell Squat'      , 'LEGS'     , 'INTERMEDIATE', 'BARBELL'   , 5.0),
    ('Lunge'              , 'LEGS'     , 'BEGINNER'    , 'BODYWEIGHT', 3.8),
    ('Leg Press'          , 'LEGS'     , 'BEGINNER'    , 'MACHINE'   , 3.5),
    ('Kettlebell Swing'   , 'LEGS'     , 'INTERMEDIATE', 'KETTLEBELL', 9.8),
    ('Shoulder Press'     , 'SHOULDERS', 'BEGINNER'    , 'DUMBBELL'  , 3.5),
    ('Lateral Raise'      , 'SHOULDERS', 'BEGINNER'    , 'DUMBBELL'  , 3.5),
    ('Dumbbell Curl'      , 'ARMS'     , 'BEGINNER'    , 'DUMBBELL'  , 3.5),
    ('Triceps Pushdown'   , 'ARMS'     , 'BEGINNER'    , 'MACHINE'   , 3.5),
    ('Crunch'             , 'CORE'     , 'BEGINNER'    , 'BODYWEIGHT', 2.8),
    ('Sit Up'             , 'CORE'     , 'INTERMEDIATE', 'BODYWEIGHT', 3.8),
    ('Jumping Jack'       , 'CARDIO'   , 'BEGINNER'    , 'BODYWEIGHT', 7.5),
    ('Burpee'             , 'CARDIO'   , 'ADVANCED'    , 'BODYWEIGHT', 7.5),
    ('Rope Jumping'       , 'CARDIO'   , 'INTERMEDIATE', 'OTHER'     , 11.0),
    ('Rowing Machine'     , 'CARDIO'   , 'BEGINNER'    , 'MACHINE'   , 5.0),
    ('Elliptical Trainer' , 'CARDIO'   , 'BEGINNER'    , 'MACHINE'   , 5.0),
    ('Stair Climber'      , 'CARDIO'   , 'INTERMEDIATE', 'MACHINE'   , 9.3)
) AS v (name, muscle_group, difficulty, equipment, met)
WHERE NOT EXISTS (SELECT 1 FROM exercises e WHERE e.name = v.name);

-- UC3.7: starter routines. They belong to nobody (user_id is null).
INSERT INTO routines (name, goal, difficulty, rest_days)
SELECT v.name, v.goal, v.difficulty, v.rest_days
FROM (VALUES
    ('Full Body Basics'    , 'STAY_FIT'         , 'BEGINNER'    , 'TUESDAY,THURSDAY,SATURDAY,SUNDAY'),
    ('Push Pull Legs'      , 'BUILD_MUSCLE'     , 'INTERMEDIATE', 'TUESDAY,THURSDAY,SATURDAY,SUNDAY'),
    ('Upper Lower Strength', 'BUILD_MUSCLE'     , 'ADVANCED'    , 'WEDNESDAY,SATURDAY,SUNDAY'),
    ('Fat Burn Circuit'    , 'LOSE_WEIGHT'      , 'BEGINNER'    , 'TUESDAY,THURSDAY,SATURDAY,SUNDAY'),
    ('Kettlebell Burn'     , 'LOSE_WEIGHT'      , 'INTERMEDIATE', 'MONDAY,WEDNESDAY,FRIDAY,SUNDAY'),
    ('Cardio Builder'      , 'IMPROVE_ENDURANCE', 'BEGINNER'    , 'WEDNESDAY,SUNDAY')
) AS v (name, goal, difficulty, rest_days)
WHERE NOT EXISTS (SELECT 1 FROM routines r WHERE r.name = v.name AND r.user_id IS NULL);

-- The exercises of the starter routines. Only for a starter routine that has no items yet.
-- Position keeps the order of the plan. Cardio that is measured in minutes is 1 set x 1 rep.
INSERT INTO routine_items (routine_id, exercise_id, training_day, sets, reps)
SELECT r.id, e.id, v.training_day, v.sets, v.reps
FROM (VALUES
    (1 , 'Full Body Basics'    , 'MONDAY'   , 'Push Up'            , 3, 10),
    (2 , 'Full Body Basics'    , 'MONDAY'   , 'Bodyweight Squat'   , 3, 15),
    (3 , 'Full Body Basics'    , 'MONDAY'   , 'Crunch'             , 3, 15),
    (4 , 'Full Body Basics'    , 'WEDNESDAY', 'Lat Pulldown'       , 3, 12),
    (5 , 'Full Body Basics'    , 'WEDNESDAY', 'Lunge'              , 3, 10),
    (6 , 'Full Body Basics'    , 'WEDNESDAY', 'Shoulder Press'     , 3, 10),
    (7 , 'Full Body Basics'    , 'FRIDAY'   , 'Machine Chest Press', 3, 12),
    (8 , 'Full Body Basics'    , 'FRIDAY'   , 'Leg Press'          , 3, 12),
    (9 , 'Full Body Basics'    , 'FRIDAY'   , 'Sit Up'             , 3, 12),
    (10, 'Push Pull Legs'      , 'MONDAY'   , 'Bench Press'        , 4, 8),
    (11, 'Push Pull Legs'      , 'MONDAY'   , 'Shoulder Press'     , 3, 10),
    (12, 'Push Pull Legs'      , 'MONDAY'   , 'Triceps Pushdown'   , 3, 12),
    (13, 'Push Pull Legs'      , 'WEDNESDAY', 'Barbell Row'        , 4, 8),
    (14, 'Push Pull Legs'      , 'WEDNESDAY', 'Lat Pulldown'       , 3, 10),
    (15, 'Push Pull Legs'      , 'WEDNESDAY', 'Dumbbell Curl'      , 3, 12),
    (16, 'Push Pull Legs'      , 'FRIDAY'   , 'Barbell Squat'      , 4, 8),
    (17, 'Push Pull Legs'      , 'FRIDAY'   , 'Leg Press'          , 3, 12),
    (18, 'Push Pull Legs'      , 'FRIDAY'   , 'Crunch'             , 3, 15),
    (19, 'Upper Lower Strength', 'MONDAY'   , 'Bench Press'        , 5, 5),
    (20, 'Upper Lower Strength', 'MONDAY'   , 'Pull Up'            , 4, 6),
    (21, 'Upper Lower Strength', 'TUESDAY'  , 'Barbell Squat'      , 5, 5),
    (22, 'Upper Lower Strength', 'TUESDAY'  , 'Sit Up'             , 3, 15),
    (23, 'Upper Lower Strength', 'THURSDAY' , 'Barbell Row'        , 4, 8),
    (24, 'Upper Lower Strength', 'THURSDAY' , 'Dumbbell Fly'       , 3, 10),
    (25, 'Upper Lower Strength', 'THURSDAY' , 'Lateral Raise'      , 3, 12),
    (26, 'Upper Lower Strength', 'FRIDAY'   , 'Leg Press'          , 4, 10),
    (27, 'Upper Lower Strength', 'FRIDAY'   , 'Lunge'              , 3, 12),
    (28, 'Fat Burn Circuit'    , 'MONDAY'   , 'Jumping Jack'       , 4, 30),
    (29, 'Fat Burn Circuit'    , 'MONDAY'   , 'Bodyweight Squat'   , 3, 15),
    (30, 'Fat Burn Circuit'    , 'WEDNESDAY', 'Rowing Machine'     , 1, 1),
    (31, 'Fat Burn Circuit'    , 'WEDNESDAY', 'Push Up'            , 3, 10),
    (32, 'Fat Burn Circuit'    , 'FRIDAY'   , 'Elliptical Trainer' , 1, 1),
    (33, 'Fat Burn Circuit'    , 'FRIDAY'   , 'Crunch'             , 3, 20),
    (34, 'Kettlebell Burn'     , 'TUESDAY'  , 'Kettlebell Swing'   , 5, 15),
    (35, 'Kettlebell Burn'     , 'TUESDAY'  , 'Sit Up'             , 3, 12),
    (36, 'Kettlebell Burn'     , 'THURSDAY' , 'Burpee'             , 4, 12),
    (37, 'Kettlebell Burn'     , 'THURSDAY' , 'Push Up'            , 3, 12),
    (38, 'Kettlebell Burn'     , 'SATURDAY' , 'Stair Climber'      , 1, 1),
    (39, 'Kettlebell Burn'     , 'SATURDAY' , 'Lunge'              , 3, 12),
    (40, 'Cardio Builder'      , 'MONDAY'   , 'Rowing Machine'     , 1, 1),
    (41, 'Cardio Builder'      , 'TUESDAY'  , 'Elliptical Trainer' , 1, 1),
    (42, 'Cardio Builder'      , 'THURSDAY' , 'Rope Jumping'       , 1, 1),
    (43, 'Cardio Builder'      , 'FRIDAY'   , 'Stair Climber'      , 1, 1),
    (44, 'Cardio Builder'      , 'SATURDAY' , 'Rowing Machine'     , 1, 1)
) AS v (position_no, routine_name, training_day, exercise_name, sets, reps)
JOIN routines r ON r.name = v.routine_name AND r.user_id IS NULL
JOIN exercises e ON e.name = v.exercise_name
WHERE NOT EXISTS (SELECT 1 FROM routine_items i WHERE i.routine_id = r.id)
ORDER BY v.position_no;
