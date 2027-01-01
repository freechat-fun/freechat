

# CharacterBackendDTO

Character backend information

## Properties

| Name | Type | Description | Notes |
|------------ | ------------- | ------------- | -------------|
|**isDefault** | **Boolean** | Whether it is the default backend |  [optional] |
|**chatPromptTaskId** | **String** | Prompt task identifier for chat |  [optional] |
|**greetingPromptTaskId** | **String** | Prompt task identifier for greeting |  [optional] |
|**moderationModelId** | **String** | Moderation model for the character&#39;s response |  [optional] |
|**moderationApiKeyName** | **String** | Api key name for moderation model |  [optional] |
|**moderationApiKeyValue** | **String** | Api key value for moderation model |  [optional] |
|**moderationParams** | **String** | Parameters for moderation model |  [optional] |
|**imageModelId** | **String** | Image model for the character |  [optional] |
|**imageApiKeyName** | **String** | Api key name for image model |  [optional] |
|**imageApiKeyValue** | **String** | Api key value for image model |  [optional] |
|**imageParams** | **String** | Parameters for image model |  [optional] |
|**messageWindowSize** | **Integer** | Max messages in the character&#39;s memory |  [optional] |
|**longTermMemoryWindowSize** | **Integer** | Max turns (a turn includes a user message and a character reply) in the character&#39;s long term memory, 0 to disable |  [optional] |
|**proactiveChatWaitingTime** | **Integer** | Minutes to wait for a proactive chat |  [optional] |
|**initQuota** | **Long** | Initial quota when opening a chat |  [optional] |
|**quotaType** | **String** | Quota type: messages | tokens | none (not limited) |  [optional] |
|**enableAlbumTool** | **Boolean** | Enable character album image retrieval tool |  [optional] |
|**enableLive** | **Boolean** | Enable realtime voice/video Live feature |  [optional] |
|**liveModelId** | **String** | Realtime Live model identifier (ModelType.LIVE) |  [optional] |
|**liveApiKeyName** | **String** | Api key name for realtime Live model |  [optional] |
|**liveApiKeyValue** | **String** | Api key value for realtime Live model |  [optional] |
|**liveParams** | **String** | Controlled parameters JSON for realtime Live model |  [optional] |
|**liveInitQuota** | **Long** | Initial Live trial quota in seconds when opening a chat |  [optional] |
|**liveQuotaType** | **String** | Live quota type: seconds | none (not limited) |  [optional] |
|**tgBotId** | **Long** | Telegram-assigned bot id (parsed from token prefix; derived server-side if omitted) |  [optional] |
|**tgBotToken** | **String** | Telegram bot token issued by BotFather (format: &#39;&lt;bot_id&gt;:&lt;secret&gt;&#39;) |  [optional] |



