# Consensus & Leader Election Module
SE2062 – Distributed Systems 
Distributed Payment Processing System – Group 11 Assignment
IT24103193 - Mannapperuma M.D.S.S.

## Overview

This module ensures that distributed nodes agree on a single leader responsible for coordinating important system decisions.

Consensus is necessary in distributed systems to avoid conflicts, inconsistent logs, and split-brain scenarios.

## Objectives

- Elect a single leader among multiple nodes
- Ensure agreement on transaction ordering
- Handle node crashes and re-election
- Maintain system consistency during failures

## Design Approach

The system uses a ZooKeeper-based leader election mechanism:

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
=======
1. Each server registers under `/servers`
2. The server with the smallest sequential node becomes the leader
3. Leader coordinates:
   - Timestamp assignment
   - Log replication
   - Transaction ordering
4. If leader crashes:
   - ZooKeeper removes its EPHEMERAL node
   - Remaining nodes automatically trigger re-election

## Leader Responsibilities
>>>>>>> ConsensusAlgorithms

- Assign global timestamps
- Coordinate replication
- Approve transaction commits
- Maintain distributed agreement

## Failure Handling

- EPHEMERAL znodes automatically removed on crash
- New leader elected automatically
- No manual intervention required

## Integration Points

This module integrates with:

- Time Synchronization (leader assigns timestamps)
- Replication module (leader coordinates log updates)
- Fault Tolerance (automatic recovery after leader crash)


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

## System Workflow
1. Client sends a payment request  
2. Load balancer routes the request to an active payment server  
3. Payment server processes the transaction  
4. Transaction is stored in the replicated database layer  
5. Fault tolerance module continuously monitors servers  
6. If a failure is detected, traffic is redirected to a backup server  
7. Recovery mechanisms bring failed nodes back into sync  
=======
- Single active leader at a time
- Consistent transaction ordering
- Automatic recovery after leader failure
>>>>>>> ConsensusAlgorithms


