package tn.esprit.evolio.enrollment.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import tn.esprit.evolio.enrollment.domain.Enrollment;
import tn.esprit.evolio.enrollment.domain.Progress;
import tn.esprit.evolio.enrollment.domain.enums.EnrollmentStatus;
import tn.esprit.evolio.enrollment.dto.request.ProgressUpdateRequest;
import tn.esprit.evolio.enrollment.dto.response.ProgressResponse;
import tn.esprit.evolio.enrollment.exception.EnrollmentNotFoundException;
import tn.esprit.evolio.enrollment.exception.InvalidEnrollmentStatusException;
import tn.esprit.evolio.enrollment.repository.EnrollmentRepository;
import tn.esprit.evolio.enrollment.repository.ProgressRepository;
import tn.esprit.evolio.enrollment.service.impl.ProgressServiceImpl;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires de ProgressServiceImpl.
 *
 * Stratégie : Mockito pur, aucun contexte Spring, aucune base de données.
 *
 * Point critique sur le mapper :
 * ProgressMapper.toResponse() appelle progress.getEnrollment().getId().
 * L'Enrollment associé au Progress doit donc avoir un id non null dans chaque test,
 * injecté via ReflectionTestUtils.setField().
 *
 * L'EnrollmentRepository n'est utilisé que lors du passage à COMPLETED (RG-12).
 * Il ne doit jamais être appelé pour des mises à jour inférieures à 100 %.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ProgressServiceImpl — Tests unitaires")
class ProgressServiceImplTest {

    // -------------------------------------------------------------------------
    // Mocks
    // -------------------------------------------------------------------------

    @Mock private ProgressRepository progressRepository;
    @Mock private EnrollmentRepository enrollmentRepository;

    @InjectMocks
    private ProgressServiceImpl service;

    // -------------------------------------------------------------------------
    // Données de test partagées
    // -------------------------------------------------------------------------

    private static final UUID ENROLLMENT_ID = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
    private static final UUID PROGRESS_ID   = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");
    private static final UUID LEARNER_ID    = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID COURSE_ID     = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final UUID LESSON_ID     = UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee");

    // =========================================================================
    // Méthodes utilitaires
    // =========================================================================

    /**
     * Construit un Enrollment avec les IDs injectés via réflexion.
     * L'id est requis car ProgressMapper.toResponse() l'utilise.
     */
    private Enrollment enrollmentWithId(UUID id, EnrollmentStatus status) {
        Enrollment e = new Enrollment(LEARNER_ID, COURSE_ID, "Titre test", status,
                LocalDateTime.now());
        ReflectionTestUtils.setField(e, "id", id);
        return e;
    }

    /**
     * Construit un Progress lié à un Enrollment donné, avec les IDs injectés.
     * completionPercentage est initialisé à 0 par le constructeur de Progress.
     */
    private Progress progressFor(Enrollment enrollment) {
        Progress p = new Progress(enrollment, LocalDateTime.now());
        ReflectionTestUtils.setField(p, "id", PROGRESS_ID);
        return p;
    }

    // =========================================================================
    // getProgress
    // =========================================================================

    @Nested
    @DisplayName("getProgress")
    class GetProgress {

        @Test
        @DisplayName("GP-01 : Progress existant → retourne ProgressResponse avec enrollmentId et pourcentage à 0")
        void getProgress_existingProgress_returnsProgressResponse() {
            // GIVEN
            Enrollment enrollment = enrollmentWithId(ENROLLMENT_ID, EnrollmentStatus.ACTIVE);
            Progress progress = progressFor(enrollment);
            when(progressRepository.findByEnrollmentId(ENROLLMENT_ID))
                    .thenReturn(Optional.of(progress));

            // WHEN
            ProgressResponse response = service.getProgress(ENROLLMENT_ID);

            // THEN
            assertThat(response).isNotNull();
            assertThat(response.getEnrollmentId()).isEqualTo(ENROLLMENT_ID);
            assertThat(response.getCompletionPercentage()).isEqualTo(0);
            assertThat(response.getLastLessonId()).isNull();
            verify(progressRepository, times(1)).findByEnrollmentId(ENROLLMENT_ID);
        }

        @Test
        @DisplayName("GP-02 : Progress inexistant → EnrollmentNotFoundException")
        void getProgress_noProgressFound_throwsEnrollmentNotFoundException() {
            // GIVEN
            when(progressRepository.findByEnrollmentId(ENROLLMENT_ID))
                    .thenReturn(Optional.empty());

            // WHEN / THEN
            assertThatThrownBy(() -> service.getProgress(ENROLLMENT_ID))
                    .isInstanceOf(EnrollmentNotFoundException.class);
        }

