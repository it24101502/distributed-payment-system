package com.example.payment;

import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.retry.ExponentialBackoffRetry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * ZooKeeperConfig
 * ───────────────
 * Creates the CuratorFramework — the main object that talks to ZooKeeper.
 *
 * WHY CURATOR instead of raw ZooKeeper client?
 *   The raw ZooKeeper client requires you to handle session expiry,
 *   reconnection, and retry logic yourself. Curator wraps all of that
 *   and also provides "recipes" (pre-built patterns like LeaderLatch).
 *
 * HOW IT CONNECTS:
 *   Reads zookeeper.connect from application.properties (localhost:2181)
 *   — this must match the clientPort in your zoo.cfg.
 *
 * RETRY POLICY (ExponentialBackoffRetry):
 *   If ZooKeeper is briefly unavailable, Curator retries with increasing
 *   delays: 1s, 2s, 4s, ... up to 3 retries. This prevents nodes from
 *   crashing just because ZooKeeper had a momentary hiccup.
 */
@Configuration
public class ZooKeeperConfig {

    @Value("${zookeeper.connect}")
    private String zookeeperConnect;

    @Value("${zookeeper.session.timeout:5000}")
    private int sessionTimeout;

    @Value("${zookeeper.connection.timeout:3000}")
    private int connectionTimeout;

    /**
     * The CuratorFramework bean is a singleton shared across the app.
     * Spring will inject it wherever @Autowired or constructor injection is used.
     */
    @Bean(destroyMethod = "close")   // close() is called on app shutdown
    public CuratorFramework curatorFramework() {
        CuratorFramework client = CuratorFrameworkFactory.builder()
                .connectString(zookeeperConnect)           // "localhost:2181"
                .sessionTimeoutMs(sessionTimeout)          // ZK session timeout
                .connectionTimeoutMs(connectionTimeout)    // TCP connection timeout
                .retryPolicy(new ExponentialBackoffRetry(1000, 3))
                .namespace("payment-consensus")            // All ZK paths prefixed with this
                .build();

        client.start();   // Opens TCP connection to ZooKeeper
        return client;
    }
}