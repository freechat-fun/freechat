// TODO: better import syntax?
import {BaseAPIRequestFactory, RequiredError, COLLECTION_FORMATS} from './baseapi.js';
import {Configuration} from '../configuration.js';
import {RequestContext, HttpMethod, ResponseContext, HttpFile, HttpInfo} from '../http/http.js';
import {ObjectSerializer} from '../models/ObjectSerializer.js';
import {ApiException} from './exception.js';
import {canConsumeForm, isCodeInRange} from '../util.js';
import {SecurityAuthentication} from '../auth/auth.js';


import { LiveAdmissionDTO } from '../models/LiveAdmissionDTO.js';
import { LiveAdmissionRequestDTO } from '../models/LiveAdmissionRequestDTO.js';
import { LiveControlAckDTO } from '../models/LiveControlAckDTO.js';
import { LiveControlRequestDTO } from '../models/LiveControlRequestDTO.js';
import { SseEmitter } from '../models/SseEmitter.js';

/**
 * no description
 */
export class LiveChatApiRequestFactory extends BaseAPIRequestFactory {

    /**
     * Resolves 4-tier same-provider credentials and creator trial quota, reserves bounded duration slice, and returns short-lived connection material (never long-lived API keys).
     * Admit realtime Live voice/video session
     * @param chatId Chat session identifier
     * @param liveAdmissionRequestDTO
     */
    public async admitLiveSession(chatId: string, liveAdmissionRequestDTO: LiveAdmissionRequestDTO, _options?: Configuration): Promise<RequestContext> {
        let _config = _options || this.configuration;

        // verify required parameter 'chatId' is not null or undefined
        if (chatId === null || chatId === undefined) {
            throw new RequiredError("LiveChatApi", "admitLiveSession", "chatId");
        }


        // verify required parameter 'liveAdmissionRequestDTO' is not null or undefined
        if (liveAdmissionRequestDTO === null || liveAdmissionRequestDTO === undefined) {
            throw new RequiredError("LiveChatApi", "admitLiveSession", "liveAdmissionRequestDTO");
        }


        // Path Params
        const localVarPath = '/api/v3/chat/live/{chatId}'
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
            ObjectSerializer.serialize(liveAdmissionRequestDTO, "LiveAdmissionRequestDTO", ""),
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
     * Executes an independent control command: stopPlayback, cancelTask, modifyTask, mute, video, screen, or close.
     * Control realtime Live session
     * @param chatId Chat session identifier
     * @param liveId Live session identifier
     * @param liveControlRequestDTO
     */
    public async controlLiveSession(chatId: string, liveId: string, liveControlRequestDTO: LiveControlRequestDTO, _options?: Configuration): Promise<RequestContext> {
        let _config = _options || this.configuration;

        // verify required parameter 'chatId' is not null or undefined
        if (chatId === null || chatId === undefined) {
            throw new RequiredError("LiveChatApi", "controlLiveSession", "chatId");
        }


        // verify required parameter 'liveId' is not null or undefined
        if (liveId === null || liveId === undefined) {
            throw new RequiredError("LiveChatApi", "controlLiveSession", "liveId");
        }


        // verify required parameter 'liveControlRequestDTO' is not null or undefined
        if (liveControlRequestDTO === null || liveControlRequestDTO === undefined) {
            throw new RequiredError("LiveChatApi", "controlLiveSession", "liveControlRequestDTO");
        }


        // Path Params
        const localVarPath = '/api/v3/chat/live/{chatId}/{liveId}/control'
            .replace('{' + 'chatId' + '}', encodeURIComponent(String(chatId)))
            .replace('{' + 'liveId' + '}', encodeURIComponent(String(liveId)));

        // Make Request Context
        const requestContext = _config.baseServer.makeRequestContext(localVarPath, HttpMethod.POST);
        requestContext.setHeaderParam("Accept", "application/json, */*;q=0.8")


        // Body Params
        const contentType = ObjectSerializer.getPreferredMediaType([
            "application/json"
        ]);
        requestContext.setHeaderParam("Content-Type", contentType);
        const serializedBody = ObjectSerializer.stringify(
            ObjectSerializer.serialize(liveControlRequestDTO, "LiveControlRequestDTO", ""),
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
     * Streams Live application metadata events (including live.quota_warning and live.quota_exhausted). Never forwards credentials or raw media.
     * Subscribe to Live metadata events
     * @param chatId Chat session identifier
     * @param liveId Live session identifier
     * @param afterSeq
     * @param lastEventID
     */
    public async streamLiveEvents(chatId: string, liveId: string, afterSeq?: string, lastEventID?: string, _options?: Configuration): Promise<RequestContext> {
        let _config = _options || this.configuration;

        // verify required parameter 'chatId' is not null or undefined
        if (chatId === null || chatId === undefined) {
            throw new RequiredError("LiveChatApi", "streamLiveEvents", "chatId");
        }


        // verify required parameter 'liveId' is not null or undefined
        if (liveId === null || liveId === undefined) {
            throw new RequiredError("LiveChatApi", "streamLiveEvents", "liveId");
        }




        // Path Params
        const localVarPath = '/api/v3/chat/live/{chatId}/{liveId}/events'
            .replace('{' + 'chatId' + '}', encodeURIComponent(String(chatId)))
            .replace('{' + 'liveId' + '}', encodeURIComponent(String(liveId)));

        // Make Request Context
        const requestContext = _config.baseServer.makeRequestContext(localVarPath, HttpMethod.GET);
        requestContext.setHeaderParam("Accept", "application/json, */*;q=0.8")

        // Query Params
        if (afterSeq !== undefined) {
            requestContext.setQueryParam("afterSeq", ObjectSerializer.serialize(afterSeq, "string", ""));
        }

        // Header Params
        requestContext.setHeaderParam("Last-Event-ID", ObjectSerializer.serialize(lastEventID, "string", ""));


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

export class LiveChatApiResponseProcessor {

    /**
     * Unwraps the actual response sent by the server from the response context and deserializes the response content
     * to the expected objects
     *
     * @params response Response returned by the server for a request to admitLiveSession
     * @throws ApiException if the response code was not in [200, 299]
     */
     public async admitLiveSessionWithHttpInfo(response: ResponseContext): Promise<HttpInfo<LiveAdmissionDTO >> {
        const contentType = ObjectSerializer.normalizeMediaType(response.headers["content-type"]);
        if (isCodeInRange("200", response.httpStatusCode)) {
            const body: LiveAdmissionDTO = ObjectSerializer.deserialize(
                ObjectSerializer.parse(await response.body.text(), contentType),
                "LiveAdmissionDTO", ""
            ) as LiveAdmissionDTO;
            return new HttpInfo(response.httpStatusCode, response.headers, response.body, body);
        }

        // Work around for missing responses in specification, e.g. for petstore.yaml
        if (response.httpStatusCode >= 200 && response.httpStatusCode <= 299) {
            const body: LiveAdmissionDTO = ObjectSerializer.deserialize(
                ObjectSerializer.parse(await response.body.text(), contentType),
                "LiveAdmissionDTO", ""
            ) as LiveAdmissionDTO;
            return new HttpInfo(response.httpStatusCode, response.headers, response.body, body);
        }

        throw new ApiException<string | Blob | undefined>(response.httpStatusCode, "Unknown API Status Code!", await response.getBodyAsAny(), response.headers);
    }

    /**
     * Unwraps the actual response sent by the server from the response context and deserializes the response content
     * to the expected objects
     *
     * @params response Response returned by the server for a request to controlLiveSession
     * @throws ApiException if the response code was not in [200, 299]
     */
     public async controlLiveSessionWithHttpInfo(response: ResponseContext): Promise<HttpInfo<LiveControlAckDTO >> {
        const contentType = ObjectSerializer.normalizeMediaType(response.headers["content-type"]);
        if (isCodeInRange("200", response.httpStatusCode)) {
            const body: LiveControlAckDTO = ObjectSerializer.deserialize(
                ObjectSerializer.parse(await response.body.text(), contentType),
                "LiveControlAckDTO", ""
            ) as LiveControlAckDTO;
            return new HttpInfo(response.httpStatusCode, response.headers, response.body, body);
        }

        // Work around for missing responses in specification, e.g. for petstore.yaml
        if (response.httpStatusCode >= 200 && response.httpStatusCode <= 299) {
            const body: LiveControlAckDTO = ObjectSerializer.deserialize(
                ObjectSerializer.parse(await response.body.text(), contentType),
                "LiveControlAckDTO", ""
            ) as LiveControlAckDTO;
            return new HttpInfo(response.httpStatusCode, response.headers, response.body, body);
        }

        throw new ApiException<string | Blob | undefined>(response.httpStatusCode, "Unknown API Status Code!", await response.getBodyAsAny(), response.headers);
    }

    /**
     * Unwraps the actual response sent by the server from the response context and deserializes the response content
     * to the expected objects
     *
     * @params response Response returned by the server for a request to streamLiveEvents
     * @throws ApiException if the response code was not in [200, 299]
     */
     public async streamLiveEventsWithHttpInfo(response: ResponseContext): Promise<HttpInfo<SseEmitter >> {
        const contentType = ObjectSerializer.normalizeMediaType(response.headers["content-type"]);
        if (isCodeInRange("200", response.httpStatusCode)) {
            const body: SseEmitter = ObjectSerializer.deserialize(
                ObjectSerializer.parse(await response.body.text(), contentType),
                "SseEmitter", ""
            ) as SseEmitter;
            return new HttpInfo(response.httpStatusCode, response.headers, response.body, body);
        }

        // Work around for missing responses in specification, e.g. for petstore.yaml
        if (response.httpStatusCode >= 200 && response.httpStatusCode <= 299) {
            const body: SseEmitter = ObjectSerializer.deserialize(
                ObjectSerializer.parse(await response.body.text(), contentType),
                "SseEmitter", ""
            ) as SseEmitter;
            return new HttpInfo(response.httpStatusCode, response.headers, response.body, body);
        }

        throw new ApiException<string | Blob | undefined>(response.httpStatusCode, "Unknown API Status Code!", await response.getBodyAsAny(), response.headers);
    }

}
