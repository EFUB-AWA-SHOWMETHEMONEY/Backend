ALTER TABLE bank_product
    ADD COLUMN min_deposit BIGINT NOT NULL,
    ADD COLUMN max_deposit BIGINT NOT NULL;
