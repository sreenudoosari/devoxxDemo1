# Component anatomy

What a well-formed component package contains in this project, class by class.
Payment is the reference example; refund/webhook/notification components follow the
same shape.

## Required files

### `<X>Component.java` — public facade (interface)

- **Visibility**: `public`
- **Type**: interface
- **Purpose**: the only type other components are allowed to import from this package
- **Methods**: business-capability methods, named in domain terms
  (`findByReference`, `issueRefund`, `recordCallback`), never CRUD terms
  (`findById`, `save`)
- **Parameters and return types**: primitives, standard JDK types, or `<X>View`
  cross-component DTOs. **Never** entities.

```java
package com.devoxx.devoxxdemo1.payment;

public interface PaymentComponent {
    PaymentView findByReference(String reference);
}
```

### `<X>View.java` — cross-component DTO (optional)

- **Visibility**: `public`
- **Type**: `record` preferred
- **Purpose**: immutable snapshot of component state safe to hand to other components
- **Rule**: never expose the entity. Convert inside the component.
- **Omit** if no other component needs to read this component's data.

```java
package com.devoxx.devoxxdemo1.payment;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentView(
    String reference,
    BigDecimal amount,
    String currency,
    PaymentStatus status,
    Instant createdAt) {}
```

Note: `PaymentStatus` here can be `public` only if other components genuinely need
to switch on it. Default to keeping it package-private and exposing a `String` status
in `PaymentView`.

### `<X>ComponentImpl.java` — facade implementation

- **Visibility**: package-private
- **Annotations**: `@Service` (or `@Component`), `@Transactional(readOnly = true)` by
  default; override per-method with `@Transactional` for writes
- **Dependencies**: injected via constructor only. Never `@Autowired` on fields.
- **Rule**: this class is the *only* place that touches the repository and the entity

```java
package com.devoxx.devoxxdemo1.payment;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class PaymentComponentImpl implements PaymentComponent {

    private final PaymentRepository paymentRepository;

    PaymentComponentImpl(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Override
    public PaymentView findByReference(String reference) {
        Payment payment = paymentRepository
            .findByReference(reference)
            .orElseThrow(() -> new PaymentNotFoundException(reference));
        return new PaymentView(
            payment.getReference(),
            payment.getAmount(),
            payment.getCurrency(),
            payment.getStatus(),
            payment.getCreatedAt());
    }
}
```

### `<X>Controller.java` — HTTP adapter

- **Visibility**: package-private
- **Annotations**: `@RestController`, `@RequestMapping("/api/<capability>s")`
- **Dependencies**: injects the **facade** (`<X>Component`), never the impl, repository, or entity
- **Request/response types**: HTTP-specific DTOs declared in the same package, also package-private

```java
package com.devoxx.devoxxdemo1.payment;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
class PaymentController {

    private final PaymentComponent paymentComponent;

    PaymentController(PaymentComponent paymentComponent) {
        this.paymentComponent = paymentComponent;
    }

    @GetMapping("/{reference}/status")
    PaymentStatusResponse getStatus(@PathVariable String reference) {
        return PaymentStatusResponse.from(paymentComponent.findByReference(reference));
    }
}
```

### `<X>Repository.java` — Spring Data interface

- **Visibility**: package-private
- **Extends**: `JpaRepository<Entity, Id>`
- **Rule**: only the component impl may inject this. No controller, no other component.

```java
package com.devoxx.devoxxdemo1.payment;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByReference(String reference);
}
```

### `<Entity>.java` — JPA entity

- **Visibility**: package-private
- **Annotations**: `@Entity`, `@Table(name = "<plural>")`
- **Fields**: private; expose only getters needed by the impl for building views
- **Rule**: never returned from the facade. Never imported outside the package.

### HTTP response/request DTOs (`<X>StatusResponse.java`, etc.)

- **Visibility**: package-private
- **Type**: `record` preferred
- **Purpose**: wire format for the controller
- **Rule**: distinct from `<X>View`. These are HTTP-shaped; `View` is cross-component-shaped.

### `<X>NotFoundException.java` and friends

- **Visibility**: package-private
- **Rule**: thrown by the impl, translated by the local `@RestControllerAdvice` (next),
  never leaked outside the package

### `<X>ExceptionHandler.java` — local advice

- **Visibility**: package-private
- **Annotations**: `@RestControllerAdvice(assignableTypes = <X>Controller.class)` so
  the advice scopes to this component only
- **Purpose**: translate component-local exceptions to `ProblemDetail`

```java
package com.devoxx.devoxxdemo1.payment;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = PaymentController.class)
class PaymentExceptionHandler {

    @ExceptionHandler(PaymentNotFoundException.class)
    ProblemDetail handleNotFound(PaymentNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }
}
```

## Visibility matrix

| File | Public? | Reason |
|---|---|---|
| `<X>Component` (facade interface) | Yes | The one allowed cross-package handle |
| `<X>View` (cross-component DTO) | Yes, if needed | Return type of facade methods |
| Everything else | No | Enforced by compiler, verified by ArchUnit |
