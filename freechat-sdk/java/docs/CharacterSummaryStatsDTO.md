

# CharacterSummaryStatsDTO

Character summary content, including interactive statistical information

## Properties

| Name | Type | Description | Notes |
|------------ | ------------- | ------------- | -------------|
|**requestId** | **String** | Request identifier |  [optional] |
|**characterId** | **Long** | Character identifier, will change after publish |  [optional] |
|**characterUid** | **String** | Character immutable identifier |  [optional] |
|**gmtCreate** | **OffsetDateTime** | Creation time |  [optional] |
|**gmtModified** | **OffsetDateTime** | Modification time |  [optional] |
|**parentUid** | **String** | Referenced character |  [optional] |
|**visibility** | **String** | Visibility: private, public, public_org, hidden |  [optional] |
|**version** | **Integer** | Version |  [optional] |
|**name** | **String** | Character name |  [optional] |
|**description** | **String** | Character description |  [optional] |
|**nickname** | **String** | Character nickname |  [optional] |
|**avatar** | **String** | Character avatar url |  [optional] |
|**picture** | **String** | Character picture url |  [optional] |
|**video** | **String** | Character video url |  [optional] |
|**gender** | **String** | Character gender: male | female | other |  [optional] |
|**lang** | **String** | Character language: en (default) | zh | ... |  [optional] |
|**greeting** | **String** | Character greeting |  [optional] |
|**defaultScene** | **String** | Default scene, which will be set as the default conversation background information when creating a new chat |  [optional] |
|**priority** | **Integer** | Character priority |  [optional] |
|**username** | **String** | Character owner |  [optional] |
|**tags** | **List&lt;String&gt;** | Tag set |  [optional] |
|**telegramUrl** | **String** | Telegram URL |  [optional] |
|**isLiveEnabled** | **Boolean** | Whether the character&#39;s default backend enables realtime Live voice calls |  [optional] |
|**liveVideoEnabled** | **Boolean** | Whether the character&#39;s default backend enables realtime Live video calls |  [optional] |
|**viewCount** | **Long** | View count |  [optional] |
|**referCount** | **Long** | Reference count |  [optional] |
|**recommendCount** | **Long** | Recommendation count |  [optional] |
|**scoreCount** | **Long** | Score count |  [optional] |
|**score** | **Long** | Average score |  [optional] |



