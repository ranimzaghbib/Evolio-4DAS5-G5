CREATE TABLE coupon_usage
(
    id            UUID      NOT NULL,
    coupon_id     UUID      NOT NULL,
    enrollment_id UUID      NOT NULL,
    learner_id    UUID      NOT NULL,
    used_at       TIMESTAMP NOT NULL,

    CONSTRAINT pk_coupon_usage PRIMARY KEY (id),

    CONSTRAINT uq_coupon_usage_enrollment_id
        UNIQUE (enrollment_id),

    CONSTRAINT uq_coupon_usage_coupon_learner
        UNIQUE (coupon_id, learner_id),

    CONSTRAINT fk_coupon_usage_coupon
        FOREIGN KEY (coupon_id)
            REFERENCES coupon (id),

    CONSTRAINT fk_coupon_usage_enrollment
        FOREIGN KEY (enrollment_id)
            REFERENCES enrollment (id)
);
