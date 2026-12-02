---
name: spring-boot-structure
description: Package layout for this Spring Boot backend. Use when creating, moving or renaming a Java class, starting a new feature (e.g. diapo, étape), or reviewing where code lives.
---

# Spring Boot package structure

Package by **layer**, at the root of `fr.ediapo.backend`. A class goes in the package that names its job; every feature (song, diapo, étape…) spreads across the same layers.

```
fr.ediapo.backend
├── EdiapoBackendApplication.java
├── config/            @Configuration classes: database, CORS, OpenAPI, beans, properties
├── controller/        XxxController: @RestController, thin
├── service/           XxxService (interface) + XxxServiceImpl (@Service): business logic
├── repository/        XxxRepository: Spring Data JPA interfaces
├── client/            XxxSource: interface to an external source
│   └── <provider>/    its implementation and HTTP client: fihirana/, youversion/
├── model/
│   ├── entity/        @Entity classes
│   └── dto/           XxxDTO, CreateXxxRequest, ErrorResponse: what crosses the API
├── exception/         GlobalExceptionHandler + XxxNotFoundException, …
├── mapper/            XxxMapper: entity ↔ dto
└── util/              stateless helpers: XxxUtil
```

The song feature is the reference example: `SongController` → `SongService`/`SongServiceImpl` → `client/SongSource` ← `client/fihirana/FihiranaSongSource`, returning `model/dto/SongDTO` + `VerseDTO`; errors in `exception/` mapped by `GlobalExceptionHandler`.

## Rules per layer

- **controller**: one resource per controller, mapped under `/api/<resource>`. Validate input (`@Valid` + validation annotations, or an explicit check that throws a domain exception), call one service method, return `ResponseEntity<XxxDTO>` with the right status. Business logic belongs in the service.
- **service**: an interface plus an `Impl`. The controller depends on the interface. `@Transactional` on methods that modify data. Business rules live here and nowhere else.
- **repository**: extend `JpaRepository`; derived query names for simple queries, `@Query` for complex ones. Database access only.
- **client**: every external integration (fihirana.org, YouVersion) sits behind an interface in `client/`, implementation in `client/<provider>/`. This is what keeps the spec's mock-data rule for fihirana.org and the backend-only YouVersion call swappable. The service depends on the interface.
- **model**: `entity/` for JPA entities (schema in Flyway, Hibernate only validates); `dto/` for records exposed by the API. Controllers return DTOs, never entities.
- **exception**: one `GlobalExceptionHandler` (`@RestControllerAdvice`) maps every domain exception to a status and an `ErrorResponse` whose message is French user-facing text. Exception class messages stay technical English.
- **config / mapper / util**: created with their first class.

## Conventions

- **Dependencies flow one way**: controller → service → repository / client. `model` and `exception` are leaves, reachable from every layer.
- **Create a package only when a class needs it**; the tree above is the target, not a scaffold.
- **Visibility is minimal**: classes used from another package are `public`; constructors, controller handler methods and exception handlers stay package-private (Spring reaches them by reflection).
- **Names end with their role**: `XxxController`, `XxxService`, `XxxServiceImpl`, `XxxRepository`, `XxxDTO`, `CreateXxxRequest`, `XxxMapper`, `XxxNotFoundException`. `Xxx` is the English name of the `GLOSSARY.md` term (`Song` for *chant*).
- **Tests mirror the package** of the class under test: `controller/SongEndpointTest`, `client/fihirana/HttpFihiranaPageClientTest`. A `@WebMvcTest` lists in `@Import` the service and client beans it runs for real.

## Done when

Every new or moved class sits in the package named by its job, no empty package exists, moves are made with `git mv`, and `./mvnw test` passes.
