# Distributed Payment Processing System
SE2062 – Distributed Systems  
Group 11 – Y2S2 Computer Science  

## Overview
The Integration Module combines all individual components of the Distributed Payment Processing System into a unified and fully functional distributed architecture. It ensures proper communication between services, correct data flow, and system reliability during failures, while maintaining consistency of payment records across nodes.

## Integrated Architecture
The system integrates the following components:
- Payment Processing Servers
- Load Balancer
- Fault Tolerance Mechanism (Heartbeat & Failover)
- Data Replication & Consistency Layer
- Database Layer
- Client/API Interface

All components communicate using REST APIs within a distributed environment.

## Integration Objectives
- Connect multiple payment servers under a load balancer  
- Enable inter-service communication  
- Integrate heartbeat-based failure detection  
- Implement automatic failover and recovery mechanisms  
- Ensure transaction consistency across servers  
- Validate complete end-to-end payment flow  

## Fault Tolerance Module
**Member 1 – Suwasthikka S (IT24101502)**  
This module ensures the system continues functioning even when one or more payment server nodes fail.  

Objectives:
- Implement redundancy using multiple payment servers  
- Failure detection using heartbeat mechanism  
- Automatic failover handling  
- Server recovery mechanism  

## System Workflow
1. Client sends a payment request  
2. Load balancer routes the request to an active payment server  
3. Payment server processes the transaction  
4. Transaction is stored in the database (replicated across nodes)  
5. Fault tolerance module continuously monitors servers  
6. If a failure is detected, traffic is redirected to a backup server  
7. Recovery mechanisms bring failed nodes back into sync  

## Current Progress
- Core service structure established  
- Fault tolerance integrated with server instances  
- Communication interfaces defined  
- Integration testing in progress  

## Testing Strategy
- Normal transaction processing  
- Server crash simulation  
- Automatic failover verification  
- Data consistency validation  
- Node recovery and synchronization testing  
