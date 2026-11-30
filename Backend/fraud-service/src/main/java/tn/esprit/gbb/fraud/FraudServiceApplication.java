package tn.esprit.gbb.fraud;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@EnableFeignClients
@SpringBootApplication
public class FraudServiceApplication {
    public static void main(String[] args) { SpringApplication.run(FraudServiceApplication.class, args); }
}
