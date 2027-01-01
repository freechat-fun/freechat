# TaskDTO

Detached background task snapshot (HTTP 202)

## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**run_id** | **str** |  | [optional]
**chat_id** | **str** |  | [optional]
**generation** | **int** |  | [optional]
**state** | **str** |  | [optional]
**phase** | **str** |  | [optional]
**target_version** | **int** |  | [optional]
**last_seq** | **str** |  | [optional]
**created** | **bool** |  | [optional]

## Example

```python
from freechat_sdk.models.task_dto import TaskDTO

# TODO update the JSON string below
json = "{}"
# create an instance of TaskDTO from a JSON string
task_dto_instance = TaskDTO.from_json(json)
# print the JSON string representation of the object
print(TaskDTO.to_json())

# convert the object into a dict
task_dto_dict = task_dto_instance.to_dict()
# create an instance of TaskDTO from a dict
task_dto_from_dict = TaskDTO.from_dict(task_dto_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


