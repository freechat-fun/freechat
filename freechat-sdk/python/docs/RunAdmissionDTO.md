# RunAdmissionDTO

Durable chat run admission response (HTTP 202)

## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**run_id** | **str** |  | [optional]
**chat_id** | **str** |  | [optional]
**generation** | **int** |  | [optional]
**driver** | **str** |  | [optional]
**state** | **str** |  | [optional]
**target_version** | **int** |  | [optional]
**last_seq** | **str** | Latest committed durable event sequence as a decimal string | [optional]
**created** | **bool** |  | [optional]

## Example

```python
from freechat_sdk.models.run_admission_dto import RunAdmissionDTO

# TODO update the JSON string below
json = "{}"
# create an instance of RunAdmissionDTO from a JSON string
run_admission_dto_instance = RunAdmissionDTO.from_json(json)
# print the JSON string representation of the object
print(RunAdmissionDTO.to_json())

# convert the object into a dict
run_admission_dto_dict = run_admission_dto_instance.to_dict()
# create an instance of RunAdmissionDTO from a dict
run_admission_dto_from_dict = RunAdmissionDTO.from_dict(run_admission_dto_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


