package com.example.payment;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

@RestController
public class PaymentController {

    private static final Logger logger = Logger.getLogger(PaymentController.class.getName());

    private final LedgerService ledgerService;
    private final LeaderElectionService leaderElectionService;
    private final TimeSync timeSync = new TimeSync();

    // Backup server URLs – in production, discover via ZooKeeper /servers
    private final String[] backups = {
            "http://localhost:8081/replicate",
            "http://localhost:8082/replicate"
    };

    public PaymentController(LedgerService ledgerService,
                             LeaderElectionService leaderElectionService) {
        this.ledgerService = ledgerService;
        this.leaderElectionService = leaderElectionService;
    }

    @PostMapping("/pay")
    public ResponseEntity<Map<String, Object>> processPayment(@RequestBody Payment payment) {
        Map<String, Object> response = new HashMap<>();

        // Deduplication
        if (ledgerService.exists(payment.getTransactionId())) {
            logger.warning("Duplicate transaction rejected: " + payment.getTransactionId());
            response.put("status", "DUPLICATE");
            response.put("message", "Transaction " + payment.getTransactionId() + " already processed");
            return ResponseEntity.status(409).body(response);
        }

        // Assign HLC timestamp if not provided (Member 3 integration)
        if (payment.getTimestamp() == null || payment.getTimestamp().isBlank()) {
            payment.setTimestamp(timeSync.now());
        } else {
            // Sync HLC with incoming timestamp to maintain causality
            timeSync.receiveRemoteTimestamp(payment.getTimestamp());
        }

        // Mark success and record server that processed it
        payment.setStatus("SUCCESS");
        payment.setServerId(leaderElectionService.getServerId());
        ledgerService.addPayment(payment);

        logger.info("Payment processed: " + payment.getTransactionId()
                + " | amount=" + payment.getAmount()
                + " | ts=" + payment.getTimestamp()
                + " | leader=" + leaderElectionService.isLeader());

        // Async replication to backups (Member 2: primary-backup replication)
        replicateToBackups(payment);

        response.put("status", "SUCCESS");
        response.put("transactionId", payment.getTransactionId());
        response.put("timestamp", payment.getTimestamp());
        response.put("processedBy", leaderElectionService.getServerId());
        response.put("isLeader", leaderElectionService.isLeader());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/replicate")
    public ResponseEntity<Map<String, Object>> replicate(@RequestBody Payment payment) {
        Map<String, Object> response = new HashMap<>();

        // Sync HLC with replicated timestamp (Member 3)
        if (payment.getTimestamp() != null) {
            timeSync.receiveRemoteTimestamp(payment.getTimestamp());
        }

        boolean added = ledgerService.addPayment(payment);
        response.put("status", added ? "STORED" : "DUPLICATE_SKIPPED");
        response.put("transactionId", payment.getTransactionId());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/ledger")
    public ResponseEntity<Map<String, Payment>> getLedger() {
        return ResponseEntity.ok(ledgerService.getLedger());
    }

    @GetMapping("/ledger/{transactionId}")
    public ResponseEntity<?> getPayment(@PathVariable String transactionId) {
        Payment payment = ledgerService.getPayment(transactionId);
        if (payment == null) {
            return ResponseEntity.status(404).body(Map.of("error", "Transaction not found"));
        }
        return ResponseEntity.ok(payment);
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("serverId",       leaderElectionService.getServerId());
        status.put("isLeader",       leaderElectionService.isLeader());
        status.put("currentLeader",  leaderElectionService.getCurrentLeaderId());
        status.put("ledgerSize",     ledgerService.size());
        status.put("hlcTimestamp",   timeSync.now());
        return ResponseEntity.ok(status);
    }

    private void replicateToBackups(Payment payment) {
        RestTemplate restTemplate = new RestTemplate();
        for (String backupUrl : backups) {
            new Thread(() -> {
                try {
                    restTemplate.postForObject(backupUrl, payment, String.class);
                    logger.info("Replicated " + payment.getTransactionId() + " to " + backupUrl);
                } catch (Exception e) {
                    logger.warning("Backup unreachable at " + backupUrl
                            + " for " + payment.getTransactionId()
                            + " (will retry later or rely on eventual consistency)");
                }
            }, "replication-" + backupUrl).start();
        }
    }
}
