# ToolApprovalDecisionDTO

Explicit approval/rejection decision for a paused task tool call

## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**approval_hash** | **str** | SHA-256 approval hash binding tool arguments, identity, and expiry |
**approved** | **bool** | true to approve, false to reject |

## Example

```python
from freechat_sdk.models.tool_approval_decision_dto import ToolApprovalDecisionDTO

# TODO update the JSON string below
json = "{}"
# create an instance of ToolApprovalDecisionDTO from a JSON string
tool_approval_decision_dto_instance = ToolApprovalDecisionDTO.from_json(json)
# print the JSON string representation of the object
print(ToolApprovalDecisionDTO.to_json())

# convert the object into a dict
tool_approval_decision_dto_dict = tool_approval_decision_dto_instance.to_dict()
# create an instance of ToolApprovalDecisionDTO from a dict
tool_approval_decision_dto_from_dict = ToolApprovalDecisionDTO.from_dict(tool_approval_decision_dto_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


