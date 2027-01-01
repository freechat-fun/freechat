# freechat_sdk.ChatRunsApi

All URIs are relative to *http://127.0.0.1:8080*

Method | HTTP request | Description
------------- | ------------- | -------------
[**admit_chat_run**](ChatRunsApi.md#admit_chat_run) | **POST** /api/v3/chat/runs/{chatId} | Admit durable foreground chat run
[**cancel_chat_run**](ChatRunsApi.md#cancel_chat_run) | **POST** /api/v3/chat/runs/{chatId}/{runId}/cancel | Cooperatively cancel a durable chat run
[**get_chat_run_snapshot**](ChatRunsApi.md#get_chat_run_snapshot) | **GET** /api/v3/chat/runs/{chatId}/{runId} | Get durable chat run snapshot
[**stream_chat_run_events**](ChatRunsApi.md#stream_chat_run_events) | **GET** /api/v3/chat/runs/{chatId}/{runId}/events | Subscribe to durable chat run v2 SSE stream


# **admit_chat_run**
> RunAdmissionDTO admit_chat_run(chat_id, run_create_dto)

Admit durable foreground chat run

Idempotently creates or returns a foreground chat run scoped by (chatId, generation, clientRequestId).

### Example

* Bearer Authentication (bearerAuth):

```python
import freechat_sdk
from freechat_sdk.models.run_admission_dto import RunAdmissionDTO
from freechat_sdk.models.run_create_dto import RunCreateDTO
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
    api_instance = freechat_sdk.ChatRunsApi(api_client)
    chat_id = 'chat_id_example' # str | Chat session identifier
    run_create_dto = freechat_sdk.RunCreateDTO() # RunCreateDTO | 

    try:
        # Admit durable foreground chat run
        api_response = api_instance.admit_chat_run(chat_id, run_create_dto)
        print("The response of ChatRunsApi->admit_chat_run:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling ChatRunsApi->admit_chat_run: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chat_id** | **str**| Chat session identifier |
 **run_create_dto** | [**RunCreateDTO**](RunCreateDTO.md)|  |

### Return type

[**RunAdmissionDTO**](RunAdmissionDTO.md)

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

# **cancel_chat_run**
> RunSnapshotDTO cancel_chat_run(chat_id, run_id, run_cancel_dto=run_cancel_dto)

Cooperatively cancel a durable chat run

Requests idempotent cancellation fenced by expectedTargetVersion.

### Example

* Bearer Authentication (bearerAuth):

```python
import freechat_sdk
from freechat_sdk.models.run_cancel_dto import RunCancelDTO
from freechat_sdk.models.run_snapshot_dto import RunSnapshotDTO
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
    api_instance = freechat_sdk.ChatRunsApi(api_client)
    chat_id = 'chat_id_example' # str | Chat session identifier
    run_id = 'run_id_example' # str | Run identifier
    run_cancel_dto = freechat_sdk.RunCancelDTO() # RunCancelDTO |  (optional)

    try:
        # Cooperatively cancel a durable chat run
        api_response = api_instance.cancel_chat_run(chat_id, run_id, run_cancel_dto=run_cancel_dto)
        print("The response of ChatRunsApi->cancel_chat_run:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling ChatRunsApi->cancel_chat_run: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chat_id** | **str**| Chat session identifier |
 **run_id** | **str**| Run identifier |
 **run_cancel_dto** | [**RunCancelDTO**](RunCancelDTO.md)|  | [optional]

### Return type

[**RunSnapshotDTO**](RunSnapshotDTO.md)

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

# **get_chat_run_snapshot**
> RunSnapshotDTO get_chat_run_snapshot(chat_id, run_id)

Get durable chat run snapshot

Returns the current durable state, sequence cursor, and result pointer of a chat run.

### Example

* Bearer Authentication (bearerAuth):

```python
import freechat_sdk
from freechat_sdk.models.run_snapshot_dto import RunSnapshotDTO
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
    api_instance = freechat_sdk.ChatRunsApi(api_client)
    chat_id = 'chat_id_example' # str | Chat session identifier
    run_id = 'run_id_example' # str | Run identifier

    try:
        # Get durable chat run snapshot
        api_response = api_instance.get_chat_run_snapshot(chat_id, run_id)
        print("The response of ChatRunsApi->get_chat_run_snapshot:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling ChatRunsApi->get_chat_run_snapshot: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chat_id** | **str**| Chat session identifier |
 **run_id** | **str**| Run identifier |

### Return type

[**RunSnapshotDTO**](RunSnapshotDTO.md)

### Authorization

[bearerAuth](../README.md#bearerAuth)

### HTTP request headers

 - **Content-Type**: Not defined
 - **Accept**: application/json

### HTTP response details

| Status code | Description | Response headers |
|-------------|-------------|------------------|
**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

# **stream_chat_run_events**
> SseEmitter stream_chat_run_events(chat_id, run_id, after_seq=after_seq, last_event_id=last_event_id)

Subscribe to durable chat run v2 SSE stream

Replays durable checkpoints after afterSeq/Last-Event-ID and tails live deltas via Redis with zero MySQL polling.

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
    api_instance = freechat_sdk.ChatRunsApi(api_client)
    chat_id = 'chat_id_example' # str | Chat session identifier
    run_id = 'run_id_example' # str | Run identifier
    after_seq = 'after_seq_example' # str |  (optional)
    last_event_id = 'last_event_id_example' # str |  (optional)

    try:
        # Subscribe to durable chat run v2 SSE stream
        api_response = api_instance.stream_chat_run_events(chat_id, run_id, after_seq=after_seq, last_event_id=last_event_id)
        print("The response of ChatRunsApi->stream_chat_run_events:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling ChatRunsApi->stream_chat_run_events: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chat_id** | **str**| Chat session identifier |
 **run_id** | **str**| Run identifier |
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

