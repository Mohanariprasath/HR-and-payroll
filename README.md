# WorkPulse ERP Backend

A clean, modular, human-friendly **Enterprise Resource Planning (ERP)** backend built with **Java 17**, **Spring Boot 3**, **Flyway**, and **MySQL 8**.

The codebase intentionally avoids Lombok and unnecessary abstraction layers in favor of straightforward Java 17 `record` DTOs, explicit JPA entities, and well-commented domain transactions.

---

## Tech Stack

- **Language & Runtime:** Java 17
- **Framework:** Spring Boot 3.3.5 (`Web`, `Data JPA`, `Validation`, `Security`, `Scheduling`)
- **Database & Migrations:** MySQL 8.0 + Flyway (`ddl-auto: validate`)
- **Authentication:** Stateless JWT (`io.jsonwebtoken:jjwt 0.12.6`) + `@PreAuthorize` Role-Based Access Control
- **API Docs:** Springdoc OpenAPI 3 / Swagger UI (`2.6.0`)
- **Testing:** JUnit 5, Spring MockMvc, Spring Security Test, and H2 (in MySQL compatibility mode)

---

## Modules Included

1. **Phase 0 — Foundation (`com.workpulse.erp.common` & `com.workpulse.erp.auth`)**
   - Flyway baseline user schema (`V1__init_auth_and_users.sql`)
   - Stateless JWT authentication (`/register`, `/login`, `/me`) & startup `DefaultAdminSeeder`
   - 17 ERP-wide RBAC roles (`ADMIN`, `INVENTORY_MANAGER`, `WAREHOUSE_STAFF`, `BUYER`, `SALES_MANAGER`, `FINANCE_OFFICER`, etc.)
   - Unified `GlobalExceptionHandler` (`ApiErrorResponse` JSON for 400, 401, 403, 404, 409, and 500)
2. **Module 1 — Inventory & Warehouse (`com.workpulse.erp.inventory`)**
   - **Schema:** 6 relational tables (`warehouses`, `products`, `inventory_stocks`, `stock_movements`, `stock_reservations`, `reorder_rules`)
   - **Transactions & Concurrency:** `@Transactional` stock operations, `@Version` optimistic locking on `InventoryStock`, ordered warehouse locking for deadlock-free transfers, and an immutable stock movement ledger
   - **Reservations:** Hold, fulfill, and release stock reservations safely against available stock (`quantityOnHand - reservedQuantity`)
   - **Data Pipelines:** Bulk CSV product importer with row-level error reporting, scheduled low-stock reorder rule evaluation, and live stock valuation reports

---

## Running Locally

### 1. Start MySQL 8 via Docker Compose

```bash
docker compose up -d
```

This starts MySQL 8.0 on `localhost:3306` with:
- **Database:** `workpulse_erp`
- **Username:** `workpulse`
- **Password:** `workpulse123` (root password: `root123`)

*(You can override connection settings via `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `JWT_SECRET` environment variables.)*

### 2. Start the Spring Boot Application

A Maven Wrapper (`mvnw.cmd`) is included so you do not need Maven pre-installed on your `PATH`:

```bash
.\mvnw.cmd spring-boot:run
```

*(Don't have MySQL or Docker running right now? Start immediately with the built-in `local` profile backed by in-memory H2 in MySQL mode + Flyway:)*

```bash
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

Flyway automatically runs `V1__init_auth_and_users.sql` and `V2__inventory_and_warehouse.sql` on startup, and `DefaultAdminSeeder` creates the initial admin user if not already present.

- **API Base URL:** `http://localhost:8080`
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`

### 3. Run Integration Tests (No Docker Required)

```bash
mvn test
```

Tests run against an in-memory H2 database configured in MySQL mode with Flyway migrations and Hibernate schema validation enabled.

---

## Default Admin Credentials

| Field | Value |
|---|---|
| **Email** | `admin@workpulse.local` |
| **Password** | `Admin@123` |
| **Role** | `ADMIN` |

---

## Example `curl` Walkthrough

### 1. Log in as Default Admin (and save JWT)

```bash
curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "admin@workpulse.local",
    "password": "Admin@123"
  }'
