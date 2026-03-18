package com.example.payment;

import org.apache.zookeeper.*;

import java.util.concurrent.CountDownLatch;

public class ZKInitializer {

    private static final String ZK_ADDRESS = "localhost:2181";

    private static final int SESSION_TIMEOUT = 3000;

    public static void main(String[] args) throws Exception {

        CountDownLatch connectedSignal = new CountDownLatch(1);

        ZooKeeper zk = new ZooKeeper(ZK_ADDRESS, SESSION_TIMEOUT, event -> {
            
            if (event.getState() == Watcher.Event.KeeperState.SyncConnected) {

                System.out.println("Connected to ZooKeeper");
                connectedSignal.countDown(); // Signal that connection is established
            }
        });

        connectedSignal.await();

        createIfNotExists(zk, "/servers");     // Stores active server registrations (EPHEMERAL nodes)
        createIfNotExists(zk, "/requests");    // Stores incoming client payment requests
        createIfNotExists(zk, "/processing");  // Stores requests currently being processed
        createIfNotExists(zk, "/completed");   // Stores successfully completed requests
        createIfNotExists(zk, "/heartbeat");   // Stores heartbeat nodes for server health monitoring

        zk.close();

        System.out.println("ZooKeeper structure initialized.");
    }

    private static void createIfNotExists(ZooKeeper zk, String path) throws Exception {

        if (zk.exists(path, false) == null) {

            zk.create(
                    path,
                    new byte[0],                    // Empty data stored in node
                    ZooDefs.Ids.OPEN_ACL_UNSAFE,    // No access control (for lab/demo use)
                    CreateMode.PERSISTENT           // Node type
            );

            System.out.println("Created node: " + path);
        }
    }
}
