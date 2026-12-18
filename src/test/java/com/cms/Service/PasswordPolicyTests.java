package com.cms.Service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordPolicyTests {

    @Test
    void requiresLengthLettersAndNumbers() {
        assertThat(PasswordPolicy.problem("short1")).contains("at least 8");
        assertThat(PasswordPolicy.problem("onlyletters")).contains("letter and one number");
        assertThat(PasswordPolicy.problem("12345678")).contains("letter and one number");
        assertThat(PasswordPolicy.problem("x".repeat(70) + "123")).contains("at most 72");
        assertThat(PasswordPolicy.problem("Graduate2026")).isNull();
    }
}
