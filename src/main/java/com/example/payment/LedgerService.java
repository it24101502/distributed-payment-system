package com.example.payment;

import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;


@Service
public class LedgerService {

    private static final Logger logger = Logger.getLogger(LedgerService.class.getName());

    // ConcurrentHashMap: thread-safe, no global lock, suitable for high-concurrency payment writes
    private final Map<String, Payment> ledger = new ConcurrentHashMap<>();

    public boolean exists(String transactionId) {
        return ledger.containsKey(transactionId);
    }

    public boolean addPayment(Payment payment) {
        if (exists(payment.getTransactionId())) {
            logger.warning("Duplicate transaction rejected: " + payment.getTransactionId());
            return false;
        }
        ledger.put(payment.getTransactionId(), payment);
        logger.info("Payment recorded in ledger: " + payment.getTransactionId()
                + " | amount=" + payment.getAmount()
                + " | status=" + payment.getStatus()
                + " | ts=" + payment.getTimestamp());
        return true;
    }

    public Map<String, Payment> getLedger() {
        return Collections.unmodifiableMap(ledger);
    }

    public int size() {
        return ledger.size();
    }

    public Payment getPayment(String transactionId) {
        return ledger.get(transactionId);
    }
}
