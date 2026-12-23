package tn.esprit.userservice.Entities;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Photo uploaded by a user, kept apart from Profile so it is only loaded when shown. */
@Entity
@Table(name = "profile_photos")
@Getter
@Setter
@NoArgsConstructor
public class ProfilePhoto {

    /** Same value as the user's id: one photo per user. */
    @Id
    private UUID userId;

    @Column(nullable = false, length = 20)
    private String contentType;

    @Lob
    @Basic(fetch = FetchType.LAZY)
    @Column(nullable = false, columnDefinition = "MEDIUMBLOB")
    private byte[] data;

    @Column(nullable = false)
    private Instant updatedAt;
}
