# RunCreateDTO

Durable v3 chat run creation request

## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**client_request_id** | **str** | Idempotency key scoped by (chatId, generation) |
**message** | [**ChatMessageDTO**](ChatMessageDTO.md) | Chat message payload |

## Example

```python
from freechat_sdk.models.run_create_dto import RunCreateDTO

# TODO update the JSON string below
json = "{}"
# create an instance of RunCreateDTO from a JSON string
run_create_dto_instance = RunCreateDTO.from_json(json)
# print the JSON string representation of the object
print(RunCreateDTO.to_json())

# convert the object into a dict
run_create_dto_dict = run_create_dto_instance.to_dict()
# create an instance of RunCreateDTO from a dict
run_create_dto_from_dict = RunCreateDTO.from_dict(run_create_dto_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


