# RunSnapshotDTO

Durable chat run snapshot

## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**run_id** | **str** |  | [optional]
**chat_id** | **str** |  | [optional]
**generation** | **int** |  | [optional]
**driver** | **str** |  | [optional]
**state** | **str** |  | [optional]
**phase** | **str** |  | [optional]
**target_version** | **int** |  | [optional]
**last_seq** | **str** | Latest committed durable event sequence as a decimal string | [optional]
**result_message_id** | **int** |  | [optional]
**error_code** | **str** |  | [optional]
**stream_buffer_unavailable** | **bool** |  | [optional]
**completed_at_ms** | **int** |  | [optional]

## Example

```python
from freechat_sdk.models.run_snapshot_dto import RunSnapshotDTO

# TODO update the JSON string below
json = "{}"
# create an instance of RunSnapshotDTO from a JSON string
run_snapshot_dto_instance = RunSnapshotDTO.from_json(json)
# print the JSON string representation of the object
print(RunSnapshotDTO.to_json())

# convert the object into a dict
run_snapshot_dto_dict = run_snapshot_dto_instance.to_dict()
# create an instance of RunSnapshotDTO from a dict
run_snapshot_dto_from_dict = RunSnapshotDTO.from_dict(run_snapshot_dto_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


