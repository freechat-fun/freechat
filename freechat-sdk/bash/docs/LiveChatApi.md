# LiveChatApi

All URIs are relative to **

Method | HTTP request | Description
------------- | ------------- | -------------
[**admitLiveSession**](LiveChatApi.md#admitLiveSession) | **POST** /api/v3/chat/live/{chatId} | Admit realtime Live voice/video session
[**controlLiveSession**](LiveChatApi.md#controlLiveSession) | **POST** /api/v3/chat/live/{chatId}/{liveId}/control | Control realtime Live session
[**streamLiveEvents**](LiveChatApi.md#streamLiveEvents) | **GET** /api/v3/chat/live/{chatId}/{liveId}/events | Subscribe to Live metadata events



## admitLiveSession

Admit realtime Live voice/video session

Resolves 4-tier same-provider credentials and creator trial quota, reserves bounded duration slice, and returns short-lived connection material (never long-lived API keys).

### Example

```bash
freechat-cli admitLiveSession chatId=value
```

### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chatId** | **string** | Chat session identifier | [default to null]
 **liveAdmissionRequestDTO** | [**LiveAdmissionRequestDTO**](LiveAdmissionRequestDTO.md) |  |

### Return type

[**LiveAdmissionDTO**](LiveAdmissionDTO.md)

### Authorization

[bearerAuth](../README.md#bearerAuth)

### HTTP request headers

- **Content-Type**: application/json
- **Accept**: application/json

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)


## controlLiveSession

Control realtime Live session

Executes an independent control command: stopPlayback, cancelTask, modifyTask, mute, video, screen, or close.

### Example

```bash
freechat-cli controlLiveSession chatId=value liveId=value
```

### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chatId** | **string** | Chat session identifier | [default to null]
 **liveId** | **string** | Live session identifier | [default to null]
 **liveControlRequestDTO** | [**LiveControlRequestDTO**](LiveControlRequestDTO.md) |  |

### Return type

[**LiveControlAckDTO**](LiveControlAckDTO.md)

### Authorization

[bearerAuth](../README.md#bearerAuth)

### HTTP request headers

- **Content-Type**: application/json
- **Accept**: application/json

[[Back to top]](#) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to Model list]](../README.md#documentation-for-models) [[Back to README]](../README.md)


## streamLiveEvents

Subscribe to Live metadata events

Streams Live application metadata events (including live.quota_warning and live.quota_exhausted). Never forwards credentials or raw media.

### Example

```bash
freechat-cli streamLiveEvents chatId=value liveId=value  afterSeq=value Last-Event-ID:value
```

### Parameters


Name | Type | Description  | Notes
------------- | ------------- | ------------- | -------------
 **chatId** | **string** | Chat session identifier | [default to null]
 **liveId** | **string** | Live session identifier | [default to null]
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

