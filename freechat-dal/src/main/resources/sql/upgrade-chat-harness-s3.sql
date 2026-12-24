-- Apply once after S2 to add FreeChat Harness S3 realtime Live multi-tenant configuration,
-- creator trial quota & chatter BYOK columns, plus chat_live_session and chat_live_segment tables.
USE `freechat`;

ALTER TABLE `character_backend`
  ADD COLUMN `enable_live` tinyint NOT NULL DEFAULT 0 COMMENT 'enable realtime voice/video live session' AFTER `tts_speaker_type`,
  ADD COLUMN `live_model_id` varchar(98) DEFAULT NULL COMMENT 'realtime live model id (ModelType.LIVE)' AFTER `enable_live`,
  ADD COLUMN `live_api_key_name` varchar(64) DEFAULT NULL COMMENT 'creator live api key name' AFTER `live_model_id`,
  ADD COLUMN `live_api_key_value` text DEFAULT NULL COMMENT 'creator encrypted live api key value' AFTER `live_api_key_name`,
  ADD COLUMN `live_params` json DEFAULT NULL COMMENT 'controlled live params JSON {baseUrl,voice,speechEagerness,enableVideoInput,enableScreenShare,videoRequiresByok,idleTimeoutSeconds}' AFTER `live_api_key_value`,
  ADD COLUMN `live_init_quota` bigint unsigned DEFAULT 0 COMMENT 'creator live trial quota in seconds' AFTER `live_params`,
  ADD COLUMN `live_quota_type` varchar(16) DEFAULT 'seconds' COMMENT 'seconds | none' AFTER `live_init_quota`
;

ALTER TABLE `chat_context`
  ADD COLUMN `live_api_key_name` varchar(64) DEFAULT NULL COMMENT 'chatter BYOK live api key name' AFTER `quota_type`,
  ADD COLUMN `live_api_key_value` text DEFAULT NULL COMMENT 'chatter encrypted BYOK live api key value' AFTER `live_api_key_name`,
  ADD COLUMN `live_quota` bigint unsigned DEFAULT 0 COMMENT 'chatter live trial quota in seconds' AFTER `live_api_key_value`,
  ADD COLUMN `live_quota_type` varchar(16) DEFAULT NULL COMMENT 'NULL=uninitialized legacy chat (lazy backfill) | seconds | none' AFTER `live_quota`
;

