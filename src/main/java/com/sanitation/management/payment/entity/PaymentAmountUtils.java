package com.sanitation.management.payment.entity;


import java.math.BigDecimal;
import java.math.RoundingMode;


public final class PaymentAmountUtils {

    private static final int PESEWAS_PER_GHS = 100;

    private static final long PAYSTACK_GHS_MINIMUM = 10L;

    private PaymentAmountUtils() {
    }

    public static long toPesewas(BigDecimal amountGhs) {

        // 1. Amount must exist
        if (amountGhs == null) {
            throw new IllegalArgumentException(
                    "Amount cannot be null"
            );
        }

        // 2. Amount must be greater than zero
        if (amountGhs.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Amount must be greater than zero"
            );
        }

        // 3. Ensure no more than two meaningful decimal places
        if (amountGhs.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException(
                    "Amount cannot have more than two decimal places"
            );
        }

        // 4. Convert GHS to pesewas
        BigDecimal amountInPesewas =
                amountGhs.multiply(
                        BigDecimal.valueOf(PESEWAS_PER_GHS)
                );

        // 5. Ensure it fits within Java's long integer range
        long pesewas;

        try {
            pesewas = amountInPesewas.longValueExact();
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException(
                    "Amount exceeds the supported integer range",
                    ex
            );
        }

        // 6. Ensure Paystack's GHS transaction minimum
        if (pesewas < PAYSTACK_GHS_MINIMUM) {
            throw new IllegalArgumentException(
                    "Minimum Paystack transaction amount is GHS 0.10"
            );
        }

        return pesewas;
    }
}
