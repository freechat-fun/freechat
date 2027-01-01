# .ChatRunsApi

All URIs are relative to *http://127.0.0.1:8080*

Method | HTTP request | Description
------------- | ------------- | -------------
[**admitChatRun**](ChatRunsApi.md#admitChatRun) | **POST** /api/v3/chat/runs/{chatId} | Admit durable foreground chat run
[**cancelChatRun**](ChatRunsApi.md#cancelChatRun) | **POST** /api/v3/chat/runs/{chatId}/{runId}/cancel | Cooperatively cancel a durable chat run
[**getChatRunSnapshot**](ChatRunsApi.md#getChatRunSnapshot) | **GET** /api/v3/chat/runs/{chatId}/{runId} | Get durable chat run snapshot
[**streamChatRunEvents**](ChatRunsApi.md#streamChatRunEvents) | **GET** /api/v3/chat/runs/{chatId}/{runId}/events | Subscribe to durable chat run v2 SSE stream


# **admitChatRun**
> RunAdmissionDTO admitChatRun(runCreateDTO)

Idempotently creates or returns a foreground chat run scoped by (chatId, generation, clientRequestId).

### Example


```typescript
import { createConfiguration, ChatRunsApi } from '';
import type { ChatRunsApiAdmitChatRunRequest } from '';

const configuration = createConfiguration();
const apiInstance = new ChatRunsApi(configuration);

const request: ChatRunsApiAdmitChatRunRequest = {
    // Chat session identifier
  chatId: "chatId_example",
  
  runCreateDTO: {
    clientRequestId: "clientRequestId_example",
    message: null,
  },
};

const data = await apiInstance.admitChatRun(request);
console.log('API called successfully. Returned data:', data);
```


### Parameters

Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **runCreateDTO** | **RunCreateDTO**|  |
 **chatId** | [**string**] | Chat session identifier | defaults to undefined


### Return type

**RunAdmissionDTO**

### Authorization

[bearerAuth](README.md#bearerAuth)

### HTTP request headers

 - **Content-Type**: application/json
 - **Accept**: application/json


### HTTP response details
| Status code | Description | Response headers |
|-------------|-------------|------------------|
**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](README.md#documentation-for-api-endpoints) [[Back to Model list]](README.md#documentation-for-models) [[Back to README]](README.md)

# **cancelChatRun**
> RunSnapshotDTO cancelChatRun()

Requests idempotent cancellation fenced by expectedTargetVersion.

### Example


```typescript
import { createConfiguration, ChatRunsApi } from '';
import type { ChatRunsApiCancelChatRunRequest } from '';

const configuration = createConfiguration();
const apiInstance = new ChatRunsApi(configuration);

const request: ChatRunsApiCancelChatRunRequest = {
    // Chat session identifier
  chatId: "chatId_example",
    // Run identifier
  runId: "runId_example",
  
  runCancelDTO: {
    expectedTargetVersion: 0,
  },
};

const data = await apiInstance.cancelChatRun(request);
console.log('API called successfully. Returned data:', data);
```


### Parameters

Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **runCancelDTO** | **RunCancelDTO**|  |
 **chatId** | [**string**] | Chat session identifier | defaults to undefined
 **runId** | [**string**] | Run identifier | defaults to undefined


### Return type

**RunSnapshotDTO**

### Authorization

[bearerAuth](README.md#bearerAuth)

### HTTP request headers

 - **Content-Type**: application/json
 - **Accept**: application/json


### HTTP response details
| Status code | Description | Response headers |
|-------------|-------------|------------------|
**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](README.md#documentation-for-api-endpoints) [[Back to Model list]](README.md#documentation-for-models) [[Back to README]](README.md)

# **getChatRunSnapshot**
> RunSnapshotDTO getChatRunSnapshot()

Returns the current durable state, sequence cursor, and result pointer of a chat run.

### Example


```typescript
import { createConfiguration, ChatRunsApi } from '';
import type { ChatRunsApiGetChatRunSnapshotRequest } from '';

const configuration = createConfiguration();
const apiInstance = new ChatRunsApi(configuration);

const request: ChatRunsApiGetChatRunSnapshotRequest = {
    // Chat session identifier
  chatId: "chatId_example",
    // Run identifier
  runId: "runId_example",
};

const data = await apiInstance.getChatRunSnapshot(request);
console.log('API called successfully. Returned data:', data);
```


### Parameters

Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chatId** | [**string**] | Chat session identifier | defaults to undefined
 **runId** | [**string**] | Run identifier | defaults to undefined


### Return type

**RunSnapshotDTO**

### Authorization

[bearerAuth](README.md#bearerAuth)

### HTTP request headers

 - **Content-Type**: Not defined
 - **Accept**: application/json


### HTTP response details
| Status code | Description | Response headers |
|-------------|-------------|------------------|
**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](README.md#documentation-for-api-endpoints) [[Back to Model list]](README.md#documentation-for-models) [[Back to README]](README.md)

# **streamChatRunEvents**
> SseEmitter streamChatRunEvents()

Replays durable checkpoints after afterSeq/Last-Event-ID and tails live deltas via Redis with zero MySQL polling.

### Example


```typescript
import { createConfiguration, ChatRunsApi } from '';
import type { ChatRunsApiStreamChatRunEventsRequest } from '';

const configuration = createConfiguration();
const apiInstance = new ChatRunsApi(configuration);

const request: ChatRunsApiStreamChatRunEventsRequest = {
    // Chat session identifier
  chatId: "chatId_example",
    // Run identifier
  runId: "runId_example",
  
  afterSeq: "afterSeq_example",
  
  lastEventID: "Last-Event-ID_example",
};

const data = await apiInstance.streamChatRunEvents(request);
console.log('API called successfully. Returned data:', data);
```


### Parameters

Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chatId** | [**string**] | Chat session identifier | defaults to undefined
 **runId** | [**string**] | Run identifier | defaults to undefined
 **afterSeq** | [**string**] |  | (optional) defaults to undefined
 **lastEventID** | [**string**] |  | (optional) defaults to undefined


### Return type

**SseEmitter**

### Authorization

[bearerAuth](README.md#bearerAuth)

### HTTP request headers

 - **Content-Type**: Not defined
 - **Accept**: text/event-stream


### HTTP response details
| Status code | Description | Response headers |
|-------------|-------------|------------------|
**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](README.md#documentation-for-api-endpoints) [[Back to Model list]](README.md#documentation-for-models) [[Back to README]](README.md)


