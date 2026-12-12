package com.evolio.quizservice.controller;

import com.evolio.quizservice.entity.Attempt;
import com.evolio.quizservice.service.AttemptService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/attempts")
@RequiredArgsConstructor
public class AttemptController {

    private final AttemptService attemptService;

    @GetMapping
    public List<Attempt> find(@RequestParam(required = false) String userId,
                              @RequestParam(required = false) Long quizId) {
        return attemptService.find(userId, quizId);
    }

    @GetMapping("/{id}")
    public Attempt findById(@PathVariable Long id) {
        return attemptService.findById(id);
    }
}
