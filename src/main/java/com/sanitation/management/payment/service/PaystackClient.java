package com.sanitation.management.payment.service;

import com.sanitation.management.payment.dto.InitializeRequest;
import com.sanitation.management.payment.dto.InitializeResponse;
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
}
