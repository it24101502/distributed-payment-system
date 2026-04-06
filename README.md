# Distributed Payment Processing System
Course: SE2062 – Distributed Systems (Year 2, Semester 2)
Group: 11 – Computer Science

---

## Overview
The Distributed Payment Processing System integrates multiple modules to ensure reliable, consistent, and fault‑tolerant payment processing. It combines individual components into a unified distributed architecture, enabling seamless communication between services, resilience during failures, and correctness in transaction handling.

---

## Integrated Architecture
The system integrates the following components:
- Payment Processing Servers (Spring Boot instances)
- Load Balancer (routes client requests)
- Fault Tolerance Mechanism (Heartbeat & Failover)  
- Data Replication & Consistency Layer (distributed ledger)
- Time Synchronization Module (global ordering of transactions)
- Consensus & Leader Election (ZooKeeper LeaderLatch)
- Client/API Interface  (REST endpoints for payments and ledger queries)

All components communicate using REST APIs within a distributed environment, coordinated via Apache ZooKeeper

---

## Integration Objectives
- Connect multiple payment servers under a load balancer  
- Enable inter‑service communication  
- Integrate heartbeat‑based failure detection  
- Implement automatic failover and recovery mechanisms  
- Ensure transaction consistency across servers via replication 
- Maintain globally ordered transaction logs with synchronized timestamps 
- Validate complete end‑to‑end payment flow  

---

## Team Members

| Member | Name | Reg No | Email | Component |
|--------|------|--------|-------|-----------|
| 1 | Suwasthikka S | IT24101502 | IT24101502@my.sliit.lk | Fault Tolerance |
| 2 | Kekulawala KVIT | IT24103453 | IT24103453@my.sliit.lk | Data Replication & Consistency |
| 3 | Peiris M P V P | IT24100245 | IT24100245@my.sliit.lk | Time Synchronization |
| 4 | Mannapperuma M D S S | IT24103193 | IT24103193@my.sliit.lk | Consensus & Agreement |

---

## Architecture

```
Clients (PaymentClient)
       │  ZooKeeper /requests queue
       ▼
ZooKeeper (localhost:2181)
  /servers      – EPHEMERAL registrations (failure detection)
  /requests     – PERSISTENT payment queue
  /processing   – EPHEMERAL locks (mutual exclusion / crash recovery)
  /completed    – PERSISTENT completed records
  /heartbeat    – EPHEMERAL heartbeats
  /leader       – Curator LeaderLatch (consensus)
       │
  ┌────┴─────────────────────┐
  │  PaymentServer nodes     │  ← claim requests, hold locks
  │  (Spring Boot instances) │
  └────┬─────────────────────┘
       │  REST /pay
       ▼
  PaymentController (Spring Boot)
  LedgerService (ConcurrentHashMap, deduplication)
       │  REST /replicate
  ┌────┴───────────────┐
  │  Backup nodes      │  ← 8081, 8082
  └────────────────────┘
```

---

## Fault Tolerance Module
**Member 1 – Suwasthikka S (IT24101502)**  
This module ensures the system continues functioning even when one or more payment server nodes fail, maintaining service availability and reliability.

**Objectives:**
-Provide redundancy using multiple payment servers
-Detect failures using a heartbeat mechanism
-Automatically reroute traffic during failover
-Enable seamless server recovery and reintegration 

**Design Approach:**
-Each server periodically sends heartbeat signals to the monitoring service
-If a heartbeat is missed beyond a threshold, the server is marked as failed
-Load balancer redirects incoming requests to healthy servers automatically
-Recovery mechanism brings failed nodes back online and synchronizes them with the latest transaction logs

**Integration Points:**
-Data Replication (ensures recovered servers receive consistent logs)
-Time Synchronization (keeps recovered nodes aligned with global transaction order)
-Client/API Interface (transparent failover without disrupting client requests)

**Expected Outcome:**
-Continuous service availability despite node failures
-Automatic detection and failover with minimal downtime
-Recovered nodes reintegrated smoothly into the cluster
-Improved resilience of the distributed payment system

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

## Time Synchronization Module
**Member 3 – Peiris M P V P (IT24100245)**  
This module ensures all payment transactions across distributed servers maintain consistent and correctly ordered timestamps.

**Objectives:**
-Prevent inconsistencies caused by clock skew across servers
-Assign identical timestamps to replicated transactions
-Maintain globally ordered transaction logs

**Design Approach:**
-Leader-based timestamping mechanism
-Leader assigns a timestamp when receiving a payment request
-Timestamp replicated to all follower servers along with the transaction log
-Followers store the transaction using the leader’s timestamp (no local generation)

**Integration Points:**
-Data Replication (timestamps included in replicated logs)
-Fault Tolerance (leader failover requires timestamp continuity)
-Consensus Module (ensures timestamp agreement during leader election)

