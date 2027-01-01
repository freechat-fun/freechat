# CharacterBackendDetailsDTO

Character backend detailed information

## Properties

Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**request_id** | **str** | Request identifier | [optional]
**backend_id** | **str** | Character backend identifier | [optional]
**gmt_create** | **datetime** | Creation time | [optional]
**gmt_modified** | **datetime** | Modification time | [optional]
**character_uid** | **str** | Character immutable identifier | [optional]
**is_default** | **bool** | Whether it is the default backend | [optional]
**chat_prompt_task_id** | **str** | Prompt task identifier for chat | [optional]
**greeting_prompt_task_id** | **str** | Prompt task identifier for greeting | [optional]
**moderation_model_id** | **str** | Moderation model for the character&#39;s response | [optional]
**moderation_api_key_name** | **str** | Api key name for moderation model | [optional]
**moderation_api_key_value** | **str** | Api key value for moderation model | [optional]
**moderation_params** | **str** | Parameters for moderation model | [optional]
**image_model_id** | **str** | Image model for the character | [optional]
**image_api_key_name** | **str** | Api key name for image model | [optional]
**image_api_key_value** | **str** | Api key value for image model | [optional]
**image_params** | **str** | Parameters for image model | [optional]
**message_window_size** | **int** | Max messages in the character&#39;s memory | [optional]
**long_term_memory_window_size** | **int** | Max turns (a turn includes a user message and a character reply) in the character&#39;s long term memory | [optional]
**proactive_chat_waiting_time** | **int** | Minutes to wait for a proactive chat | [optional]
**init_quota** | **int** | Initial quota when opening a chat | [optional]
**quota_type** | **str** | Quota type: messages | tokens | none (not limited) | [optional]
**enable_album_tool** | **bool** | Enable character album image retrieval tool | [optional]
**enable_live** | **bool** | Enable realtime voice/video Live feature | [optional]
**live_model_id** | **str** | Realtime Live model identifier | [optional]
**live_api_key_name** | **str** | Api key name for realtime Live model | [optional]
**live_api_key_value** | **str** | Masked api key value for realtime Live model | [optional]
**live_params** | **str** | Controlled parameters JSON for realtime Live model | [optional]
**live_init_quota** | **int** | Initial Live trial quota in seconds | [optional]
**live_quota_type** | **str** | Live quota type: seconds | none | [optional]
**tg_bot_id** | **int** | Telegram-assigned bot id | [optional]
**tg_bot_token** | **str** | Telegram bot token issued by BotFather | [optional]
**tg_bot_username** | **str** | Telegram bot username resolved via getMe (null when bot not active) | [optional]
**tg_bot_link** | **str** | Telegram invite link in the form https://t.me/&lt;username&gt; (null when bot not active) | [optional]

## Example

```python
from freechat_sdk.models.character_backend_details_dto import CharacterBackendDetailsDTO

# TODO update the JSON string below
json = "{}"
# create an instance of CharacterBackendDetailsDTO from a JSON string
character_backend_details_dto_instance = CharacterBackendDetailsDTO.from_json(json)
# print the JSON string representation of the object
print(CharacterBackendDetailsDTO.to_json())

# convert the object into a dict
character_backend_details_dto_dict = character_backend_details_dto_instance.to_dict()
# create an instance of CharacterBackendDetailsDTO from a dict
character_backend_details_dto_from_dict = CharacterBackendDetailsDTO.from_dict(character_backend_details_dto_dict)
```
[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


