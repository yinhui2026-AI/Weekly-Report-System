package com.weeklyreport.config;

import cn.dev33.satoken.stp.StpInterface;
import com.weeklyreport.entity.SysUser;
import com.weeklyreport.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 自定义权限验证接口扩展
 */
@Component
@RequiredArgsConstructor
public class StpInterfaceImpl implements StpInterface {

    private final SysUserMapper sysUserMapper;

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        // 本系统暂未细化到权限码，返回空列表即可
        return new ArrayList<>();
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        List<String> list = new ArrayList<>();
        SysUser user = sysUserMapper.selectById(Long.parseLong(loginId.toString()));
        if (user != null && user.getRoleType() != null) {
            list.add(user.getRoleType());
        }
        return list;
    }
}
