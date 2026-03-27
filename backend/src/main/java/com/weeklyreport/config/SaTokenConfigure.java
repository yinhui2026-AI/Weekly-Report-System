package com.weeklyreport.config;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.stp.StpUtil;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;


@Configuration
public class SaTokenConfigure implements WebMvcConfigurer {
    
    // 注册 Sa-Token 的拦截器
    @Override
    public void addInterceptors(@org.springframework.lang.NonNull InterceptorRegistry registry) {
        // 注册 Sa-Token 路由拦截器
        registry.addInterceptor(new SaInterceptor(handler -> {
            // 登录校验
            SaRouter.match("/api/v1/**").check(r -> StpUtil.checkLogin());
            // 角色校验
            SaRouter.match("/api/v1/admin/**").check(r -> StpUtil.checkRole("ADMIN"));
        })).addPathPatterns("/**")
           .excludePathPatterns("/api/v1/auth/**", "/api/v1/diag/**");
    }
}
