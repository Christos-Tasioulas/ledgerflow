package com.ledgerflow.payment.idempotency;

import com.ledgerflow.payment.dto.CreatePaymentRequest;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

public final class RequestHashUtil {

    private RequestHashUtil() {
    }

    public static String hashPaymentRequest(CreatePaymentRequest request) {
        String normalizedReference = request.paymentReference() == null
                ? ""
                : request.paymentReference().trim();
        String normalizedCurrency = request.currency() == null
                ? ""
                : request.currency().trim().toUpperCase(Locale.ROOT);
        String normalizedAmount = request.amount() == null
                ? ""
                : request.amount().stripTrailingZeros().toPlainString();

        String canonicalPayload = String.join("|",
                String.valueOf(request.organizationId()),
                String.valueOf(request.invoiceId()),
                normalizedReference,
                normalizedAmount,
                normalizedCurrency,
                String.valueOf(request.paymentMethod())
        );

        return sha256Hex(canonicalPayload);
    }

    public static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }
}
