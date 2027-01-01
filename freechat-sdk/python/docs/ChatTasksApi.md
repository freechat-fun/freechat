# freechat_sdk.ChatTasksApi

All URIs are relative to *http://127.0.0.1:8080*

Method | HTTP request | Description
------------- | ------------- | -------------
[**create_chat_task**](ChatTasksApi.md#create_chat_task) | **POST** /api/v3/chat/tasks/{chatId} | Create detached background task
[**decide_chat_task_tool_approval**](ChatTasksApi.md#decide_chat_task_tool_approval) | **POST** /api/v3/chat/tasks/{chatId}/{runId}/approvals/{toolCallId} | Approve or reject a paused task tool call
[**retarget_chat_task**](ChatTasksApi.md#retarget_chat_task) | **PUT** /api/v3/chat/tasks/{chatId}/{runId} | Retarget an active background task


# **create_chat_task**
> TaskDTO create_chat_task(chat_id, task_create_dto)

Create detached background task

Idempotently admits a detached TASK run and signals workers immediately via TaskWakeupBus.

### Example

* Bearer Authentication (bearerAuth):

```python
import freechat_sdk
from freechat_sdk.models.task_create_dto import TaskCreateDTO
from freechat_sdk.models.task_dto import TaskDTO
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
    api_instance = freechat_sdk.ChatTasksApi(api_client)
    chat_id = 'chat_id_example' # str | Chat session identifier
    task_create_dto = freechat_sdk.TaskCreateDTO() # TaskCreateDTO | 

    try:
        # Create detached background task
        api_response = api_instance.create_chat_task(chat_id, task_create_dto)
        print("The response of ChatTasksApi->create_chat_task:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling ChatTasksApi->create_chat_task: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chat_id** | **str**| Chat session identifier |
 **task_create_dto** | [**TaskCreateDTO**](TaskCreateDTO.md)|  |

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
**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

# **decide_chat_task_tool_approval**
> ToolApprovalDTO decide_chat_task_tool_approval(chat_id, run_id, tool_call_id, tool_approval_decision_dto)

Approve or reject a paused task tool call

Verifies owner, scope generation, targetVersion, approvalHash, and expiry; resumes task when cleared.

### Example

* Bearer Authentication (bearerAuth):

```python
import freechat_sdk
from freechat_sdk.models.tool_approval_dto import ToolApprovalDTO
from freechat_sdk.models.tool_approval_decision_dto import ToolApprovalDecisionDTO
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
    api_instance = freechat_sdk.ChatTasksApi(api_client)
    chat_id = 'chat_id_example' # str | Chat session identifier
    run_id = 'run_id_example' # str | Task run identifier
    tool_call_id = 'tool_call_id_example' # str | Tool call identifier
    tool_approval_decision_dto = freechat_sdk.ToolApprovalDecisionDTO() # ToolApprovalDecisionDTO | 

    try:
        # Approve or reject a paused task tool call
        api_response = api_instance.decide_chat_task_tool_approval(chat_id, run_id, tool_call_id, tool_approval_decision_dto)
        print("The response of ChatTasksApi->decide_chat_task_tool_approval:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling ChatTasksApi->decide_chat_task_tool_approval: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chat_id** | **str**| Chat session identifier |
 **run_id** | **str**| Task run identifier |
 **tool_call_id** | **str**| Tool call identifier |
 **tool_approval_decision_dto** | [**ToolApprovalDecisionDTO**](ToolApprovalDecisionDTO.md)|  |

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
**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

# **retarget_chat_task**
> TaskDTO retarget_chat_task(chat_id, run_id, task_retarget_dto)

Retarget an active background task

Atomically increments targetVersion, supersedes older deliveries/pending calls, and wakes workers.

### Example

* Bearer Authentication (bearerAuth):

```python
import freechat_sdk
from freechat_sdk.models.task_dto import TaskDTO
from freechat_sdk.models.task_retarget_dto import TaskRetargetDTO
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
    api_instance = freechat_sdk.ChatTasksApi(api_client)
    chat_id = 'chat_id_example' # str | Chat session identifier
    run_id = 'run_id_example' # str | Task run identifier
    task_retarget_dto = freechat_sdk.TaskRetargetDTO() # TaskRetargetDTO | 

    try:
        # Retarget an active background task
        api_response = api_instance.retarget_chat_task(chat_id, run_id, task_retarget_dto)
        print("The response of ChatTasksApi->retarget_chat_task:\n")
        pprint(api_response)
    except Exception as e:
        print("Exception when calling ChatTasksApi->retarget_chat_task: %s\n" % e)
```



### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chat_id** | **str**| Chat session identifier |
 **run_id** | **str**| Task run identifier |
 **task_retarget_dto** | [**TaskRetargetDTO**](TaskRetargetDTO.md)|  |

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
**200** | OK |  -  |

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

