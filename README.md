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

## Expected Outcome

- Single active leader at a time
- Consistent transaction ordering
- Automatic recovery after leader failure


