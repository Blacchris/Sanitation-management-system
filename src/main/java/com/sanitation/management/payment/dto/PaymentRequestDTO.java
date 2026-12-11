package com.sanitation.management.payment.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Setter
@Getter
@NoArgsConstructor
public class PaymentRequestDTO {

    // Only the request id is accepted from the client. The quotation is looked up on the server,
    // so a client can never pair a request with someone else's (or a different) quotation.
    @NotNull
    private Long serviceRequestId;

}
