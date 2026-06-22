# Hibernate bug: `@Id` in a `@MappedSuperclass` is lost when an `@IdClass` sibling shares the same superclass

This is a tiny, standalone reproducer. No Spring. No Lombok. No special types.
Just Hibernate ORM + H2 + plain JPA annotations.

## The short version

Two entities share the same `@MappedSuperclass` (`BaseEntity`), which declares a single
`@Id`:

- `SingleIdEntity` — a normal entity. Its only id is the one inherited from `BaseEntity`.
- `CompositeIdEntity` — uses a composite key via `@IdClass`, made of the inherited `id`
  plus its own `otherId`.

When both entities are part of the **same** persistence unit, Hibernate's metamodel for
`SingleIdEntity` becomes self-contradictory:

| Question asked about `SingleIdEntity`        | Mapped alone | Mapped with the `@IdClass` sibling |
| -------------------------------------------- | ------------ | ---------------------------------- |
| `entityType.hasSingleIdAttribute()`          | `true`       | `true`                             |
| `entityType.getSingularAttribute("id").isId()` | `true`     | **`false`**                        |

So Hibernate says "this entity has a single id attribute", but also says "the id attribute
is not the id". Those two answers cannot both be right.

## Why it matters

Code that trusts the metamodel breaks. For example, Spring Data JPA reads
`isId()` to decide how to find the identifier; when it returns `false`, Spring Data falls
into the `@IdClass` branch and then calls `getIdClassAttributes()`, which throws:

```
java.lang.IllegalArgumentException: This class [class ...SingleIdEntity] does not define an IdClass
```

The application fails to start, even though `SingleIdEntity` is a perfectly normal
single-id entity.

## How to run

```bash
./gradlew run
```

Default Hibernate version is `7.4.2.Final`. To try another version:

```bash
./gradlew run -PhibernateVersion=7.2.19.Final
./gradlew run -PhibernateVersion=6.6.4.Final
```

The program builds two `SessionFactory` instances:

- **CASE A** maps `SingleIdEntity` alone.
- **CASE B** maps `SingleIdEntity` together with the `@IdClass` sibling.

It then prints `hasSingleIdAttribute()` and `isId()` for `SingleIdEntity` in each case.

**Exit code 1 means the bug was reproduced (this is the expected result for this repro).**
Exit code 0 means the bug is gone (e.g. on a fixed version). Each case also prints a
machine-readable `RESULT ...` line, for example:

```
RESULT caseA=ID_DETECTED hasSingleIdAttribute=true isId=true
RESULT caseB=ID_NOT_DETECTED hasSingleIdAttribute=true isId=false
```

On versions where the metamodel fails to build, the line is `RESULT caseB=BOOT_EXCEPTION error=...`.

## Run as a test

There is also a JUnit test that asserts the correct behavior, so maintainers can run a test
instead of reading console output:

```bash
./gradlew test
```

The test **passes on a fixed version** and **fails on an affected version**. You can point
it at a specific version with `-PhibernateVersion=...`.

## What we observed

| Hibernate version | Result                                                                                          |
| ----------------- | ----------------------------------------------------------------------------------------------- |
| `6.6.4.Final`     | Throws `IllegalArgumentException: expecting IdClass mapping` while building the metamodel        |
| `7.2.19.Final`    | No boot error, but `isId()` is `false` while `hasSingleIdAttribute()` is `true` (contradiction)  |
| `7.4.2.Final`     | Same as 7.2.19: silent contradiction                                                             |

On 6.6.4 the failure happens inside `MetadataContext.wrapUp` →
`AttributeFactory.resolveVirtualIdentifierMember`:

```
java.lang.IllegalArgumentException: expecting IdClass mapping
    at org.hibernate.metamodel.internal.AttributeFactory.resolveVirtualIdentifierMember(AttributeFactory.java:715)
    at org.hibernate.metamodel.internal.AttributeFactory.resolveEntityMember(AttributeFactory.java:765)
    at org.hibernate.metamodel.internal.AttributeFactory.resolveMappedSuperclassMember(AttributeFactory.java:781)
    ...
    at org.hibernate.metamodel.internal.MetadataContext.wrapUp(MetadataContext.java:378)
```

This points at the shared `@MappedSuperclass` being resolved in "virtual identifier"
(`@IdClass`) mode and that result bleeding into the single-id entity.

## Files

- `BaseEntity` — `@MappedSuperclass` with the single `@Id`.
- `SingleIdEntity` — normal entity, inherits the id.
- `CompositeIdEntity` — `@IdClass` entity that also extends `BaseEntity`.
- `ReproMain` — builds the two session factories and prints the metamodel answers.
