# LiveModelCapabilityDTO

Realtime Live model capability descriptor

## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**model_id** | **str** | Model identifier (ModelType.LIVE) | [optional]
**provider** | **str** | Model provider | [optional]
**name** | **str** | Model display name | [optional]
**type** | **str** | Model type (live) | [optional]
**default_base_url** | **str** | Default HTTPS API baseUrl for this provider | [optional]
**supports_audio_input** | **bool** | Whether audio input is supported | [optional]
**supports_video_input** | **bool** | Whether camera video input is supported | [optional]
**supports_screen_share** | **bool** | Whether screen share input is supported | [optional]
**supports_client_delegation** | **bool** | Whether client delegation is supported | [optional]
**voices** | [**List[VoiceOptionDTO]**](VoiceOptionDTO.md) | Available voices with language tags | [optional]
**speech_eagerness_options** | **List[str]** | Supported speechEagerness options: low | medium | high | [optional]
**default_voice** | **str** | Default voice identifier | [optional]
**default_speech_eagerness** | **str** | Default speechEagerness | [optional]

## Example

```python
from freechat_sdk.models.live_model_capability_dto import LiveModelCapabilityDTO

# TODO update the JSON string below
json = "{}"
# create an instance of LiveModelCapabilityDTO from a JSON string
live_model_capability_dto_instance = LiveModelCapabilityDTO.from_json(json)
# print the JSON string representation of the object
print(LiveModelCapabilityDTO.to_json())

# convert the object into a dict
live_model_capability_dto_dict = live_model_capability_dto_instance.to_dict()
# create an instance of LiveModelCapabilityDTO from a dict
live_model_capability_dto_from_dict = LiveModelCapabilityDTO.from_dict(live_model_capability_dto_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


