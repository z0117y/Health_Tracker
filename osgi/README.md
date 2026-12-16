# Health Tracker: OSGi version (Apache Felix)

The same Health Tracker app as `backend` + `frontend`, built with OSGi instead of Spring Boot.
This folder holds the **shared core** (users and login) that every module builds on.

## Shared core bundles

| Bundle | What it holds |
|---|---|
| `core-api` | `User`, `Roles` (USER, COACH, ADMIN) and the service interfaces `UserService` and `AuthService`. Exported so every module can use them. |
| `core-impl` | Stores users in memory, hashes passwords, registers both services. Same rules as the Spring Boot app, and the same default admin: `admin@admin.com` / `admin`, admin code `admin`. |
| `core-shell` | `ht:*` commands in the Felix Gogo shell: register, login, logout, users... |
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
   ```
   Get `AuthService` from the OSGi service registry, for example with a `ServiceTracker`
   (see `core-shell/.../Activator.java`).
4. Give your Gogo commands their own scope, e.g. `nutri:`, so names never clash.

Module 1 (users) can add fields to `User` and methods to `UserService` here.
