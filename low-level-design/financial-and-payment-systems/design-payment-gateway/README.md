# Design Payment Gateway

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Processor adapter, idempotency

Charge a payment token and process a full refund using an injected processor. The tests use local fakes.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class PaymentGatewayDemo {
        +main()
    }
    class PaymentGatewayService {
        +pay()
        +refund()
        +observe()
        +dispatch()
    }
    class PaymentProcessors {
        +charge()
        +refund()
    }
    class RetryingCheckout {
        +submit()
    }
    class PaymentRequest {
        +converted()
    }
    class PaymentProcessor
    class PaymentProcessorFactory {
        +register()
        +get()
    }
    class Transaction
    PaymentGatewayDemo ..> PaymentGatewayService
    PaymentGatewayDemo ..> PaymentProcessors
    PaymentGatewayService ..> PaymentProcessor
    PaymentGatewayService ..> Transaction
    PaymentProcessors ..|> PaymentProcessor
    RetryingCheckout ..> PaymentGatewayService
    RetryingCheckout ..> PaymentRequest
    PaymentProcessorFactory ..> PaymentProcessor
```

### Rules and scope

A key binds a token and amount in cents. Replays return the recorded status, including declines and refunds. A changed payload under the same key is rejected.

## Complexity and Trade-offs

Expected O(1) lookups exclude processor latency. Calls serialize in one instance. Recovery after a timeout or restart requires durable records and processor-side idempotency.

## Extensions

Partial refunds, currency conversion, retry backoff, idempotency and merchant events.

The caller supplies the clock, conversion rate and processor. Retries reuse the provider key after a transient failure. In-memory events require a durable outbox for process recovery.

## Concurrency and Thread Safety

A synchronized ledger binds each key to its request. Concurrent refunds check the remaining amount in the same critical section that records the result. Merchant callbacks receive completed transactions via a separate queue.

## Test Coverage

- **Behavior**  [`retrySafety`](./src/test/java/com/systemdesign/lld/paymentgateway/PaymentGatewayTest.java), [`declined`](./src/test/java/com/systemdesign/lld/paymentgateway/PaymentGatewayTest.java), [`retryRefund`](./src/test/java/com/systemdesign/lld/paymentgateway/PaymentGatewayTest.java), [`refundLimits`](./src/test/java/com/systemdesign/lld/paymentgateway/PaymentGatewayTest.java), [`backoff`](./src/test/java/com/systemdesign/lld/paymentgateway/PaymentGatewayTest.java), [`refundAuditTrail`](./src/test/java/com/systemdesign/lld/paymentgateway/PaymentGatewayTest.java)
- **Concurrency**  [`refundRace`](./src/main/java/com/systemdesign/lld/paymentgateway/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`PaymentGatewayDemo.java`](./src/main/java/com/systemdesign/lld/paymentgateway/PaymentGatewayDemo.java)
- [`PaymentGatewayService.java`](./src/main/java/com/systemdesign/lld/paymentgateway/PaymentGatewayService.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/paymentgateway/concurrency/ConcurrencyDemo.java)

**enums**

- [`PaymentEnums.java`](./src/main/java/com/systemdesign/lld/paymentgateway/enums/PaymentEnums.java)

**extensions**

- [`RetryingCheckout.java`](./src/main/java/com/systemdesign/lld/paymentgateway/extensions/RetryingCheckout.java)

**factory**

- [`PaymentProcessorFactory.java`](./src/main/java/com/systemdesign/lld/paymentgateway/factory/PaymentProcessorFactory.java)

**models**

- [`PaymentRequest.java`](./src/main/java/com/systemdesign/lld/paymentgateway/models/PaymentRequest.java)
- [`PaymentResponse.java`](./src/main/java/com/systemdesign/lld/paymentgateway/models/PaymentResponse.java)
- [`Transaction.java`](./src/main/java/com/systemdesign/lld/paymentgateway/models/Transaction.java)

**observers**

- [`PaymentObserver.java`](./src/main/java/com/systemdesign/lld/paymentgateway/observers/PaymentObserver.java)

**strategy**

- [`PaymentProcessor.java`](./src/main/java/com/systemdesign/lld/paymentgateway/strategy/PaymentProcessor.java)
- [`PaymentProcessors.java`](./src/main/java/com/systemdesign/lld/paymentgateway/strategy/PaymentProcessors.java)

**tests**

- [`PaymentGatewayTest.java`](./src/test/java/com/systemdesign/lld/paymentgateway/PaymentGatewayTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.paymentgateway.PaymentGatewayTest
java -cp out com.systemdesign.lld.paymentgateway.PaymentGatewayDemo
java -cp out com.systemdesign.lld.paymentgateway.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] retrySafety
  [PASS] declined
  [PASS] retryRefund
  [PASS] refundLimits
  [PASS] backoff
  [PASS] refundRace
  [PASS] refundAuditTrail
Results: 7 passed, 0 failed
Transaction[key=order, cents=1000, event=PAID]
Transaction[key=order, cents=150, event=PARTIAL]
Transaction[key=order, cents=850, event=REFUNDED]
Verified refundRace
```
