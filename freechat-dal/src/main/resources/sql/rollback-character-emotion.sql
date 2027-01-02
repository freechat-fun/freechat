-- Rollback script for upgrade-character-emotion.sql.
-- Run ONLY after all backend instances have been rolled back to a release without emotion mappers.
USE `freechat`;

DROP TABLE IF EXISTS `chat_emotion_history`;
DROP TABLE IF EXISTS `chat_emotion_state`;

ALTER TABLE `character_backend`
  DROP COLUMN `emotion_params`,
  DROP COLUMN `emotion_api_key_value`,
  DROP COLUMN `emotion_api_key_name`,
  DROP COLUMN `emotion_model_id`,
  DROP COLUMN `emotion_public`,
  DROP COLUMN `enable_emotion`
;
