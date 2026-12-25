package com.bluemoon.payment.provider;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Strips sensitive payment fields (card PAN, CVV, PIN, secret hashes, tokens)
 * before persisting gateway payloads or logging metadata.
 */
public final class PaymentPayloadSanitizer {

    private static final Set<String> SENSITIVE_KEYS = Set.of(
            "vnp_securehash",
            "vnp_securehashtype",
            "signature",
            "securehash",
            "hashsecret",
            "secret",
            "cardnumber",
            "card_number",
            "pan",
            "cvv",
            "cvc",
            "pin",
            "password",
            "token",
            "access_token",
            "authorization"
    );

    private PaymentPayloadSanitizer() {
    }

    public static Map<String, String> sanitizeMap(Map<String, String> raw) {
        Map<String, String> clean = new TreeMap<>();
        if (raw == null) {
            return clean;
        }
        for (Map.Entry<String, String> entry : raw.entrySet()) {
            if (entry.getKey() == null) {
                continue;
            }
            String normalizedKey = entry.getKey().trim().toLowerCase(Locale.ROOT);
            if (!SENSITIVE_KEYS.contains(normalizedKey)) {
                clean.put(entry.getKey(), entry.getValue());
            }
        }
        return clean;
    }

    public static String toSanitizedJson(Map<String, String> raw, ObjectMapper objectMapper) {
        try {
            return objectMapper.writeValueAsString(sanitizeMap(raw));
        } catch (JsonProcessingException ex) {
            return "{}";
        }
    }
}
