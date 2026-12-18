package com.cms.Controller;

import com.cms.Configurations.SecurityConfiguration;
import com.cms.Configurations.SecurityConfiguration.PendingTwoFactor;
import com.cms.Enum.Roles;
import com.cms.Model.User;
import com.cms.Repository.UserRepository;
import com.cms.Service.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalLong;

/** The signed-in user's own account, plus the signed-out steps: forgotten password and two-factor code. */
@RestController
@RequestMapping("/account")
public class AccountController {

    private static final String TWO_FACTOR_SETUP = "cms.2faSetup";
    private static final String TWO_FACTOR_TRIES = "cms.2faTries";
    private static final String ISSUER = "UEW Certificates";

    private final AccountService accountService;
    private final UserService userService;
    private final UserRepository userRepository;
    private final TotpService totpService;
    private final QrCodeService qrCodeService;
    private final MailService mailService;
    private final RateLimiter rateLimiter;
    private final UserActivityService userActivityService;
    private final PasswordEncoder passwordEncoder;

    public AccountController(AccountService accountService, UserService userService, UserRepository userRepository,
                             TotpService totpService, QrCodeService qrCodeService, MailService mailService,
                             RateLimiter rateLimiter, UserActivityService userActivityService,
                             PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
        this.accountService = accountService;
        this.userService = userService;
        this.userRepository = userRepository;
        this.totpService = totpService;
        this.qrCodeService = qrCodeService;
        this.mailService = mailService;
        this.rateLimiter = rateLimiter;
        this.userActivityService = userActivityService;
    }

    private User currentUser() {
        return userService.findById(Integer.parseInt(SecurityContextHolder.getContext().getAuthentication().getName()));
    }

    @GetMapping("/me")
    public Map<String, Object> me() {
        User user = currentUser();
        Map<String, Object> me = new LinkedHashMap<>();
        me.put("userId", user.getUserId());
        me.put("fullName", user.getFullName());
        me.put("email", user.getEmail());
        me.put("role", user.getRole());
        me.put("mustChangePassword", user.isMustChangePassword());
        me.put("twoFactorEnabled", user.isTwoFactorEnabled());
        me.put("twoFactorAllowed", user.getRole() == Roles.ROLE_ADMIN);
        me.put("emailEnabled", mailService.isEnabled());
        return me;
    }

    @PostMapping("/change-password")
    public ResponseEntity<Map<String, String>> changePassword(@RequestParam String currentPassword,
                                                              @RequestParam String newPassword, HttpSession session) {
        User user = currentUser();
        String problem = accountService.changePassword(user, currentPassword, newPassword);
        if (problem != null) {
            return ResponseEntity.badRequest().body(Map.of("message", problem));
        }
        session.removeAttribute(SecurityConfiguration.MUST_CHANGE_PASSWORD);
        userActivityService.logActivity(user, "CHANGE_PASSWORD", "Changed their password");
        return ResponseEntity.ok(Map.of("message", "Your password has been changed."));
    }

    @PostMapping("/email")
    public ResponseEntity<Map<String, String>> setEmail(@RequestParam(required = false) String email) {
        String problem = accountService.setEmail(currentUser(), email);
        if (problem != null) {
            return ResponseEntity.badRequest().body(Map.of("message", problem));
        }
        return ResponseEntity.ok(Map.of("message", "Your email address has been saved."));
    }

