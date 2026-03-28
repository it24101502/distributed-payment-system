package com.example.payment;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

public class FollowerServer {

    private static final Logger logger = Logger.getLogger(FollowerServer.class.getName());
    private static final List<Payment> paymentLog = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 9001;

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        // Replicate endpoint
        server.createContext("/replicate", (HttpExchange exchange) -> {
            if ("POST".equals(exchange.getRequestMethod())) {
                String body   = new String(exchange.getRequestBody().readAllBytes());
                Payment payment = Payment.fromJSON(body);

                synchronized (paymentLog) {
                    boolean isDup = paymentLog.stream()
                            .anyMatch(p -> p.getTransactionId().equals(payment.getTransactionId()));
                    if (!isDup) {
                        paymentLog.add(payment);
                        logger.info("Follower [port=" + port + "] replicated: " + payment.getTransactionId());
                    }
                }

                String response = "{\"status\":\"STORED\",\"id\":\"" + payment.getTransactionId() + "\"}";
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, response.length());
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(response.getBytes());
                }
            } else {
                exchange.sendResponseHeaders(405, 0);
                exchange.getResponseBody().close();
            }
        });

        // Ledger endpoint
        server.createContext("/ledger", (HttpExchange exchange) -> {
            StringBuilder sb = new StringBuilder("[");
            synchronized (paymentLog) {
                for (int i = 0; i < paymentLog.size(); i++) {
                    sb.append(paymentLog.get(i).toJSON());
                    if (i < paymentLog.size() - 1) sb.append(",");
                }
            }
            sb.append("]");
            String response = sb.toString();
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length());
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response.getBytes());
            }
        });

        server.start();
        logger.info("Follower server running on port " + port);
    }
}
