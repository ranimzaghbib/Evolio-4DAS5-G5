
package tn.esprit.userservice.Repositories;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import tn.esprit.userservice.Entities.Certificate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CertificateRepository
        extends JpaRepository<Certificate, UUID> {

    List<Certificate> findByUserId(UUID userId);

    @Query("select x.user.id from Certificate x where x.id = :id")
    Optional<UUID> findOwnerId(@Param("id") UUID id);
}
