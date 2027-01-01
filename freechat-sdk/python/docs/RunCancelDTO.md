# RunCancelDTO

Cooperative run cancellation request

## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**expected_target_version** | **int** | Expected run targetVersion for optimistic fencing | [optional]

## Example

```python
from freechat_sdk.models.run_cancel_dto import RunCancelDTO

# TODO update the JSON string below
json = "{}"
# create an instance of RunCancelDTO from a JSON string
run_cancel_dto_instance = RunCancelDTO.from_json(json)
# print the JSON string representation of the object
print(RunCancelDTO.to_json())

# convert the object into a dict
run_cancel_dto_dict = run_cancel_dto_instance.to_dict()
# create an instance of RunCancelDTO from a dict
run_cancel_dto_from_dict = RunCancelDTO.from_dict(run_cancel_dto_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


