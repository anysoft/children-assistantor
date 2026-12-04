package com.familygrowth.system.apikey.agent;

import com.familygrowth.common.api.ApiResponse;
import com.familygrowth.system.apikey.ApiKeyScope.ScopeView;
import com.familygrowth.system.apikey.catalog.AgentOperations;
import com.familygrowth.system.security.SecurityUtils;
import com.familygrowth.system.user.service.UserAccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class AgentCapabilitiesController {
    private final UserAccountService users;

    @GetMapping("/api/v1/agent/capabilities")
    public ApiResponse<List<ScopeView>> capabilities() {
        var key = SecurityUtils.currentApiKey();
        var authorities = users.authorities(SecurityUtils.currentUser().id());
        return ApiResponse.success(AgentOperations.all().stream().filter(op -> key.scopes().contains(op.code()))
                .filter(op -> (key.accountWide() || !op.accountOnly()) && op.available(authorities))
                .map(AgentOperations.Operation::view).toList());
    }
}
