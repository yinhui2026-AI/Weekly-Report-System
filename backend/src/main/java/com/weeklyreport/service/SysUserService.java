package com.weeklyreport.service;

import com.weeklyreport.entity.SysUser;

public interface SysUserService {
    void register(SysUser user);
    String login(String username, String password);
}
