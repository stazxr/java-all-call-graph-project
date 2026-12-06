package demo.lineage.bootstrap;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication(scanBasePackages = "demo.lineage")
@MapperScan("demo.lineage.mapper")
@EnableFeignClients(basePackages = "demo.lineage.interfaces.feign")
public class LineageDemoApplication {
    public static void main(String[] args) {
        SpringApplication.run(LineageDemoApplication.class, args);
    }
}
