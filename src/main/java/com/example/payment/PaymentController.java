package com.example.payment;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@RestController
public class PaymentController {

    private final LedgerService ledgerService;

    public PaymentController(LedgerService ledgerService) {
        this.ledgerService = ledgerService;
    }

    private String[] backups = {
            "http://localhost:5001/replicate",
            "http://localhost:5002/replicate"
    };

    @PostMapping("/pay")
    public String processPayment(@RequestBody Payment payment) {

        if (ledgerService.exists(payment.getTransactionId())) {
            return "Duplicate transaction";
        }

        payment.setStatus("SUCCESS");
        ledgerService.addPayment(payment);

        RestTemplate restTemplate = new RestTemplate();

        for (String backup : backups) {
            try {
                restTemplate.postForObject(backup, payment, String.class);
            } catch (Exception e) {
                System.out.println("Retrying backup...");

                try {
                    Thread.sleep(1000);
                    restTemplate.postForObject(backup, payment, String.class);
                } catch (Exception ex) {
                    System.out.println("Backup failed permanently");
                }
            }
        }

        return "Payment processed and replicated";
    }

    @PostMapping("/replicate")
    public String replicate(@RequestBody Payment payment) {

        if (!ledgerService.exists(payment.getTransactionId())) {
            ledgerService.addPayment(payment);
        }

        return "Replication stored";
    }

    @GetMapping("/ledger")
    public Map<String, Payment> ledger() {
        return ledgerService.getLedger();
    }
}