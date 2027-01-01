

# CharacterBackendDetailsDTO

Character backend detailed information

## Properties

| Name | Type | Description | Notes |
|------------ | ------------- | ------------- | -------------|
|**requestId** | **String** | Request identifier |  [optional] |
|**backendId** | **String** | Character backend identifier |  [optional] |
|**gmtCreate** | **OffsetDateTime** | Creation time |  [optional] |
|**gmtModified** | **OffsetDateTime** | Modification time |  [optional] |
|**characterUid** | **String** | Character immutable identifier |  [optional] |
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
|**longTermMemoryWindowSize** | **Integer** | Max turns (a turn includes a user message and a character reply) in the character&#39;s long term memory |  [optional] |
|**proactiveChatWaitingTime** | **Integer** | Minutes to wait for a proactive chat |  [optional] |
|**initQuota** | **Long** | Initial quota when opening a chat |  [optional] |
|**quotaType** | **String** | Quota type: messages | tokens | none (not limited) |  [optional] |
|**enableAlbumTool** | **Boolean** | Enable character album image retrieval tool |  [optional] |
|**enableLive** | **Boolean** | Enable realtime voice/video Live feature |  [optional] |
|**liveModelId** | **String** | Realtime Live model identifier |  [optional] |
|**liveApiKeyName** | **String** | Api key name for realtime Live model |  [optional] |
|**liveApiKeyValue** | **String** | Masked api key value for realtime Live model |  [optional] |
|**liveParams** | **String** | Controlled parameters JSON for realtime Live model |  [optional] |
|**liveInitQuota** | **Long** | Initial Live trial quota in seconds |  [optional] |
|**liveQuotaType** | **String** | Live quota type: seconds | none |  [optional] |
|**tgBotId** | **Long** | Telegram-assigned bot id |  [optional] |
|**tgBotToken** | **String** | Telegram bot token issued by BotFather |  [optional] |
|**tgBotUsername** | **String** | Telegram bot username resolved via getMe (null when bot not active) |  [optional] |
|**tgBotLink** | **String** | Telegram invite link in the form https://t.me/&lt;username&gt; (null when bot not active) |  [optional] |



