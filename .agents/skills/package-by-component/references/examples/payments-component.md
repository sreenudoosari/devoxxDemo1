# Worked example: the payment component

Every file of the current package-by-layer code mapped to its package-by-component
form. This is the exact target state after the migration in
[`../migrating-existing-code.md`](../migrating-existing-code.md).

## File-by-file mapping

| Current file | Target file | Visibility change |
|---|---|---|
| `entity/Payment.java` | `payment/Payment.java` | `public` → package-private |
| `entity/PaymentStatus.java` | `payment/PaymentStatus.java` | `public` → package-private |
| `repository/PaymentRepository.java` | `payment/PaymentRepository.java` | `public` → package-private |
| `service/PaymentService.java` | `payment/PaymentComponentImpl.java` | `public` → package-private; renamed; now `implements PaymentComponent` |
| `service/PaymentNotFoundException.java` | `payment/PaymentNotFoundException.java` | `public` → package-private |
| `web/PaymentController.java` | `payment/PaymentController.java` | `public` → package-private; depends on `PaymentComponent` facade instead of `PaymentService` |
| `web/GlobalExceptionHandler.java` | `payment/PaymentExceptionHandler.java` | moved to component; scoped with `assignableTypes = PaymentController.class` |
| `web/dto/PaymentStatusResponse.java` | `payment/PaymentStatusResponse.java` | `public` → package-private; `from(Payment)` → `from(PaymentView)` |
| *(new)* | `payment/PaymentComponent.java` | **new** — public facade |
| *(new)* | `payment/PaymentView.java` | **new** — public cross-component DTO |

## Resulting files

### `PaymentComponent.java` (new, public)

```java
package com.devoxx.devoxxdemo1.payment;

public interface PaymentComponent {
    PaymentView findByReference(String reference);
}
```

### `PaymentView.java` (new, public)

```java
package com.devoxx.devoxxdemo1.payment;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentView(
    String reference,
    BigDecimal amount,
    String currency,
    String status,
    Instant createdAt) {}
```

`status` is exposed as `String` rather than the `PaymentStatus` enum so other
components don't need to import the enum. Promote to a public enum only when a
caller has to switch on it.

### `PaymentComponentImpl.java` (package-private)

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
            payment.getStatus().name(),
            payment.getCreatedAt());
    }
}
```

### `PaymentController.java` (package-private)

```java
package com.devoxx.devoxxdemo1.payment;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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

### `PaymentStatusResponse.java` (package-private)

```java
package com.devoxx.devoxxdemo1.payment;

import java.math.BigDecimal;
import java.time.Instant;

record PaymentStatusResponse(
    String reference,
    BigDecimal amount,
    String currency,
    String status,
    Instant createdAt) {

    static PaymentStatusResponse from(PaymentView view) {
        return new PaymentStatusResponse(
            view.reference(),
            view.amount(),
            view.currency(),
            view.status(),
            view.createdAt());
    }
}
```

### `PaymentRepository.java` (package-private)

```java
package com.devoxx.devoxxdemo1.payment;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByReference(String reference);
}
```

### `Payment.java` (package-private, same body, `class` → package-private)

```java
package com.devoxx.devoxxdemo1.payment;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "payments")
class Payment {
    // identical body to the current entity
}
```

### `PaymentStatus.java` (package-private enum)

```java
package com.devoxx.devoxxdemo1.payment;

enum PaymentStatus {
    PENDING,
    COMPLETED,
    FAILED
}
```

### `PaymentNotFoundException.java` (package-private)

```java
package com.devoxx.devoxxdemo1.payment;

class PaymentNotFoundException extends RuntimeException {
    PaymentNotFoundException(String reference) {
        super("Payment not found: " + reference);
    }
}
```

### `PaymentExceptionHandler.java` (package-private, replaces GlobalExceptionHandler)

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

## What changed, summarised

- Eight files moved into one package (`payment/`).
- Only two types remain `public`: `PaymentComponent` (facade) and `PaymentView` (DTO).
- Six types become package-private: controller, repository, entity, enum, exception,
  HTTP response DTO, service impl.
- One new seam: the controller no longer touches the entity. It calls the facade,
  which returns a `PaymentView`.
- The global exception handler becomes a component-local advice, scoped to the
  payment controller only.
