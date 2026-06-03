# ADR-003 — Domain Services Without @Service

## Status
Accepted

## Context
Annotating domain services with `@Service` or `@Component` creates a dependency
on the Spring framework inside the domain layer.
This makes the domain non-portable and complicates testing.

## Decision
`AsteroidServiceImpl` and `UserServiceImpl` are plain Java classes with no Spring annotations.
They are registered as Spring beans in `BeanConfig` (infrastructure layer).

```java
// infrastructure/config/BeanConfig.java
@Bean
public AsteroidUseCase asteroidUseCase(NasaGatewayPort nasaGateway,
                                        SearchHistoryRepositoryPort searchHistory) {
    return new AsteroidServiceImpl(nasaGateway, searchHistory);
}
```

## Consequences

**Positive:**
- Domain services can be instantiated in tests with `new` — no Spring context needed
- Domain is portable to other frameworks (Quarkus, Micronaut, CLI)
- Clear separation: `BeanConfig` is the only place that knows about Spring wiring

**Negative:**
- `BeanConfig` grows as the domain grows
- Less conventional — developers expect `@Service` on service classes

## Test example

```java
// No @SpringBootTest, no mocks of Spring — instantiated directly
@BeforeEach
void setUp() {
    service = new AsteroidServiceImpl(new InMemoryNasaGateway(testData), searchHistoryPort);
}
```
