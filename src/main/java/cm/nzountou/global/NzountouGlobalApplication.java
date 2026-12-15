package cm.nzountou.global;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class NzountouGlobalApplication {

    public static void main(String[] args) {
        SpringApplication.run(NzountouGlobalApplication.class, args);
    }
}
