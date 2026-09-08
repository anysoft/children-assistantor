package com.familygrowth.system.auth.vo;import com.familygrowth.system.user.vo.UserView;public record TokenResponse(String accessToken,String refreshToken,long expiresIn,UserView user){}
