package com.monitorx.backend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.monitorx.backend.dto.ApiTestRequest;
import com.monitorx.backend.dto.ApiTestResponse;
import com.monitorx.backend.service.ApiTestingService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/tester")
public class ApiTestingController {

    private final ApiTestingService apiTestingService;

    public ApiTestingController(ApiTestingService apiTestingService) {
        this.apiTestingService = apiTestingService;
    }

    @PostMapping("/send")
    public ResponseEntity<ApiTestResponse> sendRequest(
            @Valid @RequestBody ApiTestRequest request) throws Exception {

        ApiTestResponse response =
                apiTestingService.executeRequest(request);

        return ResponseEntity.ok(response);
    }
}