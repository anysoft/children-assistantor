package com.familygrowth.system.apikey;

import com.familygrowth.system.apikey.security.ApiKeyContext;
import com.familygrowth.system.apikey.service.ApiKeyAuditService;
import com.familygrowth.system.audit.entity.SysAuditLog;
import com.familygrowth.system.audit.mapper.SysAuditLogMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ApiKeyAuditServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-05T06:30:00Z");
    private final SysAuditLogMapper mapper = mock(SysAuditLogMapper.class);
    private final ApiKeyAuditService service = new ApiKeyAuditService(mapper, Clock.fixed(NOW, ZoneOffset.UTC));
    private final ApiKeyContext key = new ApiKeyContext(91L, "Care agent", Set.of("DAILY_READ"), Set.of(123L));

    @Test
    void requestAuditsIdentifyTheKeyUserChildAndActualHttpOutcome() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/agent/children/123/daily-records");
        request.setRemoteAddr("192.0.2.7");
        int[] statuses = {200, 401, 403, 400, 500};

        for (int status : statuses) service.record(key, 7L, request, status);

        ArgumentCaptor<SysAuditLog> entries = ArgumentCaptor.forClass(SysAuditLog.class);
        verify(mapper, times(statuses.length)).insert(entries.capture());
        assertThat(entries.getAllValues()).extracting(SysAuditLog::getResult)
                .containsExactly("SUCCESS", "DENIED", "DENIED", "FAILURE", "FAILURE");
        for (int i = 0; i < statuses.length; i++) {
            SysAuditLog entry = entries.getAllValues().get(i);
            assertThat(entry.getOperatorType()).isEqualTo("API_KEY");
            assertThat(entry.getOperatorUserId()).isEqualTo(7L);
            assertThat(entry.getAction()).isEqualTo("API_KEY_REQUEST");
            assertThat(entry.getResourceType()).isEqualTo("API_KEY");
            assertThat(entry.getResourceId()).isEqualTo("91");
            assertThat(entry.getChildId()).isEqualTo(123L);
            assertThat(entry.getRequestMethod()).isEqualTo("GET");
            assertThat(entry.getRequestPath()).isEqualTo(request.getRequestURI());
            assertThat(entry.getIp()).isEqualTo("192.0.2.7");
            assertThat(entry.getDetail()).isEqualTo("httpStatus=" + statuses[i]);
            assertThat(entry.getCreatedAt()).isEqualTo(LocalDateTime.ofInstant(NOW, ZoneOffset.UTC));
        }
    }

    @Test
    void sensitiveHeadersQueryAndBodyAreExcludedAndLongPathsAreBounded() {
        String path = "/api/v1/agent/children/123/" + "x".repeat(600);
        MockHttpServletRequest request = new MockHttpServletRequest("PATCH", path);
        request.setRemoteAddr("192.0.2.7");
        request.addHeader("X-API-Key", "secret-api-key");
        request.addHeader("Authorization", "Bearer secret-bearer");
        request.addHeader("X-Forwarded-For", "forged-proxy-ip");
        request.setQueryString("accessToken=secret-query&symptom=private-query-data");
        request.setContent("{\"password\":\"secret-body\",\"remark\":\"private-child-data\"}"
                .getBytes(StandardCharsets.UTF_8));

        service.record(key, 7L, request, 200);

        ArgumentCaptor<SysAuditLog> saved = ArgumentCaptor.forClass(SysAuditLog.class);
        verify(mapper).insert(saved.capture());
        SysAuditLog entry = saved.getValue();
        assertThat(entry.getRequestPath()).hasSize(512).isEqualTo(path.substring(0, 512));
        assertThat(entry.getDetail()).isEqualTo("httpStatus=200");
        assertThat(entry.getChildId()).isEqualTo(123L);
        assertThat(entry.getIp()).isEqualTo("192.0.2.7");
        assertThat(entry.toString()).doesNotContain("secret-api-key", "secret-bearer", "secret-query",
                "private-query-data", "secret-body", "private-child-data", "forged-proxy-ip");
    }

    @Test
    void unavailableAuditStorageDoesNotFailTheBusinessRequest() {
        doThrow(new IllegalStateException("audit storage unavailable")).when(mapper).insert(any(SysAuditLog.class));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/agent/me");

        assertThatCode(() -> service.record(key, 7L, request, 200)).doesNotThrowAnyException();

        verify(mapper).insert(any(SysAuditLog.class));
    }
}
