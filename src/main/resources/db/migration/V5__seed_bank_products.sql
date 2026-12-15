INSERT INTO bank_product (name, interest_rate, description, duration_days, min_deposit, max_deposit, created_at, updated_at) VALUES
('새싹 예금', 0.0340, '적은 금액으로도 가볍게 시작할 수 있는 예금이에요. 처음 저금을 배우는 친구들에게 추천해요.', 7,  100,  1000,  NOW(6), NOW(6)),
('튼튼 예금', 0.0360, '큰 금액을 오래 맡길수록 이자가 더 두둑해져요. 목돈을 모으고 싶을 때 좋아요.',             14, 1000, 10000, NOW(6), NOW(6));
