package com.cms.Controller;

import com.cms.Service.PublicVerificationService;
import com.cms.Service.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Map;

/** Public certificate check for employers: no sign-in, limited to 30 lookups a minute per address. */
@RestController
@RequestMapping("/public")
public class PublicVerifyController {

    private final PublicVerificationService verificationService;
    private final RateLimiter rateLimiter;

    public PublicVerifyController(PublicVerificationService verificationService, RateLimiter rateLimiter) {
        this.verificationService = verificationService;
        this.rateLimiter = rateLimiter;
    }

    @GetMapping("/verify/{code}")
    public ResponseEntity<Map<String, Object>> verify(@PathVariable String code,
                                                      @RequestParam(required = false) String organization,
                                                      HttpServletRequest request) {
        if (!rateLimiter.tryAcquire("verify:" + request.getRemoteAddr(), 30, Duration.ofMinutes(1))) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("message", "Too many checks from your network. Please wait a minute and try again."));
        }
        return verificationService.verify(code, organization, request.getRemoteAddr(), request.getHeader("User-Agent"))
                .<ResponseEntity<Map<String, Object>>>map(details -> ResponseEntity.ok()
                        .cacheControl(CacheControl.noStore())
                        .body(Map.of("found", true, "certificate", details)))
                .orElseGet(() -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of("found", false)));
    }
}
