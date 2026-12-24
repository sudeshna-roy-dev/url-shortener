1. URL Shortener

A simple URL Shortener application built using Java and Spring Boot. It allows users to convert long URLs into shorter links and redirect users to the original URLs.

The project also includes Redis caching to improve lookup performance and Apache Kafka to send click events to a separate Analytics Service.

2. Features

- Generate unique 8-character short URLs.
- Redirect short URLs to their original destinations.
- Deactivate existing short URLs.
- Support UTM parameters (source, medium and campaign) for tracking.
- Use Redis to cache URL data.
- Handle Redis connection failures using PostgreSQL as a fallback.
- Publish click events to Kafka for analytics.

3. Technologies Used

- Java 25
- Spring Boot
- Spring Data JPA
- PostgreSQL
- Redis
- Apache Kafka
- Maven
- Docker

4. How It Works

When a user submits a long URL, the application generates a unique short code and stores the URL in PostgreSQL.

When someone accesses the short link, the application checks whether it is active, retrieves the original URL and redirects the user.

Redis is used to cache URL data, while Kafka is used to publish click events. These events are consumed by a separate Analytics Service.

5. Running the Project

6. Prerequisites

Make sure you have the following installed:

- Java 25
- Maven
- PostgreSQL
- Redis
- Apache Kafka

7. Configuration

The application uses environment variables for database and service configuration.

| Variable | Description |
|---|---|
| `DB_URL` | PostgreSQL connection URL |
| `DB_USERNAME` | Database username |
| `DB_PASSWORD` | Database password |
| `APP_BASE_URL` | Base URL used to generate short links |
| `JPA_DDL_AUTO` | Hibernate schema management setting |
| `REDIS_HOST` | Redis hostname |
| `REDIS_PORT` | Redis port |
| `KAFKA_BOOTSTRAP_SERVERS` | Kafka broker address |

8. Start the Application

Once PostgreSQL, Redis and Kafka are running and the required environment variables are configured, execute:

```bash
mvn clean install
mvn spring-boot:run
```

The application runs on `http://localhost:8084`.

9. API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/urls` | Create a short URL |
| GET | `/{shortCode}` | Redirect to the original URL |
| PATCH | `/api/urls/{shortCode}/deactivate` | Deactivate a short URL |

10. Creating a Short URL

POST `/api/urls`

Example request:

```json
{
  "originalUrl": "https://example.com/products",
  "utmSource": "instagram",
  "utmMedium": "social",
  "utmCampaign": "summer_sale"
}
```

The response contains the original URL, generated short code, short URL and creation timestamp.

11. Related Project

The Analytics Service is a separate Spring Boot application that consumes click events from Kafka and provides APIs to view click summaries and daily analytics.
