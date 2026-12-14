ALTER TABLE item
    ADD COLUMN item_code VARCHAR(30) NOT NULL,
    ADD COLUMN category  VARCHAR(20) NOT NULL,
    ADD CONSTRAINT uk_item_code UNIQUE (item_code);