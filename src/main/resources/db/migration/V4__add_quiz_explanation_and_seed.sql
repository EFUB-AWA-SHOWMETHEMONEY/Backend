-- daily_quiz: answer를 OX(boolean)로 변경하고 해설 컬럼 추가
-- (테이블에 데이터가 없다는 전제. varchar -> bit(1) 변환 및 NOT NULL 컬럼 추가)
ALTER TABLE `daily_quiz`
    MODIFY COLUMN `answer` bit(1) NOT NULL,
    ADD COLUMN `explanation` varchar(500) NOT NULL;

-- 더미 퀴즈 3건 (quiz_date는 조회 시 필터링하지 않으므로 등록일 기준 CURDATE())
INSERT INTO `daily_quiz` (`question`, `answer`, `explanation`, `quiz_date`, `created_at`, `updated_at`) VALUES
('은행에 돈을 저금하면 이자를 받을 수 있어요.', b'1', '은행은 맡긴 돈을 사용하는 대신 고마움의 표시로 이자를 줘요.', CURDATE(), NOW(6), NOW(6)),
('사려는 사람은 많은데 물건이 부족하면 가격은 보통 내려가요.', b'0', '원하는 사람이 많고 물건이 적으면 가격은 보통 올라가요.', CURDATE(), NOW(6), NOW(6)),
('용돈을 받으면 저축할 돈을 먼저 떼어 두는 것이 좋아요.', b'1', '먼저 저축하고 남은 돈을 쓰면 계획적으로 돈을 모을 수 있어요.', CURDATE(), NOW(6), NOW(6));
