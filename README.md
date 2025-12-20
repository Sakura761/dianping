# hmdp

A Spring Boot 3.5 backend for a local-life / review service. Provides authentication, blog/content, social follow, shop/category, voucher & flash-sale, file upload, and foundational infrastructure (security, caching, messaging, search-ready).

## Tech Stack
- Language/Runtime: Java 21, Spring Boot 3.5.x, Spring MVC, Spring Security, Validation
- Data: MySQL 8.x, MyBatis-Plus 3.5.9
- Cache & Locking: Redis 6+, Spring Data Redis, Redisson 3.22.0
- Messaging: RabbitMQ 3.11+ via Spring AMQP
- Search: Spring Data Elasticsearch (optional)
- API Docs: springdoc-openapi-starter-webmvc-ui (Swagger UI)
- Utilities: Hutool, Lombok, Spring Mail

## Features (by module)
- Auth/User: email login & register, JWT issuance, user info
- Blog/Content: publish, list, like, scroll pagination
- Follow/Social: follow/unfollow, feed of followees
- Shop & Category: shop queries, category management with caching
- Voucher & Flash Sale: voucher issuance & ordering with Lua/Redisson locks and MQ buffering
- Upload: file/image upload (local or pluggable storage)
- Infra: global exception handling, unified result wrapper, interceptors, Redis/MQ/OpenAPI/Security configs

## Prerequisites
- JDK 21
- Maven 3.9+
- MySQL 8.x (import `sql/hmdp.sql`)
- Redis 6+
- RabbitMQ 3.11+
- (Optional) Elasticsearch 8.x
- SMTP account for email login

## Configuration
All keys are in `src/main/resources/application.yml` and can be overridden via environment variables.

- Database: `DB_URL` (default `jdbc:mysql://localhost:3306/hmdp`), `DB_USERNAME`, `DB_PASSWORD`
- Redis: `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASSWORD`, `REDIS_DATABASE`
- RabbitMQ: `spring.rabbitmq.*` (host/port/username/password)
- Mail: `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`
- Auth: `app.auth.token-header` (default `Authorization`), `token-prefix` (default `Bearer `), `token-ttl-minutes` (default `30`)
- Logging: `logging.level.com.sakura.hmdp=debug` for dev

## Quick Start
1. Import data: `mysql -u${DB_USERNAME} -p hmdp < sql/hmdp.sql`
2. Export env vars or edit `application.yml` for DB/Redis/RabbitMQ/Mail
3. Ensure MySQL, Redis, RabbitMQ are running (and Elasticsearch if used)
4. Run in dev: `mvn spring-boot:run`
5. Package: `mvn clean package` then `java -jar target/hmdp-0.0.1-SNAPSHOT.jar`
6. API docs: http://localhost:8080/swagger-ui.html (or `/swagger-ui/index.html`)

## Project Layout (key paths)
- Entry: `src/main/java/com/sakura/hmdp/HmdpApplication.java`
- Controllers: `controller` package
- Services: `service` & `service/impl`
- Entities/DTOs: `entity`, `dto`
- Config: `config` (Redis, RabbitMQ, Security, OpenAPI, Auth)
- Common: `common` (global exception, result wrapper, user context)
- Constants: `constant` (cache keys, MQ names, auth/system constants)
- Scripts & resources: `src/main/resources` (includes `seckill.lua`, `unlock.lua`, static/templates)
- DB init: `sql/hmdp.sql`

## Testing
- Run: `mvn test`
- Main test entry: `src/test/java/com/sakura/hmdp/HmdpApplicationTests.java`

## Operational Notes
- Disable devtools in production
- Use strong credentials and enable TLS/SSL for DB/Redis/RabbitMQ/Mail where applicable
- Tune JVM/GC and add health checks/metrics (Spring Boot Actuator recommended)
- Configure cache TTLs and guard against cache penetration/breakdown; leverage Redisson locks where provided
- RabbitMQ: ensure exchanges/queues per `MqConstants` exist or are auto-created by policy

## Flash-Sale & Concurrency Highlights
- Lua scripts (`seckill.lua`, `unlock.lua`) handle stock check/decrement and lock release
- Redisson for distributed locks and rate control around critical sections
- RabbitMQ used for async order processing / traffic smoothing

## Authentication & Security
- JWT bearer tokens in header `Authorization`, prefix `Bearer `
- Spring Security filters and interceptors wired in `config/SecurityConfig` and related components
- Adjust token TTL via `app.auth.token-ttl-minutes`

## File Uploads
- `UploadController` handles uploads; storage strategy can be swapped/extended (e.g., object storage)

## API Documentation
- Accessible via Swagger UI; annotated controllers with validation

## Maintenance
- CI-friendly build: `mvn -DskipTests package`
- Log levels adjustable per environment; default root info, app debug

## License
Internal/unspecified (set as needed).
