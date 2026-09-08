package com.familygrowth.system.audit.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.familygrowth.common.api.PageResponse;
import com.familygrowth.system.audit.entity.SysAuditLog;
import com.familygrowth.system.audit.mapper.SysAuditLogMapper;
import com.familygrowth.system.security.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.*;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {
    private final SysAuditLogMapper mapper;

    public void record(String action, String resourceType, Object resourceId, Long childId, String detail) {
        recordAs(SecurityUtils.currentUserIdOrNull(), action, resourceType, resourceId, childId, detail);
    }

    public void recordAs(Long operatorUserId, String action, String resourceType, Object resourceId, Long childId, String detail) {
        try {
            SysAuditLog entry = new SysAuditLog();
            entry.setOperatorUserId(operatorUserId);
            entry.setOperatorType(operatorUserId == null ? "SYSTEM" : "USER");
            entry.setAction(action);
            entry.setResourceType(resourceType);
            entry.setResourceId(resourceId == null ? null : String.valueOf(resourceId));
            entry.setChildId(childId);
            entry.setResult("SUCCESS");
            entry.setDetail(sanitize(detail));
            entry.setCreatedAt(LocalDateTime.now());
            RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
            if (attrs instanceof ServletRequestAttributes servlet) {
                HttpServletRequest request = servlet.getRequest();
                entry.setRequestMethod(request.getMethod());
                entry.setRequestPath(request.getRequestURI());
                entry.setIp(clientIp(request));
            }
            mapper.insert(entry);
        } catch (Exception e) {
            log.error("audit write failed action={} resourceType={} resourceId={}", action, resourceType, resourceId, e);
        }
    }

    public PageResponse<SysAuditLog> list(Long childId, long page, long size) {
        return list(childId, null, page, size);
    }

    public PageResponse<SysAuditLog> list(Long childId, String action, long page, long size) {
        return PageResponse.of(mapper.selectPage(Page.of(page, Math.min(size, 100)),
                new LambdaQueryWrapper<SysAuditLog>().eq(childId != null, SysAuditLog::getChildId, childId)
                        .eq(action != null && !action.isBlank(), SysAuditLog::getAction, action)
                        .orderByDesc(SysAuditLog::getCreatedAt)));
    }

    public static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        return forwarded == null || forwarded.isBlank() ? request.getRemoteAddr() : forwarded.split(",")[0].trim();
    }

    private String sanitize(String detail) {
        if (detail == null) return null;
        return detail.replaceAll("(?i)(password|accessToken|refreshToken)\\s*[=:]\\s*[^,;} ]+", "$1=[REDACTED]");
    }
}
