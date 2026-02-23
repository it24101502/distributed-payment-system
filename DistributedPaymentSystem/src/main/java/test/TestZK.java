// This is a code to test whether ZooKeeper works

package main.java.test;

import org.apache.zookeeper.ZooKeeper;

public class TestZK {
    public static void main(String[] args) throws Exception {
        ZooKeeper zk = new ZooKeeper("localhost:2181", 3000, null);
        System.out.println("Connected to ZooKeeper");
        zk.close();
    }
}

// console output: Connected to ZooKeeper
// Testing success.