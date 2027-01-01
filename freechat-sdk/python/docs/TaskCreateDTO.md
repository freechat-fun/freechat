# TaskCreateDTO

Create detached background task request

## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**client_request_id** | **str** | Idempotency key scoped by (chatId, generation) |
**goal** | **str** | Task goal description |
**causal_run_id** | **str** | Optional causal foreground run UUID | [optional]

## Example

```python
from freechat_sdk.models.task_create_dto import TaskCreateDTO

# TODO update the JSON string below
json = "{}"
# create an instance of TaskCreateDTO from a JSON string
task_create_dto_instance = TaskCreateDTO.from_json(json)
# print the JSON string representation of the object
print(TaskCreateDTO.to_json())

# convert the object into a dict
task_create_dto_dict = task_create_dto_instance.to_dict()
# create an instance of TaskCreateDTO from a dict
task_create_dto_from_dict = TaskCreateDTO.from_dict(task_create_dto_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


