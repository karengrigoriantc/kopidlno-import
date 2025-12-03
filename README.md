# Kopidlno Import Service

This project is a solution to the problem of download, parse, and save XML data—the implementation focuses on scalability, memory efficiency, and data integrity.
## Architecture & Design Principles
The core philosophy behind this implementation is Stream Processing and Granularity.
# 1. Zero-Disk & Constant Memory Footprint (O(1))
   The system implements a pure streaming pipeline to maintain a constant memory footprint without utilizing disk storage. The application opens an HTTP stream, wraps it in a ZipInputStream for on-the-fly decompression, and chains a DigestInputStream to calculate the SHA-256 hash simultaneously. This stream is fed directly into a StAX parser, allowing files of any size to be processed with low, stable RAM usage and no temporary file creation.
# 2. Transaction Management & Batching
   Database interactions are optimized using TransactionTemplate to process records in discrete batches. The parsing logic accumulates records in a buffer and delegates them to the service layer only when the configured batch size is reached. This method prevents long-held database locks and effectively manages the Hibernate context size throughout the import process.
# 3. Idempotency (Upsert Strategy)
   To ensure data consistency and prevent duplicates, the import logic follows an Upsert strategy. The service layer performs an existence check (findByCode) for every record; existing entries are updated, while new ones are created. This ensures the import process remains safe to execute multiple times on the same dataset.
## Key Features

*   **StAX Streaming:** Uses the Streaming API for XML instead of DOM/SAX, providing the best balance of performance and memory control.
*   **Security Constraints:** The XML parser is explicitly configured to disable External Entities to prevent **XXE (XML External Entity) attacks**.
*   **Audit Trail:** Every import attempt is logged in the `import_history` table with a timestamp, execution status, and a **content hash** of the source file. This ensures data provenance—you know exactly which version of the file was processed.
*   **Testcontainers:** Integration tests spin up a real PostgreSQL Docker container, ensuring the SQL queries and foreign key constraints work in a real environment, not just in-memory H2.
*   **Liquibase Migrations:** Database schema is version-controlled and managed automatically.

## Tech Stack

*   **Java 17** 
*   **Spring Boot 3.2** (Web, Data JPA)
*   **PostgreSQL 16**
*   **Liquibase** (Schema Management)
*   **MapStruct** (Zero-overhead DTO mapping)
*   **Testcontainers** (Integration testing)
*   **Lombok** (Boilerplate reduction)

## Getting Started

### Prerequisites
*   Docker & Docker Compose
*   Java 17

### 1. Start the Environment
Spin up the PostgreSQL database using Docker Compose:

```bash
docker-compose up -d
```

### 2. Build & Run
Compile the application. Note that tests will run automatically using Testcontainers, so ensure Docker is running.

```bash
./mvnw clean install
./mvnw spring-boot:run
```

### 3. API Usage

The application exposes a REST API to control the process and view data.

**Trigger the Import Process**
Initiates the download, unzip, parse, and upsert workflow.
```bash
curl -X POST http://localhost:8080/api/import
```
_Response:_ `{"status":"OK", "message":"Import finished successfully (Upsert mode)."}`

**Check Database Statistics**
View the count of records currently in the database.
```bash
curl http://localhost:8080/api/stats
```

**Retrieve Data**
Get a list of municipalities or a specific one by its code.
```bash
curl http://localhost:8080/api/municipality
curl http://localhost:8080/api/municipality/(id of the existing one)
```

## Testing

To run the integration tests ensuring the parsing logic and database persistence work together:

```bash
./mvnw test
```