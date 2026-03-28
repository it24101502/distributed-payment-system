package com.example.payment;

import org.apache.zookeeper.*;
import org.apache.zookeeper.Watcher.Event.EventType;
import org.apache.zookeeper.Watcher.Event.KeeperState;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.logging.Logger;

public class PaymentClient implements Watcher {

    private static final Logger logger = Logger.getLogger(PaymentClient.class.getName());

    private static final String ZOOKEEPER_ADDRESS = "localhost:2181";
    private static final int    SESSION_TIMEOUT   = 5000;
    private static final String SERVERS_PATH      = "/servers";
    private static final String REQUESTS_PATH     = "/requests";
    private static final int    REQUEST_INTERVAL  = 3000; // ms between payments

    private ZooKeeper zooKeeper;
    private final CountDownLatch connectedSignal = new CountDownLatch(1);
    private List<String> activeServers = new ArrayList<>();

    public static void main(String[] args) {
        new PaymentClient().startClient();
    }

    public void startClient() {
        try {
            connectToZookeeper();
            ensureRequestsNode();
            updateServerList();

            logger.info("PaymentClient started. Sending requests every " + REQUEST_INTERVAL + "ms...");

            while (true) {
                sendPaymentRequest();
                Thread.sleep(REQUEST_INTERVAL);
            }

        } catch (Exception e) {
            logger.severe("Client Error: " + e.getMessage());
        }
    }

    private void connectToZookeeper() throws IOException, InterruptedException {
        zooKeeper = new ZooKeeper(ZOOKEEPER_ADDRESS, SESSION_TIMEOUT, this);
        connectedSignal.await();
        logger.info("PaymentClient connected to ZooKeeper");
    }

    private void ensureRequestsNode() throws KeeperException, InterruptedException {
        if (zooKeeper.exists(REQUESTS_PATH, false) == null) {
            zooKeeper.create(REQUESTS_PATH, new byte[]{},
                    ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.PERSISTENT);
        }
    }

    private void updateServerList() throws KeeperException, InterruptedException {
        List<String> servers = zooKeeper.getChildren(SERVERS_PATH, true);
        synchronized (this) {
            activeServers = new ArrayList<>(servers);
        }
        logger.info("Active servers: " + activeServers);
    }

    private void sendPaymentRequest() throws Exception {
        synchronized (this) {
            if (activeServers.isEmpty()) {
                logger.warning("No active servers available – request will queue.");
            }
        }

        String requestId   = "req_" + UUID.randomUUID().toString().substring(0, 8);
        String requestPath = REQUESTS_PATH + "/" + requestId;

        String requestData = "status=PENDING"
                + ";amount=100.0"
                + ";timestamp=" + System.currentTimeMillis()
                + ";clientId=client_" + ProcessHandle.current().pid();

        zooKeeper.create(
                requestPath,
                requestData.getBytes(),
                ZooDefs.Ids.OPEN_ACL_UNSAFE,
                CreateMode.PERSISTENT
        );

        logger.info("Enqueued payment request: " + requestId);
    }

    @Override
    public void process(WatchedEvent event) {
        if (event.getState() == KeeperState.SyncConnected
                && event.getType() == EventType.None) {
            connectedSignal.countDown();
        }

        if (event.getType() == EventType.NodeChildrenChanged
                && SERVERS_PATH.equals(event.getPath())) {
            try {
                logger.info("Server list changed – updating...");
                updateServerList();
            } catch (Exception e) {
                logger.warning("Error updating server list: " + e.getMessage());
            }
        }

        if (event.getState() == KeeperState.Expired) {
            logger.severe("ZooKeeper session expired. Reconnecting...");
            try {
                connectToZookeeper();
                updateServerList();
            } catch (Exception e) {
                logger.severe("Reconnection failed: " + e.getMessage());
            }
        }
    }
}
