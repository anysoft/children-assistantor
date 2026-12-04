package com.familygrowth.system.apikey.controller;

import com.familygrowth.common.api.ApiResponse;
import com.familygrowth.system.apikey.ApiKeyScope;
import com.familygrowth.system.apikey.dto.CreateApiKeyRequest;
import com.familygrowth.system.apikey.service.ApiKeyService;
import com.familygrowth.system.apikey.vo.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import com.familygrowth.system.apikey.dto.ApiKeyPermissions;
import java.util.List;

@Tag(name = "API Key Management")
@RestController
@RequestMapping("/api/v1/me/api-keys")
@RequiredArgsConstructor
public class ApiKeyController {
    private final ApiKeyService service;

    @GetMapping
    public ApiResponse<List<ApiKeyView>> list(HttpServletResponse response) {
        noStore(response);
        return ApiResponse.success(service.list());
    }

    @GetMapping("/scopes")
    public ApiResponse<List<ApiKeyScope.ScopeView>> scopes() {
        return ApiResponse.success(service.options());
    }

    @PostMapping
    public ApiResponse<CreatedApiKey> create(@Valid @RequestBody CreateApiKeyRequest request, HttpServletResponse response) {
        noStore(response);
        return ApiResponse.success(service.create(request));
    }

    @PutMapping("/{id}/permissions")
    public ApiResponse<Void> updatePermissions(@PathVariable long id, @Valid @RequestBody ApiKeyPermissions request) {
        service.updatePermissions(id, request);
        return ApiResponse.success();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> revoke(@PathVariable long id) {
        service.revoke(id);
        return ApiResponse.success();
    }

    private void noStore(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Pragma", "no-cache");
    }
}