        @Test
        @DisplayName("GP-03 : getProgress accessible en lecture pour une inscription COMPLETED")
        void getProgress_completedEnrollment_returnsProgressResponse() {
            // GIVEN — getProgress ne vérifie pas le statut, lecture seule pour tous statuts (RG-14)
            Enrollment enrollment = enrollmentWithId(ENROLLMENT_ID, EnrollmentStatus.COMPLETED);
            Progress progress = progressFor(enrollment);
            ReflectionTestUtils.setField(progress, "completionPercentage", 100);

            when(progressRepository.findByEnrollmentId(ENROLLMENT_ID))
                    .thenReturn(Optional.of(progress));

            // WHEN
            ProgressResponse response = service.getProgress(ENROLLMENT_ID);

            // THEN
            assertThat(response.getCompletionPercentage()).isEqualTo(100);
            verify(enrollmentRepository, never()).save(any());
        }

        @Test
        @DisplayName("GP-04 : getProgress accessible en lecture pour une inscription CANCELLED")
        void getProgress_cancelledEnrollment_returnsProgressResponse() {
            // GIVEN
            Enrollment enrollment = enrollmentWithId(ENROLLMENT_ID, EnrollmentStatus.CANCELLED);
            Progress progress = progressFor(enrollment);
            ReflectionTestUtils.setField(progress, "completionPercentage", 42);

            when(progressRepository.findByEnrollmentId(ENROLLMENT_ID))
                    .thenReturn(Optional.of(progress));

            // WHEN
            ProgressResponse response = service.getProgress(ENROLLMENT_ID);

            // THEN
            assertThat(response.getCompletionPercentage()).isEqualTo(42);
        }
    }

    // =========================================================================
    // updateProgress — scénarios nominaux
    // =========================================================================

    @Nested
    @DisplayName("updateProgress — scénarios nominaux")
    class UpdateProgressNominal {

        private Enrollment activeEnrollment;
        private Progress progress;

        @BeforeEach
        void setUpActive() {
            activeEnrollment = enrollmentWithId(ENROLLMENT_ID, EnrollmentStatus.ACTIVE);
            progress = progressFor(activeEnrollment);
        }

