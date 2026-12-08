# Glow Beauty Store — Spring Boot Backend

Java 21 + Spring Boot 3.3.5 REST API backed by **MySQL 8 / TiDB Cloud** (`glow_beauty_store`).

## Key Features
- JWT Authentication (separate Customer & Admin login flows) + BCrypt hashing.
- 6-digit Email OTP verification for registration and checkout confirmation.
- Single-use hashed password reset tokens.
- Smart Indian Address Book + India Post PIN lookup + OpenStreetMap/Nominatim reverse geocoding.
- Coupon validation (`GLOW20`, `BEAUTY10`) & real-time stock management.
- Full MySQL 8 & TiDB Cloud support (`database/tidb_all_in_one.sql`, `database/schema/schema.sql`, `database/seeds/seed_reference.sql`).
- Product image upload handler (`/uploads/**`).

## Run Locally
Configure `.env` from `.env.example` (for local MySQL or TiDB Cloud), then run:
```powershell
mvn clean package
java -jar target\glow-beauty-backend-1.0.0.jar
```
See [PROJECT_SETUP.md](file:///D:/Project/documentation/PROJECT_SETUP.md) for TiDB Cloud & MySQL details.
