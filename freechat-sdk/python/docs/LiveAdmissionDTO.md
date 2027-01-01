# LiveAdmissionDTO

Admitted realtime Live session and short-lived connection material (never contains long-lived API keys)

## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**live_id** | **str** |  | [optional]
**run_id** | **str** |  | [optional]
**chat_id** | **str** |  | [optional]
**generation** | **int** |  | [optional]
**connection_generation** | **int** |  | [optional]
**provider** | **str** |  | [optional]
**model_id** | **str** |  | [optional]
**state** | **str** |  | [optional]
**billing_mode** | **str** |  | [optional]
**reserved_slice_seconds** | **float** |  | [optional]
**deadline** | **datetime** |  | [optional]
**answer_sdp** | **str** |  | [optional]
**ephemeral_token** | **str** |  | [optional]
**ws_url** | **str** |  | [optional]
**session_config** | **Dict[str, Optional[object]]** |  | [optional]
**token_expires_at** | **datetime** |  | [optional]
**sideband_active** | **bool** |  | [optional]
**reused** | **bool** |  | [optional]

## Example

```python
from freechat_sdk.models.live_admission_dto import LiveAdmissionDTO

# TODO update the JSON string below
json = "{}"
# create an instance of LiveAdmissionDTO from a JSON string
live_admission_dto_instance = LiveAdmissionDTO.from_json(json)
# print the JSON string representation of the object
print(LiveAdmissionDTO.to_json())

# convert the object into a dict
live_admission_dto_dict = live_admission_dto_instance.to_dict()
# create an instance of LiveAdmissionDTO from a dict
live_admission_dto_from_dict = LiveAdmissionDTO.from_dict(live_admission_dto_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


