# freechat_sdk.LiveChatApi

All URIs are relative to *http://127.0.0.1:8080*

Method | HTTP request | Description
------------- | ------------- | -------------
[**admit_live_session**](LiveChatApi.md#admit_live_session) | **POST** /api/v3/chat/live/{chatId} | Admit realtime Live voice/video session
[**control_live_session**](LiveChatApi.md#control_live_session) | **POST** /api/v3/chat/live/{chatId}/{liveId}/control | Control realtime Live session
[**stream_live_events**](LiveChatApi.md#stream_live_events) | **GET** /api/v3/chat/live/{chatId}/{liveId}/events | Subscribe to Live metadata events


# **admit_live_session**
> LiveAdmissionDTO admit_live_session(chat_id, live_admission_request_dto)

Admit realtime Live voice/video session

Resolves 4-tier same-provider credentials and creator trial quota, reserves bounded duration slice, and returns short-lived connection material (never long-lived API keys).

### Example

* Bearer Authentication (bearerAuth):

```python
import freechat_sdk
from freechat_sdk.models.live_admission_dto import LiveAdmissionDTO
from freechat_sdk.models.live_admission_request_dto import LiveAdmissionRequestDTO
from freechat_sdk.rest import ApiException
from pprint import pprint

# Defining the host is optional and defaults to http://127.0.0.1:8080
# See configuration.py for a list of all supported configuration parameters.
configuration = freechat_sdk.Configuration(
    host = "http://127.0.0.1:8080"
)

# The client must configure the authentication and authorization parameters
# in accordance with the API server security policy.
# Examples for each auth method are provided below, use the example that
# satisfies your auth use case.

# Configure Bearer authorization: bearerAuth
configuration = freechat_sdk.Configuration(
    access_token = os.environ["BEARER_TOKEN"]
)

# Enter a context with an instance of the API client
with freechat_sdk.ApiClient(configuration) as api_client:
    # Create an instance of the API class
    api_instance = freechat_sdk.LiveChatApi(api_client)
    chat_id = 'chat_id_example' # str | Chat session identifier
    live_admission_request_dto = freechat_sdk.LiveAdmissionRequestDTO() # LiveAdmissionRequestDTO | 

    try:
        # Admit realtime Live voice/video session
        api_response = api_instance.admit_live_session(chat_id, live_admission_request_dto)
        print("The response of LiveChatApi->admit_live_session:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling LiveChatApi->admit_live_session: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chat_id** | **str**| Chat session identifier |
 **live_admission_request_dto** | [**LiveAdmissionRequestDTO**](LiveAdmissionRequestDTO.md)|  |

### Return type

[**LiveAdmissionDTO**](LiveAdmissionDTO.md)

### Authorization

[bearerAuth](../README.md#bearerAuth)

### HTTP request headers

 - **Content-Type**: application/json
 - **Accept**: application/json

### HTTP response details

| Status code | Description | Response headers |
|-------------|-------------|------------------|
**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

# **control_live_session**
> LiveControlAckDTO control_live_session(chat_id, live_id, live_control_request_dto)

Control realtime Live session

Executes an independent control command: stopPlayback, cancelTask, modifyTask, mute, video, screen, or close.

### Example

* Bearer Authentication (bearerAuth):

```python
import freechat_sdk
from freechat_sdk.models.live_control_ack_dto import LiveControlAckDTO
from freechat_sdk.models.live_control_request_dto import LiveControlRequestDTO
from freechat_sdk.rest import ApiException
from pprint import pprint

# Defining the host is optional and defaults to http://127.0.0.1:8080
# See configuration.py for a list of all supported configuration parameters.
configuration = freechat_sdk.Configuration(
    host = "http://127.0.0.1:8080"
)

# The client must configure the authentication and authorization parameters
# in accordance with the API server security policy.
# Examples for each auth method are provided below, use the example that
# satisfies your auth use case.

# Configure Bearer authorization: bearerAuth
configuration = freechat_sdk.Configuration(
    access_token = os.environ["BEARER_TOKEN"]
)

# Enter a context with an instance of the API client
with freechat_sdk.ApiClient(configuration) as api_client:
    # Create an instance of the API class
    api_instance = freechat_sdk.LiveChatApi(api_client)
    chat_id = 'chat_id_example' # str | Chat session identifier
    live_id = 'live_id_example' # str | Live session identifier
    live_control_request_dto = freechat_sdk.LiveControlRequestDTO() # LiveControlRequestDTO | 

    try:
        # Control realtime Live session
        api_response = api_instance.control_live_session(chat_id, live_id, live_control_request_dto)
        print("The response of LiveChatApi->control_live_session:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling LiveChatApi->control_live_session: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chat_id** | **str**| Chat session identifier |
 **live_id** | **str**| Live session identifier |
 **live_control_request_dto** | [**LiveControlRequestDTO**](LiveControlRequestDTO.md)|  |

### Return type

[**LiveControlAckDTO**](LiveControlAckDTO.md)

### Authorization

[bearerAuth](../README.md#bearerAuth)

### HTTP request headers

 - **Content-Type**: application/json
 - **Accept**: application/json

### HTTP response details

| Status code | Description | Response headers |
|-------------|-------------|------------------|
**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

# **stream_live_events**
> SseEmitter stream_live_events(chat_id, live_id, after_seq=after_seq, last_event_id=last_event_id)

Subscribe to Live metadata events

Streams Live application metadata events (including live.quota_warning and live.quota_exhausted). Never forwards credentials or raw media.

### Example

* Bearer Authentication (bearerAuth):

```python
import freechat_sdk
from freechat_sdk.models.sse_emitter import SseEmitter
from freechat_sdk.rest import ApiException
from pprint import pprint

# Defining the host is optional and defaults to http://127.0.0.1:8080
# See configuration.py for a list of all supported configuration parameters.
configuration = freechat_sdk.Configuration(
    host = "http://127.0.0.1:8080"
)

# The client must configure the authentication and authorization parameters
# in accordance with the API server security policy.
# Examples for each auth method are provided below, use the example that
# satisfies your auth use case.

# Configure Bearer authorization: bearerAuth
configuration = freechat_sdk.Configuration(
    access_token = os.environ["BEARER_TOKEN"]
)

# Enter a context with an instance of the API client
with freechat_sdk.ApiClient(configuration) as api_client:
    # Create an instance of the API class
    api_instance = freechat_sdk.LiveChatApi(api_client)
    chat_id = 'chat_id_example' # str | Chat session identifier
    live_id = 'live_id_example' # str | Live session identifier
    after_seq = 'after_seq_example' # str |  (optional)
    last_event_id = 'last_event_id_example' # str |  (optional)

    try:
        # Subscribe to Live metadata events
        api_response = api_instance.stream_live_events(chat_id, live_id, after_seq=after_seq, last_event_id=last_event_id)
        print("The response of LiveChatApi->stream_live_events:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling LiveChatApi->stream_live_events: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chat_id** | **str**| Chat session identifier |
 **live_id** | **str**| Live session identifier |
 **after_seq** | **str**|  | [optional]
 **last_event_id** | **str**|  | [optional]

### Return type

[**SseEmitter**](SseEmitter.md)

### Authorization

[bearerAuth](../README.md#bearerAuth)

### HTTP request headers

 - **Content-Type**: Not defined
 - **Accept**: text/event-stream

### HTTP response details

| Status code | Description | Response headers |
|-------------|-------------|------------------|
**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

