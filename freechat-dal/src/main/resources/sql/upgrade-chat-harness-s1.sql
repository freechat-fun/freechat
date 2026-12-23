-- Apply once to an existing database to add FreeChat Harness S1 durable run storage,
-- O(1) materialized quota ledger, and chat_history.run_id linkage without altering existing rows.
USE `freechat`;

ALTER TABLE `chat_history`
  MODIFY COLUMN `message_origin` varchar(24) DEFAULT NULL COMMENT 'user-input | assistant-output | tool | template-example | system | task-result | live-confirmed; controls evidence eligibility',
  ADD COLUMN `run_id` char(36) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT 'owning harness run UUID for message rows; null for legacy rows and markers',
  ADD INDEX `idx_memory_run_id` (`memory_id`, `run_id`, `id`);

CREATE TABLE `chat_run_scope` (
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

CREATE TABLE `chat_run_quota` (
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

CREATE TABLE `chat_run` (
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

CREATE TABLE `chat_run_event` (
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

CREATE TABLE `chat_run_attempt` (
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
