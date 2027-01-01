# .ChatTasksApi

All URIs are relative to *http://127.0.0.1:8080*

Method | HTTP request | Description
------------- | ------------- | -------------
[**createChatTask**](ChatTasksApi.md#createChatTask) | **POST** /api/v3/chat/tasks/{chatId} | Create detached background task
[**decideChatTaskToolApproval**](ChatTasksApi.md#decideChatTaskToolApproval) | **POST** /api/v3/chat/tasks/{chatId}/{runId}/approvals/{toolCallId} | Approve or reject a paused task tool call
[**retargetChatTask**](ChatTasksApi.md#retargetChatTask) | **PUT** /api/v3/chat/tasks/{chatId}/{runId} | Retarget an active background task


# **createChatTask**
> TaskDTO createChatTask(taskCreateDTO)

Idempotently admits a detached TASK run and signals workers immediately via TaskWakeupBus.

### Example


```typescript
import { createConfiguration, ChatTasksApi } from '';
import type { ChatTasksApiCreateChatTaskRequest } from '';

const configuration = createConfiguration();
const apiInstance = new ChatTasksApi(configuration);

const request: ChatTasksApiCreateChatTaskRequest = {
    // Chat session identifier
  chatId: "chatId_example",
  
  taskCreateDTO: {
    clientRequestId: "clientRequestId_example",
    goal: "goal_example",
    causalRunId: "causalRunId_example",
  },
};

const data = await apiInstance.createChatTask(request);
console.log('API called successfully. Returned data:', data);
```


### Parameters

Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **taskCreateDTO** | **TaskCreateDTO**|  |
 **chatId** | [**string**] | Chat session identifier | defaults to undefined


### Return type

**TaskDTO**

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

# **decideChatTaskToolApproval**
> ToolApprovalDTO decideChatTaskToolApproval(toolApprovalDecisionDTO)

Verifies owner, scope generation, targetVersion, approvalHash, and expiry; resumes task when cleared.

### Example


```typescript
import { createConfiguration, ChatTasksApi } from '';
import type { ChatTasksApiDecideChatTaskToolApprovalRequest } from '';

const configuration = createConfiguration();
const apiInstance = new ChatTasksApi(configuration);

const request: ChatTasksApiDecideChatTaskToolApprovalRequest = {
    // Chat session identifier
  chatId: "chatId_example",
    // Task run identifier
  runId: "runId_example",
    // Tool call identifier
  toolCallId: "toolCallId_example",
  
  toolApprovalDecisionDTO: {
    approvalHash: "approvalHash_example",
    approved: true,
  },
};

const data = await apiInstance.decideChatTaskToolApproval(request);
console.log('API called successfully. Returned data:', data);
```


### Parameters

Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **toolApprovalDecisionDTO** | **ToolApprovalDecisionDTO**|  |
 **chatId** | [**string**] | Chat session identifier | defaults to undefined
 **runId** | [**string**] | Task run identifier | defaults to undefined
 **toolCallId** | [**string**] | Tool call identifier | defaults to undefined


### Return type

**ToolApprovalDTO**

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

# **retargetChatTask**
> TaskDTO retargetChatTask(taskRetargetDTO)

Atomically increments targetVersion, supersedes older deliveries/pending calls, and wakes workers.

### Example


```typescript
import { createConfiguration, ChatTasksApi } from '';
import type { ChatTasksApiRetargetChatTaskRequest } from '';

const configuration = createConfiguration();
const apiInstance = new ChatTasksApi(configuration);

const request: ChatTasksApiRetargetChatTaskRequest = {
    // Chat session identifier
  chatId: "chatId_example",
    // Task run identifier
  runId: "runId_example",
  
  taskRetargetDTO: {
    expectedTargetVersion: 0,
    goal: "goal_example",
  },
};

const data = await apiInstance.retargetChatTask(request);
console.log('API called successfully. Returned data:', data);
```


### Parameters

Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **taskRetargetDTO** | **TaskRetargetDTO**|  |
 **chatId** | [**string**] | Chat session identifier | defaults to undefined
 **runId** | [**string**] | Task run identifier | defaults to undefined


### Return type

**TaskDTO**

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


