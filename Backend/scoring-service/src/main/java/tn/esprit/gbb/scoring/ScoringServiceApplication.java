package tn.esprit.gbb.scoring;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@EnableFeignClients
@SpringBootApplication
public class ScoringServiceApplication {
    public static void main(String[] args) { SpringApplication.run(ScoringServiceApplication.class, args); }
}
