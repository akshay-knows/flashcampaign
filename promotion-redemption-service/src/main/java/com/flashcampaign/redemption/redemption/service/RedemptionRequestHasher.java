package com.flashcampaign.redemption.redemption.service;

import com.flashcampaign.redemption.redemption.dto.request.CreateRedemptionRequest;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

@Component
public class RedemptionRequestHasher {

    public String generateHash(CreateRedemptionRequest request) {
        List<String> fields = List.of(
                request.getCustomerId().trim(),
                request.getPromoCode().trim().toUpperCase(Locale.ROOT),
                request.getCartReference().trim(),
                request.getCartAmount().stripTrailingZeros().toPlainString(),
                request.getCurrency().trim().toUpperCase(Locale.ROOT)
        );

        // Length-prefix each field so separators inside customer input cannot create collisions.
        StringBuilder canonical = new StringBuilder();
        for (String field : fields) {
            canonical.append(field.length()).append(':').append(field);
        }

        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable.", exception);
        }
    }
}
