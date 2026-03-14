package com.example.payment;

import org.springframework.stereotype.Service;
import java.util.HashMap;
import java.util.Map;

@Service
public class LedgerService {

    private Map<String, Payment> ledger = new HashMap<>();

    public boolean exists(String transactionId) {
        return ledger.containsKey(transactionId);
    }

    public void addPayment(Payment payment) {
        ledger.put(payment.getTransactionId(), payment);
    }

    public Map<String, Payment> getLedger() {
        return ledger;
    }
}