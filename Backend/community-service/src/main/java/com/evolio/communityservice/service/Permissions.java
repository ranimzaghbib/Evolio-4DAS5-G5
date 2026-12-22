package com.evolio.communityservice.service;

import com.evolio.communityservice.entity.Role;
import com.evolio.communityservice.exception.ForbiddenException;

/** Règles d'autorisation communes à tous les services. */
public final class Permissions {

    private Permissions() {
    }

    public static void requireAdmin(Role role) {
        if (role != Role.ADMIN) {
            throw new ForbiddenException("Action réservée à l'administrateur");
        }
    }

    public static void requireAuthor(Long authorId, Long userId) {
        if (!authorId.equals(userId)) {
            throw new ForbiddenException("Seul l'auteur peut modifier ce contenu");
        }
    }

    public static void requireAuthorOrAdmin(Long authorId, Long userId, Role role) {
        if (role != Role.ADMIN && !authorId.equals(userId)) {
            throw new ForbiddenException("Seul l'auteur ou l'administrateur peut supprimer ce contenu");
        }
    }
}
