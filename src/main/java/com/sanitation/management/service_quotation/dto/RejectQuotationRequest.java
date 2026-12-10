package com.sanitation.management.service_quotation.dto;

import jakarta.validation.constraints.Size;

/** Optional: the customer may say why they declined. */
public record RejectQuotationRequest(@Size(max = 255) String reason) {
}
