package tn.esprit.userservice.Service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import tn.esprit.userservice.Entities.Profile;
import tn.esprit.userservice.Entities.User;
import tn.esprit.userservice.Exceptions.InvalidRequestException;
import tn.esprit.userservice.Repositories.ProfilePhotoRepository;
import tn.esprit.userservice.Repositories.ProfileRepository;
import tn.esprit.userservice.Repositories.UserRepository;

class ProfilePhotoServiceTest {

    static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0};

    private final ProfilePhotoRepository photos = mock(ProfilePhotoRepository.class);
    private final ProfileRepository profiles = mock(ProfileRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final ProfilePhotoService service = new ProfilePhotoService(photos, profiles, users);
    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        User user = new User();
        user.setId(userId);
        when(users.findById(userId)).thenReturn(Optional.of(user));
        when(photos.findById(userId)).thenReturn(Optional.empty());
        when(profiles.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void detectsImagesFromTheirContent() {
        assertThat(ProfilePhotoService.imageType(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0})).isEqualTo("image/jpeg");
        assertThat(ProfilePhotoService.imageType(PNG)).isEqualTo("image/png");
        assertThat(ProfilePhotoService.imageType("GIF89a...".getBytes())).isEqualTo("image/gif");
        assertThat(ProfilePhotoService.imageType("RIFF0000WEBPVP8 ".getBytes())).isEqualTo("image/webp");
        assertThat(ProfilePhotoService.imageType("<svg onload=alert(1)>".getBytes())).isNull();
    }

    @Test
    void uploadCreatesTheProfileAndPointsToThePhoto() {
        when(profiles.findByUserId(userId)).thenReturn(Optional.empty());

        var dto = service.upload(userId, new MockMultipartFile("file", "me.png", "image/png", PNG));

        assertThat(dto.photoUrl()).startsWith("/api/users/" + userId + "/photo?v=");
        verify(photos).save(any());
    }

    @Test
    void aFakeImageIsRefusedEvenWithAnImageName() {
        var file = new MockMultipartFile("file", "photo.png", "image/png", "<html>".getBytes());

        assertThatThrownBy(() -> service.upload(userId, file))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage(ProfilePhotoService.NOT_AN_IMAGE);
        verify(photos, never()).save(any());
    }

    @Test
    void aPhotoOver2MbIsRefused() {
        byte[] big = new byte[(int) ProfilePhotoService.MAX_SIZE + 1];
        System.arraycopy(PNG, 0, big, 0, PNG.length);

        assertThatThrownBy(() -> service.upload(userId, new MockMultipartFile("file", "big.png", "image/png", big)))
                .hasMessage(ProfilePhotoService.TOO_BIG);
    }

    @Test
    void deleteClearsThePhotoUrl() {
        Profile profile = new Profile();
        profile.setPhotoUrl("/api/users/" + userId + "/photo?v=1");
        when(profiles.findByUserId(userId)).thenReturn(Optional.of(profile));

        service.delete(userId);

        verify(photos).deleteById(userId);
        assertThat(profile.getPhotoUrl()).isNull();
    }
}
