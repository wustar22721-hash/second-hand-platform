package com.secondhand;

import com.secondhand.common.config.AppProperties;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 二手交易平台主启动类
 */
@SpringBootApplication
@MapperScan("com.secondhand.**.mapper")
@EnableScheduling
@EnableConfigurationProperties(AppProperties.class)
public class SecondHandApplication {

    public static void main(String[] args) {
        SpringApplication.run(SecondHandApplication.class, args);
    }

}
