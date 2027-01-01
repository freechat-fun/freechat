# LiveChatApi

All URIs are relative to *http://127.0.0.1:8080*

| Method | HTTP request | Description |
|------------- | ------------- | -------------|
| [**admitLiveSession**](LiveChatApi.md#admitLiveSession) | **POST** /api/v3/chat/live/{chatId} | Admit realtime Live voice/video session |
| [**controlLiveSession**](LiveChatApi.md#controlLiveSession) | **POST** /api/v3/chat/live/{chatId}/{liveId}/control | Control realtime Live session |
| [**streamLiveEvents**](LiveChatApi.md#streamLiveEvents) | **GET** /api/v3/chat/live/{chatId}/{liveId}/events | Subscribe to Live metadata events |


<a id="admitLiveSession"></a>
# **admitLiveSession**
> LiveAdmissionDTO admitLiveSession(chatId, liveAdmissionRequestDTO)

Admit realtime Live voice/video session

Resolves 4-tier same-provider credentials and creator trial quota, reserves bounded duration slice, and returns short-lived connection material (never long-lived API keys).

### Example
```java
// Import classes:
import fun.freechat.client.ApiClient;
import fun.freechat.client.ApiException;
import fun.freechat.client.Configuration;
import fun.freechat.client.auth.*;
import fun.freechat.client.models.*;
import fun.freechat.client.api.LiveChatApi;

public class Example {
  public static void main(String[] args) {
    ApiClient defaultClient = Configuration.getDefaultApiClient();
    defaultClient.setBasePath("http://127.0.0.1:8080");
    
    // Configure HTTP bearer authorization: bearerAuth
    HttpBearerAuth bearerAuth = (HttpBearerAuth) defaultClient.getAuthentication("bearerAuth");
    bearerAuth.setBearerToken("BEARER TOKEN");

    LiveChatApi apiInstance = new LiveChatApi(defaultClient);
    String chatId = "chatId_example"; // String | Chat session identifier
    LiveAdmissionRequestDTO liveAdmissionRequestDTO = new LiveAdmissionRequestDTO(); // LiveAdmissionRequestDTO | 
    try {
      LiveAdmissionDTO result = apiInstance.admitLiveSession(chatId, liveAdmissionRequestDTO);
      System.out.println(result);
    } catch (ApiException e) {
      System.err.println("Exception when calling LiveChatApi#admitLiveSession");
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
| **liveAdmissionRequestDTO** | [**LiveAdmissionRequestDTO**](LiveAdmissionRequestDTO.md)|  | |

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
| **200** | OK |  -  |

<a id="controlLiveSession"></a>
# **controlLiveSession**
> LiveControlAckDTO controlLiveSession(chatId, liveId, liveControlRequestDTO)

Control realtime Live session

Executes an independent control command: stopPlayback, cancelTask, modifyTask, mute, video, screen, or close.

### Example
```java
// Import classes:
import fun.freechat.client.ApiClient;
import fun.freechat.client.ApiException;
import fun.freechat.client.Configuration;
import fun.freechat.client.auth.*;
import fun.freechat.client.models.*;
import fun.freechat.client.api.LiveChatApi;

public class Example {
  public static void main(String[] args) {
    ApiClient defaultClient = Configuration.getDefaultApiClient();
    defaultClient.setBasePath("http://127.0.0.1:8080");
    
    // Configure HTTP bearer authorization: bearerAuth
    HttpBearerAuth bearerAuth = (HttpBearerAuth) defaultClient.getAuthentication("bearerAuth");
    bearerAuth.setBearerToken("BEARER TOKEN");

    LiveChatApi apiInstance = new LiveChatApi(defaultClient);
    String chatId = "chatId_example"; // String | Chat session identifier
    String liveId = "liveId_example"; // String | Live session identifier
    LiveControlRequestDTO liveControlRequestDTO = new LiveControlRequestDTO(); // LiveControlRequestDTO | 
    try {
      LiveControlAckDTO result = apiInstance.controlLiveSession(chatId, liveId, liveControlRequestDTO);
      System.out.println(result);
    } catch (ApiException e) {
      System.err.println("Exception when calling LiveChatApi#controlLiveSession");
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
| **liveId** | **String**| Live session identifier | |
| **liveControlRequestDTO** | [**LiveControlRequestDTO**](LiveControlRequestDTO.md)|  | |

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
| **200** | OK |  -  |

<a id="streamLiveEvents"></a>
# **streamLiveEvents**
> SseEmitter streamLiveEvents(chatId, liveId, afterSeq, lastEventID)

Subscribe to Live metadata events

Streams Live application metadata events (including live.quota_warning and live.quota_exhausted). Never forwards credentials or raw media.

### Example
```java
// Import classes:
import fun.freechat.client.ApiClient;
import fun.freechat.client.ApiException;
import fun.freechat.client.Configuration;
import fun.freechat.client.auth.*;
import fun.freechat.client.models.*;
import fun.freechat.client.api.LiveChatApi;

public class Example {
  public static void main(String[] args) {
    ApiClient defaultClient = Configuration.getDefaultApiClient();
    defaultClient.setBasePath("http://127.0.0.1:8080");
    
    // Configure HTTP bearer authorization: bearerAuth
    HttpBearerAuth bearerAuth = (HttpBearerAuth) defaultClient.getAuthentication("bearerAuth");
    bearerAuth.setBearerToken("BEARER TOKEN");

    LiveChatApi apiInstance = new LiveChatApi(defaultClient);
    String chatId = "chatId_example"; // String | Chat session identifier
    String liveId = "liveId_example"; // String | Live session identifier
    String afterSeq = "afterSeq_example"; // String | 
    String lastEventID = "lastEventID_example"; // String | 
    try {
      SseEmitter result = apiInstance.streamLiveEvents(chatId, liveId, afterSeq, lastEventID);
      System.out.println(result);
    } catch (ApiException e) {
      System.err.println("Exception when calling LiveChatApi#streamLiveEvents");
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
| **liveId** | **String**| Live session identifier | |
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

