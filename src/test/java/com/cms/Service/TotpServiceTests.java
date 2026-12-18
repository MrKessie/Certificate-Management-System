package com.cms.Service;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.OptionalLong;

import static org.assertj.core.api.Assertions.assertThat;

class TotpServiceTests {

    private final TotpService totp = new TotpService();

    // RFC 6238 test secret "12345678901234567890" (SHA-1)
    private static final String SECRET = TotpService.base32("12345678901234567890".getBytes(StandardCharsets.US_ASCII));

    @Test
    void matchesTheRfc6238TestVectors() {
        assertThat(SECRET).isEqualTo("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ");
        // The RFC lists 8-digit codes; the 6-digit codes are their last six digits
        assertThat(totp.verify(SECRET, "287082", null, 59)).hasValue(1L);
        assertThat(totp.verify(SECRET, "081804", null, 1111111109L)).isPresent();
        assertThat(totp.verify(SECRET, "050471", null, 1111111111L)).isPresent();
        assertThat(totp.verify(SECRET, "005924", null, 1234567890L)).isPresent();
    }

    @Test
    void acceptsOneStepOfClockDriftButNoMore() {
        String code = TotpService.code(TotpService.unbase32(SECRET), 1000);
        assertThat(totp.verify(SECRET, code, null, 1000 * 30L + 31)).isPresent(); // one step later
        assertThat(totp.verify(SECRET, code, null, 1000 * 30L - 1)).isPresent(); // one step earlier
        assertThat(totp.verify(SECRET, code, null, 1000 * 30L + 61)).isEmpty();  // two steps later
    }

    @Test
    void aCodeCannotBeUsedTwice() {
        OptionalLong first = totp.verify(SECRET, "287082", null, 59);
        assertThat(totp.verify(SECRET, "287082", first.getAsLong(), 59)).isEmpty();
    }

    @Test
    void rejectsMalformedCodes() {
        assertThat(totp.verify(SECRET, "28708", null, 59)).isEmpty();
        assertThat(totp.verify(SECRET, "abcdef", null, 59)).isEmpty();
        assertThat(totp.verify(null, "287082", null, 59)).isEmpty();
    }

    @Test
    void newSecretsRoundTripThroughBase32() {
        String secret = totp.newSecret();
        assertThat(secret).hasSize(32).matches("[A-Z2-7]+");
        assertThat(TotpService.base32(TotpService.unbase32(secret))).isEqualTo(secret);
        assertThat(totp.otpauthUri(secret, "1001", "UEW Certificates"))
                .startsWith("otpauth://totp/UEW%20Certificates%3A1001?secret=" + secret);
    }
}
