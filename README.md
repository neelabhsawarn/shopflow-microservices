# ShopFlow — E-commerce Microservices

ShopFlow is a hands-on Java microservices project that develops an e-commerce backend incrementally, from REST APIs and database integration to event-driven communication, containerisation, CI/CD and orchestration.

The current implementation focuses on the **Product Service**. Other services are planned, not yet implemented.

## Current status

| Component | Status |
| --- | --- |
| Git monorepo and feature branching | Set up |
| Product Service (Spring Boot, Java 21) | In development |
| PostgreSQL 17 in Docker with persistent storage | Running and verified locally |
| Flyway schema migration and JPA persistence | Implemented |
| Product listing and creation APIs | Implemented |
| Request validation and duplicate SKU handling | Implemented |
| PostgreSQL integration tests with Testcontainers | Written; run locally to confirm current results |
| Product lookup, update and deletion | Planned |
| Other microservices, Kafka, Docker Compose and Kubernetes | Planned |

## Technology stack

- Java 21, Spring Boot 4.0.10 and Maven Wrapper
- Spring MVC, Bean Validation, Spring Boot Actuator
- Spring Data JPA, Hibernate, HikariCP and PostgreSQL 17
- Flyway for database schema migrations
- JUnit and Testcontainers for integration testing
- Docker Desktop (WSL 2 on Windows), Git and GitHub

## Architecture

ShopFlow uses a monorepo containing independently buildable and deployable microservices. Each service will own its own data. A single PostgreSQL server may host separate logical databases during local development.

The current Product Service uses layered architecture:

```mermaid
flowchart TD
    A[HTTP client] --> B[Product Controller]
    B --> C[Product Service]
    C --> D[Product Repository]
    D --> E[(PostgreSQL product_db)]
```

DTOs define the API contract, mappers convert entities to response objects, and centralized exception handling returns consistent error responses. Flyway manages the schema; Hibernate validates it rather than generating it automatically.

### Service ports

| Service | Port | Status |
| --- | --- | --- |
| API Gateway | 8080 | Planned |
| Product Service | 8081 | Current |
| Order Service | 8082 | Planned |
| Inventory Service | 8083 | Planned |
| Payment Service | 8084 | Planned |
| Notification Service | TBD | Planned |
| PostgreSQL | 5432 | Current infrastructure |

## Repository structure

```text
shopflow-microservices/
├── README.md
├── .gitignore
└── product-service/
    ├── pom.xml
    ├── mvnw
    ├── mvnw.cmd
    └── src/
        ├── main/
        │   ├── java/com/shopflow/product/
        │   │   ├── controller/
        │   │   ├── service/
        │   │   ├── repository/
        │   │   ├── entity/
        │   │   ├── dto/
        │   │   ├── mapper/
        │   │   └── exception/
        │   └── resources/
        │       ├── application.yaml
        │       └── db/migration/
        │           └── V1__create_products_table.sql
        └── test/
```

This is the logical structure; generated files and minor package/file naming variations may differ from the local checkout.

## Getting started (Windows / PowerShell)

### Prerequisites

- Java 21 JDK
- Git
- Docker Desktop with the Docker Engine running
- IntelliJ IDEA or another Java IDE (optional)
- Maven is not required separately because the project includes Maven Wrapper

Verify your tools:

```powershell
java -version
git --version
docker --version
docker compose version
```

### 1. Open the repository

Open the `shopflow-microservices` root folder in IntelliJ IDEA. If needed, add `product-service/pom.xml` as a Maven project and select Java 21 as the project SDK.

### 2. Start PostgreSQL

If you already have the existing project container, reuse it:

```powershell
docker start ecommerce-postgres
```

If the container is already running, no further action is required. For a fresh setup only, from PowerShell set a local password and create the container:

```powershell
$env:DB_USERNAME = 'postgres'
$env:DB_PASSWORD = Read-Host 'Enter a local PostgreSQL password'

docker run -d `
  --name ecommerce-postgres `
  -e POSTGRES_USER=postgres `
  -e "POSTGRES_PASSWORD=$env:DB_PASSWORD" `
  -e POSTGRES_DB=product_db `
  -p 127.0.0.1:5432:5432 `
  -v ecommerce_pgdata:/var/lib/postgresql/data `
  postgres:17
```

Do not run the fresh setup command if `ecommerce-postgres` already exists. Do not start another PostgreSQL container on the same host port.

| Database setting | Value |
| --- | --- |
| Container | `ecommerce-postgres` |
| Database | `product_db` |
| Host | `localhost` |
| Port | `5432` |
| Default user | `postgres` (local development only) |
| Password | Set locally via `DB_PASSWORD` |
| Persistent volume | `ecommerce_pgdata` |

Verify PostgreSQL:

```powershell
docker ps
docker logs ecommerce-postgres
docker exec ecommerce-postgres pg_isready -U postgres -d product_db
```

Connect interactively if required:

```powershell
docker exec -it ecommerce-postgres psql -U postgres -d product_db
```

Run `SELECT current_database();` or `\dt` in psql; use `\q` to exit.

### 3. Configure Spring Boot

The Product Service uses `product-service/src/main/resources/application.yaml`. Its relevant database and server configuration is:

```yaml
spring:
  application:
    name: product-service
  datasource:
    url: jdbc:postgresql://localhost:5432/product_db
    username: ${DB_USERNAME:postgres}
    password: ${DB_PASSWORD}
  jpa:
    hibernate:
      ddl-auto: validate
    show-sql: true
    open-in-view: false
