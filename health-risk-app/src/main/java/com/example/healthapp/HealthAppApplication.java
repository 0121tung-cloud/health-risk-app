package com.example.healthapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 整個程式的「電源開關」。
 * 執行這個 main() 方法，Spring Boot 就會：
 *   1. 啟動一個內建的網頁伺服器（預設 port 8080）
 *   2. 連線到 SQLite 資料庫，並依照 schema.sql 建立資料表
 *   3. 把 src/main/resources/static 底下的網頁檔案發布出去
 *   4. 掃描所有 @RestController，把 API 路由註冊好
 */
@SpringBootApplication
public class HealthAppApplication {
    public static void main(String[] args) {
        SpringApplication.run(HealthAppApplication.class, args);
    }
}
