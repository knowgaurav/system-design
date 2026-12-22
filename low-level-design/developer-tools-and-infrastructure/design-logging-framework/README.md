# Design Logging Framework

> **Track** Low-Level Design · **Stack** Java 25 · **Key Concepts** `Log levels`, `Appenders`, `Formatting`, `Asynchronous delivery`

`LogManager` keeps named `Logger` instances. A logger checks severity and creates a `LogMessage`. `AsyncLogProcessor` dispatches work to the chosen `LogAppender` objects. `LogFormatter` controls the output representation.

← [Back to Low-Level Design](../../README.md) · [AlgoMaster · 3.3 Full Class Diagram](https://algomaster.io/learn/low-level-design/design-logging-framework#3-3-full-class-diagram)

[Revision](#interview-revision) · [Diagram](#design-overview) · [Files](#project-layout) · [Run](#quickstart) · [Concurrency](#concurrency-and-thread-safety) · [Extensions](#extensions)

---

## Interview Revision

**Walkthrough**  A warning goes to the console and a file. Changing the file to structured JSON should leave severity filtering and console formatting alone.

**Trace the demo** · [LoggingFrameworkDemo](./src/main/java/com/systemdesign/lld/logging/LoggingFrameworkDemo.java)

Compare the debug lines from `UserService` and `Main`. Changing the configured level makes the later debug message from `Main` visible.

### Interview Questions & Trade-offs

| Question | What to explain |
|---|---|
| **Why split appender and formatter?** | The appender decides where a record goes. The formatter decides how its fields are represented. The same representation can be used by several destinations. |
| **What must be synchronized for rotation?** | Check size or time, select the active file and write the complete record under the same output lock. Two writers must never rotate the same file independently. |
| **What can go wrong at shutdown?** | If producers can submit after the consumer stops, accepted records can disappear. Stop accepting work, drain accepted records and surface failures before returning. |
| **Why can one log message appear twice?** | A named logger can write locally and propagate to a parent that uses the same destination. Configure additivity and appender placement together. |

---

## Design Overview

The diagram follows the course model. The [project layout](#project-layout) maps it to Java files.

```mermaid
classDiagram
    direction TB
    class LogLevel {
        <<enumeration>>
        DEBUG
        INFO
        WARN
        ERROR
        FATAL
        -int level
        +isGreaterOrEqual(LogLevel other) boolean
    }

    class LogMessage {
        -LocalDateTime timestamp
        -LogLevel level
        -String loggerName
        -String threadName
        -String message
    }

    class LogFormatter {
        <<interface>>
        +format(LogMessage logMessage) String
    }

    class SimpleTextFormatter {
        -DateTimeFormatter DATE_TIME_FORMATTER
        +format(LogMessage logMessage) String
    }

    class LogAppender {
        <<interface>>
        +append(LogMessage logMessage) void
        +close() void
        +setFormatter(LogFormatter formatter) void
    }

    class ConsoleAppender {
        -LogFormatter formatter
        +append(LogMessage logMessage) void
        +close() void
        +setFormatter(LogFormatter formatter) void
    }

    class FileAppender {
        -FileWriter writer
        -LogFormatter formatter
        +append(LogMessage logMessage) void
        +close() void
        +setFormatter(LogFormatter formatter) void
    }

    class AsyncLogProcessor {
        -ExecutorService executor
        +process(LogMessage logMessage, List~LogAppender~ appenders) void
        +stop() void
    }

    class Logger {
        -String name
        -LogLevel level
        -List~LogAppender~ appenders
        +addAppender(LogAppender appender) void
        +setLevel(LogLevel level) void
        +log(LogLevel messageLevel, String message) void
        +debug(String message) void
        +info(String message) void
        +warn(String message) void
        +error(String message) void
        +fatal(String message) void
    }

    class LogManager {
        -LogManager INSTANCE
        -Map~String, Logger~ loggers
        -AsyncLogProcessor processor
        +getInstance() LogManager
        +getLogger(String name) Logger
        +shutdown() void
    }

    LogFormatter <|.. SimpleTextFormatter
    LogAppender <|.. ConsoleAppender
    LogAppender <|.. FileAppender
    LogAppender o--> LogFormatter
    Logger *--> "many" LogAppender
    Logger ..> LogMessage : creates
    Logger ..> LogManager : uses
    LogManager *--> AsyncLogProcessor
    LogManager *--> "many" Logger
    AsyncLogProcessor ..> LogAppender : dispatches to
    AsyncLogProcessor ..> LogMessage
    LogMessage --> LogLevel
```

## Complexity Analysis

| Operation | Time | Extra space | Assumptions |
|---|---|---|---|
| Get a named logger | $O(1)$ | $O(1)$ | Expected lookup in the logger registry. |
| Route a record | $O(A)$ | $O(A)$ | Snapshot A destinations before asynchronous delivery. |
| Format text | $O(B)$ | $O(B)$ | B characters in the output record. |

---

## Project Layout

```text
design-logging-framework/
├── README.md
└── src/
    ├── main/java/com/systemdesign/lld/logging/
    │   ├── entities/
    │   │   └── LogMessage.java        # timestamp, level, loggerName, threadName
    │   ├── enums/
    │   │   └── LogLevel.java          # DEBUG, INFO, WARN, ERROR …
    │   ├── strategies/
    │   │   ├── appender/
    │   │   │   └── LogAppender.java   # LogAppender, ConsoleAppender, FileAppender
    │   │   └── formatter/
    │   │       └── LogFormatter.java  # LogFormatter, SimpleTextFormatter
    │   ├── AsyncLogProcessor.java     # process(), stop()
    │   ├── Logger.java                # addAppender(), log()
    │   ├── LoggingFrameworkDemo.java  # Run the course scenarios
    │   └── LogManager.java            # shutdown()
    └── test/java/com/systemdesign/lld/logging/
        └── LoggerTest.java            # Rendered severity, logger and message
```

<details>
<summary>Browse source files</summary>

| Folder | Source files |
|---|---|
| `entities` | [LogMessage.java](./src/main/java/com/systemdesign/lld/logging/entities/LogMessage.java) |
| `enums` | [LogLevel.java](./src/main/java/com/systemdesign/lld/logging/enums/LogLevel.java) |
| `strategies/appender` | [LogAppender.java](./src/main/java/com/systemdesign/lld/logging/strategies/appender/LogAppender.java) |
| `strategies/formatter` | [LogFormatter.java](./src/main/java/com/systemdesign/lld/logging/strategies/formatter/LogFormatter.java) |
| Main | [AsyncLogProcessor.java](./src/main/java/com/systemdesign/lld/logging/AsyncLogProcessor.java) · [Logger.java](./src/main/java/com/systemdesign/lld/logging/Logger.java) · [LoggingFrameworkDemo.java](./src/main/java/com/systemdesign/lld/logging/LoggingFrameworkDemo.java) · [LogManager.java](./src/main/java/com/systemdesign/lld/logging/LogManager.java) |
| Local test | [LoggerTest.java](./src/test/java/com/systemdesign/lld/logging/LoggerTest.java) |

</details>

---

## Quickstart

[Code Implementation](https://algomaster.io/learn/low-level-design/design-logging-framework#4-code-implementation) · [Run and Test](https://algomaster.io/learn/low-level-design/design-logging-framework#5-run-and-test)

From this folder, run the local check for **rendered severity, logger and message** and then the course demo with JDK 25.

```bash
classes="$(mktemp -d)"
find src -name '*.java' -print > "$classes/sources"
javac -encoding UTF-8 -d "$classes" @"$classes/sources"
java -ea -cp "$classes" com.systemdesign.lld.logging.LoggerTest
java -cp "$classes" com.systemdesign.lld.logging.LoggingFrameworkDemo
```

<details>
<summary>Sample output from one run</summary>

```text
Passed — Rendered severity, logger and message

2026-12-28 13:04:45.713 [main] INFO - com.example.Main: Application starting up.
2026-12-28 13:04:45.714 [main] WARN - com.example.Main: This is a warning message.
2026-12-28 13:04:45.715 [main] INFO - com.example.UserService: User service starting.
2026-12-28 13:04:45.715 [main] DEBUG - com.example.UserService: Detailed debug output for the user service.
2026-12-28 13:04:45.715 [main] DEBUG - com.example.Main: This debug message should now be visible.
Logging framework shut down gracefully.
```

</details>

---

## Concurrency and Thread Safety

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-logging-framework#6-concurrency-and-thread-safety)

`FileAppender.append` serializes writes on that appender. An asynchronous worker also needs to drain accepted messages before shutdown.

<details>
<summary>Concurrency snippets · read in context</summary>

```java
class FileAppender implements LogAppender {
    private FileWriter writer;
    private LogFormatter formatter;

    @Override
    public synchronized void append(LogMessage logMessage) {
        try {
            writer.write(formatter.format(logMessage));
            writer.flush();
        } catch (IOException e) {
            System.out.println("Failed to write logs to file: " + e.getMessage());
        }
    }
}
```

```java
class Logger {

    private final List<LogAppender> appenders = new CopyOnWriteArrayList<>();

    public void addAppender(LogAppender appender) {
        appenders.add(appender);
    }

    private void callAppenders(LogMessage logMessage) {

        if (!appenders.isEmpty()) {
            LogManager.getInstance().getProcessor().process(logMessage, this.appenders);
        }
    }
}
```

```java
public void stop() {

    executor.shutdown();
    try {
        if (!executor.awaitTermination(2, TimeUnit.SECONDS)) {

            executor.shutdownNow();
        }
    } catch (InterruptedException e) {
        executor.shutdownNow();
        Thread.currentThread().interrupt();
    }
}
```

</details>

---

## Extensions

[Open this section on AlgoMaster](https://algomaster.io/learn/low-level-design/design-logging-framework#7-extensions)

These are follow-up snippets from the lesson. They assume the surrounding classes and stay separate from the runnable demo.

<details>
<summary>Log Rotation by Size and Time</summary>

```java
class RollingFileAppender implements LogAppender {
    private final String basePath;
    private final long maxBytes;
    private long currentBytes = 0;
    private FileWriter writer;
    private LogFormatter formatter = new SimpleTextFormatter();

    public synchronized void append(LogMessage logMessage) {
        String line = formatter.format(logMessage);
        if (currentBytes + line.length() > maxBytes) {
            rollOver();
        }
        try {
            writer.write(line);
            writer.flush();
            currentBytes += line.length();
        } catch (IOException e) {
            System.out.println("Write failed: " + e.getMessage());
        }
    }

    private void rollOver() {

        currentBytes = 0;
    }
}
```

</details>

<details>
<summary>Level and Regex Filtering</summary>

```java
interface LogFilter {
    boolean isLoggable(LogMessage message);
}

class RegexFilter implements LogFilter {
    private final Pattern denyPattern;

    public RegexFilter(String regex) {
        this.denyPattern = Pattern.compile(regex);
    }

    @Override
    public boolean isLoggable(LogMessage message) {

        return !denyPattern.matcher(message.getMessage()).find();
    }
}
```

</details>

<details>
<summary>Structured JSON Output</summary>

```java
class JsonFormatter implements LogFormatter {
    @Override
    public String format(LogMessage m) {
        return String.format(
            "{\"timestamp\":\"%s\",\"level\":\"%s\",\"logger\":\"%s\",\"thread\":\"%s\",\"message\":\"%s\"}\n",
            m.getTimestamp(), m.getLevel(), m.getLoggerName(),
            m.getThreadName(), escape(m.getMessage()));
    }

    private String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
```

</details>

<details>
<summary>Logger Hierarchy and Additivity</summary>

```java
class Logger {
    private LogLevel level;
    private final Logger parent;
    private boolean additivity = true;

    public LogLevel getEffectiveLevel() {
        for (Logger logger = this; logger != null; logger = logger.parent) {
            if (logger.level != null) {
                return logger.level;
            }
        }
        return LogLevel.DEBUG;
    }

    private void callAppenders(LogMessage logMessage) {
        if (!appenders.isEmpty()) {
            LogManager.getInstance().getProcessor().process(logMessage, this.appenders);
        }
        if (additivity && parent != null) {
            parent.callAppenders(logMessage);
        }
    }
}

class LogManager {

    private Logger createLogger(String name) {
        if (name.equals("root")) {
            return rootLogger;
        }
        int lastDot = name.lastIndexOf('.');
        String parentName = (lastDot == -1) ? "root" : name.substring(0, lastDot);
        return new Logger(name, getLogger(parentName));
    }
}
```

</details>
