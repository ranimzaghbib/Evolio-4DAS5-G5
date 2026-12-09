package com.evolio.communityservice.controller;

import com.evolio.communityservice.dto.ReplyRequest;
import com.evolio.communityservice.dto.ReplyResponse;
import com.evolio.communityservice.entity.Role;
import com.evolio.communityservice.service.ReplyService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/replies")
public class ReplyController {

    private final ReplyService replyService;

    public ReplyController(ReplyService replyService) {
        this.replyService = replyService;
    }

    @GetMapping("/{id}")
    public ReplyResponse getById(@PathVariable("id") Long id) {
        return replyService.getById(id);
    }

    @PutMapping("/{id}")
    public ReplyResponse update(
            @PathVariable("id") Long id,
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody ReplyRequest request) {
        return replyService.update(id, userId, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable("id") Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") Role role) {
        replyService.delete(id, userId, role);
        return ResponseEntity.noContent().build();
    }
}
