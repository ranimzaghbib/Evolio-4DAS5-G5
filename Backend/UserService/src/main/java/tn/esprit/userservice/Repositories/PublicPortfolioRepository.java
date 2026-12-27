
package tn.esprit.userservice.Repositories;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import tn.esprit.userservice.Entities.PublicPortfolio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PublicPortfolioRepository
        extends JpaRepository<PublicPortfolio, UUID> {

    Optional<PublicPortfolio> findByUserId(UUID userId);

    Optional<PublicPortfolio> findByPublicSlug(String publicSlug);

    boolean existsByUserId(UUID userId);

    boolean existsByPublicSlug(String publicSlug);

    @Query("select x.user.id from PublicPortfolio x where x.id = :id")
    Optional<UUID> findOwnerId(@Param("id") UUID id);
}
