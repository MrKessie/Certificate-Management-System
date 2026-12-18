package com.cms;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class VerificationCodesTests {

    @Test
    void generatedCodesHaveTheExpectedShapeAndAreUnique() {
        Set<String> codes = new HashSet<>();
        for (int i = 0; i < 2000; i++) {
            String code = VerificationCodes.generate();
            assertThat(code).matches("[2-9A-HJKMNP-Z]{4}-[2-9A-HJKMNP-Z]{4}");
            assertThat(VerificationCodes.normalise(code)).isEqualTo(code);
            codes.add(code);
        }
        assertThat(codes).hasSize(2000);
    }

    @Test
    void typedCodesAreNormalised() {
        assertThat(VerificationCodes.normalise(" 7kq2 m9xd ")).isEqualTo("7KQ2-M9XD");
        assertThat(VerificationCodes.normalise("7KQ2M9XD")).isEqualTo("7KQ2-M9XD");
        assertThat(VerificationCodes.normalise("7KQ2-M9X")).isNull();
        assertThat(VerificationCodes.normalise("0KQ2-M9XD")).isNull(); // 0 is never used
        assertThat(VerificationCodes.normalise(null)).isNull();
        assertThat(VerificationCodes.normalise("../../etc")).isNull();
    }
}
