package com.example.train_operate;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@MapperScan("com.example.train_operate.mapper")
public class TrainOperateApplication{

    public static void main(String[] args) {
        SpringApplication.run(TrainOperateApplication.class, args);
    }

//    /**
//     * （本地部署时需要修改）
//     * 将Web项目打包成war包部署到外部tomcat运行时需要改变启动方式
//     */
//    protected SpringApplicationBuilder configure(SpringApplicationBuilder builder){
//        return builder.sources(TrainOperateApplication.class);
//    }
}
