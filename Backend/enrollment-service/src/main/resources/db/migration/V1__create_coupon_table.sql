CREATE TABLE coupon
(
    id                  UUID         NOT NULL,
    code                VARCHAR(50)  NOT NULL,
    discount_percentage SMALLINT     NOT NULL,
    expiration_date     DATE         NOT NULL,
    max_usages          INTEGER      NOT NULL,
    current_usages      INTEGER      NOT NULL DEFAULT 0,
    active              BOOLEAN      NOT NULL DEFAULT TRUE,

    CONSTRAINT pk_coupon PRIMARY KEY (id),
    CONSTRAINT uq_coupon_code UNIQUE (code),

    CONSTRAINT chk_coupon_discount_percentage
        CHECK (discount_percentage BETWEEN 1 AND 100),
    CONSTRAINT chk_coupon_max_usages
        CHECK (max_usages > 0),
    CONSTRAINT chk_coupon_current_usages
        CHECK (current_usages >= 0 AND current_usages <= max_usages)
);
