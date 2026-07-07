package com.upt.sistema.shared.security;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class LoginProtectionService {

    private static final Logger auditLog = LoggerFactory.getLogger("LOGIN_AUDIT");

    private final int maxAttempts;
    private final long blockDurationMinutes;
    private final ConcurrentHashMap<String, Attempt> attempts = new ConcurrentHashMap<>();

    public LoginProtectionService(@Value("${app.login.max-attempts:5}") int maxAttempts,
                                  @Value("${app.login.block-duration:15}") long blockDurationMinutes) {
        this.maxAttempts = maxAttempts;
        this.blockDurationMinutes = blockDurationMinutes;
    }

    public boolean isBlocked(HttpServletRequest request) {
        String ip = remoteIp(request);
        Attempt a = attempts.get(ip);
        if (a == null) return false;
        if (a.count >= maxAttempts) {
            if (Instant.now().isBefore(a.blockedUntil)) {
                return true;
            }
            attempts.remove(ip);
        }
        return false;
    }

    public void recordFailure(HttpServletRequest request) {
        String ip = remoteIp(request);
        Attempt a = attempts.computeIfAbsent(ip, k -> new Attempt());
        a.count++;
        a.lastFailure = Instant.now();
        if (a.count >= maxAttempts) {
            a.blockedUntil = Instant.now().plusSeconds(blockDurationMinutes * 60);
            auditLog.warn("LOGIN_BLOCKED ip={} count={} duration={}min", ip, a.count, blockDurationMinutes);
        }
        auditLog.warn("LOGIN_FAILURE ip={} username={} count={}", ip, request.getParameter("username"), a.count);
    }

    public void recordSuccess(HttpServletRequest request) {
        String ip = remoteIp(request);
        attempts.remove(ip);
        auditLog.info("LOGIN_SUCCESS ip={} username={}", ip, request.getParameter("username"));
    }

    public int failedAttempts(HttpServletRequest request) {
        Attempt a = attempts.get(remoteIp(request));
        return a == null ? 0 : a.count;
    }

    private String remoteIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        String ip = request.getRemoteAddr();
        return ip == null ? "unknown" : ip;
    }

    private static class Attempt {
        int count;
        Instant lastFailure;
        Instant blockedUntil;
    }
}
