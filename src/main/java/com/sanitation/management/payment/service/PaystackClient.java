package com.sanitation.management.payment.service;

import com.sanitation.management.payment.dto.InitializeRequest;
import com.sanitation.management.payment.dto.InitializeResponse;
import com.sanitation.management.payment.dto.VerifyResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class PaystackClient {

    private final RestClient client;

    public PaystackClient(RestClient paystackClient) {
        this.client = paystackClient;
    }

    public InitializeResponse initialize(InitializeRequest req) {
        return client.post()
                .uri("/transaction/initialize")
                .body(req)
                .retrieve()
                .body(InitializeResponse.class);
    }

    /** Asks Paystack directly what happened to a transaction. Used when the webhook is late or missing. */
    public VerifyResponse verify(String reference) {
        return client.get()
                .uri("/transaction/verify/{reference}", reference)
                .retrieve()
                .body(VerifyResponse.class);
    }
}
