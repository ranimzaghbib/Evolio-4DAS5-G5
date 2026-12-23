package tn.esprit.userservice.Service;

import java.io.IOException;
import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import lombok.RequiredArgsConstructor;
import tn.esprit.userservice.Dto.ProfileDTO;
import tn.esprit.userservice.Entities.Profile;
import tn.esprit.userservice.Entities.ProfilePhoto;
import tn.esprit.userservice.Entities.User;
import tn.esprit.userservice.Exceptions.InvalidRequestException;
import tn.esprit.userservice.Exceptions.ResourceNotFoundException;
import tn.esprit.userservice.Mapper.UserMapper;
import tn.esprit.userservice.Repositories.ProfilePhotoRepository;
import tn.esprit.userservice.Repositories.ProfileRepository;
import tn.esprit.userservice.Repositories.UserRepository;

/**
 * Profile photos uploaded from the user's computer. The image is stored in the
 * database and served by UserService; the profile's photoUrl points to it.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ProfilePhotoService {

    public static final long MAX_SIZE = 2 * 1024 * 1024;
    static final String TOO_BIG = "The photo must be at most 2 MB";
    static final String NOT_AN_IMAGE = "The photo must be a JPEG, PNG, WEBP or GIF image";

    private final ProfilePhotoRepository photoRepository;
    private final ProfileRepository profileRepository;
    private final UserRepository userRepository;

    /** Saves the photo, links it to the profile (created if needed) and returns the profile. */
    public ProfileDTO upload(UUID userId, MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new InvalidRequestException(NOT_AN_IMAGE);
        }
        if (file.getSize() > MAX_SIZE) {
            throw new InvalidRequestException(TOO_BIG);
        }
        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw new InvalidRequestException(NOT_AN_IMAGE);
        }
        // The real type comes from the file's content, never from its name
        String type = imageType(data);
        if (type == null) {
            throw new InvalidRequestException(NOT_AN_IMAGE);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        ProfilePhoto photo = photoRepository.findById(userId).orElseGet(ProfilePhoto::new);
        photo.setUserId(userId);
        photo.setContentType(type);
        photo.setData(data);
        photo.setUpdatedAt(Instant.now());
        photoRepository.save(photo);

        Profile profile = profileRepository.findByUserId(userId).orElseGet(() -> {
            Profile created = new Profile();
            user.setProfile(created);
            return created;
        });
        // Version in the URL so browsers show the new photo at once
        profile.setPhotoUrl("/api/users/" + userId + "/photo?v=" + photo.getUpdatedAt().toEpochMilli());
        return UserMapper.toProfileDTO(profileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public ProfilePhoto get(UUID userId) {
        return photoRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Photo not found"));
    }

    /** Removes the uploaded photo; the profile keeps no photo. */
    public void delete(UUID userId) {
        photoRepository.deleteById(userId);
        profileRepository.findByUserId(userId).ifPresent(profile -> {
            profile.setPhotoUrl(null);
            profileRepository.save(profile);
        });
    }

    /** Detects JPEG, PNG, GIF and WEBP from their first bytes; null otherwise. */
    static String imageType(byte[] d) {
        if (d.length >= 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (d.length >= 8 && (d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G'
                && d[4] == 0x0D && d[5] == 0x0A && d[6] == 0x1A && d[7] == 0x0A) {
            return "image/png";
        }
        if (d.length >= 6 && d[0] == 'G' && d[1] == 'I' && d[2] == 'F' && d[3] == '8'
                && (d[4] == '7' || d[4] == '9') && d[5] == 'a') {
            return "image/gif";
        }
        if (d.length >= 12 && d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F'
                && d[8] == 'W' && d[9] == 'E' && d[10] == 'B' && d[11] == 'P') {
            return "image/webp";
        }
        return null;
    }
}
