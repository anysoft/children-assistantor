package com.familygrowth.system.auth.controller;
import com.familygrowth.common.api.ApiResponse;import com.familygrowth.system.auth.dto.*;import com.familygrowth.system.auth.service.AuthService;import com.familygrowth.system.auth.vo.TokenResponse;import com.familygrowth.system.user.vo.UserView;import io.swagger.v3.oas.annotations.*;import io.swagger.v3.oas.annotations.tags.Tag;import jakarta.servlet.http.HttpServletRequest;import jakarta.validation.Valid;import lombok.RequiredArgsConstructor;import org.springframework.web.bind.annotation.*;
@Tag(name="Authentication") @RestController @RequestMapping("/api/v1/auth") @RequiredArgsConstructor public class AuthController {private final AuthService service;
 @Operation(summary="注册")@PostMapping("/register")public ApiResponse<TokenResponse> register(@Valid @RequestBody RegisterRequest r,HttpServletRequest request){return ApiResponse.success(service.register(r,request));}
 @Operation(summary="登录")@PostMapping("/login")public ApiResponse<TokenResponse> login(@Valid @RequestBody LoginRequest r,HttpServletRequest request){return ApiResponse.success(service.login(r,request));}
 @Operation(summary="刷新令牌")@PostMapping("/refresh")public ApiResponse<TokenResponse> refresh(@Valid @RequestBody RefreshRequest r,HttpServletRequest request){return ApiResponse.success(service.refresh(r.refreshToken(),request));}
 @Operation(summary="注销 Refresh Token")@PostMapping("/logout")public ApiResponse<Void> logout(@Valid @RequestBody RefreshRequest r){service.logout(r.refreshToken());return ApiResponse.success();}
 @Operation(summary="当前账号")@GetMapping("/me")public ApiResponse<UserView> me(){return ApiResponse.success(service.me());}
 @Operation(summary="绑定飞书 Open ID")@PutMapping("/me/feishu")public ApiResponse<UserView> bindFeishu(@Valid @RequestBody FeishuBindRequest r){return ApiResponse.success(service.bindFeishu(r.openId()));}
}
