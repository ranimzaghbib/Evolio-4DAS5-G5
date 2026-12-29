CREATE TABLE enrollment
(
    id           UUID         NOT NULL,
    learner_id   UUID         NOT NULL,
    course_id    UUID         NOT NULL,
    course_title VARCHAR(255) NOT NULL,
    status       VARCHAR(20)  NOT NULL,
    enrolled_at  TIMESTAMP    NOT NULL,
    completed_at TIMESTAMP,
    cancelled_at TIMESTAMP,

    CONSTRAINT pk_enrollment PRIMARY KEY (id),

    CONSTRAINT chk_enrollment_status
        CHECK (status IN ('ACTIVE', 'COMPLETED', 'CANCELLED'))
);

-- Index unique partiel : interdit deux inscriptions ACTIVE ou COMPLETED
-- pour le même apprenant et le même cours (RG-01).
-- Autorise plusieurs lignes CANCELLED pour le même (learner_id, course_id),
-- ce qui permet la réinscription après annulation (D-05).
CREATE UNIQUE INDEX uq_enrollment_learner_course_active
    ON enrollment (learner_id, course_id)
    WHERE status IN ('ACTIVE', 'COMPLETED');

-- Index simple pour accélérer la vue « Mes abonnements » (GET /api/enrollments?learnerId=).
CREATE INDEX idx_enrollment_learner_id
    ON enrollment (learner_id);

-- Index simple pour les recherches par cours.
CREATE INDEX idx_enrollment_course_id
    ON enrollment (course_id);
