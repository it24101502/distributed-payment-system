# distributed-payment-system
Distributed Payment Processing System - Group 11 Assignment

# Time Synchronization Module  
Distributed Payment Processing System  

## Overview
This module implements time synchronization for the distributed payment processing system.  
It ensures that all payment transactions across multiple servers maintain consistent and correctly ordered timestamps.

In a distributed environment, different servers may have slight differences in system clocks (clock skew).  
This module prevents inconsistencies by assigning timestamps centrally and replicating them across all nodes.

## Design Approach

The system follows a **leader-based timestamping approach**:

1. The leader server receives the payment request.
2. The leader assigns a timestamp using its system clock.
3. The same timestamp is replicated to all follower servers.
4. Followers store the payment using the leader’s timestamp (without generating a new one).

This ensures identical timestamps across all replicas.

## Timestamp Format

Timestamps are generated using the ISO 8601 format:

## Implementation Details

- Timestamp generated using system clock.
- Timestamp is attached to each payment object.
- Replicated to follower servers during log replication.
- Payment logs are sorted based on timestamps when displayed.
