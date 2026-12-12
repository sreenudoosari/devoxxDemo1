# Adding a new component

Worked example: adding a **refund** capability. The procedure is identical for
webhook, reconciliation, or notification components — substitute the name.

## Procedure

1. **Pick the capability name**. Singular noun, kebab-case-to-camelCase in Java
   (`refund`, `webhook`, `reconciliation`). One capability per component — if you
   catch yourself writing *"and"* in the name, it's two components.

2. **Create the package**: `com.devoxx.devoxxdemo1.<capability>`. Flat. No sub-packages.

3. **Define the facade first**. Start from the use case, not the data model. For
   refunds, the capability is *"issue a refund against an existing payment reference"*
   and *"query refund status by refund reference"*:

   ```java
   package com.devoxx.devoxxdemo1.refund;

   import java.math.BigDecimal;

   public interface RefundComponent {
       RefundView issue(String paymentReference, BigDecimal amount);
       RefundView findByReference(String refundReference);
   }
   ```

4. **Define the cross-component DTO** (only if other components will consume it):

   ```java
   package com.devoxx.devoxxdemo1.refund;

   import java.math.BigDecimal;
   import java.time.Instant;

   public record RefundView(
       String refundReference,
       String paymentReference,
       BigDecimal amount,
       String status,
       Instant issuedAt) {}
   ```

5. **Add the entity, repository, impl, controller, response DTO, exceptions, and
   local advice** — all package-private. Follow
   [`component-anatomy.md`](component-anatomy.md) for the exact shape of each file.

6. **If the component needs data from another component, inject its facade** —
   never the repository or entity. For `RefundComponent` validating that the
   payment reference exists:

   ```java
   @Service
   @Transactional
   class RefundComponentImpl implements RefundComponent {

       private final RefundRepository refundRepository;
       private final PaymentComponent paymentComponent;   // cross-component via facade

       RefundComponentImpl(RefundRepository refundRepository, PaymentComponent paymentComponent) {
           this.refundRepository = refundRepository;
           this.paymentComponent = paymentComponent;
       }

       @Override
       public RefundView issue(String paymentReference, BigDecimal amount) {
           PaymentView payment = paymentComponent.findByReference(paymentReference);
           // ... validate amount against payment.amount, persist, return
       }
   }
   ```

7. **Write tests inside the same component package** so test code can see the
   package-private classes directly:

   ```
   src/test/java/com/devoxx/devoxxdemo1/refund/
     RefundControllerTest.java       @WebMvcTest(RefundController.class)
     RefundComponentImplTest.java    unit test with a stub PaymentComponent
     RefundRepositoryIT.java         @DataJpaTest
   ```

8. **Update ArchUnit rules** if this is the first new component — see
   [`archunit-rules.md`](archunit-rules.md).

9. **Verify the review checklist** in the main `SKILL.md`.

## Extending an existing component

When the user asks for *"a new endpoint on payments"* or *"payments needs a method
to X"*:

1. **Add the method to the facade first** (`PaymentComponent`). Name it in domain
   terms.
2. Implement it in `PaymentComponentImpl`.
3. Add the HTTP method to `PaymentController`.
4. If the new behaviour writes data, override transactionality:
   `@Transactional` on the impl method (the class-level default is `readOnly = true`).
5. Add tests at the same two levels (`PaymentControllerTest` and
   `PaymentComponentImplTest`).

Do **not**:
- Add a second facade to the same component — if it feels like one, you're splitting
  a capability that should stay together, or you've actually found two components
  (in which case create a new package)
- Make a repository method `public` to call it from a test — the test lives inside
  the same package, so package-private is enough

## When to split a component

Split when **any** of these are true:
- Two distinct business capabilities share the package only by accident of data
  shape (e.g. "payment query" and "payment ingestion from provider webhooks" — the
  second belongs in `webhook/`)
- The facade interface has more than ~10 methods
- The package has more than ~15 classes
- You find yourself writing conditional logic in the impl based on the caller
  (that's two capabilities with different policies)
