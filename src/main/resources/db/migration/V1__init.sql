
/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `auction` (
  `max_participants` int NOT NULL,
  `auction_owner` bigint DEFAULT NULL,
  `commit_deadline` datetime(6) DEFAULT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `current_bidder_id` bigint DEFAULT NULL,
  `current_price` bigint NOT NULL,
  `entry_deadline` datetime(6) NOT NULL,
  `final_price` bigint DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `inventory_id` bigint NOT NULL,
  `open_start_time` datetime(6) DEFAULT NULL,
  `ready_start_time` datetime(6) NOT NULL,
  `reveal_deadline` datetime(6) DEFAULT NULL,
  `start_price` bigint NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `version` bigint NOT NULL,
  `status` enum('CLOSED','FAILED','OPEN','READY') NOT NULL,
  `type` enum('PRIVATE','PUBLIC') NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKhqn557w273ab5gs7pe2cnmjp8` (`auction_owner`),
  KEY `FKbqycal8lt4jaa3e97tb9oguuh` (`current_bidder_id`),
  KEY `FK6m0e9c8rd1tcfngopehtw4jd` (`inventory_id`),
  CONSTRAINT `FK6m0e9c8rd1tcfngopehtw4jd` FOREIGN KEY (`inventory_id`) REFERENCES `inventory` (`id`),
  CONSTRAINT `FKbqycal8lt4jaa3e97tb9oguuh` FOREIGN KEY (`current_bidder_id`) REFERENCES `member` (`id`) ON DELETE SET NULL,
  CONSTRAINT `FKhqn557w273ab5gs7pe2cnmjp8` FOREIGN KEY (`auction_owner`) REFERENCES `member` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `balance_history` (
  `amount` bigint NOT NULL,
  `balance_after` bigint NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `member_id` bigint NOT NULL,
  `reference_id` bigint DEFAULT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `reference_type` enum('ATTENDANCE','AUCTION','BANK_PRODUCT','QUIZ','SHOP_ITEM','TRADE') DEFAULT NULL,
  `type` enum('ADMIN_GRANT','ATTENDANCE_REWARD','AUCTION_BID','AUCTION_BID_REFUND','AUCTION_SALE','AUCTION_WIN','BANK_DEPOSIT','BANK_WITHDRAW','QUIZ_REWARD','SHOP_PURCHASE','SHOP_SELL','TRADE_RECEIVE','TRADE_SEND') NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_balance_history_member_created` (`member_id`,`created_at`),
  KEY `idx_balance_history_reference` (`reference_type`,`reference_id`),
  CONSTRAINT `FKe5cdc6alfoqt75ardtnchptay` FOREIGN KEY (`member_id`) REFERENCES `member` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `bank_account` (
  `bank_product_id` bigint NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `expected_interest` bigint NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `maturity_date` datetime(6) NOT NULL,
  `member_id` bigint NOT NULL,
  `start_date` datetime(6) NOT NULL,
  `start_money` bigint NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `status` enum('ACTIVE','COMPLETED') NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKm3n83lpktuyinucke33ohlv1p` (`bank_product_id`),
  KEY `FKbiiw3axe9hwdk10rcojng15f5` (`member_id`),
  CONSTRAINT `FKbiiw3axe9hwdk10rcojng15f5` FOREIGN KEY (`member_id`) REFERENCES `member` (`id`) ON DELETE CASCADE,
  CONSTRAINT `FKm3n83lpktuyinucke33ohlv1p` FOREIGN KEY (`bank_product_id`) REFERENCES `bank_product` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `bank_product` (
  `duration_days` int NOT NULL,
  `interest_rate` decimal(5,4) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `updated_at` datetime(6) DEFAULT NULL,
  `description` varchar(255) DEFAULT NULL,
  `name` varchar(255) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `daily_quiz` (
  `quiz_date` date NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `updated_at` datetime(6) DEFAULT NULL,
  `answer` varchar(255) NOT NULL,
  `question` varchar(255) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `daily_quiz_attempt` (
  `is_correct` bit(1) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `member_id` bigint NOT NULL,
  `quiz_id` bigint NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK45qsk9uuet8p6d50mv2o4cf59` (`quiz_id`,`member_id`),
  KEY `FKo8w23gkk6u0b6sx1nvgf7nlwk` (`member_id`),
  CONSTRAINT `FKm2mg487v9q4aqvttwy6sv7d0` FOREIGN KEY (`quiz_id`) REFERENCES `daily_quiz` (`id`),
  CONSTRAINT `FKo8w23gkk6u0b6sx1nvgf7nlwk` FOREIGN KEY (`member_id`) REFERENCES `member` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `inventory` (
  `is_equipped` bit(1) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `item_id` bigint NOT NULL,
  `member_id` bigint DEFAULT NULL,
  `quantity` bigint NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKg88227ib8dvwpgi1esifv4p5x` (`member_id`,`item_id`),
  KEY `FKrflym5lxj6xhmu4ok3ohmun5a` (`item_id`),
  CONSTRAINT `FKp743m73qaot2ayby1upr6sgd0` FOREIGN KEY (`member_id`) REFERENCES `member` (`id`) ON DELETE SET NULL,
  CONSTRAINT `FKrflym5lxj6xhmu4ok3ohmun5a` FOREIGN KEY (`item_id`) REFERENCES `item` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `item` (
  `for_sale` bit(1) NOT NULL DEFAULT b'1',
  `created_at` datetime(6) DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `price` bigint NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `description` varchar(255) NOT NULL,
  `image_url` varchar(255) DEFAULT NULL,
  `name` varchar(255) NOT NULL,
  `grade` enum('LEGENDARY','NORMAL','UNIQUE') NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `kakao_member` (
  `created_at` datetime(6) DEFAULT NULL,
  `member_id` bigint NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `oauth_id` varchar(25) NOT NULL,
  PRIMARY KEY (`oauth_id`),
  UNIQUE KEY `UKs97gyle8mbb48g3gv9ayox82b` (`member_id`),
  CONSTRAINT `FKst68rjgndlbavmsy95hqm4cfs` FOREIGN KEY (`member_id`) REFERENCES `member` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `member` (
  `age` int NOT NULL,
  `alarm` bit(1) NOT NULL,
  `capital` bigint NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `updated_at` datetime(6) DEFAULT NULL,
  `nickname` varchar(10) NOT NULL,
  `name` varchar(20) NOT NULL,
  `type` enum('KAKAO','SELF') NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKhh9kg6jti4n1eoiertn2k6qsc` (`nickname`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `notification` (
  `expired` bit(1) NOT NULL,
  `is_read` bit(1) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `member_id` bigint NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `content` varchar(100) NOT NULL,
  `type` enum('AUCTION','DEPOSIT','TRADE') NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK1xep8o2ge7if6diclyyx53v4q` (`member_id`),
  CONSTRAINT `FK1xep8o2ge7if6diclyyx53v4q` FOREIGN KEY (`member_id`) REFERENCES `member` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `private_bid` (
  `is_active` bit(1) NOT NULL,
  `is_verified` bit(1) NOT NULL,
  `auction_id` bigint NOT NULL,
  `bidder_id` bigint DEFAULT NULL,
  `committed_at` datetime(6) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `revealed_amount` bigint DEFAULT NULL,
  `revealed_at` datetime(6) DEFAULT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `commit_hash` varchar(64) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_private_bid_active` (`auction_id`,`bidder_id`,`is_active`),
  KEY `FK8stpn7emsipx0fmllvnirfotj` (`bidder_id`),
  CONSTRAINT `FK8stpn7emsipx0fmllvnirfotj` FOREIGN KEY (`bidder_id`) REFERENCES `member` (`id`) ON DELETE SET NULL,
  CONSTRAINT `FKikd4s9u6aqcq09febtyxv7h65` FOREIGN KEY (`auction_id`) REFERENCES `auction` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `public_bid` (
  `amount` bigint NOT NULL,
  `auction_id` bigint NOT NULL,
  `bidder_id` bigint DEFAULT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `updated_at` datetime(6) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKi42dw94to3rbqdwp92uisr8eb` (`auction_id`),
  KEY `FKck1ibupm4d0hhb3swag0kdakh` (`bidder_id`),
  CONSTRAINT `FKck1ibupm4d0hhb3swag0kdakh` FOREIGN KEY (`bidder_id`) REFERENCES `member` (`id`) ON DELETE SET NULL,
  CONSTRAINT `FKi42dw94to3rbqdwp92uisr8eb` FOREIGN KEY (`auction_id`) REFERENCES `auction` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `self_member` (
  `created_at` datetime(6) DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `member_id` bigint NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `login_id` varchar(20) NOT NULL,
  `login_password` varchar(100) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKa9q5i845d4m7ghill909cu8el` (`member_id`),
  UNIQUE KEY `UKcfypo0v66qq0rpyrmk3m0jx20` (`login_id`),
  CONSTRAINT `FKim46oo2196vdnk1r7xudmo26c` FOREIGN KEY (`member_id`) REFERENCES `member` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `trade` (
  `p1_confirmed` bit(1) NOT NULL DEFAULT b'0',
  `p2_confirmed` bit(1) NOT NULL DEFAULT b'0',
  `created_at` datetime(6) DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `inventory1_id` bigint DEFAULT NULL,
  `inventory2_id` bigint DEFAULT NULL,
  `participant1_id` bigint DEFAULT NULL,
  `participant2_id` bigint DEFAULT NULL,
  `price1` bigint DEFAULT NULL,
  `price2` bigint DEFAULT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `status` enum('ACCEPTED','EXPIRED','FAILED','PENDING','SUCCESS') NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK4t0yhw96xurf6kucu9lk87eyt` (`inventory1_id`),
  KEY `FK9s68227bjiaq2kfbwndxfvlbe` (`inventory2_id`),
  KEY `FKmyrgwgwfghh849k3b2ojg5jrs` (`participant1_id`),
  KEY `FKd4ss0l5ym0o2diivlvejr1l5m` (`participant2_id`),
  CONSTRAINT `FK4t0yhw96xurf6kucu9lk87eyt` FOREIGN KEY (`inventory1_id`) REFERENCES `inventory` (`id`),
  CONSTRAINT `FK9s68227bjiaq2kfbwndxfvlbe` FOREIGN KEY (`inventory2_id`) REFERENCES `inventory` (`id`),
  CONSTRAINT `FKd4ss0l5ym0o2diivlvejr1l5m` FOREIGN KEY (`participant2_id`) REFERENCES `member` (`id`) ON DELETE SET NULL,
  CONSTRAINT `FKmyrgwgwfghh849k3b2ojg5jrs` FOREIGN KEY (`participant1_id`) REFERENCES `member` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `trade_chat` (
  `created_at` datetime(6) DEFAULT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `receiver_id` bigint DEFAULT NULL,
  `sender_id` bigint DEFAULT NULL,
  `trade_id` bigint NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `message` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKdfem4vub73vrbtmvo9dhf7d` (`receiver_id`),
  KEY `FK6fph11olgfxc1u6ft7tp61jg` (`sender_id`),
  KEY `FK8qlgopj82r7fgspeeawo2bwsq` (`trade_id`),
  CONSTRAINT `FK6fph11olgfxc1u6ft7tp61jg` FOREIGN KEY (`sender_id`) REFERENCES `member` (`id`) ON DELETE SET NULL,
  CONSTRAINT `FK8qlgopj82r7fgspeeawo2bwsq` FOREIGN KEY (`trade_id`) REFERENCES `trade` (`id`),
  CONSTRAINT `FKdfem4vub73vrbtmvo9dhf7d` FOREIGN KEY (`receiver_id`) REFERENCES `member` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

