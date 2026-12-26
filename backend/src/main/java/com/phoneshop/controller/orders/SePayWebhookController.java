package com.phoneshop.controller.orders;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phoneshop.service.OnlinePaymentService;
import com.phoneshop.service.OnlinePaymentService.Receipt;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class SePayWebhookController {
    private static final Logger log = LoggerFactory.getLogger(SePayWebhookController.class);
    private static final Pattern REF = Pattern.compile("TV[1-9][0-9]{0,9}X[0-9A-F]{8}(?![0-9A-F])");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss")
            .withResolverStyle(ResolverStyle.STRICT);
    private final OnlinePaymentService payments;
    private final ObjectMapper mapper;
    private final String secret;

    public SePayWebhookController(OnlinePaymentService payments, ObjectMapper mapper, Environment env) {
        this.payments = payments;
        this.mapper = mapper;
        this.secret = env.getProperty("SEPAY_WEBHOOK_SECRET", "").strip();
    }

    private boolean valid(String timestamp, String signature, byte[] body) throws GeneralSecurityException {
        if (timestamp == null || !timestamp.matches("[0-9]{10}") ||
                Math.abs(Instant.now().getEpochSecond() - Long.parseLong(timestamp)) > 300 ||
                signature == null || !signature.matches("sha256=[a-fA-F0-9]{64}")) return false;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        mac.update((timestamp + ".").getBytes(StandardCharsets.US_ASCII));
        return MessageDigest.isEqual(mac.doFinal(body), HexFormat.of().parseHex(signature.substring(7)));
    }

    @PostMapping(value="/api/webhooks/sepay", consumes="application/json")
    public ResponseEntity<Map<String,Boolean>> receive(
            @RequestHeader(value="X-SePay-Timestamp", required=false) String timestamp,
            @RequestHeader(value="X-SePay-Signature", required=false) String signature,
            @RequestBody byte[] body) throws GeneralSecurityException {
        if (secret.isBlank()) return ResponseEntity.status(503).body(Map.of("success", false));
        if (!valid(timestamp, signature, body)) return ResponseEntity.status(401).body(Map.of("success", false));
        var ack = ResponseEntity.ok(Map.of("success", true));
        try {
            JsonNode event = mapper.reader().with(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
                    .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).readTree(body);
            if (event == null || !event.isObject()) return ResponseEntity.badRequest().body(Map.of("success", false));
            if (!"in".equals(event.path("transferType").asText()) ||
                    !"VietinBank".equalsIgnoreCase(event.path("gateway").asText())) return ack;
            String id = event.path("id").asText();
            var amount = event.path("transferAmount");
            if (!id.matches("[1-9][0-9]{0,18}") || !amount.isNumber() || amount.decimalValue().signum() <= 0
                    || amount.decimalValue().stripTrailingZeros().scale() > 0)
                return ResponseEntity.badRequest().body(Map.of("success", false));

            var match = REF.matcher(event.path("content").asText().toUpperCase(Locale.ROOT));
            if (!match.find()) {
                log.info("SePay event {} has no order reference", id);
                return ack;
            }
            String ref = match.group();
            if (match.find()) {
                log.warn("Ambiguous SePay event {} requires reconciliation", id);
                return ack;
            }
            var creditedAt = LocalDateTime.parse(event.path("transactionDate").asText(), DATE);
            var receipt = new Receipt(ref, amount.decimalValue(), "SEPAY-" + id);
            if (!payments.confirmIncoming(event.path("accountNumber").asText(), receipt, creditedAt, "sepay"))
                log.warn("Unmatched SePay event {} requires reconciliation", id);
            return ack;
        } catch (IOException | DateTimeParseException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false));
        } catch (DuplicateKeyException e) {
            log.warn("Duplicate SePay receipt prevented; check reconciliation");
            return ack;
        }
    }
}
