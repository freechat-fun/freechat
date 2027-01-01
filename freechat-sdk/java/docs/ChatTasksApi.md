# ChatTasksApi

All URIs are relative to *http://127.0.0.1:8080*

| Method | HTTP request | Description |
|------------- | ------------- | -------------|
| [**createChatTask**](ChatTasksApi.md#createChatTask) | **POST** /api/v3/chat/tasks/{chatId} | Create detached background task |
| [**decideChatTaskToolApproval**](ChatTasksApi.md#decideChatTaskToolApproval) | **POST** /api/v3/chat/tasks/{chatId}/{runId}/approvals/{toolCallId} | Approve or reject a paused task tool call |
| [**retargetChatTask**](ChatTasksApi.md#retargetChatTask) | **PUT** /api/v3/chat/tasks/{chatId}/{runId} | Retarget an active background task |


<a id="createChatTask"></a>
# **createChatTask**
> TaskDTO createChatTask(chatId, taskCreateDTO)

Create detached background task

Idempotently admits a detached TASK run and signals workers immediately via TaskWakeupBus.

### Example
```java
// Import classes:
import fun.freechat.client.ApiClient;
import fun.freechat.client.ApiException;
import fun.freechat.client.Configuration;
import fun.freechat.client.auth.*;
import fun.freechat.client.models.*;
import fun.freechat.client.api.ChatTasksApi;

public class Example {
  public static void main(String[] args) {
    ApiClient defaultClient = Configuration.getDefaultApiClient();
    defaultClient.setBasePath("http://127.0.0.1:8080");
    
    // Configure HTTP bearer authorization: bearerAuth
    HttpBearerAuth bearerAuth = (HttpBearerAuth) defaultClient.getAuthentication("bearerAuth");
    bearerAuth.setBearerToken("BEARER TOKEN");

    ChatTasksApi apiInstance = new ChatTasksApi(defaultClient);
    String chatId = "chatId_example"; // String | Chat session identifier
    TaskCreateDTO taskCreateDTO = new TaskCreateDTO(); // TaskCreateDTO | 
    try {
      TaskDTO result = apiInstance.createChatTask(chatId, taskCreateDTO);
      System.out.println(result);
    } catch (ApiException e) {
      System.err.println("Exception when calling ChatTasksApi#createChatTask");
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
| **taskCreateDTO** | [**TaskCreateDTO**](TaskCreateDTO.md)|  | |

### Return type

[**TaskDTO**](TaskDTO.md)

### Authorization

[bearerAuth](../README.md#bearerAuth)

### HTTP request headers

 - **Content-Type**: application/json
 - **Accept**: application/json

### HTTP response details
| Status code | Description | Response headers |
|-------------|-------------|------------------|
| **200** | OK |  -  |

<a id="decideChatTaskToolApproval"></a>
# **decideChatTaskToolApproval**
> ToolApprovalDTO decideChatTaskToolApproval(chatId, runId, toolCallId, toolApprovalDecisionDTO)

Approve or reject a paused task tool call

Verifies owner, scope generation, targetVersion, approvalHash, and expiry; resumes task when cleared.

### Example
```java
// Import classes:
import fun.freechat.client.ApiClient;
import fun.freechat.client.ApiException;
import fun.freechat.client.Configuration;
import fun.freechat.client.auth.*;
import fun.freechat.client.models.*;
import fun.freechat.client.api.ChatTasksApi;

public class Example {
  public static void main(String[] args) {
    ApiClient defaultClient = Configuration.getDefaultApiClient();
    defaultClient.setBasePath("http://127.0.0.1:8080");
    
    // Configure HTTP bearer authorization: bearerAuth
    HttpBearerAuth bearerAuth = (HttpBearerAuth) defaultClient.getAuthentication("bearerAuth");
    bearerAuth.setBearerToken("BEARER TOKEN");

    ChatTasksApi apiInstance = new ChatTasksApi(defaultClient);
    String chatId = "chatId_example"; // String | Chat session identifier
    String runId = "runId_example"; // String | Task run identifier
    String toolCallId = "toolCallId_example"; // String | Tool call identifier
    ToolApprovalDecisionDTO toolApprovalDecisionDTO = new ToolApprovalDecisionDTO(); // ToolApprovalDecisionDTO | 
    try {
      ToolApprovalDTO result = apiInstance.decideChatTaskToolApproval(chatId, runId, toolCallId, toolApprovalDecisionDTO);
      System.out.println(result);
    } catch (ApiException e) {
      System.err.println("Exception when calling ChatTasksApi#decideChatTaskToolApproval");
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
| **runId** | **String**| Task run identifier | |
| **toolCallId** | **String**| Tool call identifier | |
| **toolApprovalDecisionDTO** | [**ToolApprovalDecisionDTO**](ToolApprovalDecisionDTO.md)|  | |

### Return type

[**ToolApprovalDTO**](ToolApprovalDTO.md)

### Authorization

[bearerAuth](../README.md#bearerAuth)

### HTTP request headers

 - **Content-Type**: application/json
 - **Accept**: application/json

### HTTP response details
| Status code | Description | Response headers |
|-------------|-------------|------------------|
| **200** | OK |  -  |

<a id="retargetChatTask"></a>
# **retargetChatTask**
> TaskDTO retargetChatTask(chatId, runId, taskRetargetDTO)

Retarget an active background task

Atomically increments targetVersion, supersedes older deliveries/pending calls, and wakes workers.

### Example
```java
// Import classes:
import fun.freechat.client.ApiClient;
import fun.freechat.client.ApiException;
import fun.freechat.client.Configuration;
import fun.freechat.client.auth.*;
import fun.freechat.client.models.*;
import fun.freechat.client.api.ChatTasksApi;

public class Example {
  public static void main(String[] args) {
    ApiClient defaultClient = Configuration.getDefaultApiClient();
    defaultClient.setBasePath("http://127.0.0.1:8080");
    
    // Configure HTTP bearer authorization: bearerAuth
    HttpBearerAuth bearerAuth = (HttpBearerAuth) defaultClient.getAuthentication("bearerAuth");
    bearerAuth.setBearerToken("BEARER TOKEN");

    ChatTasksApi apiInstance = new ChatTasksApi(defaultClient);
    String chatId = "chatId_example"; // String | Chat session identifier
    String runId = "runId_example"; // String | Task run identifier
    TaskRetargetDTO taskRetargetDTO = new TaskRetargetDTO(); // TaskRetargetDTO | 
    try {
      TaskDTO result = apiInstance.retargetChatTask(chatId, runId, taskRetargetDTO);
      System.out.println(result);
    } catch (ApiException e) {
      System.err.println("Exception when calling ChatTasksApi#retargetChatTask");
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
| **runId** | **String**| Task run identifier | |
| **taskRetargetDTO** | [**TaskRetargetDTO**](TaskRetargetDTO.md)|  | |

### Return type

[**TaskDTO**](TaskDTO.md)

### Authorization

[bearerAuth](../README.md#bearerAuth)

### HTTP request headers

 - **Content-Type**: application/json
 - **Accept**: application/json

### HTTP response details
| Status code | Description | Response headers |
|-------------|-------------|------------------|
| **200** | OK |  -  |

