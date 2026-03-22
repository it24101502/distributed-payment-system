package com.example.payment;

import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.recipes.leader.LeaderLatch;
import org.apache.curator.framework.recipes.leader.LeaderLatchListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

/**
 * LeaderElectionService
 * ─────────────────────
 * This is the HEART of the consensus algorithm for your project.
 *
 * ══════════════════════════════════════════════════════════════════
 * WHAT IS LEADER ELECTION?
 * ══════════════════════════════════════════════════════════════════
 * In a distributed payment system with 3 nodes, only ONE should
 * accept and coordinate payments at any time. This "leader" ensures:
 *   1. Payments are not double-processed
 *   2. All nodes agree on the order of transactions
 *   3. If the leader fails, a new one is automatically elected
 *
 * ══════════════════════════════════════════════════════════════════
 * HOW CURATOR LeaderLatch WORKS (ZooKeeper consensus):
 * ══════════════════════════════════════════════════════════════════
 *
 *  Step 1 — All nodes connect to ZooKeeper and call leaderLatch.start()
 *           Each node creates an EPHEMERAL SEQUENTIAL znode:
 *             /payment-consensus/payment/election/latch-0000000001
 *             /payment-consensus/payment/election/latch-0000000002
 *             /payment-consensus/payment/election/latch-0000000003
 *
 *  Step 2 — ZooKeeper assigns monotonically increasing numbers.
 *           The node with the LOWEST number becomes the leader.
 *
 *  Step 3 — Each non-leader watches the node just BEFORE it
 *           (not all watching the leader — this avoids the "herd effect"
 *            where all nodes stampede to re-elect when the leader dies).
 *
 *  Step 4 — Leader dies (crash / network partition):
 *           Its ephemeral znode is automatically deleted by ZooKeeper
 *           (because the ZK session expires when TCP disconnects).
 *           The next node in sequence sees the deletion and becomes leader.
 *
 *  Step 5 — isLeader() is now true for the new leader.
 *           PaymentController checks isLeader() before accepting /pay.
 *
 * ══════════════════════════════════════════════════════════════════
 * EPHEMERAL ZNODES — WHY THEY MATTER:
 * ══════════════════════════════════════════════════════════════════
 * A normal znode persists until explicitly deleted.
 * An EPHEMERAL znode is automatically deleted when the client's
 * session ends (disconnect/crash). This is what makes the leader
 * election automatic — no manual cleanup needed.
 *
 * ══════════════════════════════════════════════════════════════════
 * SPLIT-BRAIN PREVENTION:
 * ══════════════════════════════════════════════════════════════════
 * What if the network splits into two groups and both think they
 * are the leader? ZooKeeper prevents this with QUORUM:
 *   - ZooKeeper itself requires a majority of its own nodes to function.
 *   - LeaderLatch only elects a leader if ZK is healthy (quorum met).
 *   - If a node loses ZK connection, isLeader() returns false immediately.
 */
@Service
public class LeaderElectionService implements LeaderLatchListener {

    private static final Logger log = LoggerFactory.getLogger(LeaderElectionService.class);

    private final CuratorFramework curator;
    private LeaderLatch leaderLatch;

    @Value("${node.id}")
    private String nodeId;

    @Value("${zookeeper.election.path}")
    private String electionPath;

    public LeaderElectionService(CuratorFramework curator) {
        this.curator = curator;
    }

    /**
     * Called automatically by Spring after the bean is created.
     * Starts the leader election process.
     */
    @PostConstruct
    public void start() throws Exception {
        log.info("[{}] Starting leader election on path: {}", nodeId, electionPath);

        // LeaderLatch: Curator's implementation of the ZooKeeper leader recipe.
        // nodeId is stored IN the znode so other nodes can see who the leader is.
        leaderLatch = new LeaderLatch(curator, electionPath, nodeId);

        // Register this class as a listener for leadership changes
        leaderLatch.addListener(this);

        // This creates our ephemeral sequential znode and begins watching
        leaderLatch.start();

        log.info("[{}] Leader latch started. Waiting for election result...", nodeId);
    }

    /**
     * Called by Curator when THIS node becomes the leader.
     * (Runs on ZooKeeper's internal event thread)
     */
    @Override
    public void isLeader() {
        log.info("★★★ [{}] I AM NOW THE LEADER ★★★", nodeId);
        log.info("[{}] This node will now accept payment requests.", nodeId);
    }

    /**
     * Called by Curator when THIS node loses leadership
     * (e.g., ZooKeeper session lost, node voluntarily steps down).
     */
    @Override
    public void notLeader() {
        log.warn("[{}] Leadership lost. Redirecting clients to new leader.", nodeId);
    }

    /**
     * Returns true if this node is currently the elected leader.
     * Called by PaymentController before processing each payment.
     */
    public boolean isCurrentlyLeader() {
        return leaderLatch != null && leaderLatch.hasLeadership();
    }

    /**
     * Returns the node ID of the CURRENT leader (even if we're not it).
     * Used to tell clients where to redirect their payment requests.
     */
    public String getCurrentLeaderId() {
        try {
            // getLeader() queries ZooKeeper for who currently holds the latch
            return leaderLatch.getLeader().getId();
        } catch (Exception e) {
            log.error("Could not determine current leader", e);
            return "unknown";
        }
    }

    /**
     * Returns this node's own ID (from application.properties).
     */
    public String getNodeId() {
        return nodeId;
    }

    /**
     * Called by Spring when the application is shutting down.
     * Cleanly releases the latch, triggering re-election on other nodes.
     */
    @PreDestroy
    public void stop() {
        try {
            if (leaderLatch != null) {
                log.info("[{}] Releasing leadership latch (shutdown)", nodeId);
                leaderLatch.close();
            }
        } catch (Exception e) {
            log.error("Error closing leader latch", e);
        }
    }
}