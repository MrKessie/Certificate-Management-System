package com.cms.Service;

import com.cms.Model.User;
import com.cms.Repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

/** Locks an account for a while after too many wrong passwords in a row. */
@Service
public class LoginAttemptService {

    private final UserRepository userRepository;
    private final int maxAttempts;
    private final Duration lockDuration;

    public LoginAttemptService(UserRepository userRepository,
                               @Value("${cms.security.max-failed-logins:5}") int maxAttempts,
                               @Value("${cms.security.lock-minutes:15}") int lockMinutes) {
        this.userRepository = userRepository;
        this.maxAttempts = maxAttempts;
        this.lockDuration = Duration.ofMinutes(lockMinutes);
    }

    public Duration getLockDuration() {
        return lockDuration;
    }

    /** @return true if this failure locked the account */
    @Transactional
    public boolean recordFailure(String userIdText) {
        User user = find(userIdText);
        if (user == null || user.isLocked()) {
            return false;
        }
        int attempts = user.getFailedLoginAttempts() + 1;
        boolean lock = attempts >= maxAttempts;
        user.setFailedLoginAttempts(lock ? 0 : attempts);
        if (lock) {
            user.setLockedUntil(LocalDateTime.now().plus(lockDuration));
        }
        userRepository.save(user);
        return lock;
    }

    @Transactional
    public void recordSuccess(String userIdText) {
        User user = find(userIdText);
        if (user != null && (user.getFailedLoginAttempts() != 0 || user.getLockedUntil() != null)) {
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
            userRepository.save(user);
        }
    }

    /** Minutes until the account unlocks (at least 1), or 0 if it is not locked. */
    public long minutesLocked(String userIdText) {
        User user = find(userIdText);
        if (user == null || !user.isLocked()) {
            return 0;
        }
        long seconds = Duration.between(LocalDateTime.now(), user.getLockedUntil()).toSeconds();
        return Math.max(1, (seconds + 59) / 60); // rounded up
    }

    private User find(String userIdText) {
        try {
            return userRepository.findByUserId(Integer.parseInt(userIdText.trim()));
        } catch (NumberFormatException | NullPointerException e) {
            return null;
        }
    }
}
