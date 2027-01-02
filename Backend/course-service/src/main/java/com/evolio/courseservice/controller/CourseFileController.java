package com.evolio.courseservice.controller;

import com.evolio.courseservice.service.CourseFileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.mongodb.gridfs.GridFsResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Tag(name = "Fichiers")
@RestController
@RequestMapping("/api/courses/files")
@RequiredArgsConstructor
public class CourseFileController {

    private final CourseFileService fileService;

    @Operation(summary = "Envoyer un PDF ou une vidéo")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> upload(@RequestParam("file") MultipartFile file) throws IOException {
        return Map.of("url", fileService.save(file));
    }

    @Operation(summary = "Ouvrir un fichier")
    @GetMapping("/{id}")
    public ResponseEntity<Resource> read(@PathVariable String id) {
        GridFsResource file = fileService.read(id);
        // inline : le navigateur affiche le fichier au lieu de le télécharger
        ContentDisposition inline = ContentDisposition.inline()
                .filename(file.getFilename(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, inline.toString())
                .body(file);
    }
}
