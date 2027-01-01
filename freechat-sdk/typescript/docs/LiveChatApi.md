# .LiveChatApi

All URIs are relative to *http://127.0.0.1:8080*

Method | HTTP request | Description
------------- | ------------- | -------------
[**admitLiveSession**](LiveChatApi.md#admitLiveSession) | **POST** /api/v3/chat/live/{chatId} | Admit realtime Live voice/video session
[**controlLiveSession**](LiveChatApi.md#controlLiveSession) | **POST** /api/v3/chat/live/{chatId}/{liveId}/control | Control realtime Live session
[**streamLiveEvents**](LiveChatApi.md#streamLiveEvents) | **GET** /api/v3/chat/live/{chatId}/{liveId}/events | Subscribe to Live metadata events


# **admitLiveSession**
> LiveAdmissionDTO admitLiveSession(liveAdmissionRequestDTO)

Resolves 4-tier same-provider credentials and creator trial quota, reserves bounded duration slice, and returns short-lived connection material (never long-lived API keys).

### Example


```typescript
import { createConfiguration, LiveChatApi } from '';
import type { LiveChatApiAdmitLiveSessionRequest } from '';

const configuration = createConfiguration();
const apiInstance = new LiveChatApi(configuration);

const request: LiveChatApiAdmitLiveSessionRequest = {
    // Chat session identifier
  chatId: "chatId_example",
  
  liveAdmissionRequestDTO: {
    clientRequestId: "clientRequestId_example",
    consentVersion: "consentVersion_example",
    mode: "mode_example",
    offerSdp: "offerSdp_example",
    audioInput: true,
    videoInput: true,
    screenInput: true,
  },
};

const data = await apiInstance.admitLiveSession(request);
console.log('API called successfully. Returned data:', data);
```


### Parameters

Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **liveAdmissionRequestDTO** | **LiveAdmissionRequestDTO**|  |
 **chatId** | [**string**] | Chat session identifier | defaults to undefined


### Return type

**LiveAdmissionDTO**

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

# **controlLiveSession**
> LiveControlAckDTO controlLiveSession(liveControlRequestDTO)

Executes an independent control command: stopPlayback, cancelTask, modifyTask, mute, video, screen, or close.

### Example


```typescript
import { createConfiguration, LiveChatApi } from '';
import type { LiveChatApiControlLiveSessionRequest } from '';

const configuration = createConfiguration();
const apiInstance = new LiveChatApi(configuration);

const request: LiveChatApiControlLiveSessionRequest = {
    // Chat session identifier
  chatId: "chatId_example",
    // Live session identifier
  liveId: "liveId_example",
  
  liveControlRequestDTO: {
    commandId: "commandId_example",
    connectionGeneration: 1,
    action: "action_example",
    enabled: true,
    targetTaskRunId: "targetTaskRunId_example",
    expectedTargetVersion: 1,
    newGoal: "newGoal_example",
    backgroundPolicy: "backgroundPolicy_example",
  },
};

const data = await apiInstance.controlLiveSession(request);
console.log('API called successfully. Returned data:', data);
```


### Parameters

Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **liveControlRequestDTO** | **LiveControlRequestDTO**|  |
 **chatId** | [**string**] | Chat session identifier | defaults to undefined
 **liveId** | [**string**] | Live session identifier | defaults to undefined


### Return type

**LiveControlAckDTO**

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

# **streamLiveEvents**
> SseEmitter streamLiveEvents()

Streams Live application metadata events (including live.quota_warning and live.quota_exhausted). Never forwards credentials or raw media.

### Example


```typescript
import { createConfiguration, LiveChatApi } from '';
import type { LiveChatApiStreamLiveEventsRequest } from '';

const configuration = createConfiguration();
const apiInstance = new LiveChatApi(configuration);

const request: LiveChatApiStreamLiveEventsRequest = {
    // Chat session identifier
  chatId: "chatId_example",
    // Live session identifier
  liveId: "liveId_example",
  
  afterSeq: "afterSeq_example",
  
  lastEventID: "Last-Event-ID_example",
};

const data = await apiInstance.streamLiveEvents(request);
console.log('API called successfully. Returned data:', data);
```


### Parameters

Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chatId** | [**string**] | Chat session identifier | defaults to undefined
 **liveId** | [**string**] | Live session identifier | defaults to undefined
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


