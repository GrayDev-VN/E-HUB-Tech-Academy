package com.ehub.test;

import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;

import java.net.URI;

public class IsolatedDatabaseInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    @Override
    public void initialize(ConfigurableApplicationContext context) {
        var environment = context.getEnvironment();
        requireIsolatedDatabase(environment.getProperty("spring.datasource.url"));
        String hikariUrl = environment.getProperty("spring.datasource.hikari.jdbc-url");
        if (hikariUrl != null) requireIsolatedDatabase(hikariUrl);
    }

    private void requireIsolatedDatabase(String url) {
        if (url != null && url.startsWith("jdbc:postgresql://")) {
            try {
                URI uri = URI.create(url.substring("jdbc:".length()));
                String database = uri.getPath();
                if (uri.getHost() != null && database != null
                        && database.matches("/ehub_refactor_test(?:_[a-z0-9_]+)?")) {
                    return;
                }
            } catch (IllegalArgumentException ignored) {
                // Do not expose the supplied connection string in test logs.
            }
        }
        throw new IllegalStateException("Spring integration tests require an isolated ehub_refactor_test database. "
                + "Run scripts/Test-Local.ps1 to provision the test services.");
    }
}
