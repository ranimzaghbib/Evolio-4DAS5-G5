-- V7: Migrate course_id columns from UUID to VARCHAR(50)
-- Motivation : Course Service utilise MongoDB ObjectIds (String 24 hex).
-- Enrollment Service doit stocker ces identifiants tels quels, sans conversion.
--
-- L'index unique partiel uq_enrollment_learner_course_active porte sur course_id.
-- PostgreSQL ne peut pas modifier directement une colonne utilisée dans un index
-- partiel — il faut le supprimer puis le recréer.

-- ── enrollment table ──────────────────────────────────────────────────────────

-- 1. Supprimer l'index unique partiel qui porte sur course_id
DROP INDEX IF EXISTS uq_enrollment_learner_course_active;
DROP INDEX IF EXISTS idx_enrollment_course_id;

-- 2. Modifier le type de la colonne
ALTER TABLE enrollment
    ALTER COLUMN course_id TYPE VARCHAR(50) USING course_id::text;

-- 3. Recréer l'index unique partiel avec le nouveau type
CREATE UNIQUE INDEX uq_enrollment_learner_course_active
    ON enrollment (learner_id, course_id)
    WHERE status IN ('ACTIVE', 'COMPLETED');

CREATE INDEX idx_enrollment_course_id
    ON enrollment (course_id);

-- ── payment table ─────────────────────────────────────────────────────────────

DROP INDEX IF EXISTS idx_payment_course_id;

ALTER TABLE payment
    ALTER COLUMN course_id TYPE VARCHAR(50) USING course_id::text;
