// TODO: better import syntax?
import {BaseAPIRequestFactory, RequiredError, COLLECTION_FORMATS} from './baseapi.js';
import {Configuration} from '../configuration.js';
import {RequestContext, HttpMethod, ResponseContext, HttpFile, HttpInfo} from '../http/http.js';
import {ObjectSerializer} from '../models/ObjectSerializer.js';
import {ApiException} from './exception.js';
import {canConsumeForm, isCodeInRange} from '../util.js';
import {SecurityAuthentication} from '../auth/auth.js';


import { TaskCreateDTO } from '../models/TaskCreateDTO.js';
import { TaskDTO } from '../models/TaskDTO.js';
import { TaskRetargetDTO } from '../models/TaskRetargetDTO.js';
import { ToolApprovalDTO } from '../models/ToolApprovalDTO.js';
import { ToolApprovalDecisionDTO } from '../models/ToolApprovalDecisionDTO.js';

/**
 * no description
 */
export class ChatTasksApiRequestFactory extends BaseAPIRequestFactory {

    /**
     * Idempotently admits a detached TASK run and signals workers immediately via TaskWakeupBus.
     * Create detached background task
     * @param chatId Chat session identifier
     * @param taskCreateDTO
     */
    public async createChatTask(chatId: string, taskCreateDTO: TaskCreateDTO, _options?: Configuration): Promise<RequestContext> {
        let _config = _options || this.configuration;

        // verify required parameter 'chatId' is not null or undefined
        if (chatId === null || chatId === undefined) {
            throw new RequiredError("ChatTasksApi", "createChatTask", "chatId");
        }


        // verify required parameter 'taskCreateDTO' is not null or undefined
        if (taskCreateDTO === null || taskCreateDTO === undefined) {
            throw new RequiredError("ChatTasksApi", "createChatTask", "taskCreateDTO");
        }


        // Path Params
        const localVarPath = '/api/v3/chat/tasks/{chatId}'
            .replace('{' + 'chatId' + '}', encodeURIComponent(String(chatId)));

        // Make Request Context
        const requestContext = _config.baseServer.makeRequestContext(localVarPath, HttpMethod.POST);
        requestContext.setHeaderParam("Accept", "application/json, */*;q=0.8")


        // Body Params
        const contentType = ObjectSerializer.getPreferredMediaType([
            "application/json"
        ]);
        requestContext.setHeaderParam("Content-Type", contentType);
        const serializedBody = ObjectSerializer.stringify(
            ObjectSerializer.serialize(taskCreateDTO, "TaskCreateDTO", ""),
            contentType
        );
        requestContext.setBody(serializedBody);

        let authMethod: SecurityAuthentication | undefined;
        // Apply auth methods
        authMethod = _config.authMethods["bearerAuth"]
        if (authMethod?.applySecurityAuthentication) {
            await authMethod?.applySecurityAuthentication(requestContext);
        }

        const defaultAuth: SecurityAuthentication | undefined = _config?.authMethods?.default
        if (defaultAuth?.applySecurityAuthentication) {
            await defaultAuth?.applySecurityAuthentication(requestContext);
        }

        return requestContext;
    }

