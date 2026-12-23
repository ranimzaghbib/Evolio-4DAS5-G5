package tn.esprit.userservice.Controllers;

import java.time.Duration;
import java.util.UUID;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import lombok.RequiredArgsConstructor;
import tn.esprit.userservice.Dto.ProfileDTO;
import tn.esprit.userservice.Entities.ProfilePhoto;
import tn.esprit.userservice.Service.ProfilePhotoService;

@RestController
@RequestMapping("/api/users/{userId}/photo")
@RequiredArgsConstructor
public class ProfilePhotoController {

    private final ProfilePhotoService photoService;

    @PreAuthorize("@access.isUser(#userId)")
    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload the profile photo (JPEG, PNG, WEBP or GIF, 2 MB max)")
    public ProfileDTO upload(@PathVariable UUID userId, @RequestParam("file") MultipartFile file) {
        return photoService.upload(userId, file);
    }

    /** Public, so that <img> tags can show it (they cannot send a token). */
    @GetMapping
    @SecurityRequirements
    @Operation(summary = "Get the profile photo (no login needed)")
    public ResponseEntity<byte[]> get(@PathVariable UUID userId) {
        ProfilePhoto photo = photoService.get(userId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.getContentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePublic())
                .body(photo.getData());
    }

    @PreAuthorize("@access.isUser(#userId)")
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID userId) {
        photoService.delete(userId);
    }
}
