# LiveControlAckDTO

Live control command acknowledgement

## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**live_id** | **str** |  | [optional]
**connection_generation** | **int** |  | [optional]
**action** | **str** |  | [optional]
**accepted** | **bool** |  | [optional]
**state** | **str** |  | [optional]
**detail** | **str** |  | [optional]

## Example

```python
from freechat_sdk.models.live_control_ack_dto import LiveControlAckDTO

# TODO update the JSON string below
json = "{}"
# create an instance of LiveControlAckDTO from a JSON string
live_control_ack_dto_instance = LiveControlAckDTO.from_json(json)
# print the JSON string representation of the object
print(LiveControlAckDTO.to_json())

# convert the object into a dict
live_control_ack_dto_dict = live_control_ack_dto_instance.to_dict()
# create an instance of LiveControlAckDTO from a dict
live_control_ack_dto_from_dict = LiveControlAckDTO.from_dict(live_control_ack_dto_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


