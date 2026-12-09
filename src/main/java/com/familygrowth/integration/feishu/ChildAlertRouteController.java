package com.familygrowth.integration.feishu;

import com.familygrowth.common.api.ApiResponse;
import com.familygrowth.common.exception.ForbiddenException;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.enums.ChildMemberRole;
import com.familygrowth.member.service.ChildPermissionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/children/{childId}/alert-route")
@RequiredArgsConstructor
class ChildAlertRouteController {
    private final ChildPermissionService permissions;
    private final ChildAlertRoutes routes;

    private final ChildCommandBots bots;

    record TestReminder(@jakarta.validation.constraints.NotNull
                        @jakarta.validation.constraints.Pattern(regexp="oc_[a-zA-Z0-9_-]{1,100}") String chatId) {}

    @PostMapping("/test")
    ApiResponse<Void> test(@PathVariable long childId, @Valid @RequestBody TestReminder request) {
        requireOwner(childId);
        var bot = bots.requireAlertChat(childId, request.chatId());
        bots.client(bot).sendTestPickupReminder(childId, request.chatId());
        return ApiResponse.success();
    }

    private void requireOwner(long childId) {
        if (permissions.require(childId, ChildAction.MANAGE_ALERT).getMemberRole() != ChildMemberRole.CHILD_OWNER)
            throw new ForbiddenException("仅儿童 owner 可以管理群告警");
    }

    @GetMapping
    ApiResponse<ChildAlertRoutes.View> get(@PathVariable long childId) {
        requireOwner(childId);
        return ApiResponse.success(routes.view(childId));
    }

    @PutMapping
    ApiResponse<ChildAlertRoutes.View> save(@PathVariable long childId, @Valid @RequestBody ChildAlertRoutes.Change change) {
        requireOwner(childId);
        routes.save(childId, change);
        return ApiResponse.success(routes.view(childId));
    }
}
