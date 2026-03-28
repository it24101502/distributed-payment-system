package com.example.payment;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;

public class FollowerServer {

    private static List<Payment> paymentLog = new ArrayList<>();
    private static LamportClock clock = new LamportClock();

    public static void main(String[] args) throws Exception {

        int port = Integer.parseInt(args[0]); // pass 9001 or 9002

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/replicate", (HttpExchange exchange) -> {

            if ("POST".equals(exchange.getRequestMethod())) {

                String body = new String(exchange.getRequestBody().readAllBytes());

                Payment payment = Payment.fromJSON(body);

                try {
                    int receivedTime = Integer.parseInt(payment.getTimestamp().replace("L",""));
                    clock.update(receivedTime);
                } catch (Exception ignored) {}

                paymentLog.add(payment);

                String response = "Replicated: " + payment.toString();
                exchange.sendResponseHeaders(200, response.length());

                OutputStream os = exchange.getResponseBody();
                os.write(response.getBytes());
                os.close();
            }
        });

        server.start();
        System.out.println("Follower running on port " + port);
    }
}