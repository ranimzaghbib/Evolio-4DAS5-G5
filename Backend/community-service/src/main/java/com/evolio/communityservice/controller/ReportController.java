package com.evolio.communityservice.controller;

import com.evolio.communityservice.dto.ReportRequest;
import com.evolio.communityservice.dto.ReportResponse;
import com.evolio.communityservice.dto.ReportStatusRequest;
import com.evolio.communityservice.entity.ReportStatus;
import com.evolio.communityservice.entity.Role;
import com.evolio.communityservice.service.ReportService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @PostMapping
    public ResponseEntity<ReportResponse> create(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") Role role,
            @Valid @RequestBody ReportRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reportService.create(userId, role, request));
    }

    @GetMapping
    public List<ReportResponse> getAll(
            @RequestHeader("X-User-Role") Role role,
            @RequestParam(name = "status", required = false) ReportStatus status) {
        return reportService.getAll(role, status);
    }

    @GetMapping("/{id}")
    public ReportResponse getById(
            @PathVariable("id") Long id,
            @RequestHeader("X-User-Role") Role role) {
        return reportService.getById(id, role);
    }

    @PatchMapping("/{id}/status")
    public ReportResponse updateStatus(
            @PathVariable("id") Long id,
            @RequestHeader("X-User-Role") Role role,
            @Valid @RequestBody ReportStatusRequest request) {
        return reportService.updateStatus(id, role, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable("id") Long id,
            @RequestHeader("X-User-Role") Role role) {
        reportService.delete(id, role);
        return ResponseEntity.noContent().build();
    }
}
