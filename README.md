# Courier and Logistics Tracking System

A REST API for running courier operations: booking shipments, pricing them, assigning delivery agents and warehouses, and tracking them by tracking number.

![Java](https://img.shields.io/badge/Java-25-orange) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1-6DB33F) ![PostgreSQL](https://img.shields.io/badge/PostgreSQL-database-4169E1) ![Swagger](https://img.shields.io/badge/OpenAPI-Swagger%20UI-85EA2D)

**[Try the live demo (Swagger UI)](https://courier-api-production-ebd8d3b3.up.railway.app/swagger-ui/index.html)** · 50 REST endpoints · 7 related entities

## Highlights

- **Automatic pricing:** shipping cost is calculated on the server from weight, with a surcharge for fragile items.
- **One-request booking:** creating a shipment also saves its package, payment and first tracking entry in one transaction.
- **Operational rules:** unique tracking numbers, and only available agents can be booked.
- **Query performance:** database indexes, JPA entity graphs, batch fetching and response compression.
- **Consistent errors:** clear 400, 404 and 409 responses in one JSON structure.

## Tech Stack

| Area | Technology |
|---|---|
| Language | Java 25 |
| Framework | Spring Boot 4.1 (Web MVC) |
| Persistence | Spring Data JPA, Hibernate |
| Database | PostgreSQL |
| API docs | springdoc-openapi (Swagger UI) |
| Build | Maven, Lombok |
| Deployment | Railway |

## Architecture

```text
Client  -->  Controller  -->  Service  -->  Repository  -->  PostgreSQL
                                 |
                              errors  -->  GlobalExceptionHandler
```

## Data Model

```text
Customer        1 ---- *  Shipment
Warehouse       1 ---- *  Shipment
Delivery Agent  1 ---- *  Shipment
Shipment        1 ---- 1  Package
Shipment        1 ---- 1  Payment
Shipment        1 ---- *  Tracking History
```

`1` means one and `*` means many.

## Shipping Price

| Weight (kg) | Price |
|---|---|
| Up to 1 | 100 |
| Over 1, up to 5 | 250 |
| Over 5, up to 10 | 500 |
| Over 10 | 800 + 40 per kg above 10 |
| Fragile package | + 150 |

## API Reference

<details>
<summary><b>Shipments</b> (14 endpoints)</summary>

| Method | Endpoint | Description |
|---|---|---|
| POST | `/shipment` | Create a shipment |
| GET | `/shipment` | List all |
| GET | `/shipment/shipmentId/{shipmentId}` | Find by ID |
| GET | `/shipment/trackingNumber/{trackingNumber}` | Find by tracking number |
| PUT | `/shipment/shipmentId/{shipmentId}/shipmentStatus/{shipmentStatus}` | Update status |
| POST | `/shipment/shipmentId/{shipmentId}/deliveryAgentId/{deliveryAgentId}` | Assign a delivery agent |
| POST | `/shipment/shipmentId/{shipmentId}/wareHouseId/{wareHouseId}` | Assign a warehouse |
| DELETE | `/shipment/shipmentId/{shipmentId}` | Delete |
| GET | `/shipment/customerId/{customerId}` | Filter by customer |
| GET | `/shipment/wareHouseId/{wareHouseId}` | Filter by warehouse |
| GET | `/shipment/deliveryAgentId/{deliveryAgentId}` | Filter by agent |
| GET | `/shipment/source/{source}/destination/{destination}` | Filter by route |
| GET | `/shipment/deliveryDate?deliveryDate=YYYY-MM-DD` | Filter by delivery date |
| GET | `/shipment/pageNumber/{pageNumber}/pageSize/{pageSize}/fieldName/{fieldName}` | Paginate and sort |

</details>

<details>
<summary><b>Customers</b> (8 endpoints)</summary>

| Method | Endpoint | Description |
|---|---|---|
| POST | `/customer` | Create |
| GET | `/customer` | List all |
| GET | `/customer/customerId/{customerId}` | Find by ID |
| GET | `/customer/email/{email}` | Find by email |
| GET | `/customer/contact/{customerPhone}` | Find by phone |
| PATCH | `/customer/customerId/{customerId}` | Partial update |
| DELETE | `/customer/customerId/{customerId}` | Delete |
| GET | `/customer/page/{pageNumber}/{pageSize}/{fieldName}` | Paginate and sort |

</details>

<details>
<summary><b>Delivery agents</b> (9 endpoints)</summary>

| Method | Endpoint | Description |
|---|---|---|
| POST | `/deliveryAgent` | Create |
| GET | `/deliveryAgent` | List all |
| GET | `/deliveryAgent/deliveryAgentId/{deliveryAgentId}` | Find by ID |
| GET | `/deliveryAgent/vehicleNumber/{vehicleNumber}` | Find by vehicle number |
| GET | `/deliveryAgent/deliveryContact/{deliveryAgentPhone}` | Find by phone |
| GET | `/deliveryAgent/rating/{rating}` | Find ratings above a value |
| PATCH | `/deliveryAgent/deliveryAgentId/{deliveryAgentId}` | Partial update |
| PATCH | `/deliveryAgent/deliveryAgentId/{deliveryAgentId}/availability` | Toggle availability |
| DELETE | `/deliveryAgent/deliveryAgentId/{deliveryAgentId}` | Delete |

</details>

<details>
<summary><b>Warehouses</b> (8 endpoints)</summary>

| Method | Endpoint | Description |
|---|---|---|
| POST | `/wareHouse` | Create |
| GET | `/wareHouse` | List all |
| GET | `/wareHouse/wareHouseId/{wareHouseId}` | Find by ID |
| GET | `/wareHouse/location/{location}` | Find by location |
| GET | `/wareHouse/capacity/{capacity}` | Find by capacity |
| GET | `/wareHouse/capacityGreaterThan/{value}` | Find capacity above a value |
| PUT | `/wareHouse` | Update |
| DELETE | `/wareHouse/wareHouseId/{wareHouseId}` | Delete |

</details>

<details>
<summary><b>Payments</b> (4 endpoints)</summary>

| Method | Endpoint | Description |
|---|---|---|
| GET | `/payment` | List all |
| GET | `/payment/paymentId/{paymentId}` | Find by ID |
| PATCH | `/payment/paymentId/{paymentId}/paymentStatus/{paymentStatus}` | Update status |
| DELETE | `/payment/paymentId/{paymentId}` | Delete a payment not linked to a shipment |

</details>

<details>
<summary><b>Packages</b> (3 endpoints)</summary>

| Method | Endpoint | Description |
|---|---|---|
| GET | `/packageEntity` | List all |
| GET | `/packageEntity/packageEntityId/{packageEntityId}` | Find by ID |
| GET | `/packageEntity/packageType/{type}` | Filter by type |

</details>

<details>
<summary><b>Tracking history</b> (4 endpoints)</summary>

| Method | Endpoint | Description |
|---|---|---|
| GET | `/trackingHistory` | List all |
| GET | `/trackingHistory/trackingHistoryId/{trackingHistoryId}` | Find by ID |
| GET | `/trackingHistory/trackingNumber/{trackingNumber}` | Find by tracking number |
| GET | `/trackingHistory/trackingHistoryStatus/{trackingHistoryStatus}` | Filter by status |

</details>

## Quick Try

Create a customer, a warehouse and an available delivery agent, then book a shipment with `POST /shipment` using their IDs:

```json
{"trackingNumber": "TRK1001", "source": "Bengaluru", "destination": "Patna", "weight": 4,
  "customer": {"customerId": 1}, "wareHouse": {"wareHouseId": 1}, "deliveryAgent": {"deliveryAgentId": 1},
  "packageEntity": {"fragile": true}, "payment": {"paymentMethod": "UPI", "paymentStatus": "PENDING"}}
```

The calculated payment amount here is 400 (250 + 150). The demo database is shared, so use a new tracking number.

## Run Locally

**Requirements:** JDK 25 and PostgreSQL. The Maven wrapper is included.

```bash
git clone https://github.com/sauravkr3107/Courier-And-Logistics-Tracking-System.git
cd Courier-And-Logistics-Tracking-System

# create an empty PostgreSQL database first, then:
export DB_URL=jdbc:postgresql://localhost:5432/courier_db
export DB_USERNAME=your_username
export DB_PASSWORD=your_password

./mvnw spring-boot:run
```

On Windows PowerShell, set variables as `$env:DB_URL="..."` and run `.\mvnw.cmd spring-boot:run`.

Then open http://localhost:8080/swagger-ui/index.html. Set `PORT` to use a different port.

## Tests

```bash
./mvnw test
```

Includes tests for the courier lifecycle and Swagger documentation.

## Planned Improvements

- Add a tracking history entry on every status change
- Check agent availability on reassignment and release agents after delivery
- Authentication with Spring Security
- More unit tests

## Author

**Saurav Kumar** · Java Developer
[GitHub](https://github.com/sauravkr3107) · [LinkedIn](https://www.linkedin.com/in/saurav-kumar-796163237) · [LeetCode](https://leetcode.com/u/sauravkumar3107/)
