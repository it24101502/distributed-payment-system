package com.example.payment;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public class Payment {

    private String transactionId;
    private double amount;
    private String timestamp;   // ISO-8601 or epoch ms string
    private String status;      // PENDING | SUCCESS | FAILED
    private String serverId;    // which server processed this payment

    public Payment() {}

    @JsonCreator
    public Payment(
            @JsonProperty("transactionId") String transactionId,
            @JsonProperty("amount") double amount,
            @JsonProperty("timestamp") String timestamp,
            @JsonProperty("status") String status) {
        this.transactionId = transactionId;
        this.amount = amount;
        this.timestamp = timestamp;
        this.status = status;
    }

    public Payment(String transactionId, double amount, String timestamp, String status, String serverId) {
        this.transactionId = transactionId;
        this.amount = amount;
        this.timestamp = timestamp;
        this.status = status;
        this.serverId = serverId;
    }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getServerId() { return serverId; }
    public void setServerId(String serverId) { this.serverId = serverId; }

    public String toJSON() {
        return "{"
                + "\"transactionId\":\"" + transactionId + "\","
                + "\"amount\":" + amount + ","
                + "\"timestamp\":\"" + timestamp + "\","
                + "\"status\":\"" + status + "\","
                + "\"serverId\":\"" + (serverId != null ? serverId : "") + "\""
                + "}";
    }

    public static Payment fromJSON(String json) {
        String cleaned = json.replaceAll("[{}\" ]", "");
        String[] parts = cleaned.split(",");

        String id = null, ts = null, st = null, srv = null;
        double amt = 0.0;

        for (String part : parts) {
            String[] kv = part.split(":", 2);
            if (kv.length == 2) {
                switch (kv[0].trim()) {
                    case "transactionId" -> id  = kv[1].trim();
                    case "amount"        -> { try { amt = Double.parseDouble(kv[1].trim()); } catch (NumberFormatException ignored) {} }
                    case "timestamp"     -> ts  = kv[1].trim();
                    case "status"        -> st  = kv[1].trim();
                    case "serverId"      -> srv = kv[1].trim();
                }
            }
        }
        Payment p = new Payment(id, amt, ts, st);
        p.setServerId(srv);
        return p;
    }

    @Override
    public String toString() {
        return "Payment{transactionId='" + transactionId + "', amount=" + amount
                + ", timestamp='" + timestamp + "', status='" + status
                + "', serverId='" + serverId + "'}";
    }
}
