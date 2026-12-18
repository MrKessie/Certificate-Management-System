package com.cms.Service;

import com.cms.Model.User;
import com.cms.Repository.UserRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LoginAttemptServiceTests {

    private final UserRepository users = mock(UserRepository.class);
    private final LoginAttemptService service = new LoginAttemptService(users, 3, 15);
    private final User user = new User();

    LoginAttemptServiceTests() {
        user.setUserId(7);
        when(users.findByUserId(7)).thenReturn(user);
    }

    @Test
    void locksAfterTooManyFailuresInARow() {
        assertThat(service.recordFailure("7")).isFalse();
        assertThat(service.recordFailure("7")).isFalse();
        assertThat(service.recordFailure("7")).isTrue();
        assertThat(user.isLocked()).isTrue();
        assertThat(service.minutesLocked("7")).isBetween(14L, 15L);
        // Failures while locked do not extend the lock
        LocalDateTime until = user.getLockedUntil();
        assertThat(service.recordFailure("7")).isFalse();
        assertThat(user.getLockedUntil()).isEqualTo(until);
    }

    @Test
    void aSuccessfulSignInResetsTheCount() {
        service.recordFailure("7");
        service.recordFailure("7");
        service.recordSuccess("7");
        assertThat(user.getFailedLoginAttempts()).isZero();
        assertThat(service.recordFailure("7")).isFalse();
    }

    @Test
    void unknownOrMalformedUserIdsAreIgnored() {
        assertThat(service.recordFailure("999")).isFalse();
        assertThat(service.recordFailure("abc")).isFalse();
        assertThat(service.recordFailure(null)).isFalse();
        assertThat(service.minutesLocked("abc")).isZero();
    }
}
