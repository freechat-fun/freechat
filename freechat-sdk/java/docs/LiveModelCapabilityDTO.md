

# LiveModelCapabilityDTO

Realtime Live model capability descriptor

## Properties

| Name | Type | Description | Notes |
|------------ | ------------- | ------------- | -------------|
|**modelId** | **String** | Model identifier (ModelType.LIVE) |  [optional] |
|**provider** | **String** | Model provider |  [optional] |
|**name** | **String** | Model display name |  [optional] |
|**type** | **String** | Model type (live) |  [optional] |
|**defaultBaseUrl** | **String** | Default HTTPS API baseUrl for this provider |  [optional] |
|**supportsAudioInput** | **Boolean** | Whether audio input is supported |  [optional] |
|**supportsVideoInput** | **Boolean** | Whether camera video input is supported |  [optional] |
|**supportsScreenShare** | **Boolean** | Whether screen share input is supported |  [optional] |
|**supportsClientDelegation** | **Boolean** | Whether client delegation is supported |  [optional] |
|**voices** | [**List&lt;VoiceOptionDTO&gt;**](VoiceOptionDTO.md) | Available voices with language tags |  [optional] |
|**speechEagernessOptions** | **List&lt;String&gt;** | Supported speechEagerness options: low | medium | high |  [optional] |
|**defaultVoice** | **String** | Default voice identifier |  [optional] |
|**defaultSpeechEagerness** | **String** | Default speechEagerness |  [optional] |



