package com.gemsquora;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import java.util.TimeZone;

@SpringBootApplication
@org.springframework.scheduling.annotation.EnableScheduling
public class GemsQuoraApplication {
    public static void main(String[] args) {
        // PostgreSQL receives the JVM timezone during connection setup. UTC avoids host-specific aliases.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(GemsQuoraApplication.class, args);
    }
}
