# Design Payment Gateway

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Processor Factory`, `Template Method`, `Observer`, `Idempotency`

`PaymentGatewayService` selects a `PaymentProcessor` through `PaymentProcessorFactory`. `AbstractPaymentProcessor` owns retry behavior and delegates provider work to `doProcess`. Status changes drive customer and merchant callbacks.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-payment-gateway#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  A charge succeeds but its response times out. Retrying with the same payment key must recover the original transaction or its pending status before attempting another debit.

**Trace the demo** · [PaymentGatewayDemo](./src/main/java/com/systemdesign/lld/paymentgateway/PaymentGatewayDemo.java)

The card and PayPal scenarios use different processing steps. Within either transaction, compare the ID in the merchant notification with the one in the customer email.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why centralize retry handling?** | The shared processor can cap retries and apply backoff consistently. A concrete processor knows which provider errors are transient and which are final declines. |
| **How do you stop duplicate charges?** | Claim the idempotency key before dispatch. Bind it to the original request and reject reuse for a different amount. Replays should return the recorded result. |
| **How do partial refunds interact?** | Track the amount already returned against the original payment. Validate and reserve the remaining refundable amount atomically across concurrent requests. |
| **How should a merchant callback be retried?** | Identify the transaction and the status event. Retry delivery of that event independently from processing the customer’s payment. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class PaymentMethod {
        <<enumeration>>
        CREDIT_CARD
        PAYPAL
        UPI
    }

    class PaymentStatus {
        <<enumeration>>
        INITIATED
        SUCCESSFUL
        FAILED
    }

    class PaymentRequest {
        -String idempotencyKey
        -String payerId
        -double amount
        -String currency
        -PaymentMethod paymentMethod
        -Map~String, String~ paymentDetails
    }

    class PaymentResponse {
        -PaymentStatus status
        -String message
    }

    class Transaction {
        -String id
        -PaymentRequest request
        -PaymentStatus status
        -LocalDateTime timestamp
    }

    class PaymentProcessor {
        <<interface>>
        +processPayment(PaymentRequest) PaymentResponse
    }

    class AbstractPaymentProcessor {
        <<abstract>>
        -int MAX_RETRIES
        +processPayment(PaymentRequest) PaymentResponse
        #doProcess(PaymentRequest) PaymentResponse
    }

    class CreditCardProcessor {
        #doProcess(PaymentRequest) PaymentResponse
    }

    class PayPalProcessor {
        #doProcess(PaymentRequest) PaymentResponse
    }

    class UPIProcessor {
        #doProcess(PaymentRequest) PaymentResponse
    }

    class PaymentProcessorFactory {
        +getProcessor(PaymentMethod) PaymentProcessor
    }

    class PaymentObserver {
        <<interface>>
        +onTransactionUpdate(Transaction) void
    }

    class CustomerNotifier {
        +onTransactionUpdate(Transaction) void
    }

    class MerchantNotifier {
        +onTransactionUpdate(Transaction) void
    }

    class PaymentGatewayService {
        -List~PaymentObserver~ observers
        +addObserver(PaymentObserver) void
        +removeObserver(PaymentObserver) void
        -notifyObservers(Transaction) void
        -updateStatus(Transaction, PaymentStatus) void
        +processPayment(PaymentRequest) Transaction
    }

    PaymentRequest --> PaymentMethod
    PaymentResponse --> PaymentStatus
    Transaction *-- PaymentRequest
    Transaction --> PaymentStatus
    PaymentProcessor <|.. AbstractPaymentProcessor
    AbstractPaymentProcessor <|-- CreditCardProcessor
    AbstractPaymentProcessor <|-- PayPalProcessor
    AbstractPaymentProcessor <|-- UPIProcessor
    PaymentObserver <|.. CustomerNotifier
    PaymentObserver <|.. MerchantNotifier
    PaymentProcessorFactory ..> PaymentProcessor : creates
    PaymentGatewayService o--> PaymentObserver
    PaymentGatewayService ..> PaymentProcessorFactory : uses
    PaymentGatewayService ..> Transaction : manages
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Choose a processor | $O(1)$ | $O(1)$ | Fixed set of payment methods. |
| Attempt a payment | $O(A)$ | $O(1)$ | At most A attempts, excluding provider latency. |
| Publish a status | $O(L)$ | $O(1)$ | Iterate over L listeners, excluding callback work. |

---

## Project Layout

```text
design-payment-gateway/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/paymentgateway/
    │   ├── enums/
    │   │   └── PaymentEnums.java             # PaymentMethod, PaymentStatus
    │   ├── factory/
    │   │   └── PaymentProcessorFactory.java  # getProcessor()
    │   ├── models/
    │   │   ├── PaymentRequest.java           # idempotencyKey, payerId, amount, currency
    │   │   ├── PaymentResponse.java          # status, message
    │   │   └── Transaction.java              # id, request, status, timestamp
    │   ├── observers/
    │   │   └── PaymentObserver.java          # PaymentObserver, CustomerNotifier, MerchantNotifier
    │   ├── strategy/
    │   │   ├── PaymentProcessor.java         # PaymentProcessor, AbstractPaymentProcessor
    │   │   └── PaymentProcessors.java        # CreditCardProcessor, PayPalProcessor, UPIProcessor
    │   ├── PaymentGatewayDemo.java           # Run the course scenarios
    │   └── PaymentGatewayService.java        # addObserver(), removeObserver()
    └── test/java/com/systemdesign/lld/paymentgateway/
        └── PaymentGatewayTest.java           # Reject a zero payment amount
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `enums` | [PaymentEnums.java](./src/main/java/com/systemdesign/lld/paymentgateway/enums/PaymentEnums.java) |
| `factory` | [PaymentProcessorFactory.java](./src/main/java/com/systemdesign/lld/paymentgateway/factory/PaymentProcessorFactory.java) |
| `models` | [PaymentRequest.java](./src/main/java/com/systemdesign/lld/paymentgateway/models/PaymentRequest.java) · [PaymentResponse.java](./src/main/java/com/systemdesign/lld/paymentgateway/models/PaymentResponse.java) · [Transaction.java](./src/main/java/com/systemdesign/lld/paymentgateway/models/Transaction.java) |
| `observers` | [PaymentObserver.java](./src/main/java/com/systemdesign/lld/paymentgateway/observers/PaymentObserver.java) |
| `strategy` | [PaymentProcessor.java](./src/main/java/com/systemdesign/lld/paymentgateway/strategy/PaymentProcessor.java) · [PaymentProcessors.java](./src/main/java/com/systemdesign/lld/paymentgateway/strategy/PaymentProcessors.java) |
| Main | [PaymentGatewayDemo.java](./src/main/java/com/systemdesign/lld/paymentgateway/PaymentGatewayDemo.java) · [PaymentGatewayService.java](./src/main/java/com/systemdesign/lld/paymentgateway/PaymentGatewayService.java) |
| Local test | [PaymentGatewayTest.java](./src/test/java/com/systemdesign/lld/paymentgateway/PaymentGatewayTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-payment-gateway#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-payment-gateway#5-run-and-test)

From this folder, run the local check for **reject a zero payment amount** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.paymentgateway.PaymentGatewayTest
java -cp "$classes" com.systemdesign.lld.paymentgateway.PaymentGatewayDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Reject a zero payment amount

----------- SCENARIO 1: Successful Credit Card Payment -----------
Processing credit card payment of amount 150.75 INR
--- MERCHANT NOTIFICATION ---
Transaction 30e87ecb-d9bc-4535-901c-1ce3c4336d22 status updated to: SUCCESSFUL
-----------------------------
--- CUSTOMER EMAIL ---
Your payment of 150.75 was successful. Transaction ID: 30e87ecb-d9bc-4535-901c-1ce3c4336d22
----------------------

----------- SCENARIO 2: Successful PayPal Payment -----------
Redirecting to PayPal for payer U-456
--- MERCHANT NOTIFICATION ---
Transaction adef1694-1231-452f-8040-b53a90b225c8 status updated to: SUCCESSFUL
-----------------------------
--- CUSTOMER EMAIL ---
Your payment of 88.5 was successful. Transaction ID: adef1694-1231-452f-8040-b53a90b225c8
----------------------
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-payment-gateway#6-concurrency-and-thread-safety)

Two attempts with the same request key can both reach the processor if lookup and registration are separate. Claim the key before initiating the external charge.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
private final ConcurrentHashMap<String, Transaction> processed = new ConcurrentHashMap<>();

public Transaction processPayment(PaymentRequest request) {
    String key = request.getIdempotencyKey();
    Transaction placeholder = new Transaction(request);
    Transaction existing = processed.putIfAbsent(key, placeholder);
    if (existing != null) {
        return existing;
    }

    PaymentProcessor processor = PaymentProcessorFactory.getProcessor(request.getPaymentMethod());
    placeholder.setStatus(processor.processPayment(request).getStatus());
    notifyObservers(placeholder);
    return placeholder;
}
```

```java
public class Transaction {
    private PaymentStatus status;

    public synchronized boolean transitionTo(PaymentStatus next, PaymentStatus expected) {
        if (status != expected) {
            return false;
        }
        status = next;
        return true;
    }
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-payment-gateway#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Refunds and Partial Refunds</summary>

```java
public Transaction refund(String transactionId, double amount) {
    Transaction txn = processed.get(transactionId);
    if (txn == null || txn.getStatus() != PaymentStatus.SUCCESSFUL) {
        throw new IllegalStateException("Transaction not refundable: " + transactionId);
    }
    double alreadyRefunded = txn.getRefundedAmount();
    if (alreadyRefunded + amount > txn.getRequest().getAmount()) {
        throw new IllegalArgumentException("Refund exceeds original amount");
    }
    txn.addRefund(amount);
    notifyObservers(txn);
    return txn;
}
```

</details>

<details>
<summary>Idempotency Keys with Retry and Backoff</summary>

```java
@Override
public PaymentResponse processPayment(PaymentRequest request) {
    int attempts = 0;
    long backoffMs = 100;
    PaymentResponse response;
    do {
        response = doProcess(request);
        if (response.getStatus() != PaymentStatus.FAILED) break;
        sleep(backoffMs);
        backoffMs *= 2;
    } while (++attempts < MAX_RETRIES);
    return response;
}
```

</details>

<details>
<summary>Webhooks and Merchant Callbacks</summary>

```java
public class WebhookNotifier implements PaymentObserver {
    private final String merchantUrl;
    private final HttpClient http = HttpClient.newHttpClient();

    public WebhookNotifier(String merchantUrl) { this.merchantUrl = merchantUrl; }

    @Override
    public void onTransactionUpdate(Transaction transaction) {
        String body = "{\"id\":\"" + transaction.getId()
                    + "\",\"status\":\"" + transaction.getStatus() + "\"}";
        HttpRequest req = HttpRequest.newBuilder(URI.create(merchantUrl))
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        http.sendAsync(req, HttpResponse.BodyHandlers.discarding());
    }
}
```

</details>

<details>
<summary>Multi-Currency Conversion</summary>

```java
public class CurrencyConverter {
    private final Map<String, Double> ratesToUsd;

    public CurrencyConverter(Map<String, Double> ratesToUsd) {
        this.ratesToUsd = ratesToUsd;
    }

    public double convert(double amount, String from, String to) {
        double inUsd = amount * ratesToUsd.getOrDefault(from, 1.0);
        return inUsd / ratesToUsd.getOrDefault(to, 1.0);
    }
}
```

</details>
