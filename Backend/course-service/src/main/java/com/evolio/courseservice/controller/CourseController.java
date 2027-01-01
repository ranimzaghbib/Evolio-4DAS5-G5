package com.evolio.courseservice.controller;

import com.evolio.courseservice.dto.CourseRequest;
import com.evolio.courseservice.entity.Course;
import com.evolio.courseservice.entity.CourseStatus;
import com.evolio.courseservice.service.CourseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Course create(@Valid @RequestBody CourseRequest request) {
        return courseService.create(request);
    }

    @GetMapping
    public List<Course> findAll(@RequestParam(required = false) CourseStatus status,@RequestParam(required = false) String categoryId, @RequestParam(required = false) String instructorId) {
        return courseService.findAll(status, categoryId, instructorId);
    }

    @GetMapping("/{id}")
    public Course findById(@PathVariable String id) {
        return courseService.findById(id);
    }

    @PutMapping("/{id}")
    public Course update(@PathVariable String id, @Valid @RequestBody CourseRequest request) {
        return courseService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        courseService.delete(id);
    }

    @PatchMapping("/{id}/publish")
    public Course publish(@PathVariable String id) {
        return courseService.publish(id);
    }

    @PatchMapping("/{id}/archive")
    public Course archive(@PathVariable String id) {
        return courseService.archive(id);
    }

    @PatchMapping("/{id}/unarchive")
    public Course unarchive(@PathVariable String id) {
        return courseService.unarchive(id);
    }
}