CREATE TABLE `chat_live_session` (
  `live_id` char(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'unique live session UUID',
  `run_id` char(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'backing LIVE_SESSION chat_run.run_id',
  `chat_id` varchar(32) NOT NULL COMMENT 'chat_context.chat_id',
  `generation` bigint unsigned NOT NULL COMMENT 'chat_run_scope generation at admission',
  `connection_generation` bigint unsigned NOT NULL COMMENT 'monotonic WebRTC connection generation within chat generation',
  `client_request_id` varchar(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'idempotent admission key',
  `request_hash` char(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'SHA-256 of canonical live admission request',
  `provider` varchar(32) NOT NULL COMMENT 'live model provider',
  `model_id` varchar(98) NOT NULL COMMENT 'resolved live model identifier',
  `provider_session_id` varchar(128) DEFAULT NULL COMMENT 'remote provider session identifier for sideband/recovery close',
  `state` varchar(24) NOT NULL COMMENT 'CREATING | ACTIVE | IDLE | CLOSE_REQUESTED | CLOSED_CONFIRMED | CLOSED_UNCONFIRMED',
  `capability_hash` char(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'SHA-256 of authorized live capabilities',
  `prompt_binding` json NOT NULL COMMENT 'prompt compiler binding JSON',
  `consent_version` varchar(64) NOT NULL COMMENT 'user media consent version',
  `audio_input` tinyint NOT NULL DEFAULT 1 COMMENT 'audio input enabled',
  `video_input` tinyint NOT NULL DEFAULT 0 COMMENT 'video input enabled',
  `screen_input` tinyint NOT NULL DEFAULT 0 COMMENT 'screen share input enabled',
  `billing_mode` varchar(16) NOT NULL COMMENT 'CHATTER_BYOK | CREATOR_QUOTA',
  `usage_seconds` decimal(18,3) NOT NULL DEFAULT 0.000 COMMENT 'monotonic cumulative usage seconds reported or conservatively settled',
  `usage_status` varchar(16) NOT NULL DEFAULT 'pending' COMMENT 'pending | confirmed | unconfirmed | reconciled',
  `reserved_slice_seconds` decimal(18,3) NOT NULL DEFAULT 0.000 COMMENT 'bounded slice seconds reserved in chat_run_quota',
  `quota_subject` varchar(128) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'live-user:<userId>',
  `chat_quota_subject` varchar(128) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT 'live-chat:<chatId> when creator-billed',
  `quota_released` tinyint NOT NULL DEFAULT 0 COMMENT 'CAS flag ensuring idempotent quota settlement',
  `last_provider_seq` bigint unsigned NOT NULL DEFAULT 0 COMMENT 'highest processed provider event sequence',
  `claim_token` char(36) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT 'owning coordinator node lease claim UUID',
  `lease_until` datetime(6) DEFAULT NULL COMMENT 'owning coordinator lease expiry (UTC)',
  `deadline` datetime(6) NOT NULL COMMENT 'hard session cutoff deadline (UTC)',
  `close_requested_at` datetime(6) DEFAULT NULL COMMENT 'server/client close request timestamp (UTC)',
  `closed_at` datetime(6) DEFAULT NULL COMMENT 'session terminal close timestamp (UTC)',
  `error_code` varchar(64) DEFAULT NULL COMMENT 'sanitized close or failure error code',
  `gmt_create` datetime(6) NOT NULL COMMENT 'row creation time (UTC)',
  `gmt_modified` datetime(6) NOT NULL COMMENT 'row last update time (UTC)',
  PRIMARY KEY (`live_id`),
  UNIQUE KEY `uk_run_id` (`run_id`),
  UNIQUE KEY `uk_chat_gen_req` (`chat_id`, `generation`, `client_request_id`),
  UNIQUE KEY `uk_chat_gen_conn` (`chat_id`, `generation`, `connection_generation`),
  INDEX `idx_lease_state` (`lease_until`, `live_id`, `state`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='durable realtime live voice/video session state, billing slice and sideband fence'
;

CREATE TABLE `chat_live_segment` (
  `live_id` char(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'owning chat_live_session.live_id',
  `segment_seq` bigint unsigned NOT NULL COMMENT 'monotonic segment sequence within live session',
  `direction` varchar(8) NOT NULL COMMENT 'in | out',
  `start_ms` bigint unsigned NOT NULL COMMENT 'segment start offset in milliseconds',
  `end_ms` bigint unsigned NOT NULL COMMENT 'segment end offset in milliseconds',
  `text_ref` varchar(256) NOT NULL COMMENT 'inline text or RunArtifactStore reference',
  `text_hash` char(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'SHA-256 of segment text',
  `segment_state` varchar(24) NOT NULL COMMENT 'DRAFT | SEALED | CONFIRMED | CORRECTED',
  `confirmation_kind` varchar(24) DEFAULT NULL COMMENT 'EXPLICIT | CORRECTION | CLOSE_FINAL',
  `transcript_revision` bigint unsigned NOT NULL DEFAULT 1 COMMENT 'monotonic revision per segment',
  `confirmed_message_id` bigint unsigned DEFAULT NULL COMMENT 'committed chat_history.id when promoted to LIVE_CONFIRMED',
  `playback_state` varchar(24) NOT NULL DEFAULT 'unknown' COMMENT 'unknown | playing | completed | interrupted',
  `playback_evidence` json DEFAULT NULL COMMENT 'optional client/provider playback evidence JSON',
  `gmt_create` datetime(6) NOT NULL COMMENT 'row creation time (UTC)',
  `gmt_modified` datetime(6) NOT NULL COMMENT 'row last update time (UTC)',
  PRIMARY KEY (`live_id`, `segment_seq`),
  INDEX `idx_live_dir_start` (`live_id`, `direction`, `start_ms`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='batched live transcript segments flushed on seal, confirmation, delegation, checkpoint or close'
;
