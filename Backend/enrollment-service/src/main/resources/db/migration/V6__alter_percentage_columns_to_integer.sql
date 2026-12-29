ALTER TABLE coupon
    ALTER COLUMN discount_percentage TYPE INTEGER
    USING discount_percentage::INTEGER;

ALTER TABLE progress
    ALTER COLUMN completion_percentage TYPE INTEGER
    USING completion_percentage::INTEGER;
