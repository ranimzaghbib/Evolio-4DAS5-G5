package tn.esprit.userservice.Repositories;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.esprit.userservice.Entities.ProfilePhoto;

public interface ProfilePhotoRepository extends JpaRepository<ProfilePhoto, UUID> {
}