    // ---------- Signed out: forgotten password ----------

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, Object>> forgotPassword(@RequestParam String userIdOrEmail, HttpServletRequest request) {
        if (!rateLimiter.tryAcquire("forgot:" + request.getRemoteAddr(), 5, Duration.ofMinutes(15))) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("message", "Too many requests. Please wait a few minutes and try again."));
        }
        accountService.sendResetLink(userIdOrEmail);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("emailEnabled", mailService.isEnabled());
        body.put("message", mailService.isEnabled()
                ? "If that account has an email address, a reset link is on its way. It works for 30 minutes."
                : "Password reset by email is not available. Please ask an administrator to reset your password.");
        return ResponseEntity.ok(body);
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(@RequestParam String token, @RequestParam String newPassword,
                                                             HttpServletRequest request) {
        if (!rateLimiter.tryAcquire("reset:" + request.getRemoteAddr(), 10, Duration.ofMinutes(15))) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("message", "Too many attempts. Please wait a few minutes and try again."));
        }
        String problem = accountService.resetPassword(token, newPassword);
        if (problem != null) {
            return ResponseEntity.badRequest().body(Map.of("message", problem));
        }
        return ResponseEntity.ok(Map.of("message", "Your password has been changed. You can sign in now."));
    }

    // ---------- Two-factor sign-in (administrators) ----------

    /** Starts setting up an authenticator app: a new secret, kept in the session until a code confirms it. */
    @PostMapping("/2fa/setup")
    public ResponseEntity<Map<String, String>> setupTwoFactor(HttpSession session) {
        User user = currentUser();
        if (user.getRole() != Roles.ROLE_ADMIN) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "Two-factor sign-in is for administrators."));
        }
        String secret = totpService.newSecret();
        session.setAttribute(TWO_FACTOR_SETUP, secret);
        String uri = totpService.otpauthUri(secret, String.valueOf(user.getUserId()), ISSUER);
        return ResponseEntity.ok(Map.of(
                "secret", secret.replaceAll("(.{4})(?!$)", "$1 "),
                "qr", "data:image/png;base64," + Base64.getEncoder().encodeToString(qrCodeService.png(uri, 240))));
    }

    @PostMapping("/2fa/enable")
    public ResponseEntity<Map<String, String>> enableTwoFactor(@RequestParam String code, HttpSession session) {
        String secret = (String) session.getAttribute(TWO_FACTOR_SETUP);
        if (secret == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Start the set-up again."));
        }
        OptionalLong step = totpService.verify(secret, code, null);
        if (step.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message",
                    "That code is not right. Check the time on your phone and try the newest code."));
        }
        User user = currentUser();
        user.setTotpSecret(secret);
        user.setTotpLastStep(step.getAsLong());
        userRepository.save(user);
        session.removeAttribute(TWO_FACTOR_SETUP);
        userActivityService.logActivity(user, "ENABLE_2FA", "Turned on two-factor sign-in");
        return ResponseEntity.ok(Map.of("message", "Two-factor sign-in is on."));
    }

    @PostMapping("/2fa/disable")
    public ResponseEntity<Map<String, String>> disableTwoFactor(@RequestParam String password) {
        User user = currentUser();
        if (!passwordEncoder.matches(password, user.getPassword())) {
            return ResponseEntity.badRequest().body(Map.of("message", "The password is not correct."));
        }
        user.setTotpSecret(null);
        user.setTotpLastStep(null);
        userRepository.save(user);
        userActivityService.logActivity(user, "DISABLE_2FA", "Turned off two-factor sign-in");
        return ResponseEntity.ok(Map.of("message", "Two-factor sign-in is off."));
    }

    /** Second step of signing in: the code from the authenticator app. */
    @PostMapping("/2fa/verify")
    public ResponseEntity<Map<String, String>> verifyTwoFactor(@RequestParam String code, HttpServletRequest request,
                                                               HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        PendingTwoFactor pending = session == null ? null : (PendingTwoFactor) session.getAttribute(SecurityConfiguration.PENDING_2FA);
        if (pending == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Your sign-in has expired. Please enter your user ID and password again."));
        }
        Integer tries = (Integer) session.getAttribute(TWO_FACTOR_TRIES);
        tries = tries == null ? 1 : tries + 1;
        session.setAttribute(TWO_FACTOR_TRIES, tries);
        if (tries > 5) {
            session.removeAttribute(SecurityConfiguration.PENDING_2FA);
            session.removeAttribute(TWO_FACTOR_TRIES);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Too many wrong codes. Please sign in again."));
        }

        Authentication authentication = pending.authentication();
        User user = userService.findById(Integer.parseInt(authentication.getName()));
        OptionalLong step = user == null ? OptionalLong.empty()
                : totpService.verify(user.getTotpSecret(), code, user.getTotpLastStep());
        if (step.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "That code is not right. Try the newest code."));
        }
        user.setTotpLastStep(step.getAsLong());
        userRepository.save(user);

        session.removeAttribute(SecurityConfiguration.PENDING_2FA);
        session.removeAttribute(TWO_FACTOR_TRIES);
        request.changeSessionId(); // a new session id for the now signed-in user
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        new HttpSessionSecurityContextRepository().saveContext(context, request, response);
        SecurityConfiguration.finishSignIn(request, response, user, pending.target());
        return null; // finishSignIn wrote the response
    }
}
