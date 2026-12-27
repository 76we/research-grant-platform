package cn.we.grant.admin;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "cn.we.grant")
public class GrantAdminApplication {
    public static void main(String[] args) {
        SpringApplication.run(GrantAdminApplication.class, args);
    }
}
