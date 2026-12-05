package com.familygrowth.system.auth.controller;
import com.familygrowth.common.api.ApiResponse;import com.familygrowth.integration.feishu.FeishuBindCodeView;import com.familygrowth.integration.feishu.FeishuBindingService;import com.familygrowth.system.auth.dto.*;import com.familygrowth.system.auth.service.AuthService;import com.familygrowth.system.auth.vo.TokenResponse;import com.familygrowth.system.user.vo.UserView;import io.swagger.v3.oas.annotations.*;import io.swagger.v3.oas.annotations.tags.Tag;import jakarta.servlet.http.HttpServletRequest;import jakarta.validation.Valid;import lombok.RequiredArgsConstructor;import org.springframework.web.bind.annotation.*;
@Tag(name="Authentication") @RestController @RequestMapping("/api/v1/auth") @RequiredArgsConstructor public class AuthController {private final AuthService service;private final FeishuBindingService feishuBinding;
 @Operation(summary="注册")@PostMapping("/register")public ApiResponse<TokenResponse> register(@Valid @RequestBody RegisterRequest r,HttpServletRequest request){return ApiResponse.success(service.register(r,request));}
 @Operation(summary="登录")@PostMapping("/login")public ApiResponse<TokenResponse> login(@Valid @RequestBody LoginRequest r,HttpServletRequest request){return ApiResponse.success(service.login(r,request));}
 @Operation(summary="刷新令牌")@PostMapping("/refresh")public ApiResponse<TokenResponse> refresh(@Valid @RequestBody RefreshRequest r,HttpServletRequest request){return ApiResponse.success(service.refresh(r.refreshToken(),request));}
 @Operation(summary="注销 Refresh Token")@PostMapping("/logout")public ApiResponse<Void> logout(@Valid @RequestBody RefreshRequest r){service.logout(r.refreshToken());return ApiResponse.success();}
 @Operation(summary="当前账号")@GetMapping("/me")public ApiResponse<UserView> me(){return ApiResponse.success(service.me());}
 @PutMapping("/me/contacts")
 public ApiResponse<UserView> updateContacts(@Valid @RequestBody ContactRequest request) {
     return ApiResponse.success(service.updateContacts(request));
 }

 @Operation(summary="修改当前账号密码")
 @PutMapping("/me/password")
 public ApiResponse<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
     service.changePassword(request);
     return ApiResponse.success();
 }
 @Operation(summary="生成飞书一次性绑定码")@PostMapping("/me/feishu-bind-code")public ApiResponse<FeishuBindCodeView> feishuBindCode(){return ApiResponse.success(feishuBinding.createCode());}
}
