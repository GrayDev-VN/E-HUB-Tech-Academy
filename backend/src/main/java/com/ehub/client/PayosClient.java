package com.ehub.client;

import com.ehub.config.PayosProperties;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import java.net.URI;
import java.time.Duration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.TreeMap;

@Component
public class PayosClient {
    private final PayosProperties properties;
    private final RestClient http;

    public PayosClient(PayosProperties properties) {
        this.properties = properties;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(4));
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.http = RestClient.builder().requestFactory(factory).baseUrl("https://api-merchant.payos.vn").build();
    }

    public JsonNode createPayment(long orderCode, int amount, UUID orderId) {
        requireConfigured();
        validateUrl(properties.returnUrl(), "/payment/return");
        validateUrl(properties.cancelUrl(), "/payment/cancel");
        String description = "EHB" + String.format("%06d", orderCode % 1_000_000);
        String returnUrl = UriComponentsBuilder.fromUriString(properties.returnUrl()).queryParam("orderId", orderId).build().toUriString();
        String cancelUrl = UriComponentsBuilder.fromUriString(properties.cancelUrl()).queryParam("orderId", orderId).build().toUriString();
        String signing = "amount=" + amount + "&cancelUrl=" + cancelUrl
                + "&description=" + description + "&orderCode=" + orderCode + "&returnUrl=" + returnUrl;
        String signature = hmac(properties.checksumKey(), signing);
        String responseBody = http.post().uri("/v2/payment-requests")
                .contentType(MediaType.APPLICATION_JSON)
                .header("x-client-id", properties.clientId()).header("x-api-key", properties.apiKey())
                .body(Map.of("orderCode",orderCode,"amount",amount,"description",description,
                        "cancelUrl",cancelUrl,"returnUrl",returnUrl,"expiredAt",java.time.Instant.now().plusSeconds(900).getEpochSecond(),"signature",signature))
                .retrieve().body(String.class);
        JsonNode response = parseResponse(responseBody);
        if (response == null || !"00".equals(response.path("code").asText()) || response.path("data").isMissingNode())
            throw new IllegalStateException("PayOS did not create a payment link");
        JsonNode data = response.path("data");
        if (data.path("orderCode").asLong(-1) != orderCode || data.path("amount").asLong(-1) != amount
                || !"VND".equals(data.path("currency").asText())) {
            throw new BaseException(ErrorCode.PAYMENT_CHECK_REQUIRED);
        }
        return response.path("data");
    }

    private void validateUrl(String value, String path) {
        try {
            URI uri = URI.create(value);
            boolean local = "localhost".equals(uri.getHost()) || "127.0.0.1".equals(uri.getHost());
            if (uri.getHost() != null && uri.getUserInfo() == null && uri.getFragment() == null
                    && uri.getQuery() == null && path.equals(uri.getPath())
                    && ("https".equals(uri.getScheme()) || (local && "http".equals(uri.getScheme())))) return;
        } catch (IllegalArgumentException | NullPointerException ignored) {
            // Invalid environment value. Do not expose it in errors.
        }
        throw new BaseException(ErrorCode.PAYMENT_CONFIGURATION_INVALID);
    }

    public JsonNode getPayment(String link) {
        requireConfigured();
        return lookup("/v2/payment-requests/{link}", link);
    }

    public JsonNode getPayout(String reference) {
        requirePayoutConfigured();
        JsonNode list = lookup("/v1/payouts?referenceId={reference}",reference).path("payouts");
        if (!list.isArray() || list.size()!=1 || !reference.equals(list.get(0).path("referenceId").asText())) {
            throw new BaseException(ErrorCode.PAYMENT_CHECK_REQUIRED);
        }
        return list.get(0);
    }

    private JsonNode lookup(String path, String id) {
        String body = http.get().uri(path,id)
                .header("x-client-id",properties.clientId()).header("x-api-key",properties.apiKey())
                .retrieve().body(String.class);
        JsonNode response = parseResponse(body);
        if (response == null || !"00".equals(response.path("code").asText()) || !response.path("data").isObject()) {
            throw new BaseException(ErrorCode.PAYMENT_CHECK_REQUIRED);
        }
        return response.path("data");
    }

    public JsonNode createPayout(String referenceId, long amount, String description, String bankBin, String accountNumber) {
        requirePayoutConfigured();
        Map<String,Object> body = Map.of("referenceId",referenceId,"amount",amount,"description",description,
                "toBin",bankBin,"toAccountNumber",accountNumber);
        String signature = hmac(properties.payoutChecksumKey(), payoutSigning(body));
        String responseBody = http.post().uri("/v1/payouts").contentType(MediaType.APPLICATION_JSON)
                .header("x-client-id",properties.clientId()).header("x-api-key",properties.apiKey())
                .header("x-idempotency-key",referenceId).header("x-signature",signature)
                .body(body).retrieve().body(String.class);
        JsonNode response = parseResponse(responseBody);
        if (response == null || !"00".equals(response.path("code").asText())) throw new IllegalStateException("PayOS did not accept refund payout");
        return response.path("data");
    }

    private JsonNode parseResponse(String body) {
        try {
            return body == null ? null : new ObjectMapper().readTree(body);
        } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
            throw new IllegalStateException("Invalid PayOS response", ex);
        }
    }

    public void cancelPayment(String paymentLinkId) {
        requireConfigured();
        http.post().uri("/v2/payment-requests/{id}/cancel",paymentLinkId)
                .contentType(MediaType.APPLICATION_JSON)
                .header("x-client-id",properties.clientId()).header("x-api-key",properties.apiKey())
                .body(Map.of("cancellationReason","Payment link expired"))
                .retrieve().toBodilessEntity();
    }

    public boolean verifyWebhook(JsonNode root) {
        if (!properties.enabled() || properties.checksumKey().isBlank()) return false;
        String signature = root.path("signature").asText("");
        JsonNode data = root.path("data");
        if (signature.isBlank() || !data.isObject()) return false;
        Map<String,Object> fields = new TreeMap<>();
        data.fields().forEachRemaining(e -> fields.put(e.getKey(), e.getValue().isNull() ? "" : e.getValue().asText()));
        StringBuilder canonical = new StringBuilder();
        fields.forEach((key,value) -> { if (!canonical.isEmpty()) canonical.append('&'); canonical.append(key).append('=').append(value); });
        return MessageDigest.isEqual(signature.toLowerCase().getBytes(StandardCharsets.UTF_8),
                hmac(properties.checksumKey(),canonical.toString()).getBytes(StandardCharsets.UTF_8));
    }

    public boolean verifyPayoutWebhook(JsonNode root) {
        if(!properties.enabled()||properties.payoutChecksumKey()==null||properties.payoutChecksumKey().isBlank()) return false;
        String signature=root.path("signature").asText("");
        JsonNode data=root.path("data");
        if(signature.isBlank()||!data.isObject()) return false;
        Map<String,Object> fields=new TreeMap<>();
        data.fields().forEachRemaining(e->fields.put(e.getKey(), canonicalValue(e.getValue())));
        StringBuilder canonical=new StringBuilder();
        fields.forEach((key,value)->{if(!canonical.isEmpty())canonical.append('&');canonical.append(key).append('=').append(java.net.URLEncoder.encode(String.valueOf(value),StandardCharsets.UTF_8).replace("+","%20"));});
        return MessageDigest.isEqual(signature.toLowerCase().getBytes(StandardCharsets.UTF_8),hmac(properties.payoutChecksumKey(),canonical.toString()).getBytes(StandardCharsets.UTF_8));
    }

    private String canonicalValue(JsonNode value) {
        if (value.isNull()) return "";
        if (!value.isContainerNode()) return value.asText();
        return sorted(value).toString();
    }

    private JsonNode sorted(JsonNode value) {
        var nodes = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance;
        if (value.isArray()) {
            var array = nodes.arrayNode();
            value.forEach(item -> array.add(sorted(item)));
            return array;
        }
        if (!value.isObject()) return value;
        var object = nodes.objectNode();
        var keys = new java.util.TreeSet<String>();
        value.fieldNames().forEachRemaining(keys::add);
        keys.forEach(key -> object.set(key, sorted(value.get(key))));
        return object;
    }

    private String payoutSigning(Map<String,Object> body) {
        var sorted = new TreeMap<>(body);
        StringBuilder result = new StringBuilder();
        sorted.forEach((key,value) -> {
            if (!result.isEmpty()) result.append('&');
            result.append(key).append('=').append(java.net.URLEncoder.encode(
                    String.valueOf(value), StandardCharsets.UTF_8).replace("+", "%20"));
        });
        return result.toString();
    }
    private String hmac(String key, String value) {
        try {
            Mac mac=Mac.getInstance("HmacSHA256"); mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));
            return java.util.HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) { throw new IllegalStateException("Cannot sign PayOS request",e); }
    }
    private void requireConfigured() {
        if (!properties.enabled() || properties.clientId().isBlank() || properties.apiKey().isBlank() || properties.checksumKey().isBlank())
            throw new BaseException(ErrorCode.PAYMENT_CONFIGURATION_INVALID);
    }

    public void requirePayoutConfigured() {
        requireConfigured();
        if (properties.payoutChecksumKey().isBlank()) {
            throw new BaseException(ErrorCode.PAYMENT_CONFIGURATION_INVALID);
        }
    }
}
