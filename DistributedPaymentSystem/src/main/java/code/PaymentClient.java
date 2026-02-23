package main.java.code;

import org.apache.zookeeper.*;
import org.apache.zookeeper.Watcher.Event.EventType;
import org.apache.zookeeper.Watcher.Event.KeeperState;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

public class PaymentClient implements Watcher {

    private static final Logger logger = Logger.getLogger(PaymentClient.class.getName());

    private static final String ZOOKEEPER_ADDRESS = "localhost:2181";

    private static final int SESSION_TIMEOUT = 3000;

    private static final String SERVERS_PATH = "/servers";

    private static final String REQUESTS_PATH = "/requests";

    private ZooKeeper zooKeeper;
    private CountDownLatch connectedSignal = new CountDownLatch(1);

    private static final int REQUEST_INTERVAL = 3000;

    private List<String> activeServers = new ArrayList<>();

    public static void main(String[] args) {
        new PaymentClient().startClient();
    }

    public void startClient() {
        try {
            connectToZookeeper();                     // Connect to ZooKeeper
            createParentNodeIfNotExists(REQUESTS_PATH); // Ensure /requests exists
            updateServerList();                       // Fetch initial active server list

            // Continuously send payment requests
            while (true) {
                sendPaymentRequest();
                Thread.sleep(REQUEST_INTERVAL);       // Wait before sending next request
            }

        } catch (Exception e) {
            logger.severe("Client Error: " + e.getMessage());
        }
    }

    private void connectToZookeeper() throws IOException, InterruptedException {
        this.zooKeeper = new ZooKeeper(ZOOKEEPER_ADDRESS, SESSION_TIMEOUT, this);
        connectedSignal.await();   // Wait until connected
        logger.info("Connected to ZooKeeper");
    }

    // Create parent znode only if it does not already exist
    private void createParentNodeIfNotExists(String path)
            throws KeeperException, InterruptedException {

        if (zooKeeper.exists(path, false) == null) {
            zooKeeper.create(
                    path,
                    new byte[]{},                      // No initial data
                    ZooDefs.Ids.OPEN_ACL_UNSAFE,       // No access restriction (lab purpose)
                    CreateMode.PERSISTENT              // Persistent node (remains after disconnect)
            );
            logger.info("Created parent node: " + path);
        }
    }

    // Fetch list of active servers and set a watcher on /servers
    private void updateServerList()
            throws KeeperException, InterruptedException {

        List<String> servers = zooKeeper.getChildren(SERVERS_PATH, true);

        synchronized (this) {
            activeServers = new ArrayList<>(servers);
        }

        logger.info("Active servers updated: " + activeServers);
    }

    private void sendPaymentRequest() throws Exception {

        synchronized (this) {
            if (activeServers.isEmpty()) {
                logger.warning("No active servers available!");
                return;
            }
        }

        String requestId = "request_" + UUID.randomUUID().toString().substring(0, 6);
        String requestPath = REQUESTS_PATH + "/" + requestId;

        String requestData =
                "status=PENDING;timestamp=" + System.currentTimeMillis();

        zooKeeper.create(
                requestPath,
                requestData.getBytes(),
                ZooDefs.Ids.OPEN_ACL_UNSAFE,
                CreateMode.PERSISTENT
        );

        logger.info("Request " + requestId + " created in distributed queue");
    }

    @Override
    public void process(WatchedEvent event) {

        // When connection is successfully established
        if (event.getState() == KeeperState.SyncConnected) {
            connectedSignal.countDown();
            logger.info("Successfully connected to ZooKeeper");
        }

        // If children of /servers change (server crash or new server added)
        if (event.getType() == EventType.NodeChildrenChanged &&
                SERVERS_PATH.equals(event.getPath())) {
            try {
                logger.info("Server list changed. Updating...");
                updateServerList();  // Refresh server list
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

    private void close() {
        try {
            if (zooKeeper != null) {
                zooKeeper.close();
            }
        } catch (InterruptedException e) {
            logger.warning("Error closing ZooKeeper connection");
        }
    }
}
