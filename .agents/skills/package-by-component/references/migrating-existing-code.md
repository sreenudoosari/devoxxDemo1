# Migrating from package-by-layer to package-by-component

The current codebase is package-by-layer. This file is the step-by-step migration.
Do **not** execute it without explicit user confirmation — the user may want to run
it incrementally, one PR per step.

## Starting point (as of writing)

```
com.devoxx.devoxxdemo1
├── DevoxxDemo1Application.java
├── entity/
│   ├── Payment.java                     public
│   └── PaymentStatus.java               public
├── repository/
│   └── PaymentRepository.java           public
├── service/
│   ├── PaymentService.java              public
│   └── PaymentNotFoundException.java    public
└── web/
    ├── PaymentController.java           public
    ├── GlobalExceptionHandler.java      public
    └── dto/
        └── PaymentStatusResponse.java   public
```

Tests enforce this with `LayeredArchitectureTests` and `TaikaiArchitectureTests`.

## Target

See `SKILL.md` *Final package shape*.

## Migration steps

Each step is an isolated, compilable commit. Run `mvn verify` between steps.

### Step 1 — Create the target package

Create empty `com.devoxx.devoxxdemo1.payment`. Leave the old packages untouched.

### Step 2 — Introduce the facade

Add `PaymentComponent` (public interface) and `PaymentView` (public record) in the
new package. Nothing else changes yet.

### Step 3 — Move the entity

Move `Payment` and `PaymentStatus` from `entity/` to `payment/`. Change both to
package-private. Update any imports in `PaymentRepository`, `PaymentService`,
`PaymentStatusResponse`.

**Expect**: `LayeredArchitectureTests.entities_live_in_entity_package_and_are_annotated`
and `services_live_in_service_package` to fail. That is intended — the old rules are
being replaced, not satisfied.

### Step 4 — Move the repository

Move `PaymentRepository` from `repository/` to `payment/`. Change to package-private.
Update imports in `PaymentService`.

### Step 5 — Move the service, rename, and expose only via facade

- Move `PaymentService` into `payment/`, rename to `PaymentComponentImpl`,
  mark package-private, and make it `implements PaymentComponent`
- Change its method to return `PaymentView` (constructed from the entity) rather
  than the entity
- Move `PaymentNotFoundException` into `payment/`, make it package-private

### Step 6 — Move the controller and the HTTP DTO

- Move `PaymentController` from `web/` to `payment/`, make it package-private, inject
  `PaymentComponent` instead of `PaymentService`
- Move `PaymentStatusResponse` from `web/dto/` to `payment/`, make it package-private,
  and change `from(Payment)` to `from(PaymentView)`

### Step 7 — Localise the exception handler

- Replace `GlobalExceptionHandler` with a package-private
  `PaymentExceptionHandler` inside `payment/`, scoped with
  `@RestControllerAdvice(assignableTypes = PaymentController.class)`
- Delete the old `web/GlobalExceptionHandler.java` if no other cross-cutting
  exceptions remain. If it still handles anything (validation errors, generic 500s),
  keep it at the root with a different name like `GenericExceptionHandler`.

### Step 8 — Delete the empty old packages

Delete `entity/`, `repository/`, `service/`, and `web/` (and `web/dto/`) once empty.

### Step 9 — Replace the ArchUnit and Taikai rules

Follow [`archunit-rules.md`](archunit-rules.md). The old
`LayeredArchitectureTests` is deleted and replaced; the Taikai configuration is
rewritten to drop layer-location assertions (`namesShouldEndWithService`,
`namesShouldEndWithController` can stay; `..service..`-style location assertions
are gone).

### Step 10 — Verify

- `mvn verify` green
- `mvn spotless:check` green
- New ArchUnit rules enforce component boundaries
- No class outside `payment/` imports anything from `payment/` except
  `PaymentComponent` and `PaymentView`

## Rollback

Each step is a single commit, so `git revert` rolls back one step at a time.
The riskiest step is #7 (exception handler scoping) — verify the Karate integration
test still returns `404` for an unknown payment reference before merging.