server:
  port: 8081
```

Preserve any additional project configuration, such as Actuator settings. Supply the real database password locally, not in source control. In IntelliJ, use **Run → Edit Configurations → Environment variables** for the Product Service. For PowerShell, set the variables in the same terminal that starts Maven:

```powershell
$env:DB_USERNAME = 'postgres'
$env:DB_PASSWORD = Read-Host 'Enter the existing PostgreSQL password'
```

For an existing initialized database, the password must match its existing credentials. Changing the Docker initialization variables does not reset that password.

### 4. Run the application

From the repository root:

```powershell
cd product-service
.\mvnw.cmd spring-boot:run
```

Alternatively, run `ProductServiceApplication` in IntelliJ.

The application listens at `http://localhost:8081`. Flyway applies outstanding migrations and Hibernate validates the schema at startup. Docker must remain running for the application to reach PostgreSQL.

Check health:

```powershell
Invoke-RestMethod http://localhost:8081/actuator/health
```

## Product API

Base URL: `http://localhost:8081/api/products`

| Method | Endpoint | Purpose | Expected status |
| --- | --- | --- | --- |
| GET | `/api/products` | List all products | 200 OK |
| POST | `/api/products` | Create a product | 201 Created |
| GET | `/api/products/{id}` | Retrieve a product | Planned |
| PUT | `/api/products/{id}` | Update a product | Planned |
| DELETE | `/api/products/{id}` | Delete a product | Planned |

### Create a product

PowerShell example (use a new SKU on repeated requests):

```powershell
$body = @{
    name = 'Dell Laptop'
    description = 'Example laptop'
    sku = 'LAP-DEMO-001'
    price = 999.99
} | ConvertTo-Json

Invoke-RestMethod `
  -Method Post `
  -Uri 'http://localhost:8081/api/products' `
  -ContentType 'application/json' `
  -Body $body
```

### List products

```powershell
Invoke-RestMethod http://localhost:8081/api/products
```

An empty catalogue returns an empty list. The response includes product ID, name, description, SKU, price, creation timestamp and update timestamp. Invalid input is handled with HTTP 400 and a duplicate SKU with HTTP 409; the service uses centralized ProblemDetail error handling.

## Data model and design decisions

| Field | Java type / purpose |
| --- | --- |
| `id` | UUID; product identifier |
| `name` | String; product name |
| `description` | String; product description |
| `sku` | String; unique stock keeping unit |
| `price` | BigDecimal; monetary amount |
| `createdAt` | Instant; creation timestamp |
| `updatedAt` | Instant; last update timestamp |

- Flyway makes schema changes explicit and version-controlled; do not manually edit an applied migration. Add a new migration for further schema changes.
- Hibernate `ddl-auto: validate` detects mismatches between entities and the database schema.
- BigDecimal avoids floating-point representation errors for monetary values.
- Request/response DTOs separate the external API contract from persistence entities.
- Constructor injection supports explicit dependencies and testability.
- The named Docker volume preserves database data independently of the container.
- PostgreSQL currently runs in Docker while the Java application runs directly on the development machine. Docker Compose is deferred until additional infrastructure is introduced.

## Testing

Run from `product-service`:

```powershell
.\mvnw.cmd test
```

Docker must be running because the integration tests use Testcontainers to start an isolated PostgreSQL database. The test configuration uses `product_test_db`, separate from the local development database.

The Product API tests cover listing an empty catalogue, a single product and multiple products. Re-run the suite to verify the current checkout; additional validation, duplicate SKU and CRUD coverage can be expanded as development continues.

## Git workflow

- `main`: stable releases
- `develop`: integration branch
- `feature/product-service`: current feature development

```powershell
git status
git add .
git diff --cached
git commit -m "docs: document ShopFlow setup and Product Service"
git push
```

Review staged changes before committing. Do not commit `.env` files, credentials, IDE-local run configurations or generated build outputs. Keep real passwords outside the repository.

## Troubleshooting

| Problem | What to check |
| --- | --- |
| Port 5432 already allocated | Run `docker ps`; reuse the existing PostgreSQL container rather than creating a second one on the same port. |
| Database connection refused | Check Docker Engine, container status, port mapping and JDBC URL. |
| Password authentication failed | Check the local environment variables and the password originally used to initialize PostgreSQL. |
| Schema validation failure | Check Flyway migration logs and entity/table mappings. |
| Wrong Java version | Check `java -version`, `.\mvnw.cmd -version` and the IntelliJ SDK. |
| Testcontainers cannot connect | Ensure Docker Desktop and its engine are running. |

For daily development, `docker stop ecommerce-postgres` stops the database; `docker start ecommerce-postgres` starts it again. Do not delete the named volume unless you intentionally want to remove the stored data.

## Roadmap

- [ ] Complete Product Service CRUD and test coverage
- [ ] Build Inventory, Order and Payment services
- [ ] Introduce synchronous service communication and API Gateway
- [ ] Add Kafka-based events and notification processing
- [ ] Introduce Docker Compose and containerise Java services
- [ ] Add CI/CD, observability and Kubernetes deployment
- [ ] Explore cloud infrastructure provisioning

This is a learning and portfolio project, not a production-ready commerce platform. Production security, deployment resilience and operational controls will be introduced incrementally.
