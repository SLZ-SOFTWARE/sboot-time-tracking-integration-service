package com.example.timetracking.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;

class ProductionProfileConfigurationTest {

    @Test
    void productionProfileRequiresExternalPostgresAndSecullumConfiguration() throws IOException {
        var sources = new YamlPropertySourceLoader().load(
                "application-prod", new ClassPathResource("application-prod.yaml"));
        PropertySource<?> properties = sources.getFirst();

        assertThat(properties.getProperty("spring.datasource.url")).isEqualTo("${DB_URL}");
        assertThat(properties.getProperty("spring.datasource.username")).isEqualTo("${DB_USERNAME}");
        assertThat(properties.getProperty("spring.datasource.password")).isEqualTo("${DB_PASSWORD}");
        assertThat(properties.getProperty("secullum.base-url")).isEqualTo("${SECULLUM_BASE_URL}");
    }

    @Test
    void productionProfileKeepsFlywayAuthoritativeAndDisablesH2Console() throws IOException {
        var sources = new YamlPropertySourceLoader().load(
                "application-prod", new ClassPathResource("application-prod.yaml"));
        PropertySource<?> properties = sources.getFirst();

        assertThat(properties.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
        assertThat(properties.getProperty("spring.flyway.enabled")).isEqualTo(true);
        assertThat(properties.getProperty("spring.h2.console.enabled")).isEqualTo(false);
        assertThat(properties.getProperty("spring.jpa.show-sql")).isEqualTo(false);
    }
}
