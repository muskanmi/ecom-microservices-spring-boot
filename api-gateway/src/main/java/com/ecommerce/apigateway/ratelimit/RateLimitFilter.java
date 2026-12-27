package com.ecommerce.apigateway.ratelimit;

import java.io.IOException;
import java.time.Clock;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Protects the platform from abuse: a strict limit on login/register/password endpoints
 * (brute force) and a generous limit on everything else. Answers 429 with Retry-After.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RateLimitFilter extends OncePerRequestFilter {

    private final boolean enabled;
    private final RateLimiter general;
    private final RateLimiter auth;

    public RateLimitFilter(
            @Value("${ratelimit.enabled:true}") boolean enabled,
            @Value("${ratelimit.general.per-minute:300}") int generalPerMinute,
            @Value("${ratelimit.auth.per-minute:20}") int authPerMinute) {
        this.enabled = enabled;
        Clock clock = Clock.systemUTC();
        this.general = new RateLimiter(generalPerMinute, 60_000, clock);
        this.auth = new RateLimiter(authPerMinute, 60_000, clock);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !enabled || "OPTIONS".equals(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String client = request.getRemoteAddr();
        boolean sensitive = isSensitive(request);
        RateLimiter limiter = sensitive ? auth : general;

        if (!limiter.tryAcquire(client + (sensitive ? "|auth" : "|general"))) {
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(limiter.windowSeconds()));
            response.setContentType("application/json");
            response.getWriter().write("{\"message\":\"Too many requests. Please slow down and try again shortly.\"}");
            return;
        }
        chain.doFilter(request, response);
    }

    static boolean isSensitive(HttpServletRequest request) {
        String path = request.getRequestURI();
        return "POST".equals(request.getMethod()) && (path.equals("/api/auth/login")
                || path.equals("/api/auth/register")
                || path.equals("/api/auth/forgot-password")
                || path.equals("/api/auth/reset-password")
                || path.startsWith("/api/auth/2fa/"));
    }
}
