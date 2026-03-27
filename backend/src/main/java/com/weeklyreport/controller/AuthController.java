package com.weeklyreport.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.weeklyreport.common.ApiResult;
import com.weeklyreport.entity.SysUser;
import com.weeklyreport.mapper.SysUserMapper;
import com.weeklyreport.service.SysUserService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final SysUserService sysUserService;
    private final SysUserMapper sysUserMapper;

    @PostMapping("/register")
    public ApiResult<String> register(@RequestBody SysUser user) {
        sysUserService.register(user);
        return ApiResult.ok("注册成功");
    }

    @PostMapping("/login")
    public ApiResult<LoginResponse> login(@RequestBody LoginRequest request) {
        String token = sysUserService.login(request.getUsername(), request.getPassword());
        SysUser user = sysUserMapper.selectOne(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, request.getUsername())
        );
        LoginResponse response = new LoginResponse();
        response.setToken(token);
        response.setRoleType(user.getRoleType());
        response.setUsername(user.getUsername());
        return ApiResult.ok(response);
    }

    @PostMapping("/logout")
    public ApiResult<String> logout() {
        StpUtil.logout();
        return ApiResult.ok("退出成功");
    }

    @Data
    public static class LoginRequest {
        private String username;
        private String password;
    }

    @Data
    public static class LoginResponse {
        private String token;
        private String roleType;
        private String username;
    }
}
