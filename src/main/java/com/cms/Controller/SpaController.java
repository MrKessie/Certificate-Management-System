package com.cms.Controller;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the React app (built from frontend/ into classpath:/static/app) for every page URL.
 * React Router then shows the right page. API endpoints keep their own paths.
 */
@Controller
public class SpaController {

    private static final ClassPathResource APP = new ClassPathResource("static/app/index.html");

    /** Shown instead of a bare 404 when the app has not been built yet (e.g. a fresh clone run from an IDE). */
    private static final String NOT_BUILT = """
            <!DOCTYPE html>
            <html lang="en"><head><meta charset="UTF-8"><title>Frontend not built</title>
            <style>body{font-family:system-ui,Arial,sans-serif;max-width:640px;margin:10vh auto;padding:0 1rem;color:#1f2937}
            code,pre{background:#f3f3f9;border-radius:6px}pre{padding:1rem}code{padding:.1rem .3rem}</style></head>
            <body><h1>The frontend has not been built yet</h1>
            <p>The server is running, but the React app it serves is missing from
            <code>src/main/resources/static/app/</code>. Build it once from the project folder:</p>
            <pre>cd frontend
            npm install
            npm run build</pre>
            <p>Then reload this page (restart the server if your IDE does not copy new resources by itself).</p>
            <p><code>./mvnw spring-boot:run</code> and <code>./mvnw package</code> build it automatically.</p>
            </body></html>
            """;

    /** Page URLs of the React app; keep in step with PAGE_URLS in SecurityConfiguration. */
    @GetMapping({"/", "/login", "/admin", "/admin/**", "/client", "/client/**",
            "/verify", "/verify/**", "/forgot-password", "/reset-password", "/change-password"})
    public Object app() {
        if (APP.exists()) {
            return "forward:/static/app/index.html";
        }
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).contentType(MediaType.TEXT_HTML).body(NOT_BUILT);
    }
}
