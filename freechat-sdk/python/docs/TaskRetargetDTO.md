# TaskRetargetDTO

Retarget an active background task with optimistic targetVersion fencing

## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**expected_target_version** | **int** | Expected current targetVersion |
**goal** | **str** | Updated task goal |

## Example

```python
from freechat_sdk.models.task_retarget_dto import TaskRetargetDTO

# TODO update the JSON string below
json = "{}"
# create an instance of TaskRetargetDTO from a JSON string
task_retarget_dto_instance = TaskRetargetDTO.from_json(json)
# print the JSON string representation of the object
print(TaskRetargetDTO.to_json())

# convert the object into a dict
task_retarget_dto_dict = task_retarget_dto_instance.to_dict()
# create an instance of TaskRetargetDTO from a dict
task_retarget_dto_from_dict = TaskRetargetDTO.from_dict(task_retarget_dto_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