**Expected Outcome:**
-Uniform timestamps across all nodes
-Correct ordering of transactions in distributed logs
-Improved consistency and reliability of payment history

---

## Consensus & Agreement Module
**Member 4 – Mannapperuma M D S S(IT24103193)**
This module ensures that all distributed payment servers agree on a single leader and maintain consistency in decision‑making, even during failures or network partitions.

**Objectives:**
- Elect a leader among distributed servers using ZooKeeper
- Ensure agreement on transaction ordering and replication responsibilities
- Maintain cluster stability during server crashes or failovers
- Provide a reliable coordination mechanism for timestamping and replication

**Design Approach:**
- ZooKeeper Curator LeaderLatch is used for leader election
- Each server registers with ZooKeeper using sequential ephemeral nodes
- The node with the lowest sequence number becomes the leader
- Leader coordinates replication and timestamp assignment
- If the leader fails, ZooKeeper automatically triggers a new election among remaining nodes

**Integration Points:**
- Fault Tolerance: Leader election ensures smooth failover when a node crashes
- Data Replication: Leader manages primary‑backup replication consistency
- Time Synchronization: Leader provides globally ordered timestamps for transactions
- Client/API Interface: Clients transparently interact with the current leader without disruption

**Expected Outcome:**
- Stable leader‑based coordination across the cluster
- Automatic leader re‑election during failures
- Consistent replication and timestamping across nodes
- Improved reliability and resilience of the distributed payment system

---

## Prerequisites

- Java 17+
- Maven 3.8+
- Apache ZooKeeper 3.9 running on `localhost:2181`

### Start ZooKeeper (macOS/Linux)

```bash
# Download from https://zookeeper.apache.org/releases.html
# Or via Homebrew:
brew install zookeeper
zkServer start

# Or Docker:
docker run -d -p 2181:2181 --name zookeeper zookeeper:3.9
```

---

## Running the System

### 1. Build

```bash
cd payment-system
mvn clean package -DskipTests
```

### 2. Start Primary Server (Port 8080 – Leader candidate)

```bash
java -jar target/payment-system-1.0.0.jar \
  --server.port=8080 \
  --server.id=server_A
```

### 3. Start Backup Servers (Ports 8081, 8082)

```bash
# Terminal 2
java -jar target/payment-system-1.0.0.jar \
  --server.port=8081 \
  --server.id=server_B

# Terminal 3
java -jar target/payment-system-1.0.0.jar \
  --server.port=8082 \
  --server.id=server_C
```

### 4. Run the Payment Client (ZooKeeper queue mode)

```bash
mvn exec:java -Dexec.mainClass="com.example.payment.PaymentClient"
```

---

## REST API Reference

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/pay` | Submit a payment (primary or any node) |
| POST | `/replicate` | Accept a replicated payment (backup nodes) |
| GET | `/ledger` | Return full payment ledger |
| GET | `/ledger/{id}` | Return single payment by ID |
| GET | `/status` | Server status, leader info, ledger size |

### Example: Submit a payment

```bash
curl -X POST http://localhost:8080/pay \
  -H "Content-Type: application/json" \
  -d '{
    "transactionId": "txn_001",
    "amount": 250.00
  }'
```

### Example: View ledger

```bash
curl http://localhost:8080/ledger
```

### Example: Check server status

```bash
curl http://localhost:8080/status
curl http://localhost:8081/status
curl http://localhost:8082/status
```

---

## Testing Strategy
- Normal transaction processing  
- Server crash simulation  
- Automatic failover verification  
- Data consistency validation under concurrent load  
- Node recovery and synchronization testing  

---

## ZooKeeper Node Inspection

```bash
# Connect to ZooKeeper CLI
zkCli.sh -server localhost:2181

# Inspect active servers
ls /servers
# Inspect payment queue
ls /requests
# Inspect completed payments
ls /completed
# Check a specific completed record
get /completed/req_abc123
```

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

## Branching & Integration Strategy
- Development was carried out in separate feature branches:
  - fault-tolerance
  - data-replication
  - time-synchronization
  - consensus
- These branches were merged into the integration branch, which served as the consolidated working branch for testing and validation.
- Finally, the integration branch was merged into main, ensuring the main branch contains the complete, fully integrated system.
- Commit history has been maintained across all branches to demonstrate individual contributions and integration progress.

---

## Current Progress
- Core service structure established  
- Fault tolerance integrated with server instances  
- Replication strategy implemented  
- Communication interfaces defined  
- Integration testing in progress  

---

## Expected Outcomes
- Continuous service availability despite failures
- Automatic detection and failover
- No duplicate payments
- Uniform timestamps across nodes
- Reliable distributed ledger behavior
>>>>>>> integration
