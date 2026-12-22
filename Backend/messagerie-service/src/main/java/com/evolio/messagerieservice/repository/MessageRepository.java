package com.evolio.messagerieservice.repository;

import com.evolio.messagerieservice.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {

    // Tous les messages d'une conversation, triés par date
    List<Message> findByConversationIdOrderByDateEnvoiAsc(Long conversationId);

    // Dernier message d'une conversation (pour aperçu)
    Optional<Message> findTopByConversationIdOrderByDateEnvoiDesc(Long conversationId);

    // Messages non lus : ID > dernierMessageLuId
    @Query("SELECT COUNT(m) FROM Message m WHERE m.conversationId = :conversationId " +
           "AND m.supprime = false AND m.id > :dernierMessageLuId AND m.auteurId <> :utilisateurId")
    Long countMessagesNonLus(@Param("conversationId") Long conversationId,
                              @Param("dernierMessageLuId") Long dernierMessageLuId,
                              @Param("utilisateurId") Long utilisateurId);

    // Messages d'un auteur dans une conversation
    List<Message> findByConversationIdAndAuteurId(Long conversationId, Long auteurId);

    // Nombre de messages non supprimés dans une conversation
    long countByConversationIdAndSupprimeIsFalse(Long conversationId);
}
