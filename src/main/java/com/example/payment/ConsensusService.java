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

@Service
public class ConsensusService {

    private static final Logger log = LoggerFactory.getLogger(ConsensusService.class);

    private final CuratorFramework curator;
    private LeaderLatch leaderLatch;

    @Value("${app.server-id:server_main}")
    private String serverId;

    public ConsensusService(CuratorFramework curator) {
        this.curator = curator;
    }

    @PostConstruct
    public void startLeaderElection() {
        leaderLatch = new LeaderLatch(curator, ZKInitializer.ELECTION_PATH, serverId);

        leaderLatch.addListener(new LeaderLatchListener() {
            @Override
            public void isLeader() {
                log.info("*** [{}] ELECTED AS LEADER ***", serverId);
            }

            @Override
            public void notLeader() {
                log.info("--- [{}] is now a FOLLOWER ---", serverId);
            }
        });

        try {
            leaderLatch.start();
            log.info("[{}] Joined leader election at {}", serverId, ZKInitializer.ELECTION_PATH);
        } catch (Exception e) {
            log.error("Failed to start leader election: {}", e.getMessage());
        }
    }

    public boolean isLeader() {
        return leaderLatch != null && leaderLatch.hasLeadership();
    }

    public String getCurrentLeaderId() {
        try {
            var participant = leaderLatch.getLeader();
            return participant.getId();
        } catch (Exception e) {
            return "unknown";
        }
    }

    public java.util.Collection<org.apache.curator.framework.recipes.leader.Participant> getParticipants() {
        try {
            return leaderLatch.getParticipants();
        } catch (Exception e) {
            return java.util.Collections.emptyList();
        }
    }

    @PreDestroy
    public void stop() {
        try {
            if (leaderLatch != null) {
                leaderLatch.close();
                log.info("[{}] Left leader election.", serverId);
            }
        } catch (Exception e) {
            log.warn("Error closing LeaderLatch: {}", e.getMessage());
        }
    }
}
