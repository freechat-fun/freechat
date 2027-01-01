# ChatRunsApi

All URIs are relative to **

Method | HTTP request | Description
------------- | ------------- | -------------
[**admitChatRun**](ChatRunsApi.md#admitChatRun) | **POST** /api/v3/chat/runs/{chatId} | Admit durable foreground chat run
[**cancelChatRun**](ChatRunsApi.md#cancelChatRun) | **POST** /api/v3/chat/runs/{chatId}/{runId}/cancel | Cooperatively cancel a durable chat run
[**getChatRunSnapshot**](ChatRunsApi.md#getChatRunSnapshot) | **GET** /api/v3/chat/runs/{chatId}/{runId} | Get durable chat run snapshot
[**streamChatRunEvents**](ChatRunsApi.md#streamChatRunEvents) | **GET** /api/v3/chat/runs/{chatId}/{runId}/events | Subscribe to durable chat run v2 SSE stream



## admitChatRun

Admit durable foreground chat run

Idempotently creates or returns a foreground chat run scoped by (chatId, generation, clientRequestId).

### Example

```bash
freechat-cli admitChatRun chatId=value
```

### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chatId** | **string** | Chat session identifier | [default to null]
 **runCreateDTO** | [**RunCreateDTO**](RunCreateDTO.md) |  |

### Return type

[**RunAdmissionDTO**](RunAdmissionDTO.md)

### Authorization

[bearerAuth](../README.md#bearerAuth)

### HTTP request headers

- **Content-Type**: application/json
- **Accept**: application/json

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)


## cancelChatRun

Cooperatively cancel a durable chat run

Requests idempotent cancellation fenced by expectedTargetVersion.

### Example

```bash
freechat-cli cancelChatRun chatId=value runId=value
```

### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chatId** | **string** | Chat session identifier | [default to null]
 **runId** | **string** | Run identifier | [default to null]
 **runCancelDTO** | [**RunCancelDTO**](RunCancelDTO.md) |  | [optional]

### Return type

[**RunSnapshotDTO**](RunSnapshotDTO.md)

### Authorization

[bearerAuth](../README.md#bearerAuth)

### HTTP request headers

- **Content-Type**: application/json
- **Accept**: application/json

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)


## getChatRunSnapshot

Get durable chat run snapshot

Returns the current durable state, sequence cursor, and result pointer of a chat run.

### Example

```bash
freechat-cli getChatRunSnapshot chatId=value runId=value
```

### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chatId** | **string** | Chat session identifier | [default to null]
 **runId** | **string** | Run identifier | [default to null]

### Return type

[**RunSnapshotDTO**](RunSnapshotDTO.md)

### Authorization

[bearerAuth](../README.md#bearerAuth)

### HTTP request headers

- **Content-Type**: Not Applicable
- **Accept**: application/json

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)


## streamChatRunEvents

Subscribe to durable chat run v2 SSE stream

Replays durable checkpoints after afterSeq/Last-Event-ID and tails live deltas via Redis with zero MySQL polling.

### Example

```bash
freechat-cli streamChatRunEvents chatId=value runId=value  afterSeq=value Last-Event-ID:value
```

### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chatId** | **string** | Chat session identifier | [default to null]
 **runId** | **string** | Run identifier | [default to null]
 **afterSeq** | **string** |  | [optional] [default to null]
 **lastEventID** | **string** |  | [optional] [default to null]

### Return type

[**SseEmitter**](SseEmitter.md)

### Authorization

[bearerAuth](../README.md#bearerAuth)

### HTTP request headers

- **Content-Type**: Not Applicable
- **Accept**: text/event-stream

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)

