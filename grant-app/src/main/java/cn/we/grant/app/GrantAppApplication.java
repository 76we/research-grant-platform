package cn.we.grant.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "cn.we.grant")
public class GrantAppApplication {
    public static void main(String[] args) {
        SpringApplication.run(GrantAppApplication.class, args);
    }
}
