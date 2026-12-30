package com.rubiks.solver;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseUrlTest {

    @AfterEach
    void clear() {
        System.clearProperty("spring.datasource.url");
        System.clearProperty("spring.datasource.username");
        System.clearProperty("spring.datasource.password");
    }

    @Test
    void renderStyleUrlBecomesJdbcSettings() {
        RubiksSolverApplication.useDatabaseUrlIfPresent("postgresql://rubiks:p%40ss@dpg-abc-a/rubiks");
        assertEquals("jdbc:postgresql://dpg-abc-a/rubiks", System.getProperty("spring.datasource.url"));
        assertEquals("rubiks", System.getProperty("spring.datasource.username"));
        assertEquals("p@ss", System.getProperty("spring.datasource.password"));
    }

    @Test
    void portAndQueryAreKept() {
        RubiksSolverApplication.useDatabaseUrlIfPresent("postgres://u:pw@db.example.com:5433/app?sslmode=require");
        assertEquals("jdbc:postgresql://db.example.com:5433/app?sslmode=require", System.getProperty("spring.datasource.url"));
    }

    @Test
    void noUrlLeavesLocalDatabase() {
        RubiksSolverApplication.useDatabaseUrlIfPresent(null);
        assertNull(System.getProperty("spring.datasource.url"));
    }
}
