# Smart Campus Sensor & Room Management API

## Overview

This project implements a RESTful API for the University of Westminster's Smart Campus initiative. It provides an interface for managing campus Rooms and the Sensors deployed within them (eg CO2 monitors, occupancy trackers, temperature sensors), including a full historical log of sensor readings.

The API is built using JAX-RS (Jersey 2.41) on a Grizzly HTTP server, with all data stored in-memory using thread-safe `ConcurrentHashMap` and `CopyOnWriteArrayList` structures. No database or Spring Boot is used.

**Base URL:** `http://localhost:8080/api/v1`

---

## How to Build and Run

### Prerequisites
- Java 11 or higher
- Maven 3.6+

### Steps

1. **Clone the repository**
   ```bash
   git clone https://github.com/772232/smart-campus-api.git
   cd smart-campus-api
   ```

2. **Build the project**
   ```bash
   mvn clean package
   ```

3. **Run the server**
   ```bash
   mvn exec:java -Dexec.mainClass="com.smartcampus.api.Main"
   ```
   You should see:
   ```
   Smart Campus API is running at: http://localhost:8080/
   Press Ctrl + C to stop.
   ```

4. The API is now available at `http://localhost:8080/api/v1`

---

## Sample curl Commands

### 1. Discovery endpoint
```bash
curl -X GET http://localhost:8080/api/v1
```

### 2. Create a room
```bash
curl -X POST http://localhost:8080/api/v1/rooms \
  -H "Content-Type: application/json" \
  -d '{"id": "LIB-301", "name": "Library Quiet Study", "capacity": 50}'
```

### 3. Create a sensor linked to the room
```bash
curl -X POST http://localhost:8080/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{"id": "TEMP-001", "type": "Temperature", "status": "ACTIVE", "currentValue": 0.0, "roomId": "LIB-301"}'
```

### 4. Get sensors filtered by type
```bash
curl -X GET "http://localhost:8080/api/v1/sensors?type=Temperature"
```

### 5. Post a sensor reading
```bash
curl -X POST http://localhost:8080/api/v1/sensors/TEMP-001/readings \
  -H "Content-Type: application/json" \
  -d '{"value": 22.5}'
```

### 6. Attempt to delete a room that has sensors (expect 409)
```bash
curl -X DELETE http://localhost:8080/api/v1/rooms/LIB-301
```

### 7. Create a sensor in MAINTENANCE status, then attempt to post a reading (expect 403)
```bash
# First create the maintenance sensor (must run curl 2 first so LIB-301 exists)
curl -X POST http://localhost:8080/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{"id": "CO2-001", "type": "CO2", "status": "MAINTENANCE", "currentValue": 0.0, "roomId": "LIB-301"}'

# Then attempt a reading - expect 403 Forbidden
curl -X POST http://localhost:8080/api/v1/sensors/CO2-001/readings \
  -H "Content-Type: application/json" \
  -d '{"value": 400.0}'
```

---

## API Design Overview

### Resource Hierarchy

```
/api/v1
├── /rooms
│   ├── GET    — list all rooms
│   ├── POST   — create a room
│   └── /{roomId}
│       ├── GET    — get room by ID
│       └── DELETE — delete room (blocked if sensors assigned → 409)
└── /sensors
    ├── GET    — list all sensors (optional ?type= filter)
    ├── POST   — register a sensor (roomId must exist → 422 if not)
    └── /{sensorId}
        ├── GET    — get sensor by ID
        └── /readings
            ├── GET  — get reading history for sensor
            └── POST — append new reading (updates parent currentValue; blocked if MAINTENANCE/OFFLINE → 403)
```

### Data Models

**Room**
| Field | Type | Description |
|-------|------|-------------|
| `id` | String | Unique identifier eg `LIB-301` |
| `name` | String | Human-readable name |
| `capacity` | int | Maximum occupancy |
| `sensorIds` | List\<String\> | IDs of sensors deployed in this room |

**Sensor**
| Field | Type | Description |
|-------|------|-------------|
| `id` | String | Unique identifier eg `TEMP-001` |
| `type` | String | Category: `Temperature`, `CO2`, `Occupancy`, etc. |
| `status` | String | `ACTIVE`, `MAINTENANCE`, or `OFFLINE` |
| `currentValue` | double | Most recent reading value (auto-updated on POST reading) |
| `roomId` | String | Foreign key - must reference an existing room |

**SensorReading**
| Field | Type | Description |
|-------|------|-------------|
| `id` | String | UUID auto-generated server-side if omitted |
| `timestamp` | long | Epoch milliseconds - auto-set server-side if omitted |
| `value` | double | The recorded measurement |

### Error Response Format

All errors return a consistent JSON body:
```json
{
  "status": 409,
  "error": "Conflict",
  "message": "Human-readable explanation of the problem"
}
```

### HTTP Status Codes Used

| Code | Meaning | When returned |
|------|---------|---------------|
| 200 | OK | Successful GET |
| 201 | Created | Successful POST (includes `Location` header) |
| 204 | No Content | Successful DELETE |
| 400 | Bad Request | Missing required fields |
| 403 | Forbidden | Reading posted to MAINTENANCE or OFFLINE sensor |
| 404 | Not Found | Resource does not exist |
| 409 | Conflict | Room deleted while sensors still assigned |
| 415 | Unsupported Media Type | Wrong Content-Type sent (handled by JAX-RS automatically) |
| 422 | Unprocessable Entity | Sensor posted with non-existent roomId |
| 500 | Internal Server Error | Any unexpected runtime error (never exposes stack trace) |

