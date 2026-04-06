package com.example.payment;

import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.retry.RetryNTimes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PreDestroy;

@Configuration
public class ZooKeeperConfig {

    private static final Logger log = LoggerFactory.getLogger(ZooKeeperConfig.class);

    @Value("${zookeeper.address:localhost:2181}")
    private String zkAddress;

    @Value("${zookeeper.session-timeout:5000}")
    private int sessionTimeout;

    @Value("${zookeeper.connection-timeout:3000}")
    private int connectionTimeout;

    @Value("${zookeeper.retry-attempts:3}")
    private int retryAttempts;

    @Value("${zookeeper.retry-sleep-ms:1000}")
    private int retrySleepMs;

    private CuratorFramework curatorClient;

    @Bean
    public CuratorFramework curatorFramework() {
        curatorClient = CuratorFrameworkFactory.builder()
                .connectString(zkAddress)
                .sessionTimeoutMs(sessionTimeout)
                .connectionTimeoutMs(connectionTimeout)
                .retryPolicy(new RetryNTimes(retryAttempts, retrySleepMs))
                .build();

        curatorClient.start();
        log.info("CuratorFramework started, connecting to ZooKeeper at {}", zkAddress);
        return curatorClient;
    }

    @PreDestroy
    public void shutdown() {
        if (curatorClient != null) {
            curatorClient.close();
            log.info("CuratorFramework client closed.");
        }
    }
}
