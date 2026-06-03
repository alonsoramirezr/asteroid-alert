# ADR-006 — JPA Entity Separation from Domain Model

## Status
Accepted

## Context
JPA requires `@Entity`, `@Id`, `@Column`, `@ManyToOne` and other annotations.
Placing these on domain classes couples the domain to the persistence framework,
violating the hexagonal architecture dependency rule.

## Decision
Maintain two separate classes for each persisted concept:

```
domain/model/User.java          ← pure Java, no JPA annotations
infrastructure/persistence/
    entities/UserEntity.java    ← JPA entity with all annotations
    UserRepositoryAdapter.java  ← maps between both
```

## Consequences

**Positive:**
- Domain model is free of persistence concerns
- JPA configuration (fetch type, column names, indexes) lives in infrastructure
- Can change persistence strategy without touching domain

**Negative:**
- Double the number of classes for persisted concepts
- Manual mapping code in adapters (toEntity/toDomain methods)

## N+1 resolution stays in infrastructure

```java
// SearchHistoryJpaRepository — N+1 resolved via @EntityGraph
@EntityGraph(attributePaths = {"user"})
List<SearchHistoryEntity> findAllWithUsers();
```

The domain never knows this optimization exists.
It just calls `searchHistoryRepository.findAllWithUsers()` through the port.
