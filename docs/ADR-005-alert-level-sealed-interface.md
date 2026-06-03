# ADR-005 — AlertLevel as Sealed Interface

## Status
Accepted

## Context
NASA's NeoWs API provides a single boolean `is_potentially_hazardous_asteroid`.
This binary flag is insufficient for a meaningful threat assessment.
The domain needs to express four distinct threat levels with different conditions.

## Decision
Model `AlertLevel` as a Java 21 sealed interface with four record implementations.
Classification logic lives in a static `calculate()` method on the interface itself.

## Alternatives considered

**Enum:** Simple but can't carry different data per variant.
`AlertLevel.HIGH` and `AlertLevel.CRITICAL` have the same `reason` field — manageable.
But sealed interfaces allow richer per-variant data in the future.

**String constant:** No compile-time safety, easy to mistype.

## Consequences

**Positive:**
- Every `switch` on `AlertLevel` is exhaustive — compiler enforces handling all cases
- Adding a new level (e.g. `Extreme`) forces updates everywhere it's handled
- Classification logic is self-contained in the domain model

**Negative:**
- More verbose than an enum for simple cases
- Requires understanding of sealed interfaces (Java 17+)

## Classification rules

```java
static AlertLevel calculate(boolean hazardous, DiameterRange diameter, CloseApproach approach) {
    double lunar = approach.missDistanceLunar();
    double avgKm = diameter.averageKm();

    if (hazardous && lunar < 10)           return new Critical("...");
    if (hazardous || lunar < 30)           return new High("...");
    if (avgKm > 0.5 && lunar < 100)        return new Medium("...");
    return new Low("...");
}
```
