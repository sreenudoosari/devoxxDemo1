---
name: payment-package-by-component
version: 0.1.0
compatible_agents: ["claude-code", "copilot", "cursor", "devin", "windsurf"]
description: >
  Package-by-component architecture rules for the devoxxDemo1 payment-status service.
  Use this skill whenever you generate, modify, or review Java code in this project —
  specifically when adding or changing REST controllers, services, repositories, entities,
  DTOs, exception handlers, or when organising new business capabilities such as refunds,
  webhooks, reconciliation, or customer notifications. Enforces Simon Brown's
  package-by-component style (one public facade per component, package-private internals,
  vertical slicing by business capability) and the ArchUnit/Taikai rules required to keep it.
---

# Payment package-by-component architecture

## What this project is

`devoxxDemo1` is a Spring Boot 4.x service that exposes the status of a payment by
reference (`GET /api/payments/{reference}/status`). It persists `Payment` records
(reference, amount, currency, status, createdAt) in an H2 database via Spring Data JPA.
Future components likely to appear: **refunds**, **provider webhooks**,
**reconciliation**, **customer notifications**. This skill governs how those arrive.

## The architectural choice

Simon Brown's three styles, compared on this codebase:

| Style | Example | Problem |
|---|---|---|
| Package-by-layer (current) | `web/`, `service/`, `repository/`, `entity/` | Payment behaviour is scattered across four packages. Everything must be `public` to cross layer boundaries. The compiler cannot stop `web/` from reaching into `repository/` — only ArchUnit can, and only after the fact. |
| Package-by-feature | `payment/` containing `PaymentController`, `PaymentService`, `PaymentRepository`, `Payment` — all `public` | Co-located, but still no encapsulation. A future `refund/` could import `PaymentRepository` directly and skip the service. |
| **Package-by-component (target)** | `payment/` with one `public` facade `PaymentComponent`; controller, repository, entity, impl all **package-private** | The compiler enforces encapsulation. Cross-component access is only possible through the facade. One package = one C4 component = one box on the Level 3 diagram. |

We target **package-by-component**. The payload below applies whenever this skill is active.

## Core rules (non-negotiable)

### 1. One component = one package

A component is a vertical slice that owns a single business capability.
Current/expected components:

- `com.devoxx.devoxxdemo1.payment` — payment status queries
- `com.devoxx.devoxxdemo1.refund` — issuing and tracking refunds *(future)*
- `com.devoxx.devoxxdemo1.webhook` — receiving provider callbacks *(future)*
- `com.devoxx.devoxxdemo1.reconciliation` — matching payments to ledger *(future)*
- `com.devoxx.devoxxdemo1.notification` — customer status notifications *(future)*

No sub-packages inside a component unless the component genuinely exceeds ~15 classes.
If that happens, split the component — don't nest.

### 2. Exactly one public type per component — the facade

Each component package exposes **one** `public` interface, named `<Capability>Component`
(e.g. `PaymentComponent`, `RefundComponent`). Every other class in the package is
**package-private** (no modifier).

```java
package com.devoxx.devoxxdemo1.payment;

public interface PaymentComponent {
    PaymentView findByReference(String reference);
}
```

`PaymentView` (a DTO that other components may consume) is also `public` and lives
alongside the facade. HTTP response DTOs (`PaymentStatusResponse`) stay
**package-private** — only the controller serialises them.

### 3. The REST controller lives inside the component package

`PaymentController` moves **into** `com.devoxx.devoxxdemo1.payment` and becomes
**package-private**. It is an adapter *owned* by the component, not a separate layer.
Only one controller per component unless the HTTP surface genuinely warrants splitting.

### 4. Repositories, entities, exceptions, impls are package-private

- `Payment` (entity) — package-private
- `PaymentRepository extends JpaRepository<Payment, Long>` — package-private
- `PaymentComponentImpl implements PaymentComponent` — package-private, `@Service` or
  `@Component`
- `PaymentNotFoundException` — package-private if thrown only internally and translated
  to `ProblemDetail` by a local `@RestControllerAdvice` inside the same package

> Spring caveat: Spring Boot 3+/4+ accepts package-private `@Service`, `@Repository`,
> `@RestController`, and `@RestControllerAdvice` beans with constructor injection. Do
> **not** make a class `public` just to appease Spring — that's the layered habit this
> skill exists to break.

### 5. Cross-component calls go through the facade only

A component may depend on another component **only** via its public facade. No direct
imports of another component's entity, repository, DTO internals, or exception types.
If `RefundComponent` needs to read a payment, it injects `PaymentComponent` and calls
`findByReference` — it never imports `Payment` or `PaymentRepository`.

If a shared concept emerges (e.g. money, currency codes), promote it to a dedicated
`shared/` package only after it has been duplicated at least twice. Avoid premature
`common/util/` packages.

### 6. One global exception handler stays global

