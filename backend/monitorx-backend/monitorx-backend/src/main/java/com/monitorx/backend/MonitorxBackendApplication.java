package com.monitorx.backend;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MonitorxBackendApplication {

    public static void main(String[] args) {

        // Temporary database diagnostic before Hibernate startup
        try {
            String url = System.getenv("MONITORX_DB_URL");
            String username = System.getenv("MONITORX_DB_USERNAME");
            String password = System.getenv("MONITORX_DB_PASSWORD");

            System.out.println("========== DATABASE DIAGNOSTIC START ==========");

            try (Connection connection =
                    DriverManager.getConnection(url, username, password)) {

                System.out.println("JDBC URL: " + connection.getMetaData().getURL());
                System.out.println("Database User: " + connection.getMetaData().getUserName());
                System.out.println("Catalog: " + connection.getCatalog());

                try (Statement statement = connection.createStatement();
                     ResultSet rs = statement.executeQuery(
                             "SELECT DATABASE(), @@hostname, @@port")) {

                    if (rs.next()) {
                        System.out.println("Database: " + rs.getString(1));
                        System.out.println("Hostname: " + rs.getString(2));
                        System.out.println("Port: " + rs.getString(3));
                    }
                }

                try (Statement statement = connection.createStatement();
                     ResultSet rs = statement.executeQuery(
                             "SELECT TABLE_SCHEMA, TABLE_NAME, COLUMN_NAME " +
                             "FROM INFORMATION_SCHEMA.COLUMNS " +
                             "WHERE TABLE_NAME = 'api_schema_snapshots' " +
                             "ORDER BY TABLE_SCHEMA, ORDINAL_POSITION")) {

                    while (rs.next()) {
                        System.out.println(
                                "Schema: " + rs.getString(1)
                                + " | Table: " + rs.getString(2)
                                + " | Column: " + rs.getString(3));
                    }
                }
            }

            System.out.println("========== DATABASE DIAGNOSTIC END ==========");

        } catch (Exception e) {
            System.err.println("DATABASE DIAGNOSTIC FAILED: " + e.getMessage());
        }

        SpringApplication.run(MonitorxBackendApplication.class, args);
    }
}