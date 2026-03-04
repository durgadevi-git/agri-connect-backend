# Agri Connect Hub — Backend (Spring Boot + Gradle + PostgreSQL)

## Requirements
- Java 17+
- PostgreSQL running on localhost:5432
- Database: `agri_connect_hub`

## Quick Start

### 1. Create PostgreSQL database
```sql
CREATE DATABASE agri_connect_hub;
```

### 2. Configure credentials (if needed)
Edit `src/main/resources/application.properties`:
```
spring.datasource.username=postgres
spring.datasource.password=postgres
```

### 3. Run the application
```bash
./gradlew bootRun
```
Server starts at: http://localhost:8080

### 4. Default Admin Account
- **Email:** admin@gmail.com
- **Password:** 12345

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | /api/auth/register | Register new user |
| POST | /api/auth/login | Login |
| GET | /api/auth/me | Get current user |
| POST | /api/kyc/send-otp | Send KYC OTP (simulated) |
| POST | /api/kyc/verify-otp | Verify KYC OTP |
| GET | /api/kyc/status | Get KYC status |
| GET | /api/crops | List crop listings |
| POST | /api/crops | Create crop listing |
| GET | /api/vehicles | List vehicles |
| POST | /api/vehicles/book | Book vehicle |
| GET | /api/manpower | List manpower |
| GET | /api/orders/my | My orders |
| GET | /api/stats | Platform statistics |

## KYC Flow
1. User sends Aadhaar number → POST /api/kyc/send-otp
2. Backend generates 5-digit OTP, saves to DB, **returns OTP in response** (simulated SMS for demo)
3. User submits OTP → POST /api/kyc/verify-otp
4. On match: `kycVerified = true` saved in DB

## Roles
- `farmer` - Can list crops
- `buyer` - Can place orders
- `vehicle_owner` - Can list vehicles
- `manpower` - Can list manpower services
- `admin` - Platform administrator (pre-seeded)
