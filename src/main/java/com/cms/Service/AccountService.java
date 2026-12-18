package com.cms.Service;

import com.cms.Model.PasswordResetToken;
import com.cms.Model.User;
import com.cms.Repository.PasswordResetTokenRepository;
import com.cms.Repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

/** Password changes, password-reset links and two-factor settings of user accounts. */
@Service
public class AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountService.class);
    private static final Duration RESET_LINK_LIFETIME = Duration.ofMinutes(30);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final MailService mailService;
    private final PublicLinks publicLinks;

    public AccountService(UserRepository userRepository, PasswordResetTokenRepository tokenRepository,
                          PasswordEncoder passwordEncoder, MailService mailService, PublicLinks publicLinks) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailService = mailService;
        this.publicLinks = publicLinks;
    }

    /** @return why the change was refused, or null if the password was changed */
    @Transactional
    public String changePassword(User user, String currentPassword, String newPassword) {
        if (currentPassword == null || !passwordEncoder.matches(currentPassword, user.getPassword())) {
            return "The current password is not correct.";
        }
        if (passwordEncoder.matches(newPassword == null ? "" : newPassword, user.getPassword())) {
            return "The new password must be different from the current one.";
        }
        String problem = PasswordPolicy.problem(newPassword);
        if (problem != null) {
            return problem;
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false);
        userRepository.save(user);
        return null;
    }

    /** An administrator sets a temporary password; the user must change it at next sign-in. */
    @Transactional
    public String setTemporaryPassword(User user, String temporaryPassword) {
        String problem = PasswordPolicy.problem(temporaryPassword);
        if (problem != null) {
            return problem;
        }
        user.setPassword(passwordEncoder.encode(temporaryPassword));
        user.setMustChangePassword(true);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);
        return null;
    }

    /**
     * Emails a reset link if the user ID or email belongs to an account with an email address.
     * Says nothing either way, so the form cannot be used to find out which accounts exist.
     */
    @Transactional
    public void sendResetLink(String userIdOrEmail) {
        if (userIdOrEmail == null || userIdOrEmail.isBlank()) {
            return;
        }
        String value = userIdOrEmail.trim();
        Optional<User> found;
        if (value.matches("\\d{1,10}")) {
            found = Optional.ofNullable(userRepository.findByUserId(Integer.parseInt(value)));
        } else {
            found = userRepository.findByEmailIgnoreCase(value);
        }
        User user = found.orElse(null);
        if (user == null || user.getEmail() == null || user.getEmail().isBlank() || !mailService.isEnabled()) {
            log.info("Password reset requested for an account that cannot receive it (unknown, no email, or email off)");
            return;
        }
        tokenRepository.deleteByUser(user);
        byte[] raw = new byte[32];
        RANDOM.nextBytes(raw);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        tokenRepository.save(new PasswordResetToken(user, sha256(token), LocalDateTime.now().plus(RESET_LINK_LIFETIME)));
        try {
            mailService.send(user.getEmail(), "Reset your Certificate Management System password", String.format("""
                    Hello %s,

                    Someone asked to reset the password of your account (user ID %d). To choose a new password, \
                    open this link within 30 minutes:

                    %s

                    If you did not ask for this, ignore this email: your password stays the same.
                    """, user.getFullName(), user.getUserId(), publicLinks.resetPasswordPage(token)));
        } catch (RuntimeException e) {
            log.warn("Could not send the password reset email: {}", e.getMessage());
        }
    }

    /** @return why the reset was refused, or null if the password was changed */
    @Transactional
    public String resetPassword(String token, String newPassword) {
        PasswordResetToken reset = token == null ? null : tokenRepository.findByTokenHash(sha256(token)).orElse(null);
        if (reset == null || !reset.isUsable()) {
            return "This reset link is not valid or has expired. Please ask for a new one.";
        }
        String problem = PasswordPolicy.problem(newPassword);
        if (problem != null) {
            return problem;
        }
        User user = reset.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);
        reset.setUsedAt(LocalDateTime.now());
        tokenRepository.save(reset);
        return null;
    }

    /** @return why the address was refused, or null if it was saved */
    @Transactional
    public String setEmail(User user, String email) {
        String clean = email == null ? "" : email.trim();
        if (!clean.isEmpty() && !clean.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            return "Please enter a valid email address.";
        }
        if (clean.length() > 120) {
            return "The email address is too long.";
        }
        if (!clean.isEmpty()) {
            Optional<User> other = userRepository.findByEmailIgnoreCase(clean);
            if (other.isPresent() && other.get().getUserId() != user.getUserId()) {
                return "Another account already uses this email address.";
            }
        }
        user.setEmail(clean.isEmpty() ? null : clean);
        userRepository.save(user);
        return null;
    }

    static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
