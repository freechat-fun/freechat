CREATE DATABASE IF NOT EXISTS `freechat` CHARACTER SET utf8mb4;
USE `freechat`;

-- Private remote connector configuration only; no runtime state or plaintext header values.
CREATE TABLE IF NOT EXISTS `connector_info` (
  `connector_id` varchar(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  `user_id` varchar(32) COLLATE utf8mb4_bin NOT NULL,
  `revision` varchar(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  `name` varchar(64) NOT NULL,
  `transport` varchar(8) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  `url` varchar(2048) NOT NULL,
  `timeout` int NOT NULL DEFAULT 60000,
  `headers` json NOT NULL COMMENT 'header names mapped to encrypted values',
  `header_names` json NOT NULL COMMENT 'names only, readable without decryption',
  `active` tinyint NOT NULL DEFAULT 1,
  `gmt_create` datetime(6) NOT NULL,
  `gmt_modified` datetime(6) NOT NULL,
  PRIMARY KEY (`connector_id`),
  KEY `idx_connector_owner` (`user_id`, `gmt_modified`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Prompt-only skills contain metadata only; immutable file bodies live in the private FileStore.
CREATE TABLE IF NOT EXISTS `skill_info` (
  `skill_id` varchar(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  `user_id` varchar(32) COLLATE utf8mb4_bin NOT NULL,
  `revision` varchar(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  `name` varchar(128) NOT NULL,
  `description` text NOT NULL,
  `digest` varchar(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  `manifest` json NOT NULL COMMENT 'server-owned relative filenames, SHA-256 hashes and UTF-8 byte lengths',
  `gmt_create` datetime(6) NOT NULL,
  `gmt_modified` datetime(6) NOT NULL,
  PRIMARY KEY (`skill_id`),
  KEY `idx_skill_owner` (`user_id`, `gmt_modified`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Also serves as the durable review-attempt ledger and bounded file garbage-collection queue.
CREATE TABLE IF NOT EXISTS `skill_draft` (
  `draft_id` varchar(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  `skill_id` varchar(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  `user_id` varchar(32) COLLATE utf8mb4_bin NOT NULL,
  `revision` varchar(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  `expected_revision` varchar(32) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL,
  `name` varchar(128) DEFAULT NULL,
  `description` text DEFAULT NULL,
  `digest` varchar(64) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL,
  `manifest` json NOT NULL,
  `status` varchar(16) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  `expires_at` datetime(6) NOT NULL,
  `gc_after` datetime(6) DEFAULT NULL,
  `gmt_create` datetime(6) NOT NULL,
  `gmt_modified` datetime(6) NOT NULL,
  PRIMARY KEY (`draft_id`),
  UNIQUE KEY `uk_skill_revision` (`skill_id`, `revision`),
  KEY `idx_skill_attempts` (`user_id`, `gmt_create`),
  KEY `idx_skill_draft_owner` (`user_id`, `status`, `expires_at`),
  KEY `idx_skill_draft_gc` (`gc_after`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `user` (
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `user_id` varchar(32) NOT NULL COMMENT 'immutable user identifier',
  `username` varchar(128) NOT NULL COMMENT 'mutable user identifier',
  `password` varchar(128) NOT NULL,
  `nickname` varchar(128) DEFAULT NULL,
  `given_name` varchar(128) DEFAULT NULL,
  `middle_name` varchar(128) DEFAULT NULL,
  `family_name` varchar(128) DEFAULT NULL,
  `preferred_username` varchar(128) DEFAULT NULL,
  `profile` varchar(256) DEFAULT NULL,
  `picture` varchar(512) DEFAULT NULL,
  `website` varchar(256) DEFAULT NULL,
  `email` varchar(128) DEFAULT NULL,
  `email_verified` TINYINT NOT NULL DEFAULT 0,
  `gender` varchar(16) DEFAULT NULL,
  `birthdate` datetime DEFAULT NULL,
  `zoneinfo` varchar(32) DEFAULT NULL,
  `locale` varchar(32) DEFAULT NULL,
  `phone_number` varchar(32) DEFAULT NULL,
  `phone_number_verified` TINYINT NOT NULL DEFAULT 0,
  `address` json DEFAULT NULL,
  `updated_at` datetime DEFAULT NULL,
  `platform` varchar(128) NOT NULL DEFAULT 'system',
  `enabled` tinyint NOT NULL DEFAULT 1,
  `locked` tinyint NOT NULL DEFAULT 0,
  `expires_at` datetime DEFAULT NULL,
  `password_expires_at` datetime DEFAULT NULL,
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_user_pass` (`username`,`password`),
  KEY `idx_user_platform` (`username`,`platform`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='user table'
;

CREATE TABLE IF NOT EXISTS `authority` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `user_id` varchar(32) NOT NULL,
  `scope` text NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_scope` (`user_id`,`scope`(128)),
  INDEX `idx_user` (`user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=265 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='authority table'
;

CREATE TABLE IF NOT EXISTS `binding` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `user_id` varchar(32) NOT NULL,
  `platform` varchar(128) NOT NULL,
  `sub` varchar(256) NOT NULL,
  `iss` varchar(256) DEFAULT NULL,
  `aud` text DEFAULT NULL,
  `refresh_token` text DEFAULT NULL,
  `issued_at` datetime DEFAULT NULL,
  `expires_at` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  INDEX `idx_user` (`user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=265 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='oauth2 binding table'
;

CREATE TABLE IF NOT EXISTS `api_token` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `user_id` varchar(32) NOT NULL,
  `token` varchar(64) NOT NULL,
  `type` varchar(16) NOT NULL DEFAULT 'access',
  `policy` text DEFAULT NULL,
  `issued_at` datetime NOT NULL,
  `expires_at` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_token` (`token`),
  INDEX `idx_user` (`user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=265 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='api token table'
;

CREATE TABLE IF NOT EXISTS `prompt_info` (
  `prompt_id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT 'record identifier',
  `prompt_uid` varchar(32) NOT NULL COMMENT 'immutable prompt identifier',
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `user_id` varchar(32) NOT NULL,
  `parent_uid` varchar(32) DEFAULT NULL,
  `visibility` varchar(16) DEFAULT 'private',
  `name` varchar(128) NOT NULL COMMENT 'mutable prompt identifier',
  `type` varchar(16) DEFAULT 'string' COMMENT 'string | chat',
  `description` text DEFAULT NULL,
  `template` text DEFAULT NULL,
  `format` varchar(16) DEFAULT 'mustache' COMMENT 'mustache | f_string',
  `lang` varchar(16) DEFAULT 'en' COMMENT 'en | zh_CN | ...',
  `example` text DEFAULT NULL,
  `inputs` json DEFAULT NULL,
  `version` int unsigned DEFAULT 1,
  `ext` json DEFAULT NULL,
  `draft` text DEFAULT NULL,
  PRIMARY KEY (`prompt_id`),
  INDEX `idx_uid` (`prompt_uid`),
  INDEX `idx_visibility` (`visibility`),
  INDEX `idx_visibility_name` (`visibility`, `name`),
  INDEX `idx_user` (`user_id`),
  INDEX `idx_user_name` (`user_id`, `name`),
  INDEX `idx_modified` (`gmt_modified`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='prompt info table'
;

CREATE TABLE IF NOT EXISTS `agent_info` (
  `agent_id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT 'record identifier',
  `agent_uid` varchar(32) NOT NULL COMMENT 'immutable agent identifier',
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `user_id` varchar(32) NOT NULL,
  `parent_uid` varchar(32) DEFAULT NULL,
  `visibility` varchar(16) DEFAULT 'private',
  `name` varchar(128) NOT NULL COMMENT 'mutable agent identifier',
  `description` text DEFAULT NULL,
  `config` json DEFAULT NULL,
  `format` varchar(16) DEFAULT 'langflow',
  `example` text DEFAULT NULL,
  `parameters` json DEFAULT NULL,
  `version` int unsigned DEFAULT 1,
  `ext` json DEFAULT NULL,
  `draft` text DEFAULT NULL,
  PRIMARY KEY (`agent_id`),
  INDEX `idx_uid` (`agent_uid`),
  INDEX `idx_visibility` (`visibility`),
  INDEX `idx_visibility_name` (`visibility`, `name`),
  INDEX `idx_user` (`user_id`),
  INDEX `idx_user_name` (`user_id`, `name`),
  INDEX `idx_modified` (`gmt_modified`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='agent info table'
;

CREATE TABLE IF NOT EXISTS `plugin_info` (
  `plugin_id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT 'record identifier',
  `plugin_uid` varchar(32) NOT NULL COMMENT 'immutable plugin identifier',
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `user_id` varchar(32) NOT NULL,
  `visibility` varchar(16) DEFAULT 'private',
  `name` varchar(128) NOT NULL COMMENT 'mutable plugin identifier',
  `provider` text DEFAULT NULL COMMENT 'provider information',
  `manifest_info` text DEFAULT NULL COMMENT 'url or json',
  `manifest_format` varchar(16) DEFAULT 'dash_scope' COMMENT 'dash_scope | open_ai',
  `api_info` text DEFAULT NULL COMMENT 'url or json',
  `api_format` varchar(24) DEFAULT 'openapi_v3' COMMENT 'openapi_v3 | open_ai',
  `ext` json DEFAULT NULL,
  PRIMARY KEY (`plugin_id`),
  INDEX `idx_uid` (`plugin_uid`),
  INDEX `idx_visibility` (`visibility`),
  INDEX `idx_visibility_name` (`visibility`, `name`),
  INDEX `idx_user` (`user_id`),
  INDEX `idx_user_name` (`user_id`, `name`),
  INDEX `idx_modified` (`gmt_modified`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='plugin info table'
;

CREATE TABLE IF NOT EXISTS `character_info` (
  `character_id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT 'record identifier',
  `character_uid` varchar(32) NOT NULL COMMENT 'immutable character identifier',
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `user_id` varchar(32) NOT NULL,
  `parent_uid` varchar(32) DEFAULT NULL,
  `visibility` varchar(16) DEFAULT 'private',
  `name` varchar(128) NOT NULL COMMENT 'mutable character identifier',
  `description` text DEFAULT NULL,
  `nickname` varchar(128) DEFAULT NULL,
  `avatar` varchar(512) DEFAULT NULL,
  `picture` varchar(512) DEFAULT NULL,
  `video` varchar(512) DEFAULT NULL,
  `gender` varchar(16) DEFAULT 'other' COMMENT 'male | female | other',
  `lang` varchar(64) DEFAULT 'en' COMMENT 'en | zh | ...',
  `profile` text DEFAULT NULL,
  `greeting` text DEFAULT NULL,
  `chat_style` text DEFAULT NULL,
  `chat_example` text DEFAULT NULL,
  `default_scene` text DEFAULT NULL,
  `version` int unsigned DEFAULT 1,
  `ext` json DEFAULT NULL,
  `draft` text DEFAULT NULL,
  `priority` int unsigned DEFAULT 1,
  PRIMARY KEY (`character_id`),
  INDEX `idx_uid` (`character_uid`),
  INDEX `idx_visibility` (`visibility`),
  INDEX `idx_visibility_name` (`visibility`, `name`),
  INDEX `idx_user` (`user_id`),
  INDEX `idx_user_name` (`user_id`, `name`),
  INDEX `idx_modified` (`gmt_modified`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='character info table'
;

CREATE TABLE IF NOT EXISTS `character_backend` (
  `backend_id` varchar(32) NOT NULL,
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `character_uid` varchar(32) NOT NULL,
  `is_default` tinyint NOT NULL DEFAULT 0,
  `chat_prompt_task_id` varchar(32) NOT NULL,
  `greeting_prompt_task_id` varchar(32) DEFAULT NULL,
  `moderation_model_id` varchar(98) DEFAULT NULL,
  `moderation_api_key_name` varchar(64) DEFAULT NULL,
  `moderation_api_key_value` text DEFAULT NULL,
  `moderation_params` json DEFAULT NULL,
  `image_model_id` varchar(98) DEFAULT NULL,
  `image_api_key_name` varchar(64) DEFAULT NULL,
  `image_api_key_value` text DEFAULT NULL,
  `image_params` json DEFAULT NULL,
  `forward_to_user` tinyint NOT NULL DEFAULT 0,
  `message_window_size` int NOT NULL DEFAULT 100,
  `long_term_memory_window_size` int NOT NULL DEFAULT 0,
  `proactive_chat_waiting_time` int NOT NULL DEFAULT 0 COMMENT 'minutes, 0 for disabled',
  `init_quota` bigint unsigned DEFAULT 0,
  `quota_type` varchar(16) DEFAULT 'none' COMMENT 'messages | tokens | none',
  `enable_album_tool` tinyint NOT NULL DEFAULT 0,
  `enable_emotion` tinyint NOT NULL DEFAULT 0 COMMENT 'enable homeostatic emotion engine',
  `emotion_public` tinyint NOT NULL DEFAULT 0 COMMENT 'expose emotion dashboard/command when enable_emotion=1',
  `emotion_model_id` varchar(98) DEFAULT NULL COMMENT 'decision or fallback chat model id (e.g. [dash_scope]decision-model|decision)',
  `emotion_api_key_name` varchar(64) DEFAULT NULL COMMENT 'creator emotion model api key name',
  `emotion_api_key_value` text DEFAULT NULL COMMENT 'creator encrypted emotion model api key value',
  `emotion_params` json DEFAULT NULL COMMENT 'emotion config JSON {baseUrl,roleProfileId,protocol}',
  `enable_tts` tinyint NOT NULL DEFAULT 0,
  `tts_speaker_idx` varchar(32) DEFAULT NULL,
  `tts_speaker_wav` varchar(256) DEFAULT NULL,
  `tts_speaker_type` varchar(8) DEFAULT 'idx' COMMENT 'idx | wav',
  `enable_live` tinyint NOT NULL DEFAULT 0 COMMENT 'enable realtime voice/video live session',
  `live_model_id` varchar(98) DEFAULT NULL COMMENT 'realtime live model id (ModelType.LIVE)',
  `live_api_key_name` varchar(64) DEFAULT NULL COMMENT 'creator live api key name',
  `live_api_key_value` text DEFAULT NULL COMMENT 'creator encrypted live api key value',
  `live_params` json DEFAULT NULL COMMENT 'controlled live params JSON {baseUrl,voice,speechEagerness,enableVideoInput,enableScreenShare,videoRequiresByok,idleTimeoutSeconds}',
  `live_init_quota` bigint unsigned DEFAULT 0 COMMENT 'creator live trial quota in seconds',
  `live_quota_type` varchar(16) DEFAULT 'seconds' COMMENT 'seconds | none',
  `tg_bot_id` bigint DEFAULT NULL COMMENT 'telegram-assigned bot id (parsed from token prefix)',
  `tg_bot_token` varchar(128) DEFAULT NULL COMMENT 'telegram bot token issued by BotFather',
  PRIMARY KEY (`backend_id`),
  INDEX `idx_character` (`character_uid`),
  INDEX `idx_chat_prompt_task` (`chat_prompt_task_id`),
  INDEX `idx_tg_bot` (`tg_bot_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='character backend table'
;

CREATE TABLE IF NOT EXISTS `prompt_task` (
  `task_id` varchar(32) NOT NULL,
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `gmt_start` datetime DEFAULT NULL,
  `gmt_end` datetime DEFAULT NULL,
  `prompt_uid` varchar(32) DEFAULT NULL,
  `variables` json DEFAULT NULL COMMENT 'variables applied to the prompt template',
  `draft` tinyint NOT NULL DEFAULT 0 COMMENT 'whether to use the prompt draft content',
  `model_id` varchar(98) DEFAULT NULL,
  `api_key_name` varchar(64) DEFAULT NULL,
  `api_key_value` text DEFAULT NULL,
  `params` json DEFAULT NULL COMMENT 'model call parameters, the actual supported fields are related to modelId, depending on the model provider',
  `cron` varchar(32) DEFAULT NULL COMMENT 'cron expression for scheduled task',
  `status` varchar(16) DEFAULT NUll COMMENT 'pending | running | succeeded | failed | canceled',
  `ext` json DEFAULT NULL,
  PRIMARY KEY (`task_id`),
  INDEX `idx_prompt` (`prompt_uid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='prompt task table'
;

CREATE TABLE IF NOT EXISTS `chat_context` (
  `chat_id` varchar(32) NOT NULL,
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `gmt_read` datetime DEFAULT NULL,
  `chat_type` varchar(16) NOT NULL DEFAULT 'u2c' COMMENT 'u2c | u2u',
  `user_id` varchar(32) DEFAULT NULL,
  `user_nickname` varchar(128) DEFAULT NULL,
  `user_profile` text DEFAULT NULL,
  `backend_id` varchar(32) NOT NULL,
  `character_nickname` varchar(128) DEFAULT NULL,
  `about` text DEFAULT NULL,
  `api_key_name` varchar(64) DEFAULT NULL,
  `api_key_value` text DEFAULT NULL,
  `quota` bigint unsigned DEFAULT 0,
  `quota_type` varchar(16) DEFAULT 'none' COMMENT 'messages | tokens | none',
  `live_api_key_name` varchar(64) DEFAULT NULL COMMENT 'chatter BYOK live api key name',
  `live_api_key_value` text DEFAULT NULL COMMENT 'chatter encrypted BYOK live api key value',
  `live_quota` bigint unsigned DEFAULT 0 COMMENT 'chatter live trial quota in seconds',
  `live_quota_type` varchar(16) DEFAULT NULL COMMENT 'NULL=uninitialized legacy chat (lazy backfill) | seconds | none',
  `tg_user_id` bigint DEFAULT NULL COMMENT 'associated telegram user id (tg_user.tg_user_id)',
  `tg_chat_id` bigint DEFAULT NULL COMMENT 'associated telegram chat id (tg_chat.tg_chat_id)',
  `ext` json DEFAULT NULL,
  PRIMARY KEY (`chat_id`),
  INDEX `idx_user` (`user_id`),
  INDEX `idx_backend` (`backend_id`),
  INDEX `idx_tg_chat` (`tg_chat_id`),
  INDEX `idx_tg_user` (`tg_user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='chat context table'
;

CREATE TABLE IF NOT EXISTS `chat_history` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `memory_id` varchar(32) NOT NULL,
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `message` json DEFAULT NULL,
  `ext` json DEFAULT NULL,
  `enabled` tinyint NOT NULL DEFAULT 1,
  `tg_message_id` bigint DEFAULT NULL COMMENT 'associated telegram message id (tg_message.tg_message_id)',
  `turn_id` varchar(36) DEFAULT NULL COMMENT 'turn UUID shared by input, tool exchanges and final answer; null for unreconciled legacy rows',
  `record_kind` varchar(24) NOT NULL DEFAULT 'message' COMMENT 'message | turn-start | turn-complete | turn-abort; markers delimit durable turns',
  `source_message` json DEFAULT NULL COMMENT 'original user input before prompt transformation, retained as extraction evidence',
  `message_origin` varchar(24) DEFAULT NULL COMMENT 'user-input | assistant-output | tool | template-example | system | task-result | live-confirmed; controls evidence eligibility',
  `system_message_ref` varchar(160) DEFAULT NULL COMMENT 'chat-scoped immutable system prompt FileStore reference; no prompt body',
  `episode` bigint NOT NULL DEFAULT 0 COMMENT 'idle-delimited episode number within the chat',
  `run_id` char(36) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT 'owning harness run UUID for message rows; null for legacy rows and markers',
  PRIMARY KEY (`id`),
  INDEX `idx_memory` (`memory_id`),
  INDEX `idx_memory_enabled` (`memory_id`, `enabled`),
  INDEX `idx_tg_message` (`tg_message_id`),
  INDEX `idx_memory_enabled_id` (`memory_id`, `enabled`, `id`),
  INDEX `idx_memory_turn_id` (`memory_id`, `turn_id`, `id`),
  INDEX `idx_memory_run_id` (`memory_id`, `run_id`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='chat message table'
;

CREATE TABLE IF NOT EXISTS `chat_run_scope` (
  `chat_id` varchar(32) NOT NULL COMMENT 'persistent session scope; one run scope per chat_context.chat_id',
  `user_id` varchar(32) NOT NULL COMMENT 'trusted owner identity used to authorize scope access',
  `character_uid` varchar(32) NOT NULL COMMENT 'trusted character identity bound to this scope',
  `generation` bigint unsigned NOT NULL DEFAULT 1 COMMENT 'scope generation; incremented on clear/delete/rollback/context reset',
  `status` varchar(16) NOT NULL DEFAULT 'active' COMMENT 'active | deleted',
  `revision` bigint unsigned NOT NULL DEFAULT 0 COMMENT 'monotonically increasing scope revision',
  `active_run_id` char(36) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT 'currently claimed foreground run UUID',
  `active_lease_until` datetime(6) DEFAULT NULL COMMENT 'expiry of active foreground run lease (UTC)',
  `gmt_create` datetime(6) NOT NULL COMMENT 'scope row creation time (UTC)',
  `gmt_modified` datetime(6) NOT NULL COMMENT 'scope row last update time (UTC)',
  PRIMARY KEY (`chat_id`),
  INDEX `idx_status_lease_chat` (`status`, `active_lease_until`, `chat_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='chat harness scope generation and foreground coordination'
;

CREATE TABLE IF NOT EXISTS `chat_run_quota` (
  `quota_subject` varchar(128) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'chat:<chatId> | live-user:<userId> | live-chat:<chatId>',
  `seeded` tinyint NOT NULL DEFAULT 0 COMMENT '1 once historical baseline usage has been lazily materialized',
  `settled_tokens` bigint unsigned NOT NULL DEFAULT 0 COMMENT 'materialized settled token usage for O(1) quota checks',
  `settled_messages` bigint unsigned NOT NULL DEFAULT 0 COMMENT 'materialized settled message usage for O(1) quota checks',
  `reserved_tokens` bigint unsigned NOT NULL DEFAULT 0 COMMENT 'in-flight reserved token upper bound',
  `reserved_messages` bigint unsigned NOT NULL DEFAULT 0 COMMENT 'in-flight reserved message count',
  `settled_live_seconds` decimal(18,3) NOT NULL DEFAULT 0.000 COMMENT 'materialized settled live session duration in seconds',
  `reserved_live_seconds` decimal(18,3) NOT NULL DEFAULT 0.000 COMMENT 'in-flight reserved live slice duration in seconds',
  `active_live_connections` int unsigned NOT NULL DEFAULT 0 COMMENT 'active concurrent live connections for live-user subjects',
  `revision` bigint unsigned NOT NULL DEFAULT 0 COMMENT 'monotonically increasing ledger revision',
  `gmt_create` datetime(6) NOT NULL COMMENT 'quota row creation time (UTC)',
  `gmt_modified` datetime(6) NOT NULL COMMENT 'quota row last update time (UTC)',
  PRIMARY KEY (`quota_subject`),
  INDEX `idx_modified_subject` (`gmt_modified`, `quota_subject`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='O(1) materialized quota ledger for text and live runs'
;

CREATE TABLE IF NOT EXISTS `chat_run` (
  `run_id` char(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'run UUID',
  `chat_id` varchar(32) NOT NULL COMMENT 'chat_context.chat_id owning this run',
  `user_id` varchar(32) NOT NULL COMMENT 'trusted owner user_id',
  `character_uid` varchar(32) NOT NULL COMMENT 'trusted character_uid',
  `backend_id` varchar(32) NOT NULL COMMENT 'trusted character_backend.backend_id',
  `generation` bigint unsigned NOT NULL COMMENT 'chat_run_scope generation captured at admission',
  `driver` varchar(24) NOT NULL COMMENT 'FOREGROUND | TASK | LIVE_SESSION | LIVE_DELEGATION',
  `causal_run_id` char(36) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT 'parent run UUID if spawned causally',
  `root_run_id` char(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'root run UUID for budget and tree queries',
  `client_request_id` varchar(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'idempotency key scoped by (chat_id, generation)',
  `request_hash` char(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'SHA-256 hash of canonicalized request payload',
  `request_ref` varchar(256) DEFAULT NULL COMMENT 'optional FileStore reference for large/task/debug request artifact',
  `source_live_id` char(36) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT 'non-null only for LIVE_DELEGATION runs',
  `connection_generation` bigint unsigned DEFAULT NULL COMMENT 'live connection generation for LIVE_DELEGATION deduplication',
  `delegation_id` varchar(128) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT 'provider delegation identifier for LIVE_DELEGATION',
  `target_version` bigint unsigned NOT NULL DEFAULT 1 COMMENT 'monotonically incremented goal/target version',
  `state` varchar(24) NOT NULL COMMENT 'QUEUED | RUNNING | WAITING_APPROVAL | WAITING_EXTERNAL | RETRY_WAIT | SUCCEEDED | FAILED | CANCELLED | TIMED_OUT | NEEDS_RESTART',
  `phase` varchar(24) DEFAULT NULL COMMENT 'fine-grained runtime phase label',
  `revision` bigint unsigned NOT NULL DEFAULT 0 COMMENT 'optimistic CAS revision',
  `last_seq` bigint unsigned NOT NULL DEFAULT 0 COMMENT 'highest committed chat_run_event.seq for this run',
  `claim_token` char(36) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT 'active worker claim UUID',
  `claim_epoch` bigint unsigned NOT NULL DEFAULT 0 COMMENT 'incremented on every claim/reclaim to fence stale workers',
  `lease_until` datetime(6) DEFAULT NULL COMMENT 'renewable worker lease expiry (UTC)',
  `deadline` datetime(6) NOT NULL COMMENT 'absolute run deadline (UTC); never extended by renewal',
  `next_wake_at` datetime(6) DEFAULT NULL COMMENT 'unified wakeup/timeout index column; NULL for terminal states',
  `retry_at` datetime(6) DEFAULT NULL COMMENT 'scheduled backoff wakeup time (UTC)',
  `retry_count` int unsigned NOT NULL DEFAULT 0 COMMENT 'retry attempt counter',
  `cancel_requested_at` datetime(6) DEFAULT NULL COMMENT 'UTC timestamp when cooperative cancel was requested',
  `memory_turn_id` char(36) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT 'linked chat_history.turn_id when LTM is enabled',
  `source_message_id` bigint unsigned DEFAULT NULL COMMENT 'chat_history.id of triggering user message',
  `result_message_id` bigint unsigned DEFAULT NULL COMMENT 'chat_history.id of committed assistant result',
  `prompt_binding` json NOT NULL COMMENT 'compact prompt version/hash/cacheMode metadata',
  `budget_limits` json NOT NULL COMMENT 'effective run budget limits',
  `budget_reserved` json NOT NULL COMMENT 'currently reserved budget counters',
  `budget_reported` json NOT NULL COMMENT 'cumulative reported usage counters',
  `checkpoint_ref` varchar(256) DEFAULT NULL COMMENT 'FileStore reference to latest task checkpoint',
  `result_ref` varchar(256) DEFAULT NULL COMMENT 'inline JSON or FileStore reference to run result',
  `error_code` varchar(64) DEFAULT NULL COMMENT 'sanitized error code',
  `completed_at` datetime(6) DEFAULT NULL COMMENT 'terminal state timestamp (UTC)',
  `gc_after` datetime(6) DEFAULT NULL COMMENT 'earliest physical GC eligibility time (UTC)',
  `gmt_create` datetime(6) NOT NULL COMMENT 'run creation time (UTC)',
  `gmt_modified` datetime(6) NOT NULL COMMENT 'run last update time (UTC)',
  PRIMARY KEY (`run_id`),
  UNIQUE KEY `uk_chat_gen_request` (`chat_id`, `generation`, `client_request_id`),
  UNIQUE KEY `uk_live_delegation` (`source_live_id`, `connection_generation`, `delegation_id`),
  INDEX `idx_state_wake_run` (`next_wake_at`, `run_id`, `state`),
  INDEX `idx_chat_gen_create_run` (`chat_id`, `generation`, `gmt_create`, `run_id`),
  INDEX `idx_root_state_run` (`root_run_id`, `state`, `run_id`),
  INDEX `idx_gc_run` (`gc_after`, `run_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='durable harness run state machine, lease and scheduling metadata'
;

CREATE TABLE IF NOT EXISTS `chat_run_event` (
  `run_id` char(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'owning chat_run.run_id',
  `seq` bigint unsigned NOT NULL COMMENT 'monotonically increasing per-run lifecycle event sequence',
  `event_key` varchar(128) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'producer idempotency key within run',
  `event_type` varchar(48) NOT NULL COMMENT 'coarse lifecycle event type (deltas live in Redis Stream only)',
  `schema_version` int unsigned NOT NULL DEFAULT 1 COMMENT 'event payload schema version',
  `visibility` varchar(16) NOT NULL COMMENT 'public | internal',
  `payload` json NOT NULL COMMENT 'sanitized bounded event payload',
  `timestamp` datetime(6) NOT NULL COMMENT 'event timestamp (UTC)',
  `gmt_create` datetime(6) NOT NULL COMMENT 'row creation time (UTC)',
  `gmt_modified` datetime(6) NOT NULL COMMENT 'row last update time (UTC)',
  PRIMARY KEY (`run_id`, `seq`),
  UNIQUE KEY `uk_run_event_key` (`run_id`, `event_key`),
  INDEX `idx_run_visibility_seq` (`run_id`, `visibility`, `seq`),
  INDEX `idx_timestamp_run` (`timestamp`, `run_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='durable coarse-grained run lifecycle checkpoint journal'
;

CREATE TABLE IF NOT EXISTS `chat_run_attempt` (
  `attempt_id` char(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'unique model invocation attempt UUID',
  `run_id` char(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'owning chat_run.run_id',
  `target_version` bigint unsigned NOT NULL COMMENT 'chat_run.target_version for this attempt',
  `step_no` int unsigned NOT NULL DEFAULT 1 COMMENT 'step number within run (absorbs step metadata)',
  `attempt_no` int unsigned NOT NULL DEFAULT 1 COMMENT 'retry attempt ordinal within step',
  `state` varchar(24) NOT NULL COMMENT 'DISPATCH_INTENT | IN_FLIGHT | SUCCEEDED | FAILED | UNKNOWN',
  `model_id` varchar(98) NOT NULL COMMENT 'provider model identifier',
  `capability_hash` char(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'SHA-256 of authorized capabilities bound to this attempt',
  `request_hash` char(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'SHA-256 of assembled model request',
  `request_ref` varchar(256) DEFAULT NULL COMMENT 'optional FileStore reference for task/debug request snapshot',
  `provider_request_id` varchar(128) DEFAULT NULL COMMENT 'provider correlation or request ID',
  `quota_subject` varchar(128) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT 'chat_run_quota.quota_subject charged by this attempt',
  `reservation` json DEFAULT NULL COMMENT 'reserved quota upper bound for idempotent settlement',
  `reported_usage` json DEFAULT NULL COMMENT 'reported provider token usage',
  `usage_status` varchar(16) NOT NULL COMMENT 'PENDING | SETTLED | UNKNOWN | EXEMPT',
  `error_code` varchar(64) DEFAULT NULL COMMENT 'sanitized failure category',
  `diagnostic_ref` varchar(256) DEFAULT NULL COMMENT 'opaque reference to internal diagnostic record',
  `dispatch_at` datetime(6) DEFAULT NULL COMMENT 'provider dispatch timestamp (UTC)',
  `completed_at` datetime(6) DEFAULT NULL COMMENT 'attempt completion timestamp (UTC)',
  `gmt_create` datetime(6) NOT NULL COMMENT 'row creation time (UTC)',
  `gmt_modified` datetime(6) NOT NULL COMMENT 'row last update time (UTC)',
  PRIMARY KEY (`attempt_id`),
  UNIQUE KEY `uk_run_ver_step_attempt` (`run_id`, `target_version`, `step_no`, `attempt_no`),
  INDEX `idx_quota_state_attempt` (`quota_subject`, `state`, `attempt_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='durable model dispatch attempts, step metadata and usage settlement ledger'
;

CREATE TABLE IF NOT EXISTS `chat_run_tool_call` (
  `tool_call_id` char(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'unique tool call UUID',
  `run_id` char(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'owning chat_run.run_id',
  `target_version` bigint unsigned NOT NULL COMMENT 'chat_run.target_version bound to this tool call',
  `step_no` int unsigned NOT NULL COMMENT 'step number within run',
  `ordinal` int unsigned NOT NULL COMMENT '0-based batch ordinal within step',
  `provider_tool_id` varchar(128) DEFAULT NULL COMMENT 'provider tool call correlation ID',
  `tool_name` varchar(128) NOT NULL COMMENT 'registered tool name',
  `capability_hash` char(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'SHA-256 of authorized capability catalog',
  `arguments_hash` char(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'SHA-256 of canonical arguments JSON',
  `arguments_ref` varchar(256) NOT NULL COMMENT 'inline JSON or RunArtifactStore reference',
  `effect` varchar(16) NOT NULL COMMENT 'READ_ONLY | LOCAL_WRITE | EXTERNAL_WRITE | UNKNOWN',
  `state` varchar(24) NOT NULL COMMENT 'PREPARED | WAITING_APPROVAL | DISPATCHED | SUCCEEDED | FAILED | UNKNOWN | DENIED | CANCELLED | SUPERSEDED',
  `idempotency_key` varchar(128) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT 'stable key derived from ToolIdentity; invariant across retries',
  `receipt_ref` varchar(256) DEFAULT NULL COMMENT 'inline receipt summary or RunArtifactStore reference',
  `result_ref` varchar(256) DEFAULT NULL COMMENT 'inline result or RunArtifactStore spill reference',
  `approval_hash` char(64) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT 'SHA-256 binding toolName+args+identity+capHash+targetVersion+generation+expiresAt',
  `approval_expires_at` datetime(6) DEFAULT NULL COMMENT 'approval expiration deadline (UTC)',
  `approval_state` varchar(16) NOT NULL DEFAULT 'none' COMMENT 'none | pending | approved | rejected | expired',
  `decision_user_id` varchar(32) DEFAULT NULL COMMENT 'user who approved or rejected the tool call',
  `decision_at` datetime(6) DEFAULT NULL COMMENT 'approval decision timestamp (UTC)',
  `error_code` varchar(64) DEFAULT NULL COMMENT 'sanitized error code',
  `started_at` datetime(6) DEFAULT NULL COMMENT 'dispatch start time (UTC)',
  `settled_at` datetime(6) DEFAULT NULL COMMENT 'receipt settlement time (UTC)',
  `gmt_create` datetime(6) NOT NULL COMMENT 'row creation time (UTC)',
  `gmt_modified` datetime(6) NOT NULL COMMENT 'row last update time (UTC)',
  PRIMARY KEY (`tool_call_id`),
  UNIQUE KEY `uk_run_ver_step_ordinal` (`run_id`, `target_version`, `step_no`, `ordinal`),
  INDEX `idx_run_state_call` (`run_id`, `state`, `tool_call_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='durable task tool call ledger, approval bindings and side-effect receipts'
;

CREATE TABLE IF NOT EXISTS `chat_run_delivery` (
  `delivery_id` char(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'unique delivery outbox UUID',
  `source_run_id` char(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'producing task chat_run.run_id',
  `target_version` bigint unsigned NOT NULL COMMENT 'task target_version that produced this result',
  `chat_id` varchar(32) NOT NULL COMMENT 'destination chat_context.chat_id',
  `generation` bigint unsigned NOT NULL COMMENT 'chat_run_scope generation at task creation',
  `destination` varchar(16) NOT NULL COMMENT 'TEXT | LIVE',
  `live_id` char(36) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT 'target chat_live_session.live_id when destination=LIVE',
  `connection_generation` bigint unsigned DEFAULT NULL COMMENT 'target Live connection generation',
  `result_hash` char(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'SHA-256 of canonical task result',
  `payload_ref` varchar(256) NOT NULL COMMENT 'inline JSON or RunArtifactStore reference',
  `state` varchar(24) NOT NULL COMMENT 'PENDING | CLAIMED | DELIVERED | FAILED | SUPERSEDED | DROPPED | UNKNOWN',
  `due_at` datetime(6) NOT NULL COMMENT 'earliest delivery attempt timestamp (UTC)',
  `claim_token` char(36) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT 'active delivery worker claim UUID',
  `lease_until` datetime(6) DEFAULT NULL COMMENT 'delivery worker lease expiry (UTC)',
  `destination_run_id` char(36) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT 'created TASK_RESULT foreground run UUID',
  `destination_message_id` bigint unsigned DEFAULT NULL COMMENT 'committed chat_history.id in destination chat',
  `provider_event_id` varchar(128) DEFAULT NULL COMMENT 'provider acknowledgement ID for Live delivery',
  `delegation_id` varchar(128) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT 'provider delegation ID for Live delivery',
  `error_code` varchar(64) DEFAULT NULL COMMENT 'sanitized failure code',
  `gc_after` datetime(6) DEFAULT NULL COMMENT 'earliest GC eligibility timestamp (UTC)',
  `gmt_create` datetime(6) NOT NULL COMMENT 'row creation time (UTC)',
  `gmt_modified` datetime(6) NOT NULL COMMENT 'row last update time (UTC)',
  PRIMARY KEY (`delivery_id`),
  UNIQUE KEY `uk_source_ver_dest` (`source_run_id`, `target_version`, `destination`),
  INDEX `idx_state_due_delivery` (`state`, `due_at`, `delivery_id`),
  INDEX `idx_gc_delivery` (`gc_after`, `delivery_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='durable task result delivery outbox with generation and targetVersion gates'
;

CREATE TABLE IF NOT EXISTS `chat_live_session` (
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

CREATE TABLE IF NOT EXISTS `chat_live_segment` (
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

CREATE TABLE IF NOT EXISTS `chat_memory_state` (
  `chat_id` varchar(32) NOT NULL COMMENT 'persistent session scope; one memory state per chat_context.chat_id',
  `user_id` varchar(32) NOT NULL COMMENT 'trusted owner identity used to scope memory access',
  `character_uid` varchar(32) NOT NULL COMMENT 'trusted character identity used to scope memory access',
  `store_type` varchar(32) NOT NULL COMMENT 'embedding store type selecting the long-term memory collection',
  `generation` bigint NOT NULL DEFAULT 1 COMMENT 'scope generation; incremented to invalidate stale memory and writers',
  `version` bigint NOT NULL DEFAULT 0 COMMENT 'revision of published memory, finalized history or lifecycle state',
  `status` varchar(16) NOT NULL DEFAULT 'active' COMMENT 'active | disabled | deleted; deleted state is retained as a tombstone',
  `fingerprint` varchar(64) NOT NULL COMMENT 'configuration hash used to reject incompatible memory and extraction work',
  `last_activity` datetime(6) NOT NULL COMMENT 'latest chat activity time (UTC); lease renewal does not reset idle time',
  `latest_finalized_id` bigint NOT NULL DEFAULT 0 COMMENT 'highest finalized chat_history boundary, including completed and aborted turns',
  `episode` bigint NOT NULL DEFAULT 0 COMMENT 'current idle-delimited episode number within the chat',
  `overflow_through_id` bigint NOT NULL DEFAULT 0 COMMENT 'inclusive finalized-history cursor covered by overflow compression or abort skipping',
  `idle_through_id` bigint NOT NULL DEFAULT 0 COMMENT 'inclusive finalized-history cursor processed by idle consolidation; independent of overflow',
  `summary_id` varchar(36) DEFAULT NULL COMMENT 'committed rolling summary record UUID in Milvus; no summary body stored here',
  `profile_id` varchar(36) DEFAULT NULL COMMENT 'paired user-fact and character-delta snapshot UUID in Milvus; no profile bodies stored here',
  `profile_revalidation_pending` tinyint NOT NULL DEFAULT 0 COMMENT '1 hides the stored profile until it is revalidated against the current configuration',
  `turn_token` varchar(36) DEFAULT NULL COMMENT 'active invocation fencing UUID; null when no turn owns the session',
  `turn_lease_until` datetime(6) DEFAULT NULL COMMENT 'renewable turn lease expiry (UTC), bounded by turn_deadline',
  `turn_deadline` datetime(6) DEFAULT NULL COMMENT 'absolute turn expiry (UTC); never extended by renewal',
  `turn_revision` bigint NOT NULL DEFAULT 0 COMMENT 'revision advanced on turn admission, renewal, finalization or revocation',
  `due_at` datetime(6) DEFAULT NULL COMMENT 'earliest idle consolidation or profile revalidation time (UTC); null when not scheduled',
  `retry_at` datetime(6) DEFAULT NULL COMMENT 'retry backoff expiry (UTC); null when no backoff applies',
  `retry_attempts` int NOT NULL DEFAULT 0 COMMENT 'background extraction failure count checked against the configured retry limit',
  `claim_token` varchar(36) DEFAULT NULL COMMENT 'background extraction claim UUID; null when no worker owns the job',
  `claim_lease_until` datetime(6) DEFAULT NULL COMMENT 'renewable extraction claim expiry (UTC), bounded by claim_deadline',
  `claim_deadline` datetime(6) DEFAULT NULL COMMENT 'absolute extraction job expiry (UTC); never extended by renewal',
  `reconciled_through_id` bigint NOT NULL DEFAULT 0 COMMENT 'inclusive chat_history cursor scanned for durable turn and provenance reconciliation',
  `gmt_create` datetime(6) NOT NULL COMMENT 'state row creation time (UTC)',
  `gmt_modified` datetime(6) NOT NULL COMMENT 'state row last update time (UTC)',
  PRIMARY KEY (`chat_id`),
  INDEX `idx_status_due_chat` (`status`, `due_at`, `chat_id`),
  INDEX `idx_status_retry_chat` (`status`, `retry_at`, `chat_id`),
  INDEX `idx_claim_lease` (`claim_lease_until`),
  INDEX `idx_turn_lease` (`turn_lease_until`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='session memory scope, cursors and leases; derived memory bodies remain in Milvus'
;

CREATE TABLE IF NOT EXISTS `chat_memory_commit` (
  `attempt_id` varchar(36) NOT NULL COMMENT 'unique publication, checkpoint, provider-call receipt or control-record UUID',
  `chat_id` varchar(32) NOT NULL COMMENT 'persistent session whose memory or usage this record belongs to',
  `generation` bigint NOT NULL COMMENT 'historical scope generation retained for validation and safe vector cleanup',
  `operation` varchar(24) NOT NULL COMMENT 'OVERFLOW | IDLE | REVALIDATE | CHECKPOINT_* | SKIP_* | USAGE | CHAT_USAGE | RECONCILE | SCOPE | GC_IDS | LEGACY_GC',
  `source_start_id` bigint NOT NULL COMMENT 'inclusive source chat_history range start; zero for operations without a source range',
  `source_end_id` bigint NOT NULL COMMENT 'inclusive source boundary or operation-specific history reference; zero when not applicable',
  `expected_cursor` bigint NOT NULL COMMENT 'source cursor captured before work; publication requires it to remain unchanged',
  `expected_head` varchar(36) DEFAULT NULL COMMENT 'summary or profile head captured before work; compared during publication',
  `lease_token` varchar(36) NOT NULL COMMENT 'owning turn or extraction claim UUID; operation-specific identity for control records',
  `status` varchar(16) NOT NULL DEFAULT 'prepared' COMMENT 'prepared | committed | checkpoint | terminal | skipped | usage | control | reconciling | reconciled',
  `fingerprint` varchar(64) NOT NULL COMMENT 'configuration hash captured for this operation; checked before publishing or loading memory',
  `schema_version` int NOT NULL DEFAULT 1 COMMENT 'structured memory record schema version; separates current records from legacy vectors',
  `model_id` varchar(98) NOT NULL COMMENT 'provider model identifier for attribution; none for operations without a model call',
  `manifest` json NOT NULL COMMENT 'bounded vector UUID, kind and content-hash manifest; no memory bodies',
  `progress` json DEFAULT NULL COMMENT 'bounded source hashes, checkpoint positions or control metadata; no source or derived prose',
  `token_usage` json DEFAULT NULL COMMENT 'reported provider token counts; USAGE and CHAT_USAGE keep extraction and conversation costs separate',
  `error_category` varchar(64) DEFAULT NULL COMMENT 'sanitized failure or retirement code; never raw exception text or private payloads',
  `lease_until` datetime(6) NOT NULL COMMENT 'captured validation deadline (UTC) for prepared work; historical metadata for other statuses',
  `gc_after` datetime(6) DEFAULT NULL COMMENT 'earliest physical cleanup or repeated tombstone sweep time (UTC); null when not scheduled',
  `gmt_create` datetime(6) NOT NULL COMMENT 'ledger row creation time (UTC)',
  `gmt_modified` datetime(6) NOT NULL COMMENT 'ledger row last update time (UTC)',
  PRIMARY KEY (`attempt_id`),
  INDEX `idx_chat_generation_status` (`chat_id`, `generation`, `status`),
  INDEX `idx_status_gc_attempt` (`status`, `gc_after`, `attempt_id`),
  INDEX `idx_chat_generation_operation_end` (`chat_id`, `generation`, `operation`, `source_end_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='memory publication, checkpoint, usage and cleanup ledger; metadata only, no memory bodies'
;

CREATE TABLE IF NOT EXISTS `chat_emotion_state` (
  `chat_id` varchar(32) NOT NULL COMMENT 'related chat_context.chat_id',
  `backend_id` varchar(32) NOT NULL COMMENT 'related character_backend.backend_id',
  `role_profile_id` varchar(64) NOT NULL DEFAULT 'direct_sensitive' COMMENT 'emotion role profile preset id',
  `generation` bigint unsigned NOT NULL DEFAULT 1 COMMENT 'monotonic lifecycle generation incremented on clear/delete/rollback',
  `version` bigint unsigned NOT NULL DEFAULT 0 COMMENT 'optimistic lock CAS counter incremented on every state write',
  `turn_index` int unsigned NOT NULL DEFAULT 0 COMMENT 'monotonic active emotion turn counter within current branch',
  `last_committed_message_id` bigint unsigned DEFAULT NULL COMMENT 'latest committed chat_history.id bound to this state',
  `last_request_id` varchar(64) DEFAULT NULL COMMENT 'idempotency key of latest committed turn',
  `last_turn_at` datetime(6) DEFAULT NULL COMMENT 'server UTC timestamp when latest effective user turn was received',
  `post_dopamine` decimal(7,6) NOT NULL COMMENT 'next-turn fast state [0,1] (unboosted, post-catharsis)',
  `post_cortisol` decimal(7,6) NOT NULL COMMENT 'next-turn fast state [0,1] (unboosted, post-catharsis)',
  `post_oxytocin` decimal(7,6) NOT NULL COMMENT 'next-turn fast state [0,1] (unboosted to prevent ratcheting)',
  `post_arousal` decimal(7,6) NOT NULL COMMENT 'next-turn fast state [0,1]',
  `post_attachment_gap` decimal(7,6) NOT NULL COMMENT 'next-turn fast state [0,1]',
  `post_self_worth` decimal(7,6) NOT NULL COMMENT 'next-turn fast state [0,1]',
  `display_dopamine` decimal(7,6) NOT NULL COMMENT 'panel display snapshot (state_after aligned with display_explanation)',
  `display_cortisol` decimal(7,6) NOT NULL COMMENT 'panel display snapshot (state_after before catharsis)',
  `display_oxytocin` decimal(7,6) NOT NULL COMMENT 'panel display snapshot (state_after including relational boost)',
  `display_arousal` decimal(7,6) NOT NULL COMMENT 'panel display snapshot',
  `display_attachment_gap` decimal(7,6) NOT NULL COMMENT 'panel display snapshot',
  `display_self_worth` decimal(7,6) NOT NULL COMMENT 'panel display snapshot',
  `bond_intimacy` decimal(7,6) NOT NULL DEFAULT 0.150000 COMMENT 'slow zero-decay ledger [0,0.98]',
  `guardedness` decimal(7,6) NOT NULL DEFAULT 0.160000 COMMENT 'slow zero-decay ledger [0,0.98]',
  `romantic_pull` decimal(7,6) NOT NULL DEFAULT 0.040000 COMMENT 'slow zero-decay ledger [0,0.98]',
  `primary_imbalance_key` varchar(32) NOT NULL DEFAULT 'dopamine',
  `tension_energy` decimal(9,6) NOT NULL DEFAULT 0.000000,
  `active_drive_code` varchar(32) NOT NULL DEFAULT 'BASELINE_EASY',
  `boundary_guard_level` varchar(32) NOT NULL DEFAULT 'OPEN',
  `guidance_lang` varchar(8) NOT NULL DEFAULT 'en' COMMENT 'en | zh | ja | ta',
  `display_explanation` text DEFAULT NULL COMMENT 'sanitized user-facing explanation in character lang (no prompt directives)',
  `stimulus_interpretation` text DEFAULT NULL COMMENT 'sanitized stimulus summary in character lang',
  `last_encode_status` varchar(24) NOT NULL DEFAULT 'OK' COMMENT 'OK | FALLBACK_TIMEOUT | FALLBACK_ERROR | FALLBACK_INVALID | INIT',
  `safety_intercepted` tinyint NOT NULL DEFAULT 0,
  `intercept_reason` varchar(128) DEFAULT NULL,
  `gmt_create` datetime(6) NOT NULL,
  `gmt_modified` datetime(6) NOT NULL,
  PRIMARY KEY (`chat_id`),
  INDEX `idx_backend` (`backend_id`),
  INDEX `idx_modified` (`gmt_modified`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='per-chat current homeostatic emotion snapshot with generation and CAS version'
;

CREATE TABLE IF NOT EXISTS `chat_emotion_history` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `chat_id` varchar(32) NOT NULL COMMENT 'related chat_context.chat_id',
  `generation` bigint unsigned NOT NULL COMMENT 'lifecycle generation when committed',
  `turn_index` int unsigned NOT NULL COMMENT '1-based monotonic emotion turn index within active branch',
  `chat_history_id` bigint unsigned DEFAULT NULL COMMENT 'committed chat_history.id of assistant reply',
  `request_id` varchar(64) DEFAULT NULL COMMENT 'idempotency key (runId / clientRequestId)',
  `active` tinyint NOT NULL DEFAULT 1 COMMENT '1=active branch, 0=invalidated by regenerate rollback or clear',
  `role_profile_id` varchar(64) NOT NULL,
  `turn_at` datetime(6) NOT NULL COMMENT 'server UTC timestamp of user turn',
  `hours_since_last` decimal(10,4) NOT NULL DEFAULT 0.0000,
  `encode_status` varchar(24) NOT NULL DEFAULT 'OK' COMMENT 'OK | FALLBACK_TIMEOUT | FALLBACK_ERROR | FALLBACK_INVALID',
  `state_before_json` json NOT NULL,
  `state_decay_json` json NOT NULL,
  `stimulus_json` json NOT NULL,
  `state_fast_after_json` json NOT NULL,
  `state_after_json` json NOT NULL,
  `state_post_reply_json` json NOT NULL,
  `drift_json` json NOT NULL,
  `relational_before_json` json NOT NULL,
  `relational_after_json` json NOT NULL,
  `relational_oxytocin_boost` decimal(8,6) NOT NULL DEFAULT 0.000000,
  `primary_imbalance_key` varchar(32) NOT NULL,
  `tension_energy` decimal(9,6) NOT NULL,
  `active_drive_code` varchar(32) NOT NULL,
  `boundary_guard_level` varchar(32) NOT NULL,
  `catharsis_relief` decimal(8,6) NOT NULL DEFAULT 0.000000,
  `safety_intercepted` tinyint NOT NULL DEFAULT 0,
  `intercept_reason` varchar(128) DEFAULT NULL,
  `decision_model_id` varchar(98) DEFAULT NULL,
  `decision_latency_ms` int unsigned DEFAULT NULL,
  `guidance_lang` varchar(8) NOT NULL DEFAULT 'en',
  `display_explanation` text DEFAULT NULL,
  `stimulus_interpretation` text DEFAULT NULL,
  `gmt_create` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_chat_gen_turn` (`chat_id`, `generation`, `turn_index`),
  INDEX `idx_chat_active_id` (`chat_id`, `active`, `id`),
  INDEX `idx_chat_history` (`chat_id`, `chat_history_id`),
  UNIQUE KEY `uk_chat_request` (`chat_id`, `request_id`),
  INDEX `idx_gmt_create` (`gmt_create`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='per-turn emotion transition ledger; no raw chat prose stored'
;

CREATE TABLE IF NOT EXISTS `rag_task` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `gmt_start` datetime DEFAULT NULL,
  `gmt_end` datetime DEFAULT NULL,
  `character_uid` varchar(32) NOT NULL,
  `source_type` varchar(16) NOT NULL DEFAULT 'file' COMMENT 'file | url',
  `source` text NOT NULL,
  `max_segment_size` int NOT NULL DEFAULT 300,
  `max_overlap_size` int NOT NULL DEFAULT 30,
  `status` varchar(16) DEFAULT NUll COMMENT 'pending | running | succeeded | failed | canceled',
  `ext` json DEFAULT NULL,
  PRIMARY KEY (`id`),
  INDEX `idx_character` (`character_uid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='rag task table'
;

CREATE TABLE IF NOT EXISTS `tag` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `content` varchar(32) NOT NULL,
  `refer_type` varchar(32) DEFAULT 'prompt',
  `refer_id` varchar(32) DEFAULT NULL,
  `user_id` varchar(32) NOT NULL,
  PRIMARY KEY (`id`),
  INDEX `idx_content` (`content`),
  INDEX `idx_refer_type` (`refer_type`),
  INDEX `idx_refer` (`refer_type`, `refer_id`)
) ENGINE=InnoDB AUTO_INCREMENT=265 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='tag table'
;

CREATE TABLE IF NOT EXISTS `ai_model` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `model_id` varchar(32) NOT NULL,
  `refer_type` varchar(32) DEFAULT 'prompt',
  `refer_id` varchar(32) DEFAULT NULL,
  PRIMARY KEY (`id`),
  INDEX `idx_model_id` (`model_id`),
  INDEX `idx_refer_type` (`refer_type`),
  INDEX `idx_refer` (`refer_type`, `refer_id`)
) ENGINE=InnoDB AUTO_INCREMENT=265 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='ai model table'
;

CREATE TABLE IF NOT EXISTS `org_relationship` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `user_id` varchar(32) NOT NULL,
  `owner_id` varchar(32) NOT NULL,
  `is_virtual` tinyint NOT NULL DEFAULT 0,
  `enabled` tinyint NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  INDEX `idx_user_id` (`user_id`),
  INDEX `idx_owner_id` (`owner_id`)
) ENGINE=InnoDB AUTO_INCREMENT=265 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='organization relationship table'
;

CREATE TABLE IF NOT EXISTS `interactive_stats` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `refer_type` varchar(32) DEFAULT 'prompt',
  `refer_id` varchar(32) DEFAULT NULL,
  `view_count` bigint unsigned DEFAULT 0,
  `refer_count` bigint unsigned DEFAULT 0,
  `recommend_count` bigint unsigned DEFAULT 0,
  `score_count` bigint unsigned DEFAULT 0,
  `score` bigint unsigned DEFAULT 0,
  PRIMARY KEY (`id`),
  INDEX `idx_refer_type` (`refer_type`),
  INDEX `idx_refer` (`refer_type`, `refer_id`)
) ENGINE=InnoDB AUTO_INCREMENT=265 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='interactive statistics table'
;

CREATE TABLE IF NOT EXISTS `interactive_stats_score_details` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `refer_type` varchar(32) DEFAULT 'prompt',
  `refer_id` varchar(32) DEFAULT NULL,
  `user_id` varchar(32) NOT NULL,
  `score` bigint unsigned DEFAULT 0,
  PRIMARY KEY (`id`),
  INDEX `idx_refer` (`refer_type`, `refer_id`),
  INDEX `idx_user_refer` (`user_id`, `refer_type`, `refer_id`)
) ENGINE=InnoDB AUTO_INCREMENT=265 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='interactive statistics score details table'
;

CREATE TABLE IF NOT EXISTS `ai_api_key` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `gmt_used` datetime DEFAULT NULL,
  `name` varchar(64) NOT NULL,
  `provider` varchar(32) DEFAULT 'unknown',
  `token` text NOT NULL,
  `enabled` tinyint NOT NULL DEFAULT 1,
  `user_id` varchar(32) NOT NULL,
  PRIMARY KEY (`id`),
  INDEX `idx_user_provider` (`user_id`, `provider`)
) ENGINE=InnoDB AUTO_INCREMENT=265 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI provider API-KEY info'
;

CREATE TABLE IF NOT EXISTS `short_link` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `token` varchar(32) NOT NULL,
  `path` varchar(256) NOT NULL,
  `expires_at` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_token` (`token`),
  INDEX `idx_path` (`path`)
) ENGINE=InnoDB AUTO_INCREMENT=265 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='short link info'
;

CREATE TABLE IF NOT EXISTS `tg_user` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `backend_id` varchar(32) NOT NULL COMMENT 'related character_backend.backend_id',
  `tg_user_id` bigint NOT NULL COMMENT 'telegram user id',
  `username` varchar(64) DEFAULT NULL COMMENT 'telegram username (without @)',
  `first_name` varchar(128) DEFAULT NULL,
  `last_name` varchar(128) DEFAULT NULL,
  `ext` json DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_backend_tg_user` (`backend_id`, `tg_user_id`),
  INDEX `idx_backend` (`backend_id`)
) ENGINE=InnoDB AUTO_INCREMENT=265 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='telegram user info table'
;

CREATE TABLE IF NOT EXISTS `tg_chat` (
  `chat_id` varchar(32) NOT NULL COMMENT 'immutable chat session identifier',
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `backend_id` varchar(32) NOT NULL COMMENT 'related character_backend.backend_id',
  `tg_chat_id` bigint NOT NULL COMMENT 'telegram chat id',
  `chat_type` varchar(16) NOT NULL DEFAULT 'private' COMMENT 'private | group | supergroup',
  `title` varchar(256) DEFAULT NULL COMMENT 'group title, null for private chats',
  `ext` json DEFAULT NULL,
  PRIMARY KEY (`chat_id`),
  UNIQUE KEY `uk_backend_tg_chat` (`backend_id`, `tg_chat_id`),
  INDEX `idx_backend` (`backend_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='telegram chat session table'
;

CREATE TABLE IF NOT EXISTS `tg_message` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `gmt_create` datetime NOT NULL,
  `gmt_modified` datetime NOT NULL,
  `chat_id` varchar(32) NOT NULL COMMENT 'related tg_chat.chat_id',
  `tg_message_id` bigint NOT NULL COMMENT 'telegram message id',
  `tg_user_id` bigint DEFAULT NULL COMMENT 'sender telegram user id (null when direction=out)',
  `direction` varchar(8) NOT NULL DEFAULT 'in' COMMENT 'in | out',
  `message_type` varchar(16) NOT NULL DEFAULT 'text' COMMENT 'text | photo | voice | video | document | sticker | command',
  `content` text DEFAULT NULL COMMENT 'plain text content',
  `payload` json DEFAULT NULL COMMENT 'raw telegram update payload',
  `ext` json DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_chat_tg_message` (`chat_id`, `tg_message_id`),
  INDEX `idx_chat` (`chat_id`),
  INDEX `idx_tg_user` (`tg_user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=265 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='telegram message history table'
;
