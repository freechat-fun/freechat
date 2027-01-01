# ChatTasksApi

All URIs are relative to **

Method | HTTP request | Description
------------- | ------------- | -------------
[**createChatTask**](ChatTasksApi.md#createChatTask) | **POST** /api/v3/chat/tasks/{chatId} | Create detached background task
[**decideChatTaskToolApproval**](ChatTasksApi.md#decideChatTaskToolApproval) | **POST** /api/v3/chat/tasks/{chatId}/{runId}/approvals/{toolCallId} | Approve or reject a paused task tool call
[**retargetChatTask**](ChatTasksApi.md#retargetChatTask) | **PUT** /api/v3/chat/tasks/{chatId}/{runId} | Retarget an active background task



## createChatTask

Create detached background task

Idempotently admits a detached TASK run and signals workers immediately via TaskWakeupBus.

### Example

```bash
freechat-cli createChatTask chatId=value
```

### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chatId** | **string** | Chat session identifier | [default to null]
 **taskCreateDTO** | [**TaskCreateDTO**](TaskCreateDTO.md) |  |

### Return type

[**TaskDTO**](TaskDTO.md)

### Authorization

[bearerAuth](../README.md#bearerAuth)

### HTTP request headers

- **Content-Type**: application/json
- **Accept**: application/json

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)


## decideChatTaskToolApproval

Approve or reject a paused task tool call

Verifies owner, scope generation, targetVersion, approvalHash, and expiry; resumes task when cleared.

### Example

```bash
freechat-cli decideChatTaskToolApproval chatId=value runId=value toolCallId=value
```

### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chatId** | **string** | Chat session identifier | [default to null]
 **runId** | **string** | Task run identifier | [default to null]
 **toolCallId** | **string** | Tool call identifier | [default to null]
 **toolApprovalDecisionDTO** | [**ToolApprovalDecisionDTO**](ToolApprovalDecisionDTO.md) |  |

### Return type

[**ToolApprovalDTO**](ToolApprovalDTO.md)

### Authorization

[bearerAuth](../README.md#bearerAuth)

### HTTP request headers

- **Content-Type**: application/json
- **Accept**: application/json

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)


## retargetChatTask

Retarget an active background task

Atomically increments targetVersion, supersedes older deliveries/pending calls, and wakes workers.

### Example

```bash
freechat-cli retargetChatTask chatId=value runId=value
```

### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chatId** | **string** | Chat session identifier | [default to null]
 **runId** | **string** | Task run identifier | [default to null]
 **taskRetargetDTO** | [**TaskRetargetDTO**](TaskRetargetDTO.md) |  |

### Return type

[**TaskDTO**](TaskDTO.md)

### Authorization

[bearerAuth](../README.md#bearerAuth)

### HTTP request headers

- **Content-Type**: application/json
- **Accept**: application/json

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