    /**
     * Verifies owner, scope generation, targetVersion, approvalHash, and expiry; resumes task when cleared.
     * Approve or reject a paused task tool call
     * @param chatId Chat session identifier
     * @param runId Task run identifier
     * @param toolCallId Tool call identifier
     * @param toolApprovalDecisionDTO
     */
    public async decideChatTaskToolApproval(chatId: string, runId: string, toolCallId: string, toolApprovalDecisionDTO: ToolApprovalDecisionDTO, _options?: Configuration): Promise<RequestContext> {
        let _config = _options || this.configuration;

        // verify required parameter 'chatId' is not null or undefined
        if (chatId === null || chatId === undefined) {
            throw new RequiredError("ChatTasksApi", "decideChatTaskToolApproval", "chatId");
        }


        // verify required parameter 'runId' is not null or undefined
        if (runId === null || runId === undefined) {
            throw new RequiredError("ChatTasksApi", "decideChatTaskToolApproval", "runId");
        }


        // verify required parameter 'toolCallId' is not null or undefined
        if (toolCallId === null || toolCallId === undefined) {
            throw new RequiredError("ChatTasksApi", "decideChatTaskToolApproval", "toolCallId");
        }


        // verify required parameter 'toolApprovalDecisionDTO' is not null or undefined
        if (toolApprovalDecisionDTO === null || toolApprovalDecisionDTO === undefined) {
            throw new RequiredError("ChatTasksApi", "decideChatTaskToolApproval", "toolApprovalDecisionDTO");
        }


        // Path Params
        const localVarPath = '/api/v3/chat/tasks/{chatId}/{runId}/approvals/{toolCallId}'
            .replace('{' + 'chatId' + '}', encodeURIComponent(String(chatId)))
            .replace('{' + 'runId' + '}', encodeURIComponent(String(runId)))
            .replace('{' + 'toolCallId' + '}', encodeURIComponent(String(toolCallId)));

        // Make Request Context
        const requestContext = _config.baseServer.makeRequestContext(localVarPath, HttpMethod.POST);
        requestContext.setHeaderParam("Accept", "application/json, */*;q=0.8")


        // Body Params
        const contentType = ObjectSerializer.getPreferredMediaType([
            "application/json"
        ]);
        requestContext.setHeaderParam("Content-Type", contentType);
        const serializedBody = ObjectSerializer.stringify(
            ObjectSerializer.serialize(toolApprovalDecisionDTO, "ToolApprovalDecisionDTO", ""),
            contentType
        );
        requestContext.setBody(serializedBody);

        let authMethod: SecurityAuthentication | undefined;
        // Apply auth methods
        authMethod = _config.authMethods["bearerAuth"]
        if (authMethod?.applySecurityAuthentication) {
            await authMethod?.applySecurityAuthentication(requestContext);
        }

        const defaultAuth: SecurityAuthentication | undefined = _config?.authMethods?.default
        if (defaultAuth?.applySecurityAuthentication) {
            await defaultAuth?.applySecurityAuthentication(requestContext);
        }

        return requestContext;
    }

    /**
     * Atomically increments targetVersion, supersedes older deliveries/pending calls, and wakes workers.
     * Retarget an active background task
     * @param chatId Chat session identifier
     * @param runId Task run identifier
     * @param taskRetargetDTO
     */
    public async retargetChatTask(chatId: string, runId: string, taskRetargetDTO: TaskRetargetDTO, _options?: Configuration): Promise<RequestContext> {
        let _config = _options || this.configuration;

        // verify required parameter 'chatId' is not null or undefined
        if (chatId === null || chatId === undefined) {
            throw new RequiredError("ChatTasksApi", "retargetChatTask", "chatId");
        }


        // verify required parameter 'runId' is not null or undefined
        if (runId === null || runId === undefined) {
            throw new RequiredError("ChatTasksApi", "retargetChatTask", "runId");
        }


        // verify required parameter 'taskRetargetDTO' is not null or undefined
        if (taskRetargetDTO === null || taskRetargetDTO === undefined) {
            throw new RequiredError("ChatTasksApi", "retargetChatTask", "taskRetargetDTO");
        }


        // Path Params
        const localVarPath = '/api/v3/chat/tasks/{chatId}/{runId}'
            .replace('{' + 'chatId' + '}', encodeURIComponent(String(chatId)))
            .replace('{' + 'runId' + '}', encodeURIComponent(String(runId)));

        // Make Request Context
        const requestContext = _config.baseServer.makeRequestContext(localVarPath, HttpMethod.PUT);
        requestContext.setHeaderParam("Accept", "application/json, */*;q=0.8")


        // Body Params
        const contentType = ObjectSerializer.getPreferredMediaType([
            "application/json"
        ]);
        requestContext.setHeaderParam("Content-Type", contentType);
        const serializedBody = ObjectSerializer.stringify(
            ObjectSerializer.serialize(taskRetargetDTO, "TaskRetargetDTO", ""),
            contentType
        );
        requestContext.setBody(serializedBody);

        let authMethod: SecurityAuthentication | undefined;
        // Apply auth methods
        authMethod = _config.authMethods["bearerAuth"]
        if (authMethod?.applySecurityAuthentication) {
            await authMethod?.applySecurityAuthentication(requestContext);
        }

        const defaultAuth: SecurityAuthentication | undefined = _config?.authMethods?.default
        if (defaultAuth?.applySecurityAuthentication) {
            await defaultAuth?.applySecurityAuthentication(requestContext);
        }

        return requestContext;
    }

}

