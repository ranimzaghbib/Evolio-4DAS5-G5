
package tn.esprit.userservice.Controllers;

import org.springframework.security.access.prepost.PreAuthorize;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import tn.esprit.userservice.Dto.CertificateRequestDTO;
import tn.esprit.userservice.Dto.CertificateResponseDTO;
import tn.esprit.userservice.Service.CertificateService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/certificates")
@RequiredArgsConstructor
public class CertificateController {

    private final CertificateService certificateService;

    @PreAuthorize("@access.isUser(#userId)")
    @PostMapping("/user/{userId}")
    @ResponseStatus(HttpStatus.CREATED)
    public CertificateResponseDTO addCertificate(
            @PathVariable UUID userId,
            @Valid @RequestBody CertificateRequestDTO certificateDTO) {

        return certificateService.addCertificate(userId, certificateDTO);
    }

    @GetMapping("/user/{userId}")
    public List<CertificateResponseDTO> getCertificatesByUser(
            @PathVariable UUID userId) {

        return certificateService.getCertificatesByUser(userId);
    }

    @PreAuthorize("@access.ownsCertificate(#certificateId)")
    @PutMapping("/{certificateId}")
    public CertificateResponseDTO updateCertificate(
            @PathVariable UUID certificateId,
            @Valid @RequestBody CertificateRequestDTO certificateDTO) {

        return certificateService.updateCertificate(
                certificateId, certificateDTO);
    }

    @PreAuthorize("@access.ownsCertificate(#certificateId)")
    @DeleteMapping("/{certificateId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCertificate(
            @PathVariable UUID certificateId) {

        certificateService.deleteCertificate(certificateId);
    }
}
