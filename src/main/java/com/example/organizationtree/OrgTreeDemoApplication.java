package com.example.organizationtree;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@EnableCaching
@MapperScan("com.example.organizationtree.mapper")
@SpringBootApplication
public class OrgTreeDemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrgTreeDemoApplication.class, args);
    }
}
