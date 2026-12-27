CREATE TABLE payment
(
    id              UUID           NOT NULL,
    enrollment_id   UUID,
    learner_id      UUID           NOT NULL,
    course_id       UUID           NOT NULL,
    original_amount NUMERIC(10, 2) NOT NULL,
    discount_amount NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    final_amount    NUMERIC(10, 2) NOT NULL,
    status          VARCHAR(10)    NOT NULL,
    coupon_code     VARCHAR(50),
    simulated_at    TIMESTAMP      NOT NULL,

    CONSTRAINT pk_payment PRIMARY KEY (id),

    CONSTRAINT fk_payment_enrollment
        FOREIGN KEY (enrollment_id)
            REFERENCES enrollment (id),

    CONSTRAINT chk_payment_status
        CHECK (status IN ('SUCCESS', 'FAILED')),

    -- Cohérence entre status et enrollment_id (D-02, RG-04) :
    -- FAILED implique enrollment_id NULL, SUCCESS implique enrollment_id NOT NULL.
    CONSTRAINT chk_payment_status_enrollment_coherence
        CHECK (
            (status = 'FAILED' AND enrollment_id IS NULL)
            OR
            (status = 'SUCCESS' AND enrollment_id IS NOT NULL)
        ),

    CONSTRAINT chk_payment_original_amount
        CHECK (original_amount >= 0),
    CONSTRAINT chk_payment_discount_amount
        CHECK (discount_amount >= 0),
    CONSTRAINT chk_payment_final_amount
        CHECK (final_amount >= 0),
    CONSTRAINT chk_payment_discount_not_exceed_original
        CHECK (discount_amount <= original_amount),

    -- Garantit que final_amount correspond exactement à original_amount - discount_amount.
    CONSTRAINT chk_payment_final_amount_calculation
        CHECK (final_amount = original_amount - discount_amount)
);

-- Index unique partiel : au maximum un Payment SUCCESS par Enrollment (D-08).
-- enrollment_id peut être NULL (FAILED), l'index ne porte que sur les SUCCESS.
CREATE UNIQUE INDEX uq_payment_enrollment_success
    ON payment (enrollment_id)
    WHERE status = 'SUCCESS';

-- Index simple pour l'historique des transactions d'un apprenant
-- (GET /api/payments?learnerId=), incluant les tentatives FAILED sans enrollment_id.
CREATE INDEX idx_payment_learner_id
    ON payment (learner_id);