---

## Conceptual Report

## Part 1.1 - JAX-RS Resource Lifecycle

By default, JAX-RS resource classes are request-scoped, meaning a new instance is created for each incoming HTTP request and discarded afterwards. They are not singletons.

This has direct implications for in-memory data storage. If instance variables were used to store application data, each request would operate on a fresh object and previously stored data would be lost. To prevent this, this implementation uses singleton service classes (`RoomService`, `SensorService`, `SensorReadingService`) to persist shared data across requests.

To ensure thread safety under concurrent access, `ConcurrentHashMap` and `CopyOnWriteArrayList` are used instead of standard collections. `ConcurrentHashMap` uses internal lock striping to allow concurrent reads and writes safely without blocking the entire structure, while `CopyOnWriteArrayList` creates a new copy of the underlying array on every write, meaning reads never block and always observe a consistent snapshot of the data.



## Part 1.2 - HATEOAS and Hypermedia

HATEOAS enables an API to be self-describing at runtime by including navigational links in responses. Clients can discover available resources dynamically rather than relying on static documentation.

This improves flexibility and maintainability. Clients are not tightly coupled to hardcoded URLs and can adapt automatically if endpoints change. It also simplifies onboarding, as developers can explore the API starting from the root endpoint instead of consulting external documentation.

Unlike static documentation, which can become outdated and provides no runtime guidance, HATEOAS ensures clients always receive accurate up-to-date navigation directly from the API. Static docs require developers to manually track changes and update client code, while HATEOAS reduces this dependency by allowing clients to follow links dynamically.



## Part 2.1 - Returning IDs vs Full Objects

Returning only IDs reduces payload size but forces clients to make additional requests to retrieve full details, leading to the N+1 request problem.

Returning full objects increases response size but allows clients to obtain all necessary data in a single request, reducing network overhead and improving efficiency. For this system, returning full objects is preferable because clients require immediate access to room metadata such as name and capacity.



## Part 2.2 - Idempotency of DELETE

The DELETE operation is idempotent because repeated requests result in the same server state.

The first request removes the room and returns `204 No Content`. Subsequent requests return `404 Not Found` since the resource no longer exists. Although the response codes differ, the system state remains unchanged, satisfying the definition of idempotency.


## Part 3.1 - @Consumes and Content-Type Mismatch

The `@Consumes(MediaType.APPLICATION_JSON)` annotation ensures that the resource method only accepts requests with a `Content-Type` of `application/json`.

If a client sends data in a different format, JAX-RS does not invoke the method and instead automatically returns HTTP `415 Unsupported Media Type`. This prevents invalid data from being processed and ensures strict input validation at the framework level.


## Part 3.2 - Query Parameters vs Path-Based Filtering

Using query parameters (eg. `/sensors?type=CO2`) is preferable because filtering modifies a collection rather than identifying a unique resource.

Query parameters are optional and composable, allowing multiple filters to be applied simultaneously (eg. `?type=CO2&status=ACTIVE`). In contrast, embedding filters in the path implies a resource hierarchy and leads to unnecessary endpoint complexity.


## Part 4.1 - Sub-Resource Locator Pattern

The Sub-Resource Locator pattern delegates handling of nested paths to separate resource classes. In this implementation, `SensorResource` returns a `SensorReadingResource` for the `/sensors/{id}/readings` path.

This improves separation of concerns, as each class handles a specific responsibility. It also enhances maintainability and scalability by avoiding large monolithic controllers and allowing nested resources to evolve independently.

## Part 4.2 - Data Consistency via Side Effects

When a new sensor reading is created, the parent sensor’s `currentValue` field is updated. This ensures data consistency between the readings history and the sensor’s latest state.

Without this update, the sensor would not reflect the most recent measurement, leading to inconsistencies across the API.

---

## Part 5.2 - Why HTTP 422 is More Accurate than 404

HTTP 422 is more appropriate when a request is syntactically valid but semantically incorrect.

In this case, the endpoint exists and the JSON is valid, but the `roomId` does not reference an existing resource. This represents a validation failure rather than a missing endpoint. Returning 422 clearly communicates that the issue lies with the request data, not the URL.


## Part 5.4 — Risks of Exposing Stack Traces

Exposing stack traces reveals internal implementation details that can be exploited for software reconnaissance.

A stack trace can disclose the exact frameworks and versions in use (for example `jersey-server 2.41`), allowing an attacker to search for known vulnerabilities (CVEs) specific to that version. It also exposes class names, package structure, and method call sequences, which can be used alongside a decompiler to reconstruct parts of the application logic.

Additionally, line numbers and exception types provide insight into specific weaknesses. For example, a `NullPointerException` at a known line indicates a missing null check, revealing a concrete exploitable code path. This significantly reduces the effort required to identify and target vulnerabilities.

Using a global exception mapper prevents this information leakage by returning a generic `500 Internal Server Error` response without exposing internal details.

## Part 5.5 - Filters vs Manual Logging

JAX-RS filters provide a centralised mechanism for handling cross-cutting concerns such as logging.

Using filters ensures consistent logging across all endpoints and guarantees that both requests and responses are captured, even in cases where exceptions occur. This approach improves maintainability and avoids duplicating logging logic within individual resource methods.