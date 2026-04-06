package com.example.payment;

import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.framework.recipes.leader.LeaderLatch;
import org.apache.curator.framework.recipes.leader.LeaderLatchListener;
import org.apache.curator.retry.ExponentialBackoffRetry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

@Service
public class LeaderElectionService {

    private static final Logger logger = Logger.getLogger(LeaderElectionService.class.getName());

    @Value("${zookeeper.address:localhost:2181}")
    private String zkAddress;

    @Value("${server.id:unknown}")
    private String serverId;

    private CuratorFramework curatorClient;
    private LeaderLatch leaderLatch;
    private volatile boolean isLeader = false;

    @PostConstruct
    public void init() {
        try {
            // Curator handles reconnection automatically with exponential backoff
            curatorClient = CuratorFrameworkFactory.newClient(
                    zkAddress,
                    new ExponentialBackoffRetry(1000, 3)
            );
            curatorClient.start();

            // Wait up to 10 seconds for initial ZK connection
            curatorClient.blockUntilConnected(10, TimeUnit.SECONDS);
            logger.info("[" + serverId + "] Connected to ZooKeeper via Curator");

            // LeaderLatch path – all participants use the same path
            leaderLatch = new LeaderLatch(curatorClient, "/leader", serverId);

            leaderLatch.addListener(new LeaderLatchListener() {
                @Override
                public void isLeader() {
                    isLeader = true;
                    logger.info("★ [" + serverId + "] IS NOW THE LEADER ★");
                }

                @Override
                public void notLeader() {
                    isLeader = false;
                    logger.info("[" + serverId + "] Lost leadership / not the leader");
                }
            });

            leaderLatch.start();
            logger.info("[" + serverId + "] Participating in leader election...");

        } catch (Exception e) {
            logger.severe("[" + serverId + "] Leader election init failed: " + e.getMessage());
        }
    }

    /**
     * Returns true only if this node is currently the elected leader.
     * The primary server should call this before coordinating payment processing.
     */
    public boolean isLeader() {
        return isLeader;
    }

    public String getCurrentLeaderId() {
        try {
            if (leaderLatch != null) {
                return leaderLatch.getLeader().getId();
            }
        } catch (Exception e) {
            logger.warning("Could not determine current leader: " + e.getMessage());
        }
        return "unknown";
    }

    public String getServerId() {
        return serverId;
    }

    @PreDestroy
    public void shutdown() {
        try {
            if (leaderLatch != null) leaderLatch.close();
            if (curatorClient != null) curatorClient.close();
            logger.info("[" + serverId + "] LeaderElectionService shut down");
        } catch (Exception e) {
            logger.warning("Error during shutdown: " + e.getMessage());
        }
    }
}
