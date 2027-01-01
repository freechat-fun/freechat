# LiveAdmissionRequestDTO

Request to admit and connect a realtime Live session

## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**client_request_id** | **str** | Idempotent client request identifier |
**consent_version** | **str** | User media consent version |
**mode** | **str** | Requested mode: audio | video | screen | [optional]
**offer_sdp** | **str** | WebRTC offer SDP from browser | [optional]
**audio_input** | **bool** | Enable audio input (default true) | [optional]
**video_input** | **bool** | Enable camera video input | [optional]
**screen_input** | **bool** | Enable screen share input | [optional]

## Example

```python
from freechat_sdk.models.live_admission_request_dto import LiveAdmissionRequestDTO

# TODO update the JSON string below
json = "{}"
# create an instance of LiveAdmissionRequestDTO from a JSON string
live_admission_request_dto_instance = LiveAdmissionRequestDTO.from_json(json)
# print the JSON string representation of the object
print(LiveAdmissionRequestDTO.to_json())

# convert the object into a dict
live_admission_request_dto_dict = live_admission_request_dto_instance.to_dict()
# create an instance of LiveAdmissionRequestDTO from a dict
live_admission_request_dto_from_dict = LiveAdmissionRequestDTO.from_dict(live_admission_request_dto_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


