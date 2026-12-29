# Health Tracker: OSGi version (Apache Felix)

The same Health Tracker app as `backend` + `frontend`, built with OSGi instead of Spring Boot.
This folder holds the **shared core** (users and login) that every module builds on.

## Shared core bundles

| Bundle | What it holds |
|---|---|
| `core-api` | `User`, `Roles` (USER, COACH, ADMIN) and the service interfaces `UserService`, `AuthService` and `AuditService`. Exported so every module can use them. |
| `core-impl` | Stores users in memory, hashes passwords, registers the three services. Same rules as the Spring Boot app, and the same default admin: `admin@admin.com` / `admin`, admin code `admin`. |
| `core-shell` | `ht:*` commands in the Felix Gogo shell: register, login, logout, forgot, resetpass, users, setrole, assign, suspend, audit... |
| `distribution` | Not a bundle. Copies Felix and every bundle into the `run` folder. |

## How to run (Windows PowerShell)

You need Java 17 or newer and Maven.

1. Build (after any code change):
   ```powershell
   cd C:\Users\zheny\Health_Tracker\osgi
   mvn clean install
   ```
2. Start Felix:
   ```powershell
   cd run
   java -jar bin/felix.jar
   ```
3. At the `g!` prompt type `lb` to list bundles and `ht:usage` for the commands. `stop 0` quits.

Data is kept in memory, so it resets each time Felix starts.

## Adding your module

1. Make folders like `yourmodule-api`, `yourmodule-impl`, `yourmodule-shell` (copy a `core-*` pom.xml as a start).
2. Add them to `<modules>` in `osgi/pom.xml` and as dependencies in `distribution/pom.xml`.
3. To know who is logged in, depend on `core-api` and use `AuthService`:
   ```java
   User me = auth.requireLogin();                    // throws if nobody is logged in
   auth.requireRole(Roles.COACH, Roles.ADMIN);      // throws if the role is wrong
   auth.requireAccessTo(memberId);                   // the member, their assigned coach, or an admin
   ```
   Get `AuthService` from the OSGi service registry, for example with a `ServiceTracker`
   (see `core-shell/.../Activator.java`).
4. Give your Gogo commands their own scope, e.g. `nutri:`, so names never clash.

## Original app: health records, dashboard and history

| Bundle | What it holds |
|---|---|
| `health-api` | `HealthRecord` (steps, calories, heart rate, sleep, water) and the services `HealthService` and `HealthCalculatorService`. |
| `health-impl` | Stores the records in memory, and works out the dashboard and history numbers with the formulas of the Angular pages. |
| `health-shell` | `health:*` commands. |

| Original page | Command |
|---|---|
| Register, login, admin users | `ht:*` (shared core) |
| Dashboard, "Save Data" | `health:save`, `health:dashboard` |
| History | `health:history` |

Demo (type `health:usage` for all commands):

```
ht:register Ali Tan ali@test.com pass123 pass123
ht:login ali@test.com pass123
health:save 2026-12-24 6000 1800 75 6.5 1500
health:save 10500 2200 72 8 2500
health:dashboard
health:history
```

## Module 2: Daily Wellness Metrics, Goals & Wearable Sync

The `health-api`, `health-impl` and `health-shell` bundles expose the wellness features over the existing health records. The web app has the same features under **Daily Wellness**.

```
health:save 6500 450 75 7.5 1800
health:save 7200 500 75 7.5 2000
health:setgoals daily 7000 500 7.5 1800
health:setgoals weekly 49000 3500 52.5 12600
health:summary 7
health:sync watch.csv
health:synclog
health:report 30 pdf wellness-30d.pdf
```

A second manual save for the same date updates that day's record. Device sync is simulated. It imports up to 366 rows (256 KB) per file and skips dates already logged, including repeated dates within the file. A malformed row rejects the entire batch.

CSV example:

```csv
date,steps,calories,heartRate,sleep,water
2026-12-24,7200,500,75,7.5,2000
```

JSON uses an array of objects with those same six fields. Use real calendar dates through today and set heart rate to 0 when unavailable. Weekly progress starts on Monday. Average trends compare logged days in the selected period with the preceding period of the same length. Alerts use the app's 60–100 BPM tracking range and flag the latest day in a run of at least three nights below six hours.

## Module 1: User Profile, Biometrics & Access Control

Accounts, password reset, coach assignment and the audit log are in the shared core above.
The body profile has its own bundles:

| Bundle | What it holds |
|---|---|
| `profile-api` | `Biometrics`, `Measurement`, `ProfileOverview`... and the services `ProfileService` and `BodyCalculatorService` (BMI, BMR, TDEE). |
| `profile-impl` | The body formulas (copied from the Spring Boot `profile/logic` package) and `ProfileServiceImpl`. |
| `profile-shell` | `profile:*` commands. |

Users are never deleted. An admin suspends them, and they cannot log in until they are reactivated.