        @Test
        @DisplayName("UP-01 : mise à jour de 0 % à 50 % → pourcentage mis à jour, Enrollment non modifié")
        void updateProgress_partialProgress_updatePercentageOnly() {
            // GIVEN
            ProgressUpdateRequest request = new ProgressUpdateRequest(50, null);
            when(progressRepository.findByEnrollmentId(ENROLLMENT_ID))
                    .thenReturn(Optional.of(progress));
            when(progressRepository.save(any(Progress.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            ProgressResponse response = service.updateProgress(ENROLLMENT_ID, request);

            // THEN
            assertThat(response.getCompletionPercentage()).isEqualTo(50);

            ArgumentCaptor<Progress> progressCaptor = ArgumentCaptor.forClass(Progress.class);
            verify(progressRepository, times(1)).save(progressCaptor.capture());
            assertThat(progressCaptor.getValue().getCompletionPercentage()).isEqualTo(50);
            assertThat(progressCaptor.getValue().getUpdatedAt()).isNotNull();

            // Enrollment ne doit pas être sauvegardé pour une valeur < 100
            verify(enrollmentRepository, never()).save(any(Enrollment.class));
        }

        @Test
        @DisplayName("UP-02 : mise à jour avec lastLessonId fourni → lastLessonId enregistré")
        void updateProgress_withLastLessonId_updatesLastLessonId() {
            // GIVEN
            ProgressUpdateRequest request = new ProgressUpdateRequest(30, LESSON_ID);
            when(progressRepository.findByEnrollmentId(ENROLLMENT_ID))
                    .thenReturn(Optional.of(progress));
            when(progressRepository.save(any(Progress.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            ProgressResponse response = service.updateProgress(ENROLLMENT_ID, request);

            // THEN
            ArgumentCaptor<Progress> captor = ArgumentCaptor.forClass(Progress.class);
            verify(progressRepository, times(1)).save(captor.capture());
            assertThat(captor.getValue().getLastLessonId()).isEqualTo(LESSON_ID);
            assertThat(response.getLastLessonId()).isEqualTo(LESSON_ID);
        }

        @Test
        @DisplayName("UP-03 : lastLessonId null dans la requête → lastLessonId Progress non modifié")
        void updateProgress_nullLastLessonId_doesNotOverwriteExistingLessonId() {
            // GIVEN — Progress a déjà un lastLessonId
            ReflectionTestUtils.setField(progress, "lastLessonId", LESSON_ID);
            ProgressUpdateRequest request = new ProgressUpdateRequest(60, null);
            when(progressRepository.findByEnrollmentId(ENROLLMENT_ID))
                    .thenReturn(Optional.of(progress));
            when(progressRepository.save(any(Progress.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            service.updateProgress(ENROLLMENT_ID, request);

            // THEN — le code ne touche à lastLessonId que si request.getLastLessonId() != null
            ArgumentCaptor<Progress> captor = ArgumentCaptor.forClass(Progress.class);
            verify(progressRepository, times(1)).save(captor.capture());
            assertThat(captor.getValue().getLastLessonId()).isEqualTo(LESSON_ID);
        }

        @Test
        @DisplayName("UP-04 : mise à jour à 99 % → statut ACTIVE conservé, Enrollment non sauvegardé")
        void updateProgress_99percent_statusRemainsActive() {
            // GIVEN
            ProgressUpdateRequest request = new ProgressUpdateRequest(99, null);
            when(progressRepository.findByEnrollmentId(ENROLLMENT_ID))
                    .thenReturn(Optional.of(progress));
            when(progressRepository.save(any(Progress.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            service.updateProgress(ENROLLMENT_ID, request);

            // THEN
            assertThat(activeEnrollment.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
            verify(enrollmentRepository, never()).save(any(Enrollment.class));
        }

        @Test
        @DisplayName("UP-05 : updatedAt est renseigné après mise à jour")
        void updateProgress_updatedAtIsSetAfterUpdate() {
            // GIVEN
            LocalDateTime before = LocalDateTime.now().minusSeconds(1);
            ProgressUpdateRequest request = new ProgressUpdateRequest(75, null);
            when(progressRepository.findByEnrollmentId(ENROLLMENT_ID))
                    .thenReturn(Optional.of(progress));
            when(progressRepository.save(any(Progress.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            service.updateProgress(ENROLLMENT_ID, request);

            // THEN
            ArgumentCaptor<Progress> captor = ArgumentCaptor.forClass(Progress.class);
            verify(progressRepository, times(1)).save(captor.capture());
            assertThat(captor.getValue().getUpdatedAt()).isAfter(before);
        }
    }

    // =========================================================================
    // updateProgress — passage automatique à COMPLETED (RG-12)
    // =========================================================================

    @Nested
    @DisplayName("updateProgress — passage à COMPLETED à 100 % (RG-12)")
    class UpdateProgressCompletion {

        private Enrollment activeEnrollment;
        private Progress progress;

        @BeforeEach
        void setUpActive() {
            activeEnrollment = enrollmentWithId(ENROLLMENT_ID, EnrollmentStatus.ACTIVE);
            progress = progressFor(activeEnrollment);
        }

        @Test
        @DisplayName("UP-06 : 100 % → statut Enrollment passe à COMPLETED, enrollmentRepository.save appelé")
        void updateProgress_100percent_enrollmentStatusSetToCompleted() {
            // GIVEN
            ProgressUpdateRequest request = new ProgressUpdateRequest(100, null);
            when(progressRepository.findByEnrollmentId(ENROLLMENT_ID))
                    .thenReturn(Optional.of(progress));
            when(progressRepository.save(any(Progress.class)))
                    .thenAnswer(inv -> inv.getArgument(0));
            when(enrollmentRepository.save(any(Enrollment.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            ProgressResponse response = service.updateProgress(ENROLLMENT_ID, request);

            // THEN
            assertThat(response.getCompletionPercentage()).isEqualTo(100);

            ArgumentCaptor<Enrollment> enrollmentCaptor =
                    ArgumentCaptor.forClass(Enrollment.class);
            verify(enrollmentRepository, times(1)).save(enrollmentCaptor.capture());
            assertThat(enrollmentCaptor.getValue().getStatus())
                    .isEqualTo(EnrollmentStatus.COMPLETED);
        }

        @Test
        @DisplayName("UP-07 : 100 % → completedAt est renseigné sur l'Enrollment")
        void updateProgress_100percent_completedAtIsSet() {
            // GIVEN
            LocalDateTime before = LocalDateTime.now().minusSeconds(1);
            ProgressUpdateRequest request = new ProgressUpdateRequest(100, null);
            when(progressRepository.findByEnrollmentId(ENROLLMENT_ID))
                    .thenReturn(Optional.of(progress));
            when(progressRepository.save(any(Progress.class)))
                    .thenAnswer(inv -> inv.getArgument(0));
            when(enrollmentRepository.save(any(Enrollment.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            service.updateProgress(ENROLLMENT_ID, request);

            // THEN
            ArgumentCaptor<Enrollment> captor = ArgumentCaptor.forClass(Enrollment.class);
            verify(enrollmentRepository, times(1)).save(captor.capture());
            assertThat(captor.getValue().getCompletedAt()).isNotNull();
            assertThat(captor.getValue().getCompletedAt()).isAfter(before);
        }

        @Test
        @DisplayName("UP-08 : 100 % → progressRepository.save également appelé")
        void updateProgress_100percent_progressRepositorySaveCalledToo() {
            // GIVEN — les deux saves doivent être appelés
            ProgressUpdateRequest request = new ProgressUpdateRequest(100, null);
            when(progressRepository.findByEnrollmentId(ENROLLMENT_ID))
                    .thenReturn(Optional.of(progress));
            when(progressRepository.save(any(Progress.class)))
                    .thenAnswer(inv -> inv.getArgument(0));
            when(enrollmentRepository.save(any(Enrollment.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            service.updateProgress(ENROLLMENT_ID, request);

            // THEN
            verify(progressRepository, times(1)).save(any(Progress.class));
            verify(enrollmentRepository, times(1)).save(any(Enrollment.class));
        }
    }

    // =========================================================================
    // updateProgress — refus selon le statut de l'inscription (RG-13, RG-14)
    // =========================================================================

    @Nested
    @DisplayName("updateProgress — refus selon statut (RG-13, RG-14)")
    class UpdateProgressForbiddenByStatus {

        @Test
        @DisplayName("UP-09 : inscription COMPLETED → InvalidEnrollmentStatusException, aucun save (RG-13)")
        void updateProgress_completedEnrollment_throwsInvalidStatusException() {
            // GIVEN
            Enrollment enrollment = enrollmentWithId(ENROLLMENT_ID, EnrollmentStatus.COMPLETED);
            Progress progress = progressFor(enrollment);
            ProgressUpdateRequest request = new ProgressUpdateRequest(50, null);

            when(progressRepository.findByEnrollmentId(ENROLLMENT_ID))
                    .thenReturn(Optional.of(progress));

            // WHEN / THEN
            assertThatThrownBy(() -> service.updateProgress(ENROLLMENT_ID, request))
                    .isInstanceOf(InvalidEnrollmentStatusException.class);

            verify(progressRepository, never()).save(any(Progress.class));
            verify(enrollmentRepository, never()).save(any(Enrollment.class));
        }

        @Test
        @DisplayName("UP-10 : inscription CANCELLED → InvalidEnrollmentStatusException, aucun save (RG-14)")
        void updateProgress_cancelledEnrollment_throwsInvalidStatusException() {
            // GIVEN
            Enrollment enrollment = enrollmentWithId(ENROLLMENT_ID, EnrollmentStatus.CANCELLED);
            Progress progress = progressFor(enrollment);
            ProgressUpdateRequest request = new ProgressUpdateRequest(30, null);

            when(progressRepository.findByEnrollmentId(ENROLLMENT_ID))
                    .thenReturn(Optional.of(progress));

            // WHEN / THEN
            assertThatThrownBy(() -> service.updateProgress(ENROLLMENT_ID, request))
                    .isInstanceOf(InvalidEnrollmentStatusException.class);

            verify(progressRepository, never()).save(any(Progress.class));
            verify(enrollmentRepository, never()).save(any(Enrollment.class));
        }

        @Test
        @DisplayName("UP-11 : message d'exception inclut l'operation 'mise à jour de progression'")
        void updateProgress_forbidden_exceptionMessageContainsOperation() {
            // GIVEN
            Enrollment enrollment = enrollmentWithId(ENROLLMENT_ID, EnrollmentStatus.CANCELLED);
            Progress progress = progressFor(enrollment);
            ProgressUpdateRequest request = new ProgressUpdateRequest(10, null);

            when(progressRepository.findByEnrollmentId(ENROLLMENT_ID))
                    .thenReturn(Optional.of(progress));

            // WHEN / THEN
            assertThatThrownBy(() -> service.updateProgress(ENROLLMENT_ID, request))
                    .isInstanceOf(InvalidEnrollmentStatusException.class)
                    .hasMessageContaining("mise à jour de progression");
        }
    }

    // =========================================================================
    // updateProgress — Progress inexistant
    // =========================================================================

    @Nested
    @DisplayName("updateProgress — Progress inexistant")
    class UpdateProgressNotFound {

        @Test
        @DisplayName("UP-12 : findByEnrollmentId retourne vide → EnrollmentNotFoundException avant tout traitement")
        void updateProgress_progressNotFound_throwsEnrollmentNotFoundException() {
            // GIVEN
            when(progressRepository.findByEnrollmentId(ENROLLMENT_ID))
                    .thenReturn(Optional.empty());
            ProgressUpdateRequest request = new ProgressUpdateRequest(50, null);

            // WHEN / THEN
            assertThatThrownBy(() -> service.updateProgress(ENROLLMENT_ID, request))
                    .isInstanceOf(EnrollmentNotFoundException.class);

            // Aucune persistance ne doit avoir lieu
            verify(progressRepository, never()).save(any(Progress.class));
            verify(enrollmentRepository, never()).save(any(Enrollment.class));
        }

        @Test
        @DisplayName("UP-13 : getProgress avec Progress inexistant → EnrollmentNotFoundException")
        void getProgress_progressNotFound_throwsEnrollmentNotFoundException() {
            // GIVEN
            when(progressRepository.findByEnrollmentId(ENROLLMENT_ID))
                    .thenReturn(Optional.empty());

            // WHEN / THEN
            assertThatThrownBy(() -> service.getProgress(ENROLLMENT_ID))
                    .isInstanceOf(EnrollmentNotFoundException.class);

            verify(progressRepository, times(1)).findByEnrollmentId(ENROLLMENT_ID);
        }
    }

    // =========================================================================
    // Vérification des interactions repositories
    // =========================================================================

    @Nested
    @DisplayName("Interactions repositories")
    class RepositoryInteractions {

        @Test
        @DisplayName("RI-01 : getProgress n'appelle jamais enrollmentRepository")
        void getProgress_neverCallsEnrollmentRepository() {
            // GIVEN
            Enrollment enrollment = enrollmentWithId(ENROLLMENT_ID, EnrollmentStatus.ACTIVE);
            Progress progress = progressFor(enrollment);
            when(progressRepository.findByEnrollmentId(ENROLLMENT_ID))
                    .thenReturn(Optional.of(progress));

            // WHEN
            service.getProgress(ENROLLMENT_ID);

            // THEN — enrollmentRepository n'est jamais utilisé dans getProgress
            verify(enrollmentRepository, never()).findById(any());
            verify(enrollmentRepository, never()).save(any());
        }

        @Test
        @DisplayName("RI-02 : updateProgress < 100 % n'appelle jamais enrollmentRepository.save")
        void updateProgress_below100_neverSavesEnrollment() {
            // GIVEN
            Enrollment enrollment = enrollmentWithId(ENROLLMENT_ID, EnrollmentStatus.ACTIVE);
            Progress progress = progressFor(enrollment);
            ProgressUpdateRequest request = new ProgressUpdateRequest(85, null);

            when(progressRepository.findByEnrollmentId(ENROLLMENT_ID))
                    .thenReturn(Optional.of(progress));
            when(progressRepository.save(any(Progress.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            service.updateProgress(ENROLLMENT_ID, request);

            // THEN
            verify(enrollmentRepository, never()).save(any(Enrollment.class));
            verify(progressRepository, times(1)).save(any(Progress.class));
        }

        @Test
        @DisplayName("RI-03 : findByEnrollmentId appelé une seule fois par updateProgress")
        void updateProgress_callsFindByEnrollmentIdExactlyOnce() {
            // GIVEN
            Enrollment enrollment = enrollmentWithId(ENROLLMENT_ID, EnrollmentStatus.ACTIVE);
            Progress progress = progressFor(enrollment);
            ProgressUpdateRequest request = new ProgressUpdateRequest(40, null);

            when(progressRepository.findByEnrollmentId(ENROLLMENT_ID))
                    .thenReturn(Optional.of(progress));
            when(progressRepository.save(any(Progress.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // WHEN
            service.updateProgress(ENROLLMENT_ID, request);

            // THEN
            verify(progressRepository, times(1)).findByEnrollmentId(ENROLLMENT_ID);
        }
    }
}
