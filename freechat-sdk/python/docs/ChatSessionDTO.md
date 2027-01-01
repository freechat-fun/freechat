# ChatSessionDTO

Chat session

## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**context** | [**ChatContextDTO**](ChatContextDTO.md) | Chat context | [optional]
**character** | [**CharacterSummaryDTO**](CharacterSummaryDTO.md) | Character summary info | [optional]
**provider** | **str** | Model provider: hugging_face | open_ai | google_ai | dash_scope | ollama | unknown | [optional]
**latest_message_record** | [**ChatMessageRecordDTO**](ChatMessageRecordDTO.md) | Latest message record | [optional]
**proactive_chat_waiting_time** | **int** | Minutes to wait for a proactive chat | [optional]
**sender_status** | **str** | Sender status: online | offline | invisible | [optional]
**is_debug_enabled** | **bool** | Is it possible to debug | [optional]
**is_customized_api_key_enabled** | **bool** | Is it possible to customize api-key | [optional]
**is_live_enabled** | **bool** | Enable realtime Live voice/video feature or not | [optional]
**live_provider** | **str** | Realtime Live model provider (read-only; never exposes secrets) | [optional]
**live_video_enabled** | **bool** | Whether realtime Live video input is enabled on this backend | [optional]
**live_screen_enabled** | **bool** | Whether realtime Live screen share is enabled on this backend | [optional]
**is_customized_live_api_key_enabled** | **bool** | Whether chatter can supply their own Live API Key (BYOK) | [optional]
**is_image_enabled** | **bool** | Enable image generation model or not | [optional]
**image_provider** | **str** | Image generation model provider (read-only; never exposes secrets) | [optional]
**is_customized_image_api_key_enabled** | **bool** | Whether chatter can supply their own Image API Key (BYOK) | [optional]

## Example

```python
from freechat_sdk.models.chat_session_dto import ChatSessionDTO

# TODO update the JSON string below
json = "{}"
# create an instance of ChatSessionDTO from a JSON string
chat_session_dto_instance = ChatSessionDTO.from_json(json)
# print the JSON string representation of the object
print(ChatSessionDTO.to_json())

# convert the object into a dict
chat_session_dto_dict = chat_session_dto_instance.to_dict()
# create an instance of ChatSessionDTO from a dict
chat_session_dto_from_dict = ChatSessionDTO.from_dict(chat_session_dto_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


