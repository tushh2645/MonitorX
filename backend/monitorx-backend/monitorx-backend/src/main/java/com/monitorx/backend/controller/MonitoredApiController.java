package com.monitorx.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.validation.annotation.Validated;

import com.monitorx.backend.dto.MonitoredApiRequest;
import com.monitorx.backend.entity.MonitoredApi;
import com.monitorx.backend.service.MonitoredApiService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/monitored")
@Validated
public class MonitoredApiController {

    private final MonitoredApiService service;

    public MonitoredApiController(MonitoredApiService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MonitoredApi addApi(
            @Valid @RequestBody MonitoredApiRequest request) {

        MonitoredApi api = new MonitoredApi();

        api.setName(request.getName());
        api.setUrl(request.getUrl());
        api.setMethod(request.getMethod());

        return service.addApi(api);
    }

    @GetMapping
    public List<MonitoredApi> getAllApis() {
        return service.getAllApisForCurrentUser();
    }

    @GetMapping("/{id}")
    public MonitoredApi getApiById(
            @PathVariable @Positive Long id) {

        MonitoredApi api = service.getApiByIdForCurrentUser(id);

        if (api == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "API not found or access denied.");
        }

        return api;
    }

    @PutMapping("/{id}")
    public MonitoredApi updateApi(
            @PathVariable @Positive Long id,
            @Valid @RequestBody MonitoredApiRequest request) {

        MonitoredApi existingApi =
                service.getApiByIdForCurrentUser(id);

        if (existingApi == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "API not found or access denied.");
        }

        existingApi.setName(request.getName());
        existingApi.setUrl(request.getUrl());
        existingApi.setMethod(request.getMethod());

        return service.addApi(existingApi);
    }

    @DeleteMapping("/{id}")
    public String deleteApi(
            @PathVariable @Positive Long id) {

        service.deleteApiForCurrentUser(id);
        return "API deleted successfully!";
    }
}