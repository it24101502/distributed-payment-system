# distributed-payment-system
Distributed Payment Processing System - Group 11 Assignment

# SE2062 Distributed System Module Group Assignment [Y2S2 - Computer Science] 

# Overview

The Integration Module combines all individual components of the Distributed Payment Processing System into a unified and fully functional distributed architecture.

This module ensures proper communication between services, correct data flow, and system reliability during failures.

# Integrated Architecture

The system integrates the following components:

- Payment Processing Servers
- Load Balancer
- Fault Tolerance Mechanism (Heartbeat & Failover)
- Database Layer
- Client/API Interface

All components communicate using REST APIs within a distributed environment.

# Integration Objectives

- Connect multiple payment servers under a load balancer
- Enable inter-service communication
- Integrate heartbeat-based failure detection
- Implement automatic failover
- Ensure transaction consistency across servers
- Validate complete end-to-end payment flow

# System Workflow

1. Client sends a payment request
2. Load balancer routes the request to an active payment server
3. Payment server processes the transaction
4. Transaction is stored in the database
5. Fault tolerance module continuously monitors servers
6. If a failure is detected, traffic is redirected to a backup server

# Current Progress

- Core service structure established
- Fault tolerance integrated with server instances
- Communication interfaces defined
- Integration testing in progress

# Testing Strategy

The following integration tests are being performed:

- Normal transaction processing
- Server crash simulation
- Automatic failover verification
- Data consistency validation