```

Copy the returned `"token"` value into an environment variable:

```bash
export TOKEN="<paste-jwt-token-here>"
```

### 2. Inspect Current User (`/me`) & Register Warehouse Staff

```bash
curl -s http://localhost:8080/api/v1/auth/me \
  -H "Authorization: Bearer $TOKEN"

curl -s -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "fullName": "Rohan Verma",
    "email": "rohan.verma@workpulse.local",
    "password": "Staff@123",
    "role": "WAREHOUSE_STAFF"
  }'
```

### 3. Create Warehouses & Products

```bash
# Create primary & regional warehouses
curl -s -X POST http://localhost:8080/api/v1/inventory/warehouses \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "code": "WH-BLR-01",
    "name": "Bengaluru Central Hub",
    "location": "Peenya Industrial Area, Bengaluru"
  }'

curl -s -X POST http://localhost:8080/api/v1/inventory/warehouses \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "code": "WH-MUM-01",
    "name": "Mumbai West Distribution Center",
    "location": "Bhiwandi, Mumbai"
  }'

# Create a product
curl -s -X POST http://localhost:8080/api/v1/inventory/products \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "sku": "LAP-TP-E14",
    "name": "ThinkPad E14 Business Laptop",
    "category": "Electronics",
    "unitOfMeasure": "PCS",
    "unitPrice": 68500.00
  }'
```

### 4. Receive, Transfer, Reserve, and Issue Stock

```bash
# Receive 50 units into Warehouse 1
curl -s -X POST http://localhost:8080/api/v1/inventory/stocks/receive \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "warehouseId": 1,
    "productId": 1,
    "quantity": 50,
    "referenceCode": "PO-2026-001",
    "remarks": "Initial supplier shipment"
  }'

# Atomically transfer 15 units from Warehouse 1 to Warehouse 2
curl -s -X POST http://localhost:8080/api/v1/inventory/stocks/transfer \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "sourceWarehouseId": 1,
    "targetWarehouseId": 2,
    "productId": 1,
    "quantity": 15,
    "referenceCode": "TRF-2026-001",
    "remarks": "Regional replenishment"
  }'

# Reserve 5 units for a customer order
curl -s -X POST http://localhost:8080/api/v1/inventory/stocks/reservations \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "warehouseId": 1,
    "productId": 1,
    "orderReference": "SO-2026-101",
    "quantity": 5
  }'

# Fulfill reservation #1
curl -s -X POST http://localhost:8080/api/v1/inventory/stocks/reservations/1/fulfill \
  -H "Authorization: Bearer $TOKEN"

# Check live stock balances and audit movements
curl -s "http://localhost:8080/api/v1/inventory/stocks?warehouseId=1" \
  -H "Authorization: Bearer $TOKEN"

curl -s "http://localhost:8080/api/v1/inventory/movements?warehouseId=1&page=0&size=20" \
  -H "Authorization: Bearer $TOKEN"
```

### 5. Bulk CSV Product Import, Reorder Rules & Valuation Pipeline

```bash
# Bulk import products via CSV payload
curl -s -X POST http://localhost:8080/api/v1/inventory/pipeline/import-products-csv \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: text/plain" \
  -d $'sku,name,category,unitOfMeasure,unitPrice\nMON-27-4K,27-inch 4K IPS Monitor,Electronics,PCS,24999.00\nCHR-ERG-01,Ergonomic Mesh Chair,Furniture,PCS,14500.00'

# Configure a low-stock reorder rule and evaluate low-stock alerts
curl -s -X POST http://localhost:8080/api/v1/inventory/reorder-rules \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "warehouseId": 1,
    "productId": 1,
    "minQuantity": 40,
    "reorderQuantity": 25
  }'

curl -s http://localhost:8080/api/v1/inventory/reorder-rules/low-stock \
  -H "Authorization: Bearer $TOKEN"

# View per-warehouse and grand-total stock valuation
curl -s http://localhost:8080/api/v1/inventory/pipeline/stock-valuation \
  -H "Authorization: Bearer $TOKEN"
```
