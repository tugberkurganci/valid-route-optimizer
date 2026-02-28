# E2E Test Report

End-to-end tests performed via Playwright on the running Docker environment (`docker-compose up --build`).

## Test Environment

| Component | Details |
|-----------|---------|
| Browser | Chromium (Playwright) |
| App URL | http://localhost:8080 |
| Backend | Spring Boot 3.2 (embedded) |
| Database | PostgreSQL 15 (Docker) |
| Cache | Redis 7 (Docker) |
| Seed Data | 10 locations, 15 transportations, 2 users |

## Test Results Summary

| Total | Passed | Failed |
|-------|--------|--------|
| 16 | 16 | 0 |

---

## Admin Role Tests

### 1. Authentication

| # | Test Case | Steps | Expected | Result |
|---|-----------|-------|----------|--------|
| 1 | Admin login | Enter `admin / admin123` → Click Login | Redirect to `/routes`, header shows `admin (ADMIN)` | PASS |

### 2. Locations CRUD

| # | Test Case | Steps | Expected | Result |
|---|-----------|-------|----------|--------|
| 2 | List locations | Navigate to Locations page | Table shows 10 seed locations with ID, name, country, city, code | PASS |
| 3 | Create location | Click "Add Location" → Fill name: Test Airport, country: Test Country, city: Test City, code: TST → Click Create | New row appears with ID 11, success toast "Location created" | PASS |
| 4 | Edit location | Click edit on new location → Change name to "Updated Airport" → Click Update | Row updates, success toast "Location updated" | PASS |
| 5 | Delete location | Click delete on new location → Confirm OK | Row removed, success toast "Location deleted" | PASS |

### 3. Transportations CRUD

| # | Test Case | Steps | Expected | Result |
|---|-----------|-------|----------|--------|
| 6 | List transportations | Navigate to Transportations page | Table shows 15 seed transportations with origin, destination, type, operating days | PASS |
| 7 | Create transportation | Click "Add Transportation" → Origin: Antalya Airport (AYT), Destination: Gatwick Airport (LGW), Type: FLIGHT, Days: Mon/Wed/Fri → Click Create | New row #16 appears, success toast "Transportation created" | PASS |
| 8 | Edit transportation | Click edit on #16 → Add Saturday to operating days → Click Update | Row updates to "Mon, Wed, Fri, Sat", success toast "Transportation updated" | PASS |
| 9 | Delete transportation | Click delete on #16 → Confirm OK | Row removed, success toast "Transportation deleted", back to 15 rows | PASS |

### 4. Route Search

| # | Test Case | Steps | Expected | Result |
|---|-----------|-------|----------|--------|
| 10 | Search routes | Origin: Taksim Square (CCIST), Destination: Wembley Stadium (WEMBL), Date: Saturday → Click Search | "4 route(s) found" with correct leg combinations | PASS |
| 11 | Route details | Click "Details" on first route | Drawer opens with route map (Leaflet markers + polylines) and step-by-step timeline | PASS |

#### Route Search Results (Taksim → Wembley, Saturday)

| # | Route |
|---|-------|
| 1 | UBER (CCIST→IST) → FLIGHT (IST→LHR) → BUS (LHR→WEMBL) |
| 2 | UBER (CCIST→IST) → FLIGHT (IST→LHR) → UBER (LHR→WEMBL) |
| 3 | BUS (CCIST→IST) → FLIGHT (IST→LHR) → BUS (LHR→WEMBL) |
| 4 | BUS (CCIST→IST) → FLIGHT (IST→LHR) → UBER (LHR→WEMBL) |

> Saturday has 4 routes (not 11) because SUBWAY does not operate on weekends and SAW/LGW flights don't run on Saturday.

---

## Agency Role Tests

### 5. Authentication & Authorization

| # | Test Case | Steps | Expected | Result |
|---|-----------|-------|----------|--------|
| 12 | Agency login | Enter `agency / agency123` → Click Login | Redirect to `/routes`, header shows `agency (AGENCY)` | PASS |
| 13 | Sidebar restriction | Check sidebar menu items | Only "Routes" visible — no Locations or Transportations | PASS |
| 14 | API restriction | Agency calls `GET /api/transportations` | Returns 403 Forbidden | PASS |

### 6. Route Search (Agency)

| # | Test Case | Steps | Expected | Result |
|---|-----------|-------|----------|--------|
| 15 | Location dropdown loads | Click Origin dropdown | All 10 locations listed (GET /api/locations allowed for all authenticated users) | PASS |
| 16 | Search routes | Origin: Taksim, Destination: Wembley, Date: Saturday → Search | "4 route(s) found" — same results as admin | PASS |

---

## Bugs Found & Fixed During Testing

| Issue | Root Cause | Fix |
|-------|-----------|-----|
| SPA routes returning 401 | Spring Security blocked `/login`, `/routes` etc. | Added `SpaForwardingController` + permitAll for frontend routes |
| Agency dropdown showing "No data" | `GET /api/locations` was restricted to ADMIN role | Changed SecurityConfig to allow `GET /api/locations` for all authenticated users |
