

# LiveAdmissionRequestDTO

Request to admit and connect a realtime Live session

## Properties

| Name | Type | Description | Notes |
|------------ | ------------- | ------------- | -------------|
|**clientRequestId** | **String** | Idempotent client request identifier |  |
|**consentVersion** | **String** | User media consent version |  |
|**mode** | **String** | Requested mode: audio | video | screen |  [optional] |
|**offerSdp** | **String** | WebRTC offer SDP from browser |  [optional] |
|**audioInput** | **Boolean** | Enable audio input (default true) |  [optional] |
|**videoInput** | **Boolean** | Enable camera video input |  [optional] |
|**screenInput** | **Boolean** | Enable screen share input |  [optional] |



