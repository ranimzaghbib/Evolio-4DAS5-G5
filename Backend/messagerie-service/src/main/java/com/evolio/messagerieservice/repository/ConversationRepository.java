package com.evolio.messagerieservice.repository;

import com.evolio.messagerieservice.entity.Conversation;
import com.evolio.messagerieservice.entity.TypeConversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    // Trouver toutes les conversations d'un utilisateur (via JSON participantIds)
    @Query(value = "SELECT * FROM conversations c WHERE c.participant_ids::jsonb @> CAST(:utilisateurId AS jsonb) ORDER BY c.date_creation DESC", 
           nativeQuery = true)
    List<Conversation> findByUtilisateurId(@Param("utilisateurId") String utilisateurId);

    // Trouver une conversation directe entre 2 utilisateurs (évite les doublons)
    @Query(value = "SELECT * FROM conversations c WHERE c.type = 'DIRECTE' " +
                   "AND c.participant_ids::jsonb @> CAST(:utilisateur1Id AS jsonb) " +
                   "AND c.participant_ids::jsonb @> CAST(:utilisateur2Id AS jsonb) " +
                   "LIMIT 1", 
           nativeQuery = true)
    Optional<Conversation> findDirecteEntreUtilisateurs(
            @Param("utilisateur1Id") String utilisateur1Id,
            @Param("utilisateur2Id") String utilisateur2Id);

    // Trouver les conversations de groupe liées à un cours
    List<Conversation> findByCoursIdAndType(Long coursId, TypeConversation type);
}
