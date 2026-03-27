package com.example.payment;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class LeaderServer {

    private static List<Payment> paymentLog = new ArrayList<>();

    // Followers' endpoints
    private static List<String> followers = List.of(
            "http://localhost:9001/replicate",
            "http://localhost:9002/replicate"
    );

    public static void main(String[] args) throws Exception {

        HttpServer server = HttpServer.create(new InetSocketAddress(9000), 0);

        // Endpoint: create payment
        server.createContext("/pay", (HttpExchange exchange) -> {

            if ("POST".equals(exchange.getRequestMethod())) {

                String request = new String(exchange.getRequestBody().readAllBytes());

                String[] data = request.split(",");
                String id = data[0];
                double amount = Double.parseDouble(data[1]);

                // Assign timestamp
                String timestamp = LocalDateTime.now()
                        .format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);

                Payment payment = new Payment(id, amount, timestamp, "SUCCESS");

                paymentLog.add(payment);

                // Replicate
                replicate(payment);

                String response = "Payment processed: " + payment.toString();
                exchange.sendResponseHeaders(200, response.length());

                OutputStream os = exchange.getResponseBody();
                os.write(response.getBytes());
                os.close();
            }
        });

        server.start();
        System.out.println("Leader running on port 9000...");
    }

    private static void replicate(Payment payment) {
        for (String follower : followers) {
            try {
                URL url = new URL(follower);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();

                conn.setRequestMethod("POST");
                conn.setDoOutput(true);

                byte[] out = payment.toJSON().getBytes();
                conn.getOutputStream().write(out);

                conn.getInputStream(); // trigger request
            } catch (Exception e) {
                System.out.println("Replication failed to " + follower);
            }
        }
    }
}