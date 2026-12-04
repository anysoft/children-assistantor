package com.familygrowth.integration.feishu;

import com.familygrowth.common.api.ApiResponse;
import com.familygrowth.system.security.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/children/{child}/command-bot")
@RequiredArgsConstructor
class ChildCommandBotController {
    private final ChildCommandBots bots;

    @GetMapping
    ApiResponse<ChildCommandBots.View> get(@PathVariable long child) {
        bots.owner(child);
        var bot=bots.find(child);
        return ApiResponse.success(bot==null?null:bot.view());
    }

    @PutMapping
    ApiResponse<ChildCommandBots.View> save(@PathVariable long child,@RequestBody @Valid ChildCommandBots.Change change) {
        return ApiResponse.success(bots.save(child,change));
    }

    @PostMapping("/bind-code")
    ApiResponse<String> bindCode(@PathVariable long child) {
        return ApiResponse.success(bots.issue(child,SecurityUtils.currentUser().id()));
    }
}
