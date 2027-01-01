package com.evolio.courseservice.controller;

import com.evolio.courseservice.dto.CourseRequest;
import com.evolio.courseservice.entity.Course;
import com.evolio.courseservice.entity.CourseStatus;
import com.evolio.courseservice.service.CourseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Cours")
@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    @Operation(summary = "Créer un cours (toujours en brouillon)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Course create(@Valid @RequestBody CourseRequest request) {
        return courseService.create(request);
    }

    @Operation(summary = "Lister les cours, avec un filtre facultatif")
    @GetMapping
    public List<Course> findAll(@RequestParam(required = false) CourseStatus status,@RequestParam(required = false) String categoryId, @RequestParam(required = false) String instructorId) {
        return courseService.findAll(status, categoryId, instructorId);
    }

    @Operation(summary = "Lire un cours")
    @GetMapping("/{id}")
    public Course findById(@PathVariable String id) {
        return courseService.findById(id);
    }

    @Operation(summary = "Modifier un cours")
    @PutMapping("/{id}")
    public Course update(@PathVariable String id, @Valid @RequestBody CourseRequest request) {
        return courseService.update(id, request);
    }

    @Operation(summary = "Supprimer un cours")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        courseService.delete(id);
    }

    @Operation(summary = "Publier un brouillon")
    @PatchMapping("/{id}/publish")
    public Course publish(@PathVariable String id) {
        return courseService.publish(id);
    }

    @Operation(summary = "Archiver un cours")
    @PatchMapping("/{id}/archive")
    public Course archive(@PathVariable String id) {
        return courseService.archive(id);
    }

    @Operation(summary = "Désarchiver un cours (il redevient un brouillon)")
    @PatchMapping("/{id}/unarchive")
    public Course unarchive(@PathVariable String id) {
        return courseService.unarchive(id);
    }
}
