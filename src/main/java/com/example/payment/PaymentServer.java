package com.example.payment;

import org.apache.zookeeper.*;
import org.apache.zookeeper.Watcher.Event.KeeperState;
import org.apache.zookeeper.Watcher.Event;

import java.io.IOException;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.logging.Logger;

public class PaymentServer implements Watcher {

    private static final Logger logger = Logger.getLogger(PaymentServer.class.getName());

    private static final String ZK_ADDRESS = "localhost:2181";
    private static final int SESSION_TIMEOUT = 3000;

    private static final String SERVERS_PATH = "/servers";
    private static final String REQUESTS_PATH = "/requests";
    private static final String PROCESSING_PATH = "/processing";
    private static final String COMPLETED_PATH = "/completed";
    private static final String HEARTBEAT_PATH = "/heartbeat";

    private ZooKeeper zooKeeper;
    private String serverId;  // Unique server name
    private CountDownLatch connectedSignal = new CountDownLatch(1);

    public static void main(String[] args) {
        String id = args.length > 0 ? args[0] : "server_" + UUID.randomUUID().toString().substring(0, 4);
        new PaymentServer(id).startServer();
    }

    public PaymentServer(String serverId) {
        this.serverId = serverId;
    }

    public void startServer() {
        try {
            connectToZookeeper();

            serverId = "server_" + UUID.randomUUID().toString().substring(0, 4); // Generate unique server ID

            createParentZNodes();      
            registerServer();       
            recoverStaleProcessing();
            startHeartbeat();        
            watchRequests();       

        } catch (Exception e) {
            logger.severe("Server error: " + e.getMessage());
        }
    }

    private void connectToZookeeper() throws IOException, InterruptedException {
        zooKeeper = new ZooKeeper(ZK_ADDRESS, SESSION_TIMEOUT, this);
        connectedSignal.await();   
        logger.info("Connected to ZooKeeper");
    }

    private void createParentZNodes() throws Exception {    
        createIfNotExists(SERVERS_PATH);
        createIfNotExists(REQUESTS_PATH);
        createIfNotExists(PROCESSING_PATH);
        createIfNotExists(COMPLETED_PATH);
        createIfNotExists(HEARTBEAT_PATH);
    }

    private void createIfNotExists(String path) throws Exception {
        if (zooKeeper.exists(path, false) == null) {
            zooKeeper.create(
                    path,
                    new byte[0],
                    ZooDefs.Ids.OPEN_ACL_UNSAFE,
                    CreateMode.PERSISTENT
            );
        }
    }

    private void registerServer() throws Exception {

        String path = SERVERS_PATH + "/" + serverId;

        zooKeeper.create(
                path,
                "ACTIVE".getBytes(),
                ZooDefs.Ids.OPEN_ACL_UNSAFE,
                CreateMode.EPHEMERAL   //  Deleted automatically if server crashes
        );

        logger.info("Registered server: " + serverId);
    }

    //Heartbeat Mechanism
    private void startHeartbeat() {
        new Thread(() -> {
            while (true) {
                try {
                    String path = HEARTBEAT_PATH + "/" + serverId;
                    String timestamp =
                            String.valueOf(System.currentTimeMillis());

                    if (zooKeeper.exists(path, false) == null) {
                        zooKeeper.create(
                                path,
                                timestamp.getBytes(),
                                ZooDefs.Ids.OPEN_ACL_UNSAFE,
                                CreateMode.EPHEMERAL
                        );
                    } else {
                        zooKeeper.setData(
                                path,
                                timestamp.getBytes(),
                                -1
                        );
                    }

                    Thread.sleep(2000);

                } catch (Exception e) {
                    logger.warning("Heartbeat error: " + e.getMessage());
                }
            }
        }).start();
    }

    // Recover uncompleted processing tasks
    private void recoverStaleProcessing() throws Exception {

        List<String> processingList =
                zooKeeper.getChildren(PROCESSING_PATH, false);

        for (String req : processingList) {

            String processingPath = PROCESSING_PATH + "/" + req;

            try {
                byte[] data =
                        zooKeeper.getData(processingPath, false, null);

                zooKeeper.create(
                        REQUESTS_PATH + "/" + req,
                        data,
                        ZooDefs.Ids.OPEN_ACL_UNSAFE,
                        CreateMode.PERSISTENT
                );

                zooKeeper.delete(processingPath, -1);

                logger.info("Recovered stale request: " + req);

            } catch (KeeperException.NodeExistsException ignored) {
            }
        }
    }

    private void replicatePayment(String requestId) {
        try {
            String url = "http://localhost:5000/pay"; // MAIN replication server

            // JSON payload
            String json = "{ \"transactionId\": \"" + requestId + "\", " +
                        "\"amount\": 100.0, " +
                        "\"status\": \"SUCCESS\" }";

            java.net.URL obj = new java.net.URL(url);
            java.net.HttpURLConnection con = (java.net.HttpURLConnection) obj.openConnection();

            con.setRequestMethod("POST");
            con.setRequestProperty("Content-Type", "application/json");
            con.setDoOutput(true);

            try (java.io.OutputStream os = con.getOutputStream()) {
                os.write(json.getBytes());
                os.flush();
            }

            int responseCode = con.getResponseCode();
            logger.info("Replication response: " + responseCode);

        } catch (Exception e) {
            logger.warning("Replication failed: " + e.getMessage());
        }
    }

    // Continuously watch and process requests
    /**
     * @throws Exception
     */
    private void watchRequests() throws Exception {

        List<String> requests = zooKeeper.getChildren(REQUESTS_PATH, event -> {

            if (event.getType() == Event.EventType.NodeChildrenChanged) {
                try {
                    watchRequests();  // Re-register watcher & process again
                } catch (Exception e) {
                    logger.warning("Watcher re-registration failed: " + e.getMessage());
                }
            }
        });

        for (String req : requests) {

            String requestPath = REQUESTS_PATH + "/" + req;
            String processingPath = PROCESSING_PATH + "/" + req;

                try {
                    byte[] data =
                            zooKeeper.getData(requestPath, false, null);

                    zooKeeper.create(
                            processingPath,
                            data,
                            ZooDefs.Ids.OPEN_ACL_UNSAFE,
                            CreateMode.EPHEMERAL   // Lock mechanism
                    );

                    logger.info(serverId + " claimed " + req);

                    processPayment(req);

                    replicatePayment(req); // data-replication module

                    zooKeeper.create(
                            COMPLETED_PATH + "/" + req,
                            "DONE".getBytes(),
                            ZooDefs.Ids.OPEN_ACL_UNSAFE,
                            CreateMode.PERSISTENT
                    );

                    // DELETE original request
                    zooKeeper.delete(requestPath, -1);

                    // Remove processing lock
                    zooKeeper.delete(processingPath, -1);

                    logger.info(serverId + " completed " + req);

                } catch (KeeperException.NodeExistsException e) {
                    // Another server already claimed it
                } catch (KeeperException.NoNodeException e) {
                    // Request already taken by another server
                }
        }
        
    }
    
    // Simulate payment processing
    private void processPayment(String requestId)
            throws InterruptedException {

        logger.info(serverId + " processing " + requestId);
        Thread.sleep(3000);
    }

    @Override
    public void process(WatchedEvent event) {

        if (event.getType() == Event.EventType.None &&
            event.getState() == KeeperState.SyncConnected) {

            connectedSignal.countDown();
            logger.info("Server connected to ZooKeeper");
        }

        if (event.getState() == KeeperState.Expired) {
            logger.severe("Session expired. Restart server.");
        }
    }
}

