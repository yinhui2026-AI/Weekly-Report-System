package com.weeklyreport.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.weeklyreport.entity.SysUser;
import com.weeklyreport.mapper.SysUserMapper;
import com.weeklyreport.service.SysUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SysUserServiceImpl implements SysUserService {

    private final SysUserMapper sysUserMapper;

    @Override
    public void register(SysUser dto) {
        SysUser existing = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, dto.getUsername())
        );
        if (existing != null) {
            throw new RuntimeException("该名字已经注册，请输入不同的名字或直接登录");
        }
        // 简单模拟存储，实际应加密
        SysUser newUser = new SysUser()
                .setUsername(dto.getUsername())
                .setEmail(dto.getEmail())
                .setPassword(dto.getPassword())
                .setRoleType("EMPLOYEE");
        sysUserMapper.insert(newUser);
    }

    @Override
    public String login(String username, String password) {
        SysUser user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username)
        );
        if (user == null || !user.getPassword().equals(password)) {
            throw new RuntimeException("名字或密码错误");
        }
        // Sa-Token 登录，以用户ID为标识
        StpUtil.login(user.getId());
        return StpUtil.getTokenValue();
    }
}