Demo (type `ht:usage` and `profile:usage` for all commands):

```
ht:register Aisyah Rahman aisyah@test.com pass123 pass123
ht:register Daniel Wong daniel@test.com pass123 pass123
ht:login aisyah@test.com pass123
profile:setbio 160 68 2002-03-14 FEMALE LIGHT
profile:measure 2026-10-30 72.4 88 33
profile:history
ht:adminlogin admin@admin.com admin admin
ht:setrole 3 COACH
ht:assign 2 3
ht:login daniel@test.com pass123
profile:overview
profile:member 2
ht:forgot aisyah@test.com
ht:resetpass aisyah@test.com <code from the console> newpass1 newpass1
ht:adminlogin admin@admin.com admin admin
ht:suspend 2
ht:login aisyah@test.com newpass1
ht:adminlogin admin@admin.com admin admin
ht:audit aisyah
```

## Module 3: Workout Planner & Exercise Progression

| Bundle | What it holds |
|---|---|
| `workout-api` | `Exercise`, `Routine`, `WorkoutSession`... and the services `WorkoutService` and `WorkoutCalorieService` (calories burned on one day, for other modules). |
| `workout-impl` | The rest day, calorie, progress and recommendation rules (copied from the Spring Boot `workout/logic` package) and `WorkoutServiceImpl`, with the same 25 exercises and 6 starter routines. |
| `workout-shell` | `workout:*` commands. It only knows `workout-api`. |

`AuthService` is required. `ProfileService` is optional: it gives the body weight, and without it you type the weight yourself.

Demo in a freshly started Felix (type `workout:usage` for all commands):

```
ht:register Mei Tan mei@test.com pass123 pass123
ht:register Ben Lim ben@test.com pass123 pass123
ht:login mei@test.com pass123
workout:exercises press
workout:filter CHEST BEGINNER - 0
workout:newroutine "Leg Days" BUILD_MUSCLE BEGINNER SATURDAY,SUNDAY
workout:add MONDAY 12 3 10
workout:add TUESDAY 11 3 10
workout:save
workout:confirm
workout:routines
workout:entry 2 3 10 60 20
workout:log today
workout:log today 68
profile:setbio 160 68 2002-03-14 FEMALE LIGHT
workout:entry 2 3 10 65 20
workout:log today
workout:progress 2
workout:recommend BUILD_MUSCLE
ht:adminlogin admin@admin.com admin admin
ht:setrole 3 COACH
ht:login ben@test.com pass123
workout:newroutine "Coach Plan" STAY_FIT BEGINNER SUNDAY
workout:add MONDAY 1 3 10
workout:save
workout:assign 8 2
ht:adminlogin admin@admin.com admin admin
ht:assign 2 3
ht:login ben@test.com pass123
workout:assign 8 2
workout:assign 8 2
workout:memberprogress 2 2
```

The first `workout:log today` asks for a body weight, because Mei has no profile yet. The first `workout:assign` is refused,
because Mei is not Ben's member yet, and the last one because she already has the routine.

To show bundles changing while the app runs, use `lb` to find the numbers:

- `stop` the `profile-impl` bundle, log in as Mei and add an entry: `workout:log today` asks for the body weight, and `workout:log today 68` works. `start` it again. The body profile is empty then, because it was kept in memory.
- `stop` the `workout-impl` bundle: every command says `WorkoutService is not available`. `start` it and the commands work again. Saved routines and sessions are lost, because they were kept in memory.

## Module 4: Nutrition

| Bundle | What it holds |
|---|---|
| `nutrition-api` | Food, DietProfile, MealLog... and `NutritionService`, `NutritionCalculatorService`, `AllergenCheckerService`. |
| `nutrition-impl` | The calculator, allergen checker and meal plan rules (copied from the Spring Boot `nutrition/logic` package) and `NutritionServiceImpl`, with the same 20 starter foods. |
| `nutrition-shell` | `nutri:*` commands. Uses the shared `AuthService` to know who is logged in. |

Demo (type `nutri:usage` for all commands):

```
ht:register Ali Tan ali@test.com pass123 pass123
ht:register Siti Lim siti@test.com pass123 pass123
ht:login ali@test.com pass123
nutri:foods rice
nutri:scale 7 1.5
nutri:setprofile HALAL PEANUT 2000 120 220 60
nutri:log 5 1 BREAKFAST
nutri:confirm
nutri:log 7 1 LUNCH
nutri:day
nutri:plan
nutri:summary
ht:adminlogin admin@admin.com admin admin
nutri:addfood "Nasi Kerabu" 1 plate 500 20 70 15 LUNCH FISH true false
ht:setrole 3 COACH
ht:assign 2 3
ht:login siti@test.com pass123
nutri:summary 2
```

To show bundles changing while the app runs: `lb` to find the `nutrition-impl` number,
`stop <number>`, then `nutri:foods` says the service is not available. `start <number>` brings it back.
