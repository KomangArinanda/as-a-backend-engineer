package lab.idp.bayar;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.resilience.annotation.EnableResilientMethods;

@SpringBootApplication
@EnableResilientMethods
public class BayarApplication {
    public static void main(String[] args) {
        SpringApplication.run(BayarApplication.class, args);
    }
}
