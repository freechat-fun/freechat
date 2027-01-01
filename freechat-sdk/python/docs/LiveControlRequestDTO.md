# LiveControlRequestDTO

Independent realtime Live control command

## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**command_id** | **str** | Idempotent command identifier | [optional]
**connection_generation** | **int** | Expected Live connection generation | [optional]
**action** | **str** | Independent action: stopPlayback | cancelTask | modifyTask | mute | video | screen | close |
**enabled** | **bool** | Toggle flag for mute / video / screen | [optional]
**target_task_run_id** | **str** | Target background task runId for cancelTask / modifyTask / close(CANCEL) | [optional]
**expected_target_version** | **int** | Expected targetVersion for cancelTask / modifyTask | [optional]
**new_goal** | **str** | New goal text for modifyTask | [optional]
**background_policy** | **str** | Background task policy on close: CONTINUE | CANCEL | [optional]

## Example

```python
from freechat_sdk.models.live_control_request_dto import LiveControlRequestDTO

# TODO update the JSON string below
json = "{}"
# create an instance of LiveControlRequestDTO from a JSON string
live_control_request_dto_instance = LiveControlRequestDTO.from_json(json)
# print the JSON string representation of the object
print(LiveControlRequestDTO.to_json())

# convert the object into a dict
live_control_request_dto_dict = live_control_request_dto_instance.to_dict()
# create an instance of LiveControlRequestDTO from a dict
live_control_request_dto_from_dict = LiveControlRequestDTO.from_dict(live_control_request_dto_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


