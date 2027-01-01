

# LiveControlRequestDTO

Independent realtime Live control command

## Properties

| Name | Type | Description | Notes |
|------------ | ------------- | ------------- | -------------|
|**commandId** | **String** | Idempotent command identifier |  [optional] |
|**connectionGeneration** | **Long** | Expected Live connection generation |  [optional] |
|**action** | **String** | Independent action: stopPlayback | cancelTask | modifyTask | mute | video | screen | close |  |
|**enabled** | **Boolean** | Toggle flag for mute / video / screen |  [optional] |
|**targetTaskRunId** | **String** | Target background task runId for cancelTask / modifyTask / close(CANCEL) |  [optional] |
|**expectedTargetVersion** | **Long** | Expected targetVersion for cancelTask / modifyTask |  [optional] |
|**newGoal** | **String** | New goal text for modifyTask |  [optional] |
|**backgroundPolicy** | **String** | Background task policy on close: CONTINUE | CANCEL |  [optional] |



