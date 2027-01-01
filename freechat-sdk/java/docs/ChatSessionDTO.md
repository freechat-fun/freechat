

# ChatSessionDTO

Chat session

## Properties

| Name | Type | Description | Notes |
|------------ | ------------- | ------------- | -------------|
|**context** | [**ChatContextDTO**](ChatContextDTO.md) | Chat context |  [optional] |
|**character** | [**CharacterSummaryDTO**](CharacterSummaryDTO.md) | Character summary info |  [optional] |
|**provider** | **String** | Model provider: hugging_face | open_ai | google_ai | dash_scope | ollama | unknown |  [optional] |
|**latestMessageRecord** | [**ChatMessageRecordDTO**](ChatMessageRecordDTO.md) | Latest message record |  [optional] |
|**proactiveChatWaitingTime** | **Integer** | Minutes to wait for a proactive chat |  [optional] |
|**senderStatus** | **String** | Sender status: online | offline | invisible |  [optional] |
|**isDebugEnabled** | **Boolean** | Is it possible to debug |  [optional] |
|**isCustomizedApiKeyEnabled** | **Boolean** | Is it possible to customize api-key |  [optional] |
|**isLiveEnabled** | **Boolean** | Enable realtime Live voice/video feature or not |  [optional] |
|**liveProvider** | **String** | Realtime Live model provider (read-only; never exposes secrets) |  [optional] |
|**liveVideoEnabled** | **Boolean** | Whether realtime Live video input is enabled on this backend |  [optional] |
|**liveScreenEnabled** | **Boolean** | Whether realtime Live screen share is enabled on this backend |  [optional] |
|**isCustomizedLiveApiKeyEnabled** | **Boolean** | Whether chatter can supply their own Live API Key (BYOK) |  [optional] |
|**isImageEnabled** | **Boolean** | Enable image generation model or not |  [optional] |
|**imageProvider** | **String** | Image generation model provider (read-only; never exposes secrets) |  [optional] |
|**isCustomizedImageApiKeyEnabled** | **Boolean** | Whether chatter can supply their own Image API Key (BYOK) |  [optional] |



