-- 상점 아이템 가격을 기존의 1/10로 낮춘다.
-- (V3 시드는 이미 적용된 마이그레이션이라 수정하지 않고, item_code 기준으로 UPDATE 한다)
UPDATE item SET price = 100,   updated_at = NOW(6) WHERE item_code = 'hat-straw';
UPDATE item SET price = 10000, updated_at = NOW(6) WHERE item_code = 'hat-crown';
UPDATE item SET price = 150,   updated_at = NOW(6) WHERE item_code = 'glasses-round';
UPDATE item SET price = 800,   updated_at = NOW(6) WHERE item_code = 'glasses-sun';
UPDATE item SET price = 200,   updated_at = NOW(6) WHERE item_code = 'ribbon-bow';
UPDATE item SET price = 2000,  updated_at = NOW(6) WHERE item_code = 'hat-wizard';
UPDATE item SET price = 5000,  updated_at = NOW(6) WHERE item_code = 'angel-ring';
UPDATE item SET price = 1000,  updated_at = NOW(6) WHERE item_code = 'glasses-heart';
