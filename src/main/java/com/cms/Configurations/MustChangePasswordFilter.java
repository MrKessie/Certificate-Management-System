package com.cms.Configurations;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * While a signed-in user still has a temporary password, refuses every API call except the ones needed
 * to change it (and to sign out). Page URLs still load, and the React app sends the user to the
 * change-password page. The flag lives in the session, set at sign-in and cleared by the change.
 */
public class MustChangePasswordFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null && Boolean.TRUE.equals(session.getAttribute(SecurityConfiguration.MUST_CHANGE_PASSWORD))
                && !allowed(request)) {
            SecurityConfiguration.writeJson(response, HttpStatus.FORBIDDEN,
                    "{\"message\":\"Please change your temporary password first.\",\"mustChangePassword\":true}");
            return;
        }
        chain.doFilter(request, response);
    }

    private static boolean allowed(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (path.startsWith("/account/") || path.equals("/logout") || path.equals("/info/user-info")
                || path.startsWith("/static/") || path.equals("/error")) {
            return true;
        }
        // Page URLs only return the app shell
        return HttpMethod.GET.matches(request.getMethod()) && !path.startsWith("/certificate")
                && !path.startsWith("/info/") && !path.startsWith("/user-activity") && !path.startsWith("/reports")
                && !path.startsWith("/backups") && !path.startsWith("/register") && !path.startsWith("/public");
    }
}
