package com.jobportal.backend.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/system")
public class DatabaseInfoController {

    @Value("${app.environment}")
    private String environment;

    @Autowired
    private DataSource dataSource;

    @GetMapping("/database-info")
    public ResponseEntity<Map<String, Object>> getDatabaseInfo() {
        Map<String, Object> response = new HashMap<>();

        response.put("environment", environment);
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            response.put("status", "CONNECTED");
            response.put("databaseType", metaData.getDatabaseProductName());
            response.put("productVersion", metaData.getDatabaseProductVersion());
            response.put("driverName", metaData.getDriverName());
            response.put("databaseName", connection.getCatalog());
        } catch (java.sql.SQLException e) {
            response.put("status", "DISCONNECTED");
        }
        return ResponseEntity.ok(response);
    }
}
