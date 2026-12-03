# Shopping Cart Microservice

A Spring Boot & MongoDB backend microservice responsible for managing customer shopping carts, supporting polymorphic pricing models, enforcing strict domain validation, and providing real-time offer sales statistics.

# Assignment

Our goal is to build a small retail system that will allow our customer to purchase products via digital channels. We will build it following
microservice architecture. Your assignment will be to build a component called Shopping Cart. This component should be able to:
Provide current content of a cart for a particular customer
Add a particular item to a cart
Remove a particular item from a cart
Evict a cart
Provide statistics on how many offers of a particular id and action were sold in a particular period
With an item we should store:
An identifier of a particular offer representing that item (i.e. if an item represents a Phillips TV, we need to store an identifier
representing that TV. Metadata about the product is handled by another system called Product Catalog)
An action that we are doing for this item. If we are purchasing an item, it will be ADD. If we are upgrading an item (i.e. buying a bigger
subscription for something), it will be MODIFY. If we are removing an item (i.e. cancelling a subscription), it will be DELETE
Prices which are a complex object
A price can be one of the two types:
Recurring price a price with which we are storing a number of recurrences (i.e. 12 months, 24 months, 7 days) and a price value
One time price a one time price with which we are storing only a price value
Rules are the following:
Each item should have at least one price
All the attributes of both items and prices are mandatory and should have their respective proper values
Your task will be to:
Implement a desired application based on the described requirements (backend side only)
Present a solution and provide us with the code
Our recommended technologies to use are:
Java/Kotlin with Spring Boot for the application
MongoDB for the database
But any technology you would like is acceptable


---

## Architecture & Design Decisions

1. **Bounded Context & Catalog Decoupling:**
   Following microservice principles, product metadata (titles, descriptions, technical specs) belongs to the external **Product Catalog** service. This service stores only the commercial `offerId`, the requested lifecycle `action` (`ADD`, `MODIFY`, `DELETE`), and the associated `prices`.
2. **Polymorphic Pricing Model:**
   Uses Jackson type discrimination (`@JsonTypeInfo`) to support two distinct price types under a unified `Price` hierarchy:
   - `ONE_TIME`: Contains only a monetary `value` (`>= 0.0`).
   - `RECURRING`: Contains a monetary `value`, `recurrenceCount` (`>= 1`), and `recurrenceUnit` (`DAYS`, `WEEKS`, `MONTHS`, `YEARS`).
3. **Multi-Document ACID Transactions:**
   Adding an item updates the `shopping_carts` collection and records an immutable event in `sales_records`. Both operations are wrapped in Spring's `@Transactional` backed by `MongoTransactionManager` so partial writes never occur.
4. **Optimistic Locking (`@Version`):**
   Prevents lost updates when concurrent requests modify the same customer's cart simultaneously, returning HTTP `409 Conflict` if a race condition is detected.
5. **Indexed Analytics:**
   The `sales_records` collection uses a compound index on `{offerId, action, timestamp}` to ensure fast statistics queries even as historical data grows.

---

## Prerequisites

- **Java 21+**
- **Maven 3.8+** (or use Docker Compose directly)
- **Docker & Docker Compose**

---

## Getting Started

### Option A: Run Entire Stack via Docker Compose (Recommended)
```bash
docker-compose up --build
```

### Option B: Run Locally with Maven
1. Start MongoDB Replica Set:
   ```bash
   docker-compose up -d mongodb
   ```
2. Run the application:
   ```bash
   mvn spring-boot:run
   ```
3. Run unit & integration tests:
   ```bash
   mvn test
   ```

### Access Swagger UI (Interactive API Docs)
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`
