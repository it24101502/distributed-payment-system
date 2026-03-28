package com.example.payment;

import org.apache.zookeeper.*;
import org.apache.zookeeper.Watcher.Event;
import org.apache.zookeeper.Watcher.Event.KeeperState;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.logging.Logger;

@Component
public class PaymentServer implements Watcher {

    private static final Logger logger = Logger.getLogger(PaymentServer.class.getName());

    @Value("${zookeeper.address:localhost:2181}")
    private String zkAddress;

    @Value("${zookeeper.session.timeout:5000}")
    private int sessionTimeout;

    @Value("${server.id:}")
    private String configuredServerId;

    @Value("${server.port:8080}")
    private int serverPort;

    private static final String SERVERS_PATH    = "/servers";
    private static final String REQUESTS_PATH   = "/requests";
    private static final String PROCESSING_PATH = "/processing";
    private static final String COMPLETED_PATH  = "/completed";
    private static final String HEARTBEAT_PATH  = "/heartbeat";

    private ZooKeeper zooKeeper;
    private String serverId;
    private final CountDownLatch connectedSignal = new CountDownLatch(1);
    private volatile boolean running = true;

    // TimeSync injected via Spring context (shared singleton)
    private final TimeSync timeSync = new TimeSync();

    @PostConstruct
    public void startServer() {
        new Thread(() -> {
            try {
                connectToZookeeper();

                serverId = configuredServerId.isBlank()
                        ? "server_" + UUID.randomUUID().toString().substring(0, 6)
                        : configuredServerId;

                createParentZNodes();
                registerServer();
                recoverStaleProcessing();
                startHeartbeat();
                watchRequests();

            } catch (Exception e) {
                logger.severe("PaymentServer startup error: " + e.getMessage());
            }
        }, "payment-server-main").start();
    }

    private void connectToZookeeper() throws IOException, InterruptedException {
        zooKeeper = new ZooKeeper(zkAddress, sessionTimeout, this);
        connectedSignal.await();
        logger.info("[" + serverId + "] Connected to ZooKeeper at " + zkAddress);
    }

    private void createParentZNodes() throws Exception {
        ZKInitializer.initializeNamespace(zooKeeper);
    }

    private void registerServer() throws Exception {
        String path = SERVERS_PATH + "/" + serverId;
        zooKeeper.create(
                path,
                ("ACTIVE|port=" + serverPort).getBytes(),
                ZooDefs.Ids.OPEN_ACL_UNSAFE,
                CreateMode.EPHEMERAL
        );
        logger.info("[" + serverId + "] Registered in ZooKeeper at " + path);
    }

