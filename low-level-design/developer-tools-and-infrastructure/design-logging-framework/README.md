# Design Logging Framework

> **Track** Low-Level Design · **Stack** Java 25 · **Key concepts** Appender fan-out, lazy evaluation

Route a timestamped event to each output whose severity threshold accepts it.

← [Back to Low-Level Design](../../README.md)

## Design Overview

```mermaid
classDiagram
    direction TB
    class LoggingFrameworkDemo {
        +main()
    }
    class Logger {
        +add()
        +log()
    }
    class LogAppender
    class AsyncLogProcessor {
        +append()
        +close()
    }
    class LogLevel
    class RotatingFile {
        +append()
    }
    class LogManager {
        +register()
        +write()
    }
    class LogFormatter
    LoggingFrameworkDemo ..> Logger
    LoggingFrameworkDemo ..> LogAppender
    LoggingFrameworkDemo ..> AsyncLogProcessor
    LoggingFrameworkDemo ..> LogLevel
    LoggingFrameworkDemo ..> LogFormatter
    Logger ..> LogAppender
    Logger ..> LogLevel
    AsyncLogProcessor ..|> LogAppender
    RotatingFile ..|> LogAppender
    RotatingFile ..> LogFormatter
    LogManager ..> Logger
    LogManager ..> LogLevel
```

### Rules and scope

A supplier creates the message once after the first matching threshold. All eligible outputs are attempted, with failures reported as suppressed exceptions.

## Complexity and Trade-offs

Delivery scans N outputs synchronously. Copy-on-write registration favors frequent reads. Slow outputs delay the caller and appenders must handle concurrent calls.

## Extensions

Asynchronous output, size and time rotation, regex filters, JSON formatting and hierarchical propagation.

The asynchronous queue is unbounded. Output failures are reported at close. Rotation is checked before each record so individual lines remain intact.

## Concurrency and Thread Safety

A single virtual worker drains accepted records in order. Closing rejects new writes and waits for the worker. Synchronous writes lock the shared output. Hierarchy routing snapshots parents before invoking appenders.

## Test Coverage

- **Behavior**  [`lazyFiltering`](./src/test/java/com/systemdesign/lld/logging/LoggerTest.java), [`failureIsolation`](./src/test/java/com/systemdesign/lld/logging/LoggerTest.java), [`severityThresholds`](./src/test/java/com/systemdesign/lld/logging/LoggerTest.java), [`hierarchy`](./src/test/java/com/systemdesign/lld/logging/LoggerTest.java), [`bothRotationTriggers`](./src/test/java/com/systemdesign/lld/logging/LoggerTest.java)
- **Concurrency**  [`shutdownDrain`](./src/main/java/com/systemdesign/lld/logging/concurrency/ConcurrencyDemo.java)

## Project Layout

**Entry points**

- [`AsyncLogProcessor.java`](./src/main/java/com/systemdesign/lld/logging/AsyncLogProcessor.java)
- [`LogManager.java`](./src/main/java/com/systemdesign/lld/logging/LogManager.java)
- [`Logger.java`](./src/main/java/com/systemdesign/lld/logging/Logger.java)
- [`LoggingFrameworkDemo.java`](./src/main/java/com/systemdesign/lld/logging/LoggingFrameworkDemo.java)

**concurrency**

- [`ConcurrencyDemo.java`](./src/main/java/com/systemdesign/lld/logging/concurrency/ConcurrencyDemo.java)

**entities**

- [`LogMessage.java`](./src/main/java/com/systemdesign/lld/logging/entities/LogMessage.java)

**enums**

- [`LogLevel.java`](./src/main/java/com/systemdesign/lld/logging/enums/LogLevel.java)

**extensions**

- [`RotatingFile.java`](./src/main/java/com/systemdesign/lld/logging/extensions/RotatingFile.java)

**strategies/appender**

- [`LogAppender.java`](./src/main/java/com/systemdesign/lld/logging/strategies/appender/LogAppender.java)

**strategies/formatter**

- [`LogFormatter.java`](./src/main/java/com/systemdesign/lld/logging/strategies/formatter/LogFormatter.java)

**tests**

- [`LoggerTest.java`](./src/test/java/com/systemdesign/lld/logging/LoggerTest.java)

## Quickstart

From the project directory, run these commands with JDK 25.

```bash
javac -Xlint:all -Werror -d out $(find src -name '*.java')
java -cp out com.systemdesign.lld.logging.LoggerTest
java -cp out com.systemdesign.lld.logging.LoggingFrameworkDemo
java -cp out com.systemdesign.lld.logging.concurrency.ConcurrencyDemo
```

### Verified Output

```text
  [PASS] lazyFiltering
  [PASS] failureIsolation
  [PASS] severityThresholds
  [PASS] hierarchy
  [PASS] bothRotationTriggers
  [PASS] shutdownDrain
Results: 6 passed, 0 failed
{"time":"1970-01-01T00:00:00Z","level":"INFO","message":"order \"A\""}
Verified shutdownDrain
```
