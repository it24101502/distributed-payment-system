package com.example.payment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.ResourceAccessException;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * ConsensusReplicationService
 * ────────────────────────────
 * Handles the REPLICATION part of the consensus algorithm.
 *
 * ══════════════════════════════════════════════════════════════════
 * WHY IS THIS NEEDED?
 * ══════════════════════════════════════════════════════════════════
 * LeaderElectionService answers "who is the leader?"
 * This service answers "how does the leader make sure all
 * followers have the payment before confirming it?"
 *
 * Without this, if the leader commits a payment and then crashes
 * before telling anyone, the payment is LOST.
 *
 * ══════════════════════════════════════════════════════════════════
 * TWO APPROACHES IMPLEMENTED HERE:
 * ══════════════════════════════════════════════════════════════════
 *
 * 1. QUORUM WRITE (used for /pay):
 *    - Leader sends payment to ALL followers in parallel
 *    - Waits until MAJORITY (quorum) acknowledge
 *    - Only THEN confirms payment to client
 *    - If quorum not reached within timeout → reject payment
 *
 *    Example (3 nodes):
 *      Quorum = floor(3/2) + 1 = 2
 *      Leader + 1 follower ack = quorum met → COMMIT
 *      Leader + 0 followers ack = quorum not met → REJECT
 *
 *    This is the same idea as Raft's "majority commit" rule.
 *
 * 2. BEST-EFFORT REPLICATE (used for /replicate):
 *    - Used when a follower receives a replication request from leader
 *    - Simply stores it locally, no further replication
 *
 * ══════════════════════════════════════════════════════════════════
 * PARALLEL REPLICATION WITH TIMEOUT:
 * ══════════════════════════════════════════════════════════════════
 * We use a thread pool (ExecutorService) to send to all followers
 * simultaneously. If a follower takes >2 seconds, it's treated as
 * failed for this round. This prevents one slow node from blocking
 * all payments.
 */
@Service
public class ConsensusReplicationService {

    private static final Logger log = LoggerFactory.getLogger(ConsensusReplicationService.class);

    // Replication timeout per follower (ms)
    private static final int REPLICATION_TIMEOUT_MS = 2000;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ExecutorService executor   = Executors.newCachedThreadPool();

    @Value("${cluster.nodes}")
    private String clusterNodesConfig;   // "localhost:5000,localhost:5001,localhost:5002"

    @Value("${server.port}")
    private int myPort;

    /**
     * Attempts to replicate a payment to a quorum of followers.
     *
     * @param payment  The payment to replicate
     * @return ReplicationResult with success flag and details
     */
    public ReplicationResult replicateToQuorum(Payment payment) {
        List<String> followers = getFollowerUrls();

        if (followers.isEmpty()) {
            // Single-node cluster — no followers, quorum = 1 (just the leader)
            log.warn("No followers found. Single-node mode — payment committed locally only.");
            return new ReplicationResult(true, 1, 1, "Single-node cluster");
        }

        // Total cluster size = followers + 1 (this leader)
        int clusterSize   = followers.size() + 1;
        int quorumNeeded  = (clusterSize / 2) + 1;  // majority
        // Leader already has the entry, so we need (quorumNeeded - 1) follower acks
        int acksNeeded    = quorumNeeded - 1;

        log.info("Replicating {} to {} followers. Need {} acks for quorum ({}/{})",
                payment.getTransactionId(), followers.size(), acksNeeded, quorumNeeded, clusterSize);

        AtomicInteger successCount = new AtomicInteger(0);
        List<Future<Boolean>> futures = new ArrayList<>();

        // Fire off replication to each follower in parallel
        for (String followerUrl : followers) {
            futures.add(executor.submit(() -> {
                try {
                    String url = followerUrl + "/replicate";
                    restTemplate.postForObject(url, payment, String.class);
                    log.info("✔ Replicated {} to {}", payment.getTransactionId(), followerUrl);
                    successCount.incrementAndGet();
                    return true;
                } catch (ResourceAccessException e) {
                    log.warn("✘ Follower unreachable: {} ({})", followerUrl, e.getMessage());
                    return false;
                } catch (Exception e) {
                    log.error("✘ Replication error to {}: {}", followerUrl, e.getMessage());
                    return false;
                }
            }));
        }

        // Wait for all futures (with timeout)
        for (Future<Boolean> future : futures) {
            try {
                future.get(REPLICATION_TIMEOUT_MS, TimeUnit.MILLISECONDS);
            } catch (TimeoutException e) {
                log.warn("Follower replication timed out after {}ms", REPLICATION_TIMEOUT_MS);
                future.cancel(true);
            } catch (Exception e) {
                log.error("Replication future error: {}", e.getMessage());
            }
        }

        int totalAcks = successCount.get() + 1; // +1 for leader itself
        boolean quorumMet = totalAcks >= quorumNeeded;

        String msg = String.format("Acks: %d/%d (quorum=%d) — %s",
                totalAcks, clusterSize, quorumNeeded,
                quorumMet ? "QUORUM MET ✔" : "QUORUM NOT MET ✘");

        log.info(msg);
        return new ReplicationResult(quorumMet, totalAcks, quorumNeeded, msg);
    }

    /**
     * Builds the list of follower URLs by filtering out our own port
     * from the cluster.nodes configuration.
     */
    private List<String> getFollowerUrls() {
        List<String> followers = new ArrayList<>();
        for (String node : clusterNodesConfig.split(",")) {
            node = node.trim();
            // Skip ourselves
            if (!node.endsWith(":" + myPort)) {
                followers.add("http://" + node);
            }
        }
        return followers;
    }

    // ── Result wrapper ────────────────────────────────────────────────────────

    public static class ReplicationResult {
        public final boolean success;
        public final int     acksReceived;
        public final int     quorumNeeded;
        public final String  message;

        public ReplicationResult(boolean success, int acksReceived,
                                 int quorumNeeded, String message) {
            this.success      = success;
            this.acksReceived = acksReceived;
            this.quorumNeeded = quorumNeeded;
            this.message      = message;
        }
    }
}