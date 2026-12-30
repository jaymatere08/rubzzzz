package com.rubiks.solver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

@SpringBootApplication
public class RubiksSolverApplication {

    public static void main(String[] args) {
        useDatabaseUrlIfPresent(System.getenv("DATABASE_URL"));
        SpringApplication.run(RubiksSolverApplication.class, args);
    }

    /**
     * Hosting platforms such as Render provide the database as one URL,
     * postgresql://user:password@host:port/database. Spring needs a JDBC URL plus
     * a separate username and password, so split it. Without DATABASE_URL the app
     * keeps using the local H2 file database from application.properties.
     */
    static void useDatabaseUrlIfPresent(String databaseUrl) {
        if (databaseUrl == null || databaseUrl.isBlank()) return;
        URI uri = URI.create(databaseUrl.trim());
        String scheme = uri.getScheme();
        if (!"postgres".equals(scheme) && !"postgresql".equals(scheme)) return;

        String port = uri.getPort() > 0 ? ":" + uri.getPort() : "";
        String jdbcUrl = "jdbc:postgresql://" + uri.getHost() + port + uri.getRawPath()
                + (uri.getRawQuery() != null ? "?" + uri.getRawQuery() : "");
        System.setProperty("spring.datasource.url", jdbcUrl);

        String userInfo = uri.getRawUserInfo();
        if (userInfo != null) {
            int colon = userInfo.indexOf(':');
            String user = colon >= 0 ? userInfo.substring(0, colon) : userInfo;
            System.setProperty("spring.datasource.username", URLDecoder.decode(user, StandardCharsets.UTF_8));
            if (colon >= 0) {
                System.setProperty("spring.datasource.password",
                        URLDecoder.decode(userInfo.substring(colon + 1), StandardCharsets.UTF_8));
            }
        }
    }
}