export class ChatTasksApiResponseProcessor {

    /**
     * Unwraps the actual response sent by the server from the response context and deserializes the response content
     * to the expected objects
     *
     * @params response Response returned by the server for a request to createChatTask
     * @throws ApiException if the response code was not in [200, 299]
     */
     public async createChatTaskWithHttpInfo(response: ResponseContext): Promise<HttpInfo<TaskDTO >> {
        const contentType = ObjectSerializer.normalizeMediaType(response.headers["content-type"]);
        if (isCodeInRange("200", response.httpStatusCode)) {
            const body: TaskDTO = ObjectSerializer.deserialize(
                ObjectSerializer.parse(await response.body.text(), contentType),
                "TaskDTO", ""
            ) as TaskDTO;
            return new HttpInfo(response.httpStatusCode, response.headers, response.body, body);
        }

        // Work around for missing responses in specification, e.g. for petstore.yaml
        if (response.httpStatusCode >= 200 && response.httpStatusCode <= 299) {
            const body: TaskDTO = ObjectSerializer.deserialize(
                ObjectSerializer.parse(await response.body.text(), contentType),
                "TaskDTO", ""
            ) as TaskDTO;
            return new HttpInfo(response.httpStatusCode, response.headers, response.body, body);
        }

        throw new ApiException<string | Blob | undefined>(response.httpStatusCode, "Unknown API Status Code!", await response.getBodyAsAny(), response.headers);
    }

    /**
     * Unwraps the actual response sent by the server from the response context and deserializes the response content
     * to the expected objects
     *
     * @params response Response returned by the server for a request to decideChatTaskToolApproval
     * @throws ApiException if the response code was not in [200, 299]
     */
     public async decideChatTaskToolApprovalWithHttpInfo(response: ResponseContext): Promise<HttpInfo<ToolApprovalDTO >> {
        const contentType = ObjectSerializer.normalizeMediaType(response.headers["content-type"]);
        if (isCodeInRange("200", response.httpStatusCode)) {
            const body: ToolApprovalDTO = ObjectSerializer.deserialize(
                ObjectSerializer.parse(await response.body.text(), contentType),
                "ToolApprovalDTO", ""
            ) as ToolApprovalDTO;
            return new HttpInfo(response.httpStatusCode, response.headers, response.body, body);
        }

        // Work around for missing responses in specification, e.g. for petstore.yaml
        if (response.httpStatusCode >= 200 && response.httpStatusCode <= 299) {
            const body: ToolApprovalDTO = ObjectSerializer.deserialize(
                ObjectSerializer.parse(await response.body.text(), contentType),
                "ToolApprovalDTO", ""
            ) as ToolApprovalDTO;
            return new HttpInfo(response.httpStatusCode, response.headers, response.body, body);
        }

        throw new ApiException<string | Blob | undefined>(response.httpStatusCode, "Unknown API Status Code!", await response.getBodyAsAny(), response.headers);
    }

    /**
     * Unwraps the actual response sent by the server from the response context and deserializes the response content
     * to the expected objects
     *
     * @params response Response returned by the server for a request to retargetChatTask
     * @throws ApiException if the response code was not in [200, 299]
     */
     public async retargetChatTaskWithHttpInfo(response: ResponseContext): Promise<HttpInfo<TaskDTO >> {
        const contentType = ObjectSerializer.normalizeMediaType(response.headers["content-type"]);
        if (isCodeInRange("200", response.httpStatusCode)) {
            const body: TaskDTO = ObjectSerializer.deserialize(
                ObjectSerializer.parse(await response.body.text(), contentType),
                "TaskDTO", ""
            ) as TaskDTO;
            return new HttpInfo(response.httpStatusCode, response.headers, response.body, body);
        }

        // Work around for missing responses in specification, e.g. for petstore.yaml
        if (response.httpStatusCode >= 200 && response.httpStatusCode <= 299) {
            const body: TaskDTO = ObjectSerializer.deserialize(
                ObjectSerializer.parse(await response.body.text(), contentType),
                "TaskDTO", ""
            ) as TaskDTO;
            return new HttpInfo(response.httpStatusCode, response.headers, response.body, body);
        }

        throw new ApiException<string | Blob | undefined>(response.httpStatusCode, "Unknown API Status Code!", await response.getBodyAsAny(), response.headers);
    }

}
