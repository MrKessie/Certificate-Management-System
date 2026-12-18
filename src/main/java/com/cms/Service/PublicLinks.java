package com.cms.Service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Builds the public addresses that go into QR codes, emails and SMS messages. */
@Component
public class PublicLinks {

    private final String baseUrl;

    public PublicLinks(@Value("${cms.public-base-url:http://localhost:8080}") String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    public String baseUrl() {
        return baseUrl;
    }

    /** The page an employer opens to check a certificate, e.g. https://cms.example.edu/verify/7KQ2-M9XD */
    public String verifyPage(String code) {
        return baseUrl + "/verify/" + code;
    }

    public String verifyPage() {
        return baseUrl + "/verify";
    }

    public String resetPasswordPage(String token) {
        return baseUrl + "/reset-password?token=" + token;
    }
}
