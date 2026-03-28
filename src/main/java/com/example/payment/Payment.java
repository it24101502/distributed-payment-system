package com.example.payment;

public class Payment {

    private String transactionId;
    private double amount;
    private String timestamp;
    private String status;

    public Payment() {}

    public Payment(String transactionId, double amount, String timestamp, String status) {
        this.transactionId = transactionId;
        this.amount = amount;
        this.timestamp = timestamp;
        this.status = status;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String toJSON() {
        return "{"
                + "\"transactionId\":\"" + transactionId + "\","
                + "\"amount\":" + amount + ","
                + "\"timestamp\":\"" + timestamp + "\","
                + "\"status\":\"" + status + "\""
                + "}";
    }

    public static Payment fromJSON(String json) {
        String cleaned = json.replaceAll("[{}\" ]", "");
        String[] parts = cleaned.split(",");

        String id = null, ts = null, st = null;
        double amt = 0.0;

        for (String part : parts) {
            String[] kv = part.split(":");
            if (kv.length == 2) {
                switch (kv[0]) {
                    case "transactionId": id = kv[1]; break;
                    case "amount": amt = Double.parseDouble(kv[1]); break;
                    case "timestamp": ts = kv[1]; break;
                    case "status": st = kv[1]; break;
                }
            }
        }
        return new Payment(id, amt, ts, st);
    }

    @Override
    public String toString() {
        return "Payment{" +
                "transactionId='" + transactionId + '\'' +
                ", amount=" + amount +
                ", timestamp='" + timestamp + '\'' +
                ", status='" + status + '\'' +
                '}';
    }
}

/*
package timesync;

public class Payment {
    private String paymentId;
    private double amount;
    private String timestamp;
    private String status;

    public Payment(String paymentId, double amount, String timestamp, String status) {
        this.paymentId = paymentId;
        this.amount = amount;
        this.timestamp = timestamp;
        this.status = status;
    }

    public String toJSON() {
        return String.format(
            "{\"paymentId\":\"%s\",\"amount\":%f,\"timestamp\":\"%s\",\"status\":\"%s\"}",
            paymentId, amount, timestamp, status
        );
    }

    public static Payment fromJSON(String json) {
        String[] parts = json.replace("{", "").replace("}", "").replace("\"", "").split(",");

        String id = parts[0].split(":")[1];
        double amount = Double.parseDouble(parts[1].split(":")[1]);
        String timestamp = parts[2].split(":")[1];
        String status = parts[3].split(":")[1];

        return new Payment(id, amount, timestamp, status);
    }

    @Override
    public String toString() {
        return paymentId + " | " + amount + " | " + timestamp + " | " + status;
    }
}
 */