package tn.esprit.userservice;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import tn.esprit.userservice.Controllers.ProfilePhotoController;
import tn.esprit.userservice.Controllers.SkillController;
import tn.esprit.userservice.Controllers.SkillEndorsementController;
import tn.esprit.userservice.Controllers.UserController;
import tn.esprit.userservice.Controllers.UserPreferenceController;
import tn.esprit.userservice.Entities.AccountStatus;
import tn.esprit.userservice.Entities.User;
import tn.esprit.userservice.Repositories.CertificateRepository;
import tn.esprit.userservice.Repositories.PublicPortfolioRepository;
import tn.esprit.userservice.Repositories.SkillRepository;
import tn.esprit.userservice.Repositories.UserRepository;
import tn.esprit.userservice.Security.AccessGuard;
import tn.esprit.userservice.Entities.ProfilePhoto;
import tn.esprit.userservice.Service.CurrentUserService;
import tn.esprit.userservice.Service.ProfilePhotoService;
import tn.esprit.userservice.Service.SkillEndorsementService;
import tn.esprit.userservice.Service.SkillService;
import tn.esprit.userservice.Service.UserPreferenceService;
import tn.esprit.userservice.Service.UserService;

/** A user may only change their own data; an ADMIN may change anyone's. */
@WebMvcTest({SkillController.class, SkillEndorsementController.class,
        UserController.class, UserPreferenceController.class, ProfilePhotoController.class})
@Import({SecurityConfig.class, SecurityErrorHandler.class, AccessGuard.class})
class AccessRulesTest {

    private static final String SKILL = "{\"name\":\"Java\",\"level\":3}";

    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();
    private final UUID bobSkill = UUID.randomUUID();

    @Autowired private MockMvc mvc;

    @MockitoBean private UserRepository userRepository;
    @MockitoBean private SkillRepository skillRepository;
    @MockitoBean private CertificateRepository certificateRepository;
    @MockitoBean private PublicPortfolioRepository portfolioRepository;
    @MockitoBean private SkillService skillService;
    @MockitoBean private SkillEndorsementService endorsementService;
    @MockitoBean private UserService userService;
    @MockitoBean private CurrentUserService currentUserService;
    @MockitoBean private UserPreferenceService preferenceService;
    @MockitoBean private ProfilePhotoService photoService;

    @BeforeEach
    void users() {
        when(userRepository.findByKeycloakId("kc-alice")).thenReturn(Optional.of(user(alice, AccountStatus.ACTIF)));
        when(userRepository.findByKeycloakId("kc-bob")).thenReturn(Optional.of(user(bob, AccountStatus.ACTIF)));
        when(skillRepository.findOwnerId(bobSkill)).thenReturn(Optional.of(bob));
    }

    @Test
    void userCanChangeTheirOwnData() throws Exception {
        mvc.perform(post("/api/skills/user/" + alice).with(as("kc-alice"))
                        .contentType("application/json").content(SKILL))
                .andExpect(status().isCreated());
        mvc.perform(put("/api/skills/" + bobSkill).with(as("kc-bob"))
                        .contentType("application/json").content(SKILL))
                .andExpect(status().isOk());
        mvc.perform(get("/api/users/" + alice + "/preferences").with(as("kc-alice")))
                .andExpect(status().isOk());
    }

    @Test
    void userCannotChangeSomeoneElsesData() throws Exception {
        mvc.perform(post("/api/skills/user/" + bob).with(as("kc-alice"))
                        .contentType("application/json").content(SKILL))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/skills/" + bobSkill).with(as("kc-alice"))
                        .contentType("application/json").content(SKILL))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/skills/" + bobSkill).with(as("kc-alice")))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/users/" + bob).with(as("kc-alice"))
                        .contentType("application/json")
                        .content("{\"nom\":\"X\",\"prenom\":\"Y\",\"email\":\"x@y.tn\",\"keycloakId\":\"k\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/users/" + bob).with(as("kc-alice")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/users/" + bob + "/preferences").with(as("kc-alice")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(skillService, userService, preferenceService);
    }

    @Test
    void othersSkillsStayReadable() throws Exception {
        mvc.perform(get("/api/skills/user/" + bob).with(as("kc-alice")))
                .andExpect(status().isOk());
    }

    @Test
    void adminCanChangeAnyone() throws Exception {
        mvc.perform(delete("/api/skills/" + bobSkill).with(as("kc-alice", "ADMIN")))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/users/" + bob).with(as("kc-alice", "ADMIN")))
                .andExpect(status().isOk());

        verify(skillService).deleteSkill(bobSkill);
    }

    @Test
    void disabledAccountOwnsNothing() throws Exception {
        when(userRepository.findByKeycloakId("kc-alice")).thenReturn(Optional.of(user(alice, AccountStatus.DESACTIVE)));

        mvc.perform(post("/api/skills/user/" + alice).with(as("kc-alice"))
                        .contentType("application/json").content(SKILL))
                .andExpect(status().isForbidden());
    }

    @Test
    void endorsementAuthorComesFromTheToken() throws Exception {
        mvc.perform(post("/api/skills/" + bobSkill + "/endorsements?endorsedByUserId=" + bob)
                        .with(as("kc-alice")).contentType("application/json").content("{}"))
                .andExpect(status().isCreated());
        mvc.perform(delete("/api/endorsements/" + UUID.randomUUID() + "?endorsedByUserId=" + bob)
                        .with(as("kc-alice")))
                .andExpect(status().isNoContent());

        verify(endorsementService).createEndorsement(eq(bobSkill), eq(alice), any());
        verify(endorsementService).deleteEndorsement(any(), eq(alice));
    }

    @Test
    void unknownUserCannotEndorse() throws Exception {
        mvc.perform(post("/api/skills/" + bobSkill + "/endorsements")
                        .with(as("kc-nobody")).contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(endorsementService);
    }

    @Test
    void onlyTheOwnerCanChangeThePhoto() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "me.png", "image/png", new byte[] {1});

        mvc.perform(multipart("/api/users/" + bob + "/photo").file(file)
                        .with(r -> { r.setMethod("PUT"); return r; }).with(as("kc-alice")))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/users/" + bob + "/photo").with(as("kc-alice")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(photoService);

        mvc.perform(multipart("/api/users/" + alice + "/photo").file(file)
                        .with(r -> { r.setMethod("PUT"); return r; }).with(as("kc-alice")))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/users/" + alice + "/photo").with(as("kc-alice")))
                .andExpect(status().isNoContent());
    }

    @Test
    void photosAreVisibleWithoutLogin() throws Exception {
        ProfilePhoto photo = new ProfilePhoto();
        photo.setContentType("image/png");
        photo.setData(new byte[] {1, 2, 3});
        when(photoService.get(bob)).thenReturn(photo);

        mvc.perform(get("/api/users/" + bob + "/photo"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(new byte[] {1, 2, 3}));
    }

    private static RequestPostProcessor as(String keycloakId, String... roles) {
        SimpleGrantedAuthority[] authorities = new SimpleGrantedAuthority[roles.length];
        for (int i = 0; i < roles.length; i++) {
            authorities[i] = new SimpleGrantedAuthority("ROLE_" + roles[i]);
        }
        return jwt().jwt(j -> j.subject(keycloakId)).authorities(authorities);
    }

    private static User user(UUID id, AccountStatus status) {
        User user = new User();
        user.setId(id);
        user.setStatut(status);
        return user;
    }
}
