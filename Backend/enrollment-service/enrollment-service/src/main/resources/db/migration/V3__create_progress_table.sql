CREATE TABLE progress
(
    id                    UUID      NOT NULL,
    enrollment_id         UUID      NOT NULL,
    completion_percentage SMALLINT  NOT NULL DEFAULT 0,
    last_lesson_id        UUID,
    updated_at            TIMESTAMP NOT NULL,

    CONSTRAINT pk_progress PRIMARY KEY (id),

    CONSTRAINT uq_progress_enrollment_id
        UNIQUE (enrollment_id),

    CONSTRAINT fk_progress_enrollment
        FOREIGN KEY (enrollment_id)
            REFERENCES enrollment (id),

    CONSTRAINT chk_progress_completion_percentage
        CHECK (completion_percentage BETWEEN 0 AND 100)
);
