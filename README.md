# distributed-payment-system
Distributed Payment Processing System - Group 11 Assignment

# SE2062 Distributed System Module Group Assignment [Y2S2 - Computer Science] 

# Project Overview
This project implements a Fault-Tolerant Distributed Payment Processing System designed for an e-commerce platform.

The system supports multiple concurrent payment transactions while ensuring:
  - Fault tolerance
  - Data replication and consistency
  - Time synchronization
  - Consensus and agreement among distributed nodes
  - High availability even during node failures
  
The system is implemented as a prototype using Java.

## System Architecture
The distributed system consists of multiple payment server nodes.

Each node includes the following core modules:
  - Fault Tolerance Module
  - Replication & Consistency Module
  - Time Synchronization Module
  - Consensus & Leader Election Module

All nodes collaborate to:
  - Process payment requests
  - Replicate transaction logs
  - Maintain consistency
  - Handle failures
  - Elect a leader when necessary

## Team Members
- Member 1: Fault Tolerance - Suwasthikka S (IT24101502)
- Member 2: Data Replication & Consistency - Kekulawala KVIT (IT24103453)
- Member 3: Time Synchronization - Peiris M P V P (IT24100245)
- Member 4: Consensus & Agreement - Mannapperuma M D S S (IT24103193)

## Technology Stack
- Java
- Eclipse IDE
- GitHub

## Key Features
🔹 Fault Tolerance
- Failure detection mechanism
- Automatic failover handling
- Node recovery support

🔹 Data Replication & Consistency
- Distributed ledger replication
- Deduplication mechanism
- Consistency model implementation

🔹 Time Synchronization
- Timestamp management across nodes
- Handling of clock skew
- Log reordering for out-of-sequence events

🔹 Consensus & Agreement
- Leader election mechanism
- Distributed agreement protocol
- Handling of network partitions and crashes

## How to Run
1. Clone the repository:
          git clone <repository-link>
2. Open the project in Eclipse IDE.
3. Run the main server class.
4. Start multiple server instances to simulate distributed nodes.
5. Send payment requests through the client module.

## Evaluation Criteria Alignment
This implementation addresses:
  - Fault Tolerance – 20%
  - Data Replication – 20%
  - Time Synchronization – 20%
  - Consensus & Agreement – 20%
  - Overall Integration – 20%
