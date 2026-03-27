package com.weeklyreport.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.weeklyreport.common.ApiResult;
import com.weeklyreport.entity.SysFieldConfig;
import com.weeklyreport.entity.SysUser;
import com.weeklyreport.mapper.SysFieldConfigMapper;
import com.weeklyreport.mapper.SysUserMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 管理后台专属接口（强制鉴权 ADMIN 角色）
 */
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@SaCheckRole("ADMIN") // 注解层面的双重保险验证
public class AdminController {

    private final SysUserMapper sysUserMapper;
    private final SysFieldConfigMapper sysFieldConfigMapper;

    @GetMapping("/users")
    public ApiResult<List<SysUser>> getAllUsers() {
        return ApiResult.ok(sysUserMapper.selectList(null));
    }

    @PutMapping("/users/{userId}/role")
    public ApiResult<String> changeUserRole(@PathVariable Long userId, @RequestBody RoleUpdateRequest request) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            return ApiResult.fail(400, "用户不存在");
        }
        user.setRoleType(request.getRoleType());
        sysUserMapper.updateById(user);
        return ApiResult.ok("角色修改成功");
    }

    @GetMapping("/fields")
    public ApiResult<List<SysFieldConfig>> getAllFields() {
        return ApiResult.ok(sysFieldConfigMapper.selectList(null));
    }

    @PutMapping("/fields/{id}")
    public ApiResult<String> updateFieldVisibility(@PathVariable Long id, @RequestBody FieldVisibilityRequest request) {
        SysFieldConfig config = sysFieldConfigMapper.selectById(id);
        if (config == null) {
            return ApiResult.fail(400, "字段配置不存在");
        }
        config.setIsVisible(request.getIsVisible());
        sysFieldConfigMapper.updateById(config);
        return ApiResult.ok("字段可见性更新成功");
    }

    @Data
    public static class RoleUpdateRequest {
        private String roleType; // "EMPLOYEE", "LEADER", "ADMIN"
    }

    @Data
    public static class FieldVisibilityRequest {
        private Integer isVisible; // 1 or 0
    }
}
