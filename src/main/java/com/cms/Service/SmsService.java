package com.cms.Service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Sends SMS through any gateway that accepts an HTTP GET, such as most Ghanaian bulk-SMS providers.
 * Set cms.sms.url-template (or CMS_SMS_URL_TEMPLATE) to the provider's send URL with {to} and {message}
 * where the number and text go, for example:
 * https://sms.example.com/api/send?key=YOUR_KEY&sender=UEW&to={to}&msg={message}
 * SMS is off while the template is empty.
 */
@Service
public class SmsService {

    private final String urlTemplate;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public SmsService(@Value("${cms.sms.url-template:}") String urlTemplate) {
        this.urlTemplate = urlTemplate == null ? "" : urlTemplate.trim();
    }

    public boolean isEnabled() {
        return !urlTemplate.isEmpty();
    }

    /** @throws IOException if the gateway cannot be reached or answers with an error status */
    public void send(String phone, String message) throws IOException, InterruptedException {
        if (!isEnabled()) {
            throw new IllegalStateException("SMS is not set up.");
        }
        String url = urlTemplate
                .replace("{to}", URLEncoder.encode(phone, StandardCharsets.UTF_8))
                .replace("{message}", URLEncoder.encode(message, StandardCharsets.UTF_8));
        HttpResponse<String> response = http.send(
                HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 400) {
            throw new IOException("The SMS gateway answered " + response.statusCode());
        }
    }

    /** Keeps a leading + and the digits; returns null when nothing usable is left. */
    public static String cleanNumber(String phone) {
        if (phone == null) {
            return null;
        }
        String trimmed = phone.trim();
        String digits = trimmed.replaceAll("\\D", "");
        if (digits.length() < 9) {
            return null;
        }
        return trimmed.startsWith("+") ? "+" + digits : digits;
    }
}
