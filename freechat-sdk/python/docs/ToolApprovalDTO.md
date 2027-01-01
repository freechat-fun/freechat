# ToolApprovalDTO

Tool approval decision result

## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**tool_call_id** | **str** |  | [optional]
**run_id** | **str** |  | [optional]
**target_version** | **int** |  | [optional]
**approval_state** | **str** |  | [optional]
**tool_call_state** | **str** |  | [optional]
**run_resumed** | **bool** |  | [optional]

## Example

```python
from freechat_sdk.models.tool_approval_dto import ToolApprovalDTO

# TODO update the JSON string below
json = "{}"
# create an instance of ToolApprovalDTO from a JSON string
tool_approval_dto_instance = ToolApprovalDTO.from_json(json)
# print the JSON string representation of the object
print(ToolApprovalDTO.to_json())

# convert the object into a dict
tool_approval_dto_dict = tool_approval_dto_instance.to_dict()
# create an instance of ToolApprovalDTO from a dict
tool_approval_dto_from_dict = ToolApprovalDTO.from_dict(tool_approval_dto_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


