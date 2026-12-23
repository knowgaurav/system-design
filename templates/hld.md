# {{TOPIC_TITLE}}

> **Track:** High-Level Design (`hld`) | **Status:** 📝 Notes

## 1. Overview & Motivation

What problem does this component or system solve at scale?

## 2. Requirements & Scale Estimates

- **Functional requirements:**
  - 
- **Non-functional requirements:** (availability, consistency, latency, durability)
  - 
- **Back-of-the-envelope estimates:**
  - Traffic (QPS / read:write ratio):
  - Storage / bandwidth:

## 3. API & Data Model

- **Core APIs:**
  - 
- **Storage choices & schema sketch:**
  - 

## 4. High-Level Architecture

```mermaid
flowchart LR
    Client --> API["API Gateway / Service"]
    API --> Store[("Primary Store")]
```

## 5. Deep Dives, Bottlenecks & Trade-offs

- **Scaling bottlenecks:**
- **Failure modes & mitigation:**
- **Key trade-offs:**

## 6. Mini-Project / Experiment

*(Remove or fill in when you add a runnable prototype under `src/`.)*

```bash
make run
make test
```

## 7. References

- 
