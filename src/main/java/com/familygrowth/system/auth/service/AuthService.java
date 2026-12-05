package com.familygrowth.system.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.common.exception.*;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.auth.dto.*;import com.familygrowth.system.auth.vo.TokenResponse;
import com.familygrowth.system.security.*;import com.familygrowth.system.user.entity.*;import com.familygrowth.system.user.mapper.*;import com.familygrowth.system.user.service.UserAccountService;import com.familygrowth.system.user.vo.UserView;
import jakarta.servlet.http.HttpServletRequest;import lombok.RequiredArgsConstructor;import org.springframework.dao.DuplicateKeyException;import org.springframework.security.crypto.password.PasswordEncoder;import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;import org.springframework.util.StringUtils;
import java.nio.charset.StandardCharsets;import java.security.MessageDigest;import java.time.*;import java.util.*;

@Service @RequiredArgsConstructor public class AuthService {
 private final SysUserMapper userMapper;private final AuthRefreshTokenMapper tokenMapper;private final UserAccountService users;private final PasswordEncoder passwords;private final JwtService jwt;private final AuthProperties props;private final AuditService audit;
 @Transactional public TokenResponse register(RegisterRequest r,HttpServletRequest request){SysUser user=new SysUser();user.setUsername(r.username().trim());user.setPasswordHash(passwords.encode(r.password()));user.setNickname(StringUtils.hasText(r.nickname())?r.nickname().trim():r.username().trim());user.setEmail(blankToNull(r.email()));user.setPhone(blankToNull(r.phone()));user.setStatus("ACTIVE");try{userMapper.insert(user);}catch(DuplicateKeyException e){throw new DataConflictException("用户名、手机号或邮箱已被使用");}TokenResponse response=issue(user,request);audit.recordAs(user.getId(),"REGISTER","SYS_USER",user.getId(),null,"username="+user.getUsername());return response;}
 @Transactional public TokenResponse login(LoginRequest r,HttpServletRequest request){SysUser user=users.findByLogin(r.username().trim());if(user==null||!passwords.matches(r.password(),user.getPasswordHash()))throw new UnauthorizedException("用户名或密码错误");if(!"ACTIVE".equals(user.getStatus()))throw new UnauthorizedException("账号已停用");user.setLastLoginAt(LocalDateTime.now());user.setLastLoginIp(AuditService.clientIp(request));userMapper.updateById(user);TokenResponse response=issue(user,request);audit.recordAs(user.getId(),"LOGIN","SYS_USER",user.getId(),null,"username="+user.getUsername());return response;}
 @Transactional public TokenResponse refresh(String refreshToken,HttpServletRequest request){String hash=hash(refreshToken);AuthRefreshToken stored=tokenMapper.selectOne(new LambdaQueryWrapper<AuthRefreshToken>().eq(AuthRefreshToken::getTokenHash,hash).last("LIMIT 1"));LocalDateTime now=LocalDateTime.now();if(stored==null||stored.getRevokedAt()!=null||!stored.getExpiresAt().isAfter(now))throw new UnauthorizedException("Refresh Token 无效或已过期");AuthRefreshToken patch=new AuthRefreshToken();patch.setRevokedAt(now);int revoked=tokenMapper.update(patch,new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<AuthRefreshToken>().eq("id",stored.getId()).isNull("revoked_at").gt("expires_at",now));if(revoked!=1)throw new UnauthorizedException("Refresh Token 已被使用");return issue(users.get(stored.getUserId()),request);}
 @Transactional public void logout(String refreshToken){AuthRefreshToken stored=tokenMapper.selectOne(new LambdaQueryWrapper<AuthRefreshToken>().eq(AuthRefreshToken::getTokenHash,hash(refreshToken)).last("LIMIT 1"));if(stored!=null&&stored.getRevokedAt()==null){stored.setRevokedAt(LocalDateTime.now());tokenMapper.updateById(stored);}}
 public UserView me(){return users.view(SecurityUtils.currentUser().id());}
 @Transactional
 public UserView updateContacts(ContactRequest request) {
     long userId = SecurityUtils.currentUser().id();
     String phone = blankToNull(request.phone());
     if (phone != null && userMapper.exists(new LambdaQueryWrapper<SysUser>()
             .eq(SysUser::getUsername, phone).ne(SysUser::getId, userId))) {
         throw new DataConflictException("手机号或邮箱已被使用");
     }
     try {
         userMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<SysUser>()
                 .eq(SysUser::getId, userId)
                 .set(SysUser::getPhone, phone)
                 .set(SysUser::getEmail, blankToNull(request.email())));
     } catch (DuplicateKeyException conflict) {
         throw new DataConflictException("手机号或邮箱已被使用");
     }
     audit.recordAs(userId, "UPDATE_CONTACTS", "SYS_USER", userId, null, null);
     return users.view(userId);
 }
 @Transactional
 public void changePassword(ChangePasswordRequest request) {
     long userId = SecurityUtils.currentUser().id();
     SysUser user = users.get(userId);
     if (request.currentPassword().getBytes(StandardCharsets.UTF_8).length > 72
             || !passwords.matches(request.currentPassword(), user.getPasswordHash())) {
         throw new BusinessException("当前密码不正确");
     }
     if (request.newPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
         throw new BusinessException("新密码不能超过 72 个 UTF-8 字节");
     }
     if (request.currentPassword().equals(request.newPassword())) {
         throw new BusinessException("新密码必须与当前密码不同");
     }
     int updated = userMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<SysUser>()
             .eq(SysUser::getId, userId)
             .eq(SysUser::getPasswordHash, user.getPasswordHash())
             .set(SysUser::getPasswordHash, passwords.encode(request.newPassword())));
     if (updated != 1) throw new DataConflictException("密码已变更，请重新登录");
     tokenMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<AuthRefreshToken>()
             .eq(AuthRefreshToken::getUserId, userId)
             .isNull(AuthRefreshToken::getRevokedAt)
             .set(AuthRefreshToken::getRevokedAt, LocalDateTime.now()));
     audit.recordAs(userId, "CHANGE_PASSWORD", "SYS_USER", userId, null, null);
 }
 private TokenResponse issue(SysUser user,HttpServletRequest request){CurrentUser principal=users.principal(user.getId());String raw=randomToken();AuthRefreshToken stored=new AuthRefreshToken();stored.setUserId(user.getId());stored.setTokenHash(hash(raw));stored.setExpiresAt(LocalDateTime.now().plus(props.refreshTtl()));stored.setCreatedIp(AuditService.clientIp(request));stored.setCreatedAt(LocalDateTime.now());tokenMapper.insert(stored);return new TokenResponse(jwt.createAccessToken(principal),raw,jwt.expiresInSeconds(),UserView.of(user,principal.platformRoles()));}
 private String randomToken(){byte[] bytes=new byte[48];new java.security.SecureRandom().nextBytes(bytes);return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);}
 private String hash(String value){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
 private String blankToNull(String s){return StringUtils.hasText(s)?s.trim():null;}
}
