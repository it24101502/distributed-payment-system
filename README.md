# Distributed Payment Processing System
SE2062 – Distributed Systems  
Group 11 – Y2S2 Computer Science  

---

## Overview
The Distributed Payment Processing System integrates multiple modules to ensure reliable, consistent, and fault‑tolerant payment processing. The integration branch combines all individual components into a unified distributed architecture, ensuring proper communication between services, correct data flow, and resilience during failures.

---

## Integrated Architecture
The system integrates the following components:
- Payment Processing Servers  
- Load Balancer  
- Fault Tolerance Mechanism (Heartbeat & Failover)  
- Data Replication & Consistency Layer  
- Database Layer  
- Client/API Interface  

All components communicate using REST APIs within a distributed environment.

---

## Integration Objectives
- Connect multiple payment servers under a load balancer  
- Enable inter‑service communication  
- Integrate heartbeat‑based failure detection  
- Implement automatic failover and recovery mechanisms  
- Ensure transaction consistency across servers via replication  
- Validate complete end‑to‑end payment flow  

---

## Fault Tolerance Module
**Member 1 – Suwasthikka S (IT24101502)**  
This module ensures the system continues functioning even when one or more payment server nodes fail.

**Objectives:**
- Implement redundancy using multiple payment servers  
- Failure detection using heartbeat mechanism  
- Automatic failover handling  
- Server recovery mechanism  

---

## Data Replication and Consistency Module
**Member 2 – Kekulawala KVIT (IT24103453)**  
This module ensures payment details (ledger) are replicated across multiple nodes while maintaining consistency and availability.

**Objectives:**
- Replicate transaction logs across multiple servers  
- Prevent duplicate payment execution  
- Maintain consistent transaction history  
- Ensure idempotent request handling  

**Design Approach:**
- Each processed transaction is written to a replicated log  
- Every transaction has a unique request ID  
- Before processing, the server checks if the request ID already exists in completed logs  
- If it exists → Skip processing (duplicate prevention)  
- If not → Process and replicate the transaction  

**Integration Points:**
- Fault Tolerance (for crash recovery)  
- Time Synchronization (for ordered logs)  
- Consensus Module (for leader‑based replication)  

**Expected Outcome:**
- No duplicate payments  
- Consistent transaction logs across nodes  
- Reliable distributed ledger behavior  

---

## System Workflow
1. Client sends a payment request  
2. Load balancer routes the request to an active payment server  
3. Payment server processes the transaction  
4. Transaction is stored in the replicated database layer  
5. Fault tolerance module continuously monitors servers  
6. If a failure is detected, traffic is redirected to a backup server  
7. Recovery mechanisms bring failed nodes back into sync  

---

## Current Progress
- Core service structure established  
- Fault tolerance integrated with server instances  
- Replication strategy implemented  
- Communication interfaces defined  
- Integration testing in progress  

---

## Testing Strategy
- Normal transaction processing  
- Server crash simulation  
- Automatic failover verification  
- Data consistency validation under concurrent load  
- Node recovery and synchronization testing  
