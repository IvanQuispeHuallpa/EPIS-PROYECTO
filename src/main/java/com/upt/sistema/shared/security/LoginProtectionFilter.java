package com.upt.sistema.shared.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class LoginProtectionFilter extends OncePerRequestFilter {

    private static final AntPathRequestMatcher LOGIN_MATCHER = new AntPathRequestMatcher("/login", "POST");

    private final LoginProtectionService loginProtection;

    public LoginProtectionFilter(LoginProtectionService loginProtection) {
        this.loginProtection = loginProtection;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        if (!LOGIN_MATCHER.matches(request)) {
            chain.doFilter(request, response);
            return;
        }

        if (loginProtection.isBlocked(request)) {
            int remaining = remainingMinutes(request);
            response.sendRedirect(request.getContextPath() + "/login?error=bloqueado&minutos=" + remaining);
            return;
        }

        chain.doFilter(request, response);
    }

    private int remainingMinutes(HttpServletRequest request) {
        return loginProtection.failedAttempts(request) * 3;
    }
}