`GlobalExceptionHandler` remains in a top-level `web` package *only* if it handles
cross-component concerns (validation, generic 500s). Component-specific exceptions
(like `PaymentNotFoundException`) should be translated by a package-private
`@RestControllerAdvice` *inside* the component package, or mapped locally in the
controller — not leaked to the global advice.

### 7. The application entry point stays at the root

`DevoxxDemo1Application` stays in `com.devoxx.devoxxdemo1` so component scanning picks
up every component package automatically.

## Final package shape (target)

```
com.devoxx.devoxxdemo1
├── DevoxxDemo1Application.java            (public — Spring Boot entry point)
├── payment/
│   ├── PaymentComponent.java              (public — facade)
│   ├── PaymentView.java                   (public — cross-component DTO)
│   ├── PaymentComponentImpl.java          (package-private — @Service)
│   ├── PaymentController.java             (package-private — @RestController)
│   ├── PaymentStatusResponse.java         (package-private — HTTP response)
│   ├── PaymentRepository.java             (package-private — Spring Data)
│   ├── Payment.java                       (package-private — @Entity)
│   ├── PaymentStatus.java                 (package-private — enum)
│   ├── PaymentNotFoundException.java      (package-private)
│   └── PaymentExceptionHandler.java       (package-private — @RestControllerAdvice)
├── refund/                                (future — same shape)
├── webhook/                               (future — same shape)
└── shared/                                (only if duplication actually appears)
```

## Mode detection

When the user asks for something, first infer the mode from these signals. If
unclear, ask one question.

| User signal | Mode | Load |
|---|---|---|
| *"Add a new component"*, *"We need a refund feature"*, *"Start a webhook module"* | **New component** | [`references/adding-new-component.md`](references/adding-new-component.md) |
| *"Add endpoint to payments"*, *"Payment service needs method X"* | **Extend existing component** | [`references/adding-new-component.md`](references/adding-new-component.md) (section: extending existing) |
| *"Move the current code to package-by-component"*, *"Refactor layers"* | **Migrate from package-by-layer** | [`references/migrating-existing-code.md`](references/migrating-existing-code.md) |
| *"Review this PR / class / package"* | **Review** | This file's *Review checklist* below |

Whichever mode is active, the **Core rules** above apply to every file you touch.

## Review checklist

Before you consider any generated or edited code done, verify:

- [ ] Each new class ended up in a component package (not in `web/`, `service/`, `repository/`, `entity/`)
- [ ] Only one `public` type per component — the `<X>Component` facade (plus optional cross-component `<X>View` DTO)
- [ ] Controller, repository, entity, DTO, exception, and impl have **no** `public` modifier
- [ ] No cross-component imports except `<X>Component` and `<X>View` types
- [ ] No class from component `A` imports anything in component `B`'s package other than those two
- [ ] No circular dependency between components (verified by ArchUnit `slices()` rule)
- [ ] ArchUnit tests updated — see [`references/archunit-rules.md`](references/archunit-rules.md)
- [ ] `DevoxxDemo1Application` is still the only root-package class

## Known conflict with existing tests

The current `LayeredArchitectureTests` and `TaikaiArchitectureTests` encode
package-by-layer rules (e.g. "controllers must live in `..web..`", "services must
live in `..service..`"). **Migrating to package-by-component requires replacing those
rules.** Do not silently delete them — propose the replacement rules from
[`references/archunit-rules.md`](references/archunit-rules.md) and ask the user to
confirm before deleting the old ones.

## Pitfalls to avoid

- **Making a class `public` to work around Spring injection.** Spring handles
  package-private beans — the problem is almost always wrong constructor injection or
  misplaced annotations, not visibility.
- **Creating `common/`, `util/`, or `shared/` eagerly.** Wait for real duplication.
- **Nesting sub-packages inside a component** (`payment/service/`, `payment/web/`) —
  that resurrects package-by-layer inside the component.
- **Letting one component call another component's repository or entity directly** —
  this defeats the whole model. Route it through the facade.
- **Global `@RestControllerAdvice` catching component-specific exceptions** — makes
  the component non-self-contained.
- **Giving a component two facades** (`PaymentQueryComponent` + `PaymentCommandComponent`)
  without a real reason. Split the *component* instead if it's genuinely two capabilities.

## Bundled references

Load with `Read` when the active mode or the user's question matches:

- [`references/component-anatomy.md`](references/component-anatomy.md) — file-by-file
  breakdown of what lives inside a component package and what visibility each gets.
- [`references/adding-new-component.md`](references/adding-new-component.md) —
  step-by-step for adding a new component (worked example: `RefundComponent`).
- [`references/migrating-existing-code.md`](references/migrating-existing-code.md) —
  how to refactor the current `web/service/repository/entity` layout to
  package-by-component without breaking tests.
- [`references/archunit-rules.md`](references/archunit-rules.md) — replacement
  ArchUnit and Taikai rules that enforce package-by-component.
- [`references/examples/payments-component.md`](references/examples/payments-component.md)
  — the current `Payment*` code mapped file-by-file to its package-by-component form.
