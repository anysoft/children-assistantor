package com.familygrowth.system.apikey.service;

import com.familygrowth.system.apikey.security.ApiKeyContext;
import com.familygrowth.system.audit.entity.SysAuditLog;
import com.familygrowth.system.audit.mapper.SysAuditLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class ApiKeyAuditService {
    private static final Pattern CHILD_PATH = Pattern.compile("/children/(\\d+)(?:/|$)");
    private final SysAuditLogMapper mapper;
    private final Clock clock;

    public void record(ApiKeyContext key, long userId, HttpServletRequest request, int status) {
        try {
            SysAuditLog entry = new SysAuditLog();
            entry.setOperatorUserId(userId);
            entry.setOperatorType("API_KEY");
            entry.setAction("API_KEY_REQUEST");
            entry.setResourceType("API_KEY");
            entry.setResourceId(String.valueOf(key.id()));
            String path = request.getRequestURI();
            entry.setRequestPath(path.substring(0, Math.min(path.length(), 512)));
            entry.setRequestMethod(request.getMethod());
            entry.setIp(request.getRemoteAddr());
            var child = CHILD_PATH.matcher(path);
            if (child.find()) {
                try { entry.setChildId(Long.valueOf(child.group(1))); }
                catch (NumberFormatException ignored) { /* Invalid IDs are still audited by path. */ }
            }
            entry.setResult(status < 400 ? "SUCCESS" : status == 401 || status == 403 ? "DENIED" : "FAILURE");
            // Never record headers, query strings, request bodies, or response content.
            entry.setDetail("httpStatus=" + status);
            entry.setCreatedAt(LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC));
            mapper.insert(entry);
        } catch (Exception e) {
            log.error("API Key audit write failed keyId={}", key.id(), e);
        }
    }
}
