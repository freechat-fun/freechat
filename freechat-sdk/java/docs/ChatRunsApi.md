# ChatRunsApi

All URIs are relative to *http://127.0.0.1:8080*

| Method | HTTP request | Description |
|------------- | ------------- | -------------|
| [**admitChatRun**](ChatRunsApi.md#admitChatRun) | **POST** /api/v3/chat/runs/{chatId} | Admit durable foreground chat run |
| [**cancelChatRun**](ChatRunsApi.md#cancelChatRun) | **POST** /api/v3/chat/runs/{chatId}/{runId}/cancel | Cooperatively cancel a durable chat run |
| [**getChatRunSnapshot**](ChatRunsApi.md#getChatRunSnapshot) | **GET** /api/v3/chat/runs/{chatId}/{runId} | Get durable chat run snapshot |
| [**streamChatRunEvents**](ChatRunsApi.md#streamChatRunEvents) | **GET** /api/v3/chat/runs/{chatId}/{runId}/events | Subscribe to durable chat run v2 SSE stream |


<a id="admitChatRun"></a>
# **admitChatRun**
> RunAdmissionDTO admitChatRun(chatId, runCreateDTO)

Admit durable foreground chat run

Idempotently creates or returns a foreground chat run scoped by (chatId, generation, clientRequestId).

### Example
```java
// Import classes:
import fun.freechat.client.ApiClient;
import fun.freechat.client.ApiException;
import fun.freechat.client.Configuration;
import fun.freechat.client.auth.*;
import fun.freechat.client.models.*;
import fun.freechat.client.api.ChatRunsApi;

public class Example {
  public static void main(String[] args) {
    ApiClient defaultClient = Configuration.getDefaultApiClient();
    defaultClient.setBasePath("http://127.0.0.1:8080");
    
    // Configure HTTP bearer authorization: bearerAuth
    HttpBearerAuth bearerAuth = (HttpBearerAuth) defaultClient.getAuthentication("bearerAuth");
    bearerAuth.setBearerToken("BEARER TOKEN");

    ChatRunsApi apiInstance = new ChatRunsApi(defaultClient);
    String chatId = "chatId_example"; // String | Chat session identifier
    RunCreateDTO runCreateDTO = new RunCreateDTO(); // RunCreateDTO | 
    try {
      RunAdmissionDTO result = apiInstance.admitChatRun(chatId, runCreateDTO);
      System.out.println(result);
    } catch (ApiException e) {
      System.err.println("Exception when calling ChatRunsApi#admitChatRun");
      System.err.println("Status code: " + e.getCode());
      System.err.println("Reason: " + e.getResponseBody());
      System.err.println("Response headers: " + e.getResponseHeaders());
      e.printStackTrace();
    }
  }
}
```

### Parameters

| Name | Type | Description  | Notes |
|------------- | ------------- | ------------- | -------------|
| **chatId** | **String**| Chat session identifier | |
| **runCreateDTO** | [**RunCreateDTO**](RunCreateDTO.md)|  | |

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
| **200** | OK |  -  |

<a id="cancelChatRun"></a>
# **cancelChatRun**
> RunSnapshotDTO cancelChatRun(chatId, runId, runCancelDTO)

Cooperatively cancel a durable chat run

Requests idempotent cancellation fenced by expectedTargetVersion.

### Example
```java
// Import classes:
import fun.freechat.client.ApiClient;
import fun.freechat.client.ApiException;
import fun.freechat.client.Configuration;
import fun.freechat.client.auth.*;
import fun.freechat.client.models.*;
import fun.freechat.client.api.ChatRunsApi;

public class Example {
  public static void main(String[] args) {
    ApiClient defaultClient = Configuration.getDefaultApiClient();
    defaultClient.setBasePath("http://127.0.0.1:8080");
    
    // Configure HTTP bearer authorization: bearerAuth
    HttpBearerAuth bearerAuth = (HttpBearerAuth) defaultClient.getAuthentication("bearerAuth");
    bearerAuth.setBearerToken("BEARER TOKEN");

    ChatRunsApi apiInstance = new ChatRunsApi(defaultClient);
    String chatId = "chatId_example"; // String | Chat session identifier
    String runId = "runId_example"; // String | Run identifier
    RunCancelDTO runCancelDTO = new RunCancelDTO(); // RunCancelDTO | 
    try {
      RunSnapshotDTO result = apiInstance.cancelChatRun(chatId, runId, runCancelDTO);
      System.out.println(result);
    } catch (ApiException e) {
      System.err.println("Exception when calling ChatRunsApi#cancelChatRun");
      System.err.println("Status code: " + e.getCode());
      System.err.println("Reason: " + e.getResponseBody());
      System.err.println("Response headers: " + e.getResponseHeaders());
      e.printStackTrace();
    }
  }
}
```

### Parameters

| Name | Type | Description  | Notes |
|------------- | ------------- | ------------- | -------------|
| **chatId** | **String**| Chat session identifier | |
| **runId** | **String**| Run identifier | |
| **runCancelDTO** | [**RunCancelDTO**](RunCancelDTO.md)|  | [optional] |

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
| **200** | OK |  -  |

<a id="getChatRunSnapshot"></a>
# **getChatRunSnapshot**
> RunSnapshotDTO getChatRunSnapshot(chatId, runId)

Get durable chat run snapshot

Returns the current durable state, sequence cursor, and result pointer of a chat run.

### Example
```java
// Import classes:
import fun.freechat.client.ApiClient;
import fun.freechat.client.ApiException;
import fun.freechat.client.Configuration;
import fun.freechat.client.auth.*;
import fun.freechat.client.models.*;
import fun.freechat.client.api.ChatRunsApi;

public class Example {
  public static void main(String[] args) {
    ApiClient defaultClient = Configuration.getDefaultApiClient();
    defaultClient.setBasePath("http://127.0.0.1:8080");
    
    // Configure HTTP bearer authorization: bearerAuth
    HttpBearerAuth bearerAuth = (HttpBearerAuth) defaultClient.getAuthentication("bearerAuth");
    bearerAuth.setBearerToken("BEARER TOKEN");

    ChatRunsApi apiInstance = new ChatRunsApi(defaultClient);
    String chatId = "chatId_example"; // String | Chat session identifier
    String runId = "runId_example"; // String | Run identifier
    try {
      RunSnapshotDTO result = apiInstance.getChatRunSnapshot(chatId, runId);
      System.out.println(result);
    } catch (ApiException e) {
      System.err.println("Exception when calling ChatRunsApi#getChatRunSnapshot");
      System.err.println("Status code: " + e.getCode());
      System.err.println("Reason: " + e.getResponseBody());
      System.err.println("Response headers: " + e.getResponseHeaders());
      e.printStackTrace();
    }
  }
}
```

### Parameters

| Name | Type | Description  | Notes |
|------------- | ------------- | ------------- | -------------|
| **chatId** | **String**| Chat session identifier | |
| **runId** | **String**| Run identifier | |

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
| **200** | OK |  -  |

<a id="streamChatRunEvents"></a>
# **streamChatRunEvents**
> SseEmitter streamChatRunEvents(chatId, runId, afterSeq, lastEventID)

Subscribe to durable chat run v2 SSE stream

Replays durable checkpoints after afterSeq/Last-Event-ID and tails live deltas via Redis with zero MySQL polling.

### Example
```java
// Import classes:
import fun.freechat.client.ApiClient;
import fun.freechat.client.ApiException;
import fun.freechat.client.Configuration;
import fun.freechat.client.auth.*;
import fun.freechat.client.models.*;
import fun.freechat.client.api.ChatRunsApi;

public class Example {
  public static void main(String[] args) {
    ApiClient defaultClient = Configuration.getDefaultApiClient();
    defaultClient.setBasePath("http://127.0.0.1:8080");
    
    // Configure HTTP bearer authorization: bearerAuth
    HttpBearerAuth bearerAuth = (HttpBearerAuth) defaultClient.getAuthentication("bearerAuth");
    bearerAuth.setBearerToken("BEARER TOKEN");

    ChatRunsApi apiInstance = new ChatRunsApi(defaultClient);
    String chatId = "chatId_example"; // String | Chat session identifier
    String runId = "runId_example"; // String | Run identifier
    String afterSeq = "afterSeq_example"; // String | 
    String lastEventID = "lastEventID_example"; // String | 
    try {
      SseEmitter result = apiInstance.streamChatRunEvents(chatId, runId, afterSeq, lastEventID);
      System.out.println(result);
    } catch (ApiException e) {
      System.err.println("Exception when calling ChatRunsApi#streamChatRunEvents");
      System.err.println("Status code: " + e.getCode());
      System.err.println("Reason: " + e.getResponseBody());
      System.err.println("Response headers: " + e.getResponseHeaders());
      e.printStackTrace();
    }
  }
}
```

### Parameters

| Name | Type | Description  | Notes |
|------------- | ------------- | ------------- | -------------|
| **chatId** | **String**| Chat session identifier | |
| **runId** | **String**| Run identifier | |
| **afterSeq** | **String**|  | [optional] |
| **lastEventID** | **String**|  | [optional] |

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
| **200** | OK |  -  |