    private void startHeartbeat() {
        Thread heartbeatThread = new Thread(() -> {
            while (running) {
                try {
                    String path = HEARTBEAT_PATH + "/" + serverId;
                    String timestamp = String.valueOf(System.currentTimeMillis());

                    if (zooKeeper.exists(path, false) == null) {
                        zooKeeper.create(path, timestamp.getBytes(),
                                ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.EPHEMERAL);
                    } else {
                        zooKeeper.setData(path, timestamp.getBytes(), -1);
                    }

                    Thread.sleep(2000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    logger.warning("[" + serverId + "] Heartbeat error: " + e.getMessage());
                }
            }
        }, "heartbeat-" + serverId);
        heartbeatThread.setDaemon(true);
        heartbeatThread.start();
    }

    private void recoverStaleProcessing() throws Exception {
        List<String> stale = zooKeeper.getChildren(PROCESSING_PATH, false);
        if (!stale.isEmpty()) {
            logger.info("[" + serverId + "] Recovering " + stale.size() + " stale request(s)...");
        }
        for (String req : stale) {
            String processingPath = PROCESSING_PATH + "/" + req;
            try {
                byte[] data = zooKeeper.getData(processingPath, false, null);
                // Re-queue in /requests so any available server can pick it up
                zooKeeper.create(REQUESTS_PATH + "/" + req, data,
                        ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.PERSISTENT);
                zooKeeper.delete(processingPath, -1);
                logger.info("[" + serverId + "] Recovered stale request: " + req);
            } catch (KeeperException.NodeExistsException ignored) {
                // Already re-queued by another server
            }
        }
    }

    private void watchRequests() throws Exception {
        List<String> requests = zooKeeper.getChildren(REQUESTS_PATH, event -> {
            if (event.getType() == Event.EventType.NodeChildrenChanged) {
                try {
                    watchRequests(); // Re-register watcher
                } catch (Exception e) {
                    logger.warning("[" + serverId + "] Watcher re-registration failed: " + e.getMessage());
                }
            }
        });

        for (String req : requests) {
            String requestPath    = REQUESTS_PATH    + "/" + req;
            String processingPath = PROCESSING_PATH  + "/" + req;

            try {
                byte[] data = zooKeeper.getData(requestPath, false, null);

                // Distributed lock: EPHEMERAL node – if we crash, lock is released automatically
                zooKeeper.create(processingPath, data,
                        ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.EPHEMERAL);

                logger.info("[" + serverId + "] Claimed request: " + req);

                // Simulate processing with HLC timestamp
                String processedAt = timeSync.now();
                processPayment(req, processedAt);

                // Replicate to Spring Boot REST layer (data replication module)
                replicatePayment(req, processedAt);

                // Mark as completed (PERSISTENT)
                zooKeeper.create(COMPLETED_PATH + "/" + req,
                        ("DONE|processedBy=" + serverId + "|ts=" + processedAt).getBytes(),
                        ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.PERSISTENT);

                // Clean up
                zooKeeper.delete(requestPath, -1);
                zooKeeper.delete(processingPath, -1);

                logger.info("[" + serverId + "] Completed request: " + req + " at " + processedAt);

            } catch (KeeperException.NodeExistsException e) {
                // Another server claimed this request – skip
            } catch (KeeperException.NoNodeException e) {
                // Request already removed by another server – skip
            }
        }
    }

    private void processPayment(String requestId, String timestamp) throws InterruptedException {
        logger.info("[" + serverId + "] Processing payment: " + requestId + " ts=" + timestamp);
        Thread.sleep(500); // Simulated processing time
    }

    private void replicatePayment(String requestId, String timestamp) {
        try {
            String primaryUrl = "http://localhost:" + serverPort + "/pay";
            String json = "{\"transactionId\":\"" + requestId
                    + "\",\"amount\":100.0"
                    + ",\"timestamp\":\"" + timestamp + "\""
                    + ",\"status\":\"SUCCESS\""
                    + ",\"serverId\":\"" + serverId + "\"}";

            java.net.URL url = new java.net.URL(primaryUrl);
            java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);
            conn.setConnectTimeout(3000);
            conn.setReadTimeout(3000);

            try (java.io.OutputStream os = conn.getOutputStream()) {
                os.write(json.getBytes());
            }
            int code = conn.getResponseCode();
            logger.info("[" + serverId + "] Replication response for " + requestId + ": HTTP " + code);

        } catch (Exception e) {
            logger.warning("[" + serverId + "] Replication failed for " + requestId + ": " + e.getMessage());
        }
    }

    @Override
    public void process(WatchedEvent event) {
        if (event.getType() == Event.EventType.None) {
            if (event.getState() == KeeperState.SyncConnected) {
                connectedSignal.countDown();
                logger.info("[" + serverId + "] ZooKeeper session established");
            } else if (event.getState() == KeeperState.Expired) {
                logger.severe("[" + serverId + "] ZooKeeper session expired! Attempting reconnect...");
                try {
                    connectToZookeeper();
                    registerServer();
                } catch (Exception e) {
                    logger.severe("[" + serverId + "] Reconnect failed: " + e.getMessage());
                }
            } else if (event.getState() == KeeperState.Disconnected) {
                logger.warning("[" + serverId + "] Disconnected from ZooKeeper. Will reconnect automatically.");
            }
        }
    }

    @PreDestroy
    public void shutdown() {
        running = false;
        try {
            if (zooKeeper != null) {
                zooKeeper.close();
                logger.info("[" + serverId + "] ZooKeeper connection closed");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public String getServerId() { return serverId; }
}
