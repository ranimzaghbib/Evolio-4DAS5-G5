package com.evolio.community.controllers;

import com.evolio.community.entities.*;
import com.evolio.community.services.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/community/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Report create(@Valid @RequestBody Report report) {
        return reportService.create(report);
    }

    @GetMapping
    public List<Report> getAll(@RequestParam(required = false) ReportStatus status) {
        return reportService.getAll(status);
    }

    @PutMapping("/{id}/status")
    public Report updateStatus(@PathVariable Long id,
                               @RequestParam ReportStatus status,
                               @RequestParam UUID adminId) {
        return reportService.updateStatus(id, status, adminId);
    }
}
