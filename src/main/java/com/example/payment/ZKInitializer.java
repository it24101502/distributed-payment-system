package com.example.payment;

import org.apache.zookeeper.CreateMode;
import org.apache.zookeeper.ZooDefs;
import org.apache.zookeeper.ZooKeeper;
import org.apache.zookeeper.Watcher;

import java.util.concurrent.CountDownLatch;
import java.util.logging.Logger;

public class ZKInitializer {

    private static final Logger logger = Logger.getLogger(ZKInitializer.class.getName());
    private static final String ZK_ADDRESS    = "localhost:2181";
    private static final int    SESSION_TIMEOUT = 5000;

    public static final String ELECTION_PATH = "/leader";

    public static void main(String[] args) throws Exception {
        CountDownLatch connectedSignal = new CountDownLatch(1);

        ZooKeeper zk = new ZooKeeper(ZK_ADDRESS, SESSION_TIMEOUT, event -> {
            if (event.getState() == Watcher.Event.KeeperState.SyncConnected) {
                logger.info("Connected to ZooKeeper");
                connectedSignal.countDown();
            }
        });

        connectedSignal.await();

        // Initialize all required namespace paths
        createIfNotExists(zk, "/servers");
        createIfNotExists(zk, "/requests");
        createIfNotExists(zk, "/processing");
        createIfNotExists(zk, "/completed");
        createIfNotExists(zk, "/heartbeat");
        createIfNotExists(zk, "/leader");

        zk.close();
        logger.info("ZooKeeper namespace initialized successfully.");
    }

    public static void initializeNamespace(ZooKeeper zk) throws Exception {
        createIfNotExists(zk, "/servers");
        createIfNotExists(zk, "/requests");
        createIfNotExists(zk, "/processing");
        createIfNotExists(zk, "/completed");
        createIfNotExists(zk, "/heartbeat");
        createIfNotExists(zk, "/leader");
    }

    static void createIfNotExists(ZooKeeper zk, String path) throws Exception {
        if (zk.exists(path, false) == null) {
            zk.create(
                    path,
                    new byte[0],
                    ZooDefs.Ids.OPEN_ACL_UNSAFE,
                    CreateMode.PERSISTENT
            );
            logger.info("Created ZooKeeper node: " + path);
        }
    }
}
