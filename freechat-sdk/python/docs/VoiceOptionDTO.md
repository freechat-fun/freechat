# VoiceOptionDTO


## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**id** | **str** |  | [optional]
**name** | **str** |  | [optional]
**languages** | **List[str]** |  | [optional]
**description** | **str** |  | [optional]

## Example

```python
from freechat_sdk.models.voice_option_dto import VoiceOptionDTO

# TODO update the JSON string below
json = "{}"
# create an instance of VoiceOptionDTO from a JSON string
voice_option_dto_instance = VoiceOptionDTO.from_json(json)
# print the JSON string representation of the object
print(VoiceOptionDTO.to_json())

# convert the object into a dict
voice_option_dto_dict = voice_option_dto_instance.to_dict()
# create an instance of VoiceOptionDTO from a dict
voice_option_dto_from_dict = VoiceOptionDTO.from_dict(voice_option_dto_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


