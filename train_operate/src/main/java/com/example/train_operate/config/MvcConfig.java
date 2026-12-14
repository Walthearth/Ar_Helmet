package com.example.train_operate.config;//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by FernFlower decompiler)
//



import com.example.train_operate.util.LoginInterceptor;
import com.example.train_operate.util.RefreshTokenInterceptor;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;


@Configuration
public class MvcConfig implements WebMvcConfigurer {
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/train_operate_file/**")
                .addResourceLocations("file:///C:/train_operate_file/");
    }

    public void addInterceptors(InterceptorRegistry registry) {
        // TODO 登录拦截器
        registry.addInterceptor(new LoginInterceptor())
                .addPathPatterns("/user/**","/cabinet/**","/electric/**","/experiment/**","/host/**","/network/**"
                        ,"/meetingInfo/**","/upload/**","/meetingInfo/**","/signaling/**","/upload/**","/task/**"
                        ,"/CentralizedMaintenanceGuidelines/**","/DailyInspectionJudgment/**","/FaultDiagnosisInstruction/**"
                        ,"/ai/**")
                .excludePathPatterns(
                        "/user/login",
                        "/user/register",
                        "/doc.html",
                        "/v3/api-docs"
                ).order(1);
        // 调整拦截器的执行顺序（值越大越后执行）
        // token刷新拦截器
        registry.addInterceptor(new RefreshTokenInterceptor(stringRedisTemplate)).addPathPatterns("/**")
                .order(0);
    }
}
