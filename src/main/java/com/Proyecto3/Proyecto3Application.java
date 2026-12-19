package com.Proyecto3;

import org.springframework.boot.SpringApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class Proyecto3Application {
    // La demostración siempre crea su propia base en memoria, aunque haya otra URL en el entorno.
    @Bean(destroyMethod = "shutdown")
    @Profile("!mysql")
    EmbeddedDatabase demoDataSource() {
        return new EmbeddedDatabaseBuilder().generateUniqueName(true)
                .setType(EmbeddedDatabaseType.H2).build();
    }

    public static void main(String[] args) {
        SpringApplication.run(Proyecto3Application.class, args);
    }
}
