# Coffee POS System

This project is a Coffee POS (Point of Sale) system built with Spring Boot 3.5 and Java 17. It includes features such as accounting, checkout, and inventory management. The project is initialized using Spring Initializr with the following dependencies:

- Spring DevTools
- Lombok
- Spring Web
- Spring Security
- Spring Data JPA
- Flyway
- MySQL

## Project Structure

```
pos/
├── src/
│ ├── main/
│ │ ├── java/
│ │ │ └── com/
│ │ │ └── coffee/
│ │ │ └── pos/
│ │ │ ├── controller/
│ │ │ │ └── HealthCheckController.java
│ │ │ ├── model/
│ │ │ │ └── ...
│ │ │ ├── repository/
│ │ │ │ └── ...
│ │ │ ├── service/
│ │ │ │ └── ...
│ │ │ └── PosApplication.java
│ │ ├── resources/
│ │ │ ├── db/
│ │ │ │ └── migration/
│ │ │ │ └── V1__Init.sql
│ │ │ ├── application.properties
│ │ │ └── ...
│ ├── test/
│ │ ├── java/
│ │ │ └── com/
│ │ │ └── coffee/
│ │ │ └── pos/
│ │ │ └── ...
│ │ └── resources/
│ │ └── ...
├── mvnw
├── mvnw.cmd
├── pom.xml
├── Makefile
└── README.md
```


## Getting Started

### Prerequisites

- Java 17
- Maven
- Docker

### Setting Up MySQL with Docker

Before running the application, you need to set up a MySQL database using Docker. Use the following command to start a MySQL container:

```bash
docker run --name mysql-container -e MYSQL_ROOT_PASSWORD=my-secret-pw -e MYSQL_DATABASE=coffee-pos -p 3307:3306 -d mysql:latest
```

### Application Configuration
The defaults in `src/main/resources/application.yml` are for local development only. Override them with environment variables everywhere else:

| Variable | Default | Purpose |
| --- | --- | --- |
| `DB_URL` | `jdbc:mysql://localhost:3307/coffee-pos` | JDBC URL |
| `DB_USERNAME` | `root` | Database user (use a least-privilege account in production) |
| `DB_PASSWORD` | `my-secret-pw` | Database password |
| `POS_API_USERNAME` | `pos` | Shared API user |
| `POS_API_PASSWORD` | none, **required** | Shared API password (at most 72 bytes). The application refuses to start without it |
| `POS_CORS_ALLOWED_ORIGINS` | none | Comma-separated origins of the front end, e.g. `https://pos.example.com`. Needed when it is served from another domain |
| `JPA_SHOW_SQL` | `false` | Print SQL statements |
| `APP_LOG_LEVEL` | `INFO` | Log level of `com.coffee.pos` |

### Authentication
Every endpoint except `/api/v1/health` and `/api/v2/health` requires HTTP Basic authentication, including Swagger UI:

```bash
export POS_API_PASSWORD='choose-a-strong-password'
make dev
curl -u "pos:$POS_API_PASSWORD" http://localhost:8081/api/products
```

HTTP Basic does not encrypt the password. Put the application behind HTTPS outside of local development.

### Building and Running the Application
To build and run the application, use the following Makefile commands:

1. Clean and package the application:
```make
make clean
```

2. Run the application:
```make
make dev
```

Deployed commend
```make
make all
```
or
1. Clean and package the application:
```make
make clean
```

2. build application:
```make
make build
```

3. run application:
```make
make run
```

### API Endpoints
#### Health Check
Check if the application is running by accessing the following endpoint:
```
GET /api/v2/health
```
Response:
```json
{
  "message": "success",
  "status": "SUCCESS"
}
```

#### Orders
`POST /api/v1/orders` creates an order and deducts the ingredients in one transaction:
```json
{
  "requestId": "5f0c7d0e-6a55-4b0c-9a51-0d6c1f1f2a34",
  "expectedTotal": 140,
  "items": [
    { "productCode": "latte", "size": "中", "temperature": "冰", "sugarLevel": "無糖", "iceLevel": "微冰" }
  ]
}
```
* Prices come from the database (`product_price`, plus 20 for `中` and 40 for `大`). The order is refused with 409 if `expectedTotal` differs or an ingredient is short.
* Sending the same `requestId` again returns the existing order instead of creating a second one.

`GET /api/v1/orders?page=1&size=20&from=2026-01-01T00:00:00Z&to=2026-01-02T00:00:00Z` lists orders, newest first. `from` is inclusive, `to` is exclusive, and both are optional.

#### Restock
`POST /api/v1/goods/{id}/restock` with `{"amount": 500}` adds to the current stock.

### Additional Information
This project uses the following key dependencies:

* **Spring Boot DevTool**s**: Provides hot-reloading and other development features.
* **Lombok**: Reduces boilerplate code by generating getters, setters, and constructors.
* **Spring Web**: Enables building RESTful web services.
* **Spring Data JPA**: Simplifies data access using JPA (Java Persistence API).
* **Flyway**: Manages database migrations.
* **MySQL**: Used as the database for this application.

### Contributing
If you would like to contribute to this project, please fork the repository and submit a pull request. For major changes, please open an issue first to discuss what you would like to change.