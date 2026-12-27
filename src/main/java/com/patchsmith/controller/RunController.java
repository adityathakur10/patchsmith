package com.patchsmith.controller;

import com.patchsmith.dto.CreateRunRequest;
import com.patchsmith.dto.RunResponse;
import com.patchsmith.service.RunService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/runs")
public class RunController {

    private final RunService runService;

    public RunController(RunService runService) {
        this.runService = runService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public RunResponse create(@Valid @RequestBody CreateRunRequest request) {
        return runService.create(request.issueUrl());
    }

    @GetMapping("/{id}")
    public RunResponse get(@PathVariable Long id) {
        return runService.get(id);
    }
}
