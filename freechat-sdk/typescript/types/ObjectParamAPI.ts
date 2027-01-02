import { ResponseContext, RequestContext, HttpFile, HttpInfo } from '../http/http.js';
import { Configuration, ConfigurationOptions } from '../configuration.js'
import type { Middleware } from '../middleware.js';

import { AgentCreateDTO } from '../models/AgentCreateDTO.js';
import { AgentDetailsDTO } from '../models/AgentDetailsDTO.js';
import { AgentItemForNameDTO } from '../models/AgentItemForNameDTO.js';
import { AgentQueryDTO } from '../models/AgentQueryDTO.js';
import { AgentQueryWhere } from '../models/AgentQueryWhere.js';
import { AgentSummaryDTO } from '../models/AgentSummaryDTO.js';
import { AgentSummaryStatsDTO } from '../models/AgentSummaryStatsDTO.js';
import { AgentUpdateDTO } from '../models/AgentUpdateDTO.js';
import { AiApiKeyCreateDTO } from '../models/AiApiKeyCreateDTO.js';
import { AiApiKeyInfoDTO } from '../models/AiApiKeyInfoDTO.js';
import { AiModelInfoDTO } from '../models/AiModelInfoDTO.js';
import { ApiTokenInfoDTO } from '../models/ApiTokenInfoDTO.js';
import { AppMetaDTO } from '../models/AppMetaDTO.js';
import { CharacterBackendDTO } from '../models/CharacterBackendDTO.js';
import { CharacterBackendDetailsDTO } from '../models/CharacterBackendDetailsDTO.js';
import { CharacterCreateDTO } from '../models/CharacterCreateDTO.js';
import { CharacterDetailsDTO } from '../models/CharacterDetailsDTO.js';
import { CharacterItemForNameDTO } from '../models/CharacterItemForNameDTO.js';
import { CharacterQueryDTO } from '../models/CharacterQueryDTO.js';
import { CharacterQueryWhere } from '../models/CharacterQueryWhere.js';
import { CharacterSummaryDTO } from '../models/CharacterSummaryDTO.js';
import { CharacterSummaryStatsDTO } from '../models/CharacterSummaryStatsDTO.js';
import { CharacterUpdateDTO } from '../models/CharacterUpdateDTO.js';
import { ChatContentDTO } from '../models/ChatContentDTO.js';
import { ChatContextDTO } from '../models/ChatContextDTO.js';
import { ChatCreateDTO } from '../models/ChatCreateDTO.js';
import { ChatEmotionStateDTO } from '../models/ChatEmotionStateDTO.js';
import { ChatMessageDTO } from '../models/ChatMessageDTO.js';
import { ChatMessageRecordDTO } from '../models/ChatMessageRecordDTO.js';
import { ChatPromptContentDTO } from '../models/ChatPromptContentDTO.js';
import { ChatSessionDTO } from '../models/ChatSessionDTO.js';
import { ChatToolCallDTO } from '../models/ChatToolCallDTO.js';
import { ChatUpdateDTO } from '../models/ChatUpdateDTO.js';
import { ConnectorDetailsDTO } from '../models/ConnectorDetailsDTO.js';
import { ConnectorTestDTO } from '../models/ConnectorTestDTO.js';
import { ConnectorToolDTO } from '../models/ConnectorToolDTO.js';
import { ConnectorWriteDTO } from '../models/ConnectorWriteDTO.js';
import { HotTagDTO } from '../models/HotTagDTO.js';
import { InteractiveStatsDTO } from '../models/InteractiveStatsDTO.js';
import { LiveAdmissionDTO } from '../models/LiveAdmissionDTO.js';
import { LiveAdmissionRequestDTO } from '../models/LiveAdmissionRequestDTO.js';
import { LiveControlAckDTO } from '../models/LiveControlAckDTO.js';
import { LiveControlRequestDTO } from '../models/LiveControlRequestDTO.js';
import { LiveModelCapabilityDTO } from '../models/LiveModelCapabilityDTO.js';
import { LlmResultDTO } from '../models/LlmResultDTO.js';
import { MemoryUsageDTO } from '../models/MemoryUsageDTO.js';
import { PluginCreateDTO } from '../models/PluginCreateDTO.js';
import { PluginDetailsDTO } from '../models/PluginDetailsDTO.js';
import { PluginQueryDTO } from '../models/PluginQueryDTO.js';
import { PluginQueryWhere } from '../models/PluginQueryWhere.js';
import { PluginSummaryDTO } from '../models/PluginSummaryDTO.js';
import { PluginSummaryStatsDTO } from '../models/PluginSummaryStatsDTO.js';
import { PluginUpdateDTO } from '../models/PluginUpdateDTO.js';
import { PromptAiParamDTO } from '../models/PromptAiParamDTO.js';
import { PromptCreateDTO } from '../models/PromptCreateDTO.js';
import { PromptDetailsDTO } from '../models/PromptDetailsDTO.js';
import { PromptItemForNameDTO } from '../models/PromptItemForNameDTO.js';
import { PromptQueryDTO } from '../models/PromptQueryDTO.js';
import { PromptQueryWhere } from '../models/PromptQueryWhere.js';
import { PromptRefDTO } from '../models/PromptRefDTO.js';
import { PromptSummaryDTO } from '../models/PromptSummaryDTO.js';
import { PromptSummaryStatsDTO } from '../models/PromptSummaryStatsDTO.js';
import { PromptTaskDTO } from '../models/PromptTaskDTO.js';
import { PromptTaskDetailsDTO } from '../models/PromptTaskDetailsDTO.js';
import { PromptTemplateDTO } from '../models/PromptTemplateDTO.js';
import { PromptUpdateDTO } from '../models/PromptUpdateDTO.js';
import { RagTaskDTO } from '../models/RagTaskDTO.js';
import { RagTaskDetailsDTO } from '../models/RagTaskDetailsDTO.js';
import { RunAdmissionDTO } from '../models/RunAdmissionDTO.js';
import { RunCancelDTO } from '../models/RunCancelDTO.js';
import { RunCreateDTO } from '../models/RunCreateDTO.js';
import { RunSnapshotDTO } from '../models/RunSnapshotDTO.js';
import { SkillConfirmDTO } from '../models/SkillConfirmDTO.js';
import { SkillDetailsDTO } from '../models/SkillDetailsDTO.js';
import { SkillDraftDTO } from '../models/SkillDraftDTO.js';
import { SkillInstallDTO } from '../models/SkillInstallDTO.js';
import { SkillSummaryDTO } from '../models/SkillSummaryDTO.js';
import { SkillUpdateDTO } from '../models/SkillUpdateDTO.js';
import { SseEmitter } from '../models/SseEmitter.js';
import { TaskCreateDTO } from '../models/TaskCreateDTO.js';
import { TaskDTO } from '../models/TaskDTO.js';
import { TaskRetargetDTO } from '../models/TaskRetargetDTO.js';
import { TgMessageDTO } from '../models/TgMessageDTO.js';
import { TokenUsageDTO } from '../models/TokenUsageDTO.js';
import { ToolApprovalDTO } from '../models/ToolApprovalDTO.js';
import { ToolApprovalDecisionDTO } from '../models/ToolApprovalDecisionDTO.js';
import { UserBasicInfoDTO } from '../models/UserBasicInfoDTO.js';
import { UserDetailsDTO } from '../models/UserDetailsDTO.js';
import { UserFullDetailsDTO } from '../models/UserFullDetailsDTO.js';
import { VoiceOptionDTO } from '../models/VoiceOptionDTO.js';

import { ObservableAIServiceApi } from "./ObservableAPI.js";
import { AIServiceApiRequestFactory, AIServiceApiResponseProcessor} from "../apis/AIServiceApi.js";

export interface AIServiceApiAddAiApiKeyRequest {
    /**
     * Model call credential information
     * @type AiApiKeyCreateDTO
     * @memberof AIServiceApiaddAiApiKey
     */
    aiApiKeyCreateDTO: AiApiKeyCreateDTO
}

export interface AIServiceApiDeleteAiApiKeyRequest {
    /**
     * Credential identifier
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof AIServiceApideleteAiApiKey
     */
    id: number
}

export interface AIServiceApiDisableAiApiKeyRequest {
    /**
     * Credential identifier
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof AIServiceApidisableAiApiKey
     */
    id: number
}

export interface AIServiceApiEnableAiApiKeyRequest {
    /**
     * Credential identifier
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof AIServiceApienableAiApiKey
     */
    id: number
}

export interface AIServiceApiGetAiApiKeyRequest {
    /**
     * Credential identifier
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof AIServiceApigetAiApiKey
     */
    id: number
}

export interface AIServiceApiListAiApiKeysRequest {
    /**
     * Model provider
     * Defaults to: undefined
     * @type string
     * @memberof AIServiceApilistAiApiKeys
     */
    provider: string
}

export interface AIServiceApiListLiveCapabilitiesRequest {
    /**
     * Optional provider filter
     * Defaults to: undefined
     * @type string
     * @memberof AIServiceApilistLiveCapabilities
     */
    provider?: string
}

export class ObjectAIServiceApi {
    private api: ObservableAIServiceApi

    public constructor(configuration: Configuration, requestFactory?: AIServiceApiRequestFactory, responseProcessor?: AIServiceApiResponseProcessor) {
        this.api = new ObservableAIServiceApi(configuration, requestFactory, responseProcessor);
    }

    /**
     * Add a credential for the model service.
     * Add Model Provider Credential
     * @param param the request object
     */
    public addAiApiKeyWithHttpInfo(param: AIServiceApiAddAiApiKeyRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.addAiApiKeyWithHttpInfo(param.aiApiKeyCreateDTO,  options).toPromise();
    }

    /**
     * Add a credential for the model service.
     * Add Model Provider Credential
     * @param param the request object
     */
    public addAiApiKey(param: AIServiceApiAddAiApiKeyRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.addAiApiKey(param.aiApiKeyCreateDTO,  options).toPromise();
    }

    /**
     * Delete the credential information of the model provider.
     * Delete Credential of Model Provider
     * @param param the request object
     */
    public deleteAiApiKeyWithHttpInfo(param: AIServiceApiDeleteAiApiKeyRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.deleteAiApiKeyWithHttpInfo(param.id,  options).toPromise();
    }

    /**
     * Delete the credential information of the model provider.
     * Delete Credential of Model Provider
     * @param param the request object
     */
    public deleteAiApiKey(param: AIServiceApiDeleteAiApiKeyRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.deleteAiApiKey(param.id,  options).toPromise();
    }

    /**
     * Disable the credential information of the model provider.
     * Disable Model Provider Credential
     * @param param the request object
     */
    public disableAiApiKeyWithHttpInfo(param: AIServiceApiDisableAiApiKeyRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.disableAiApiKeyWithHttpInfo(param.id,  options).toPromise();
    }

    /**
     * Disable the credential information of the model provider.
     * Disable Model Provider Credential
     * @param param the request object
     */
    public disableAiApiKey(param: AIServiceApiDisableAiApiKeyRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.disableAiApiKey(param.id,  options).toPromise();
    }

    /**
     * Enable the credential information of the model provider.
     * Enable Model Provider Credential
     * @param param the request object
     */
    public enableAiApiKeyWithHttpInfo(param: AIServiceApiEnableAiApiKeyRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.enableAiApiKeyWithHttpInfo(param.id,  options).toPromise();
    }

    /**
     * Enable the credential information of the model provider.
     * Enable Model Provider Credential
     * @param param the request object
     */
    public enableAiApiKey(param: AIServiceApiEnableAiApiKeyRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.enableAiApiKey(param.id,  options).toPromise();
    }

    /**
     * Get the credential information of the model provider.
     * Get credential of Model Provider
     * @param param the request object
     */
    public getAiApiKeyWithHttpInfo(param: AIServiceApiGetAiApiKeyRequest, options?: ConfigurationOptions): Promise<HttpInfo<AiApiKeyInfoDTO>> {
        return this.api.getAiApiKeyWithHttpInfo(param.id,  options).toPromise();
    }

    /**
     * Get the credential information of the model provider.
     * Get credential of Model Provider
     * @param param the request object
     */
    public getAiApiKey(param: AIServiceApiGetAiApiKeyRequest, options?: ConfigurationOptions): Promise<AiApiKeyInfoDTO> {
        return this.api.getAiApiKey(param.id,  options).toPromise();
    }

    /**
     * List all credential information of the model provider.
     * List Credentials of Model Provider
     * @param param the request object
     */
    public listAiApiKeysWithHttpInfo(param: AIServiceApiListAiApiKeysRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<AiApiKeyInfoDTO>>> {
        return this.api.listAiApiKeysWithHttpInfo(param.provider,  options).toPromise();
    }

    /**
     * List all credential information of the model provider.
     * List Credentials of Model Provider
     * @param param the request object
     */
    public listAiApiKeys(param: AIServiceApiListAiApiKeysRequest, options?: ConfigurationOptions): Promise<Array<AiApiKeyInfoDTO>> {
        return this.api.listAiApiKeys(param.provider,  options).toPromise();
    }

    /**
     * Returns registered ModelType.LIVE models, voice options with language tags, speechEagerness options, video/screen support flags, and default baseUrl.
     * List Realtime Live Model Capabilities
     * @param param the request object
     */
    public listLiveCapabilitiesWithHttpInfo(param: AIServiceApiListLiveCapabilitiesRequest = {}, options?: ConfigurationOptions): Promise<HttpInfo<Array<LiveModelCapabilityDTO>>> {
        return this.api.listLiveCapabilitiesWithHttpInfo(param.provider,  options).toPromise();
    }

    /**
     * Returns registered ModelType.LIVE models, voice options with language tags, speechEagerness options, video/screen support flags, and default baseUrl.
     * List Realtime Live Model Capabilities
     * @param param the request object
     */
    public listLiveCapabilities(param: AIServiceApiListLiveCapabilitiesRequest = {}, options?: ConfigurationOptions): Promise<Array<LiveModelCapabilityDTO>> {
        return this.api.listLiveCapabilities(param.provider,  options).toPromise();
    }

}

import { ObservableAccountApi } from "./ObservableAPI.js";
import { AccountApiRequestFactory, AccountApiResponseProcessor} from "../apis/AccountApi.js";

export interface AccountApiCreateTokenRequest {
    /**
     * Token validity duration (seconds)
     * Defaults to: undefined
     * @type number
     * @memberof AccountApicreateToken
     */
    duration: number
}

export interface AccountApiCreateToken1Request {
}

export interface AccountApiDeleteTokenRequest {
    /**
     * Token content
     * Defaults to: undefined
     * @type string
     * @memberof AccountApideleteToken
     */
    token: string
}

export interface AccountApiDeleteTokenByIdRequest {
    /**
     * Token id
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof AccountApideleteTokenById
     */
    id: number
}

export interface AccountApiDisableTokenRequest {
    /**
     * Token content
     * Defaults to: undefined
     * @type string
     * @memberof AccountApidisableToken
     */
    token: string
}

export interface AccountApiDisableTokenByIdRequest {
    /**
     * Token id
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof AccountApidisableTokenById
     */
    id: number
}

export interface AccountApiGetTokenByIdRequest {
    /**
     * Token id
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof AccountApigetTokenById
     */
    id: number
}

export interface AccountApiGetUserBasicRequest {
    /**
     * Username
     * Defaults to: undefined
     * @type string
     * @memberof AccountApigetUserBasic
     */
    username: string
}

export interface AccountApiGetUserBasic1Request {
}

export interface AccountApiGetUserDetailsRequest {
}

export interface AccountApiListTokensRequest {
}

export interface AccountApiUpdateUserInfoRequest {
    /**
     * User information
     * @type UserDetailsDTO
     * @memberof AccountApiupdateUserInfo
     */
    userDetailsDTO: UserDetailsDTO
}

export interface AccountApiUploadUserPictureRequest {
    /**
     * User picture
     * Defaults to: undefined
     * @type HttpFile
     * @memberof AccountApiuploadUserPicture
     */
    file: HttpFile
}

export class ObjectAccountApi {
    private api: ObservableAccountApi

    public constructor(configuration: Configuration, requestFactory?: AccountApiRequestFactory, responseProcessor?: AccountApiResponseProcessor) {
        this.api = new ObservableAccountApi(configuration, requestFactory, responseProcessor);
    }

    /**
     * Create a timed API Token, valid for {duration} seconds.
     * Create API Token
     * @param param the request object
     */
    public createTokenWithHttpInfo(param: AccountApiCreateTokenRequest, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.createTokenWithHttpInfo(param.duration,  options).toPromise();
    }

    /**
     * Create a timed API Token, valid for {duration} seconds.
     * Create API Token
     * @param param the request object
     */
    public createToken(param: AccountApiCreateTokenRequest, options?: ConfigurationOptions): Promise<string> {
        return this.api.createToken(param.duration,  options).toPromise();
    }

    /**
     * Create a timed API Token, valid for {duration} seconds.
     * Create API Token
     * @param param the request object
     */
    public createToken1WithHttpInfo(param: AccountApiCreateToken1Request = {}, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.createToken1WithHttpInfo( options).toPromise();
    }

    /**
     * Create a timed API Token, valid for {duration} seconds.
     * Create API Token
     * @param param the request object
     */
    public createToken1(param: AccountApiCreateToken1Request = {}, options?: ConfigurationOptions): Promise<string> {
        return this.api.createToken1( options).toPromise();
    }

    /**
     * Delete an API Token.
     * Delete API Token
     * @param param the request object
     */
    public deleteTokenWithHttpInfo(param: AccountApiDeleteTokenRequest, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.deleteTokenWithHttpInfo(param.token,  options).toPromise();
    }

    /**
     * Delete an API Token.
     * Delete API Token
     * @param param the request object
     */
    public deleteToken(param: AccountApiDeleteTokenRequest, options?: ConfigurationOptions): Promise<string> {
        return this.api.deleteToken(param.token,  options).toPromise();
    }

    /**
     * Delete the API token by id.
     * Delete API Token by Id
     * @param param the request object
     */
    public deleteTokenByIdWithHttpInfo(param: AccountApiDeleteTokenByIdRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.deleteTokenByIdWithHttpInfo(param.id,  options).toPromise();
    }

    /**
     * Delete the API token by id.
     * Delete API Token by Id
     * @param param the request object
     */
    public deleteTokenById(param: AccountApiDeleteTokenByIdRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.deleteTokenById(param.id,  options).toPromise();
    }

    /**
     * Disable an API Token, the token is not deleted.
     * Disable API Token
     * @param param the request object
     */
    public disableTokenWithHttpInfo(param: AccountApiDisableTokenRequest, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.disableTokenWithHttpInfo(param.token,  options).toPromise();
    }

    /**
     * Disable an API Token, the token is not deleted.
     * Disable API Token
     * @param param the request object
     */
    public disableToken(param: AccountApiDisableTokenRequest, options?: ConfigurationOptions): Promise<string> {
        return this.api.disableToken(param.token,  options).toPromise();
    }

    /**
     * Disable the API token by id.
     * Disable API Token by Id
     * @param param the request object
     */
    public disableTokenByIdWithHttpInfo(param: AccountApiDisableTokenByIdRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.disableTokenByIdWithHttpInfo(param.id,  options).toPromise();
    }

    /**
     * Disable the API token by id.
     * Disable API Token by Id
     * @param param the request object
     */
    public disableTokenById(param: AccountApiDisableTokenByIdRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.disableTokenById(param.id,  options).toPromise();
    }

    /**
     * Get the API token by id.
     * Get API Token by Id
     * @param param the request object
     */
    public getTokenByIdWithHttpInfo(param: AccountApiGetTokenByIdRequest, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.getTokenByIdWithHttpInfo(param.id,  options).toPromise();
    }

    /**
     * Get the API token by id.
     * Get API Token by Id
     * @param param the request object
     */
    public getTokenById(param: AccountApiGetTokenByIdRequest, options?: ConfigurationOptions): Promise<string> {
        return this.api.getTokenById(param.id,  options).toPromise();
    }

    /**
     * Return user basic information, including: username, nickname, avatar link.
     * Get User Basic Information
     * @param param the request object
     */
    public getUserBasicWithHttpInfo(param: AccountApiGetUserBasicRequest, options?: ConfigurationOptions): Promise<HttpInfo<UserBasicInfoDTO>> {
        return this.api.getUserBasicWithHttpInfo(param.username,  options).toPromise();
    }

    /**
     * Return user basic information, including: username, nickname, avatar link.
     * Get User Basic Information
     * @param param the request object
     */
    public getUserBasic(param: AccountApiGetUserBasicRequest, options?: ConfigurationOptions): Promise<UserBasicInfoDTO> {
        return this.api.getUserBasic(param.username,  options).toPromise();
    }

    /**
     * Return user basic information, including: username, nickname, avatar link.
     * Get User Basic Information
     * @param param the request object
     */
    public getUserBasic1WithHttpInfo(param: AccountApiGetUserBasic1Request = {}, options?: ConfigurationOptions): Promise<HttpInfo<UserBasicInfoDTO>> {
        return this.api.getUserBasic1WithHttpInfo( options).toPromise();
    }

    /**
     * Return user basic information, including: username, nickname, avatar link.
     * Get User Basic Information
     * @param param the request object
     */
    public getUserBasic1(param: AccountApiGetUserBasic1Request = {}, options?: ConfigurationOptions): Promise<UserBasicInfoDTO> {
        return this.api.getUserBasic1( options).toPromise();
    }

    /**
     * Return the detailed user information of the current account, the fields refer to the [standard claims](https://openid.net/specs/openid-connect-core-1_0.html#Claims) of OpenID Connect (OIDC).
     * Get User Details
     * @param param the request object
     */
    public getUserDetailsWithHttpInfo(param: AccountApiGetUserDetailsRequest = {}, options?: ConfigurationOptions): Promise<HttpInfo<UserDetailsDTO>> {
        return this.api.getUserDetailsWithHttpInfo( options).toPromise();
    }

    /**
     * Return the detailed user information of the current account, the fields refer to the [standard claims](https://openid.net/specs/openid-connect-core-1_0.html#Claims) of OpenID Connect (OIDC).
     * Get User Details
     * @param param the request object
     */
    public getUserDetails(param: AccountApiGetUserDetailsRequest = {}, options?: ConfigurationOptions): Promise<UserDetailsDTO> {
        return this.api.getUserDetails( options).toPromise();
    }

    /**
     * List currently valid tokens.
     * List API Tokens
     * @param param the request object
     */
    public listTokensWithHttpInfo(param: AccountApiListTokensRequest = {}, options?: ConfigurationOptions): Promise<HttpInfo<Array<ApiTokenInfoDTO>>> {
        return this.api.listTokensWithHttpInfo( options).toPromise();
    }

    /**
     * List currently valid tokens.
     * List API Tokens
     * @param param the request object
     */
    public listTokens(param: AccountApiListTokensRequest = {}, options?: ConfigurationOptions): Promise<Array<ApiTokenInfoDTO>> {
        return this.api.listTokens( options).toPromise();
    }

    /**
     * Update the detailed user information of the current account.
     * Update User Details
     * @param param the request object
     */
    public updateUserInfoWithHttpInfo(param: AccountApiUpdateUserInfoRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.updateUserInfoWithHttpInfo(param.userDetailsDTO,  options).toPromise();
    }

    /**
     * Update the detailed user information of the current account.
     * Update User Details
     * @param param the request object
     */
    public updateUserInfo(param: AccountApiUpdateUserInfoRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.updateUserInfo(param.userDetailsDTO,  options).toPromise();
    }

    /**
     * Upload a picture of the user.
     * Upload User Picture
     * @param param the request object
     */
    public uploadUserPictureWithHttpInfo(param: AccountApiUploadUserPictureRequest, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.uploadUserPictureWithHttpInfo(param.file,  options).toPromise();
    }

    /**
     * Upload a picture of the user.
     * Upload User Picture
     * @param param the request object
     */
    public uploadUserPicture(param: AccountApiUploadUserPictureRequest, options?: ConfigurationOptions): Promise<string> {
        return this.api.uploadUserPicture(param.file,  options).toPromise();
    }

}

import { ObservableAccountManagerForAdminApi } from "./ObservableAPI.js";
import { AccountManagerForAdminApiRequestFactory, AccountManagerForAdminApiResponseProcessor} from "../apis/AccountManagerForAdminApi.js";

export interface AccountManagerForAdminApiCreateTokenForUserRequest {
    /**
     * Username
     * Defaults to: undefined
     * @type string
     * @memberof AccountManagerForAdminApicreateTokenForUser
     */
    username: string
    /**
     * Validity period (seconds)
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof AccountManagerForAdminApicreateTokenForUser
     */
    duration: number
}

export interface AccountManagerForAdminApiCreateUserRequest {
    /**
     * User information
     * @type UserFullDetailsDTO
     * @memberof AccountManagerForAdminApicreateUser
     */
    userFullDetailsDTO: UserFullDetailsDTO
}

export interface AccountManagerForAdminApiDeleteTokenForUserRequest {
    /**
     * API Token
     * Defaults to: undefined
     * @type string
     * @memberof AccountManagerForAdminApideleteTokenForUser
     */
    token: string
}

export interface AccountManagerForAdminApiDeleteUserRequest {
    /**
     * Username
     * Defaults to: undefined
     * @type string
     * @memberof AccountManagerForAdminApideleteUser
     */
    username: string
}

export interface AccountManagerForAdminApiDisableTokenForUserRequest {
    /**
     * API Token
     * Defaults to: undefined
     * @type string
     * @memberof AccountManagerForAdminApidisableTokenForUser
     */
    token: string
}

export interface AccountManagerForAdminApiGetDetailsOfUserRequest {
    /**
     * Username
     * Defaults to: undefined
     * @type string
     * @memberof AccountManagerForAdminApigetDetailsOfUser
     */
    username: string
}

export interface AccountManagerForAdminApiGetUserByTokenRequest {
    /**
     * API Token
     * Defaults to: undefined
     * @type string
     * @memberof AccountManagerForAdminApigetUserByToken
     */
    token: string
}

export interface AccountManagerForAdminApiListAuthoritiesOfUserRequest {
    /**
     * Username
     * Defaults to: undefined
     * @type string
     * @memberof AccountManagerForAdminApilistAuthoritiesOfUser
     */
    username: string
}

export interface AccountManagerForAdminApiListTokensOfUserRequest {
    /**
     * Username
     * Defaults to: undefined
     * @type string
     * @memberof AccountManagerForAdminApilistTokensOfUser
     */
    username: string
}

export interface AccountManagerForAdminApiListUsersRequest {
    /**
     * Maximum quantity
     * Defaults to: undefined
     * @type number
     * @memberof AccountManagerForAdminApilistUsers
     */
    pageSize: number
    /**
     * Current page number
     * Defaults to: undefined
     * @type number
     * @memberof AccountManagerForAdminApilistUsers
     */
    pageNum: number
}

export interface AccountManagerForAdminApiListUsers1Request {
    /**
     * Maximum quantity
     * Defaults to: undefined
     * @type number
     * @memberof AccountManagerForAdminApilistUsers1
     */
    pageSize: number
}

export interface AccountManagerForAdminApiListUsers2Request {
}

export interface AccountManagerForAdminApiUpdateAuthoritiesOfUserRequest {
    /**
     * Username
     * Defaults to: undefined
     * @type string
     * @memberof AccountManagerForAdminApiupdateAuthoritiesOfUser
     */
    username: string
    /**
     * Permission list
     * @type Set&lt;string&gt;
     * @memberof AccountManagerForAdminApiupdateAuthoritiesOfUser
     */
    requestBody: Set<string>
}

export interface AccountManagerForAdminApiUpdateUserRequest {
    /**
     * User information
     * @type UserFullDetailsDTO
     * @memberof AccountManagerForAdminApiupdateUser
     */
    userFullDetailsDTO: UserFullDetailsDTO
}

export class ObjectAccountManagerForAdminApi {
    private api: ObservableAccountManagerForAdminApi

    public constructor(configuration: Configuration, requestFactory?: AccountManagerForAdminApiRequestFactory, responseProcessor?: AccountManagerForAdminApiResponseProcessor) {
        this.api = new ObservableAccountManagerForAdminApi(configuration, requestFactory, responseProcessor);
    }

    /**
     * Create an API Token for a specified user, valid for duration seconds.
     * Create API Token for User.
     * @param param the request object
     */
    public createTokenForUserWithHttpInfo(param: AccountManagerForAdminApiCreateTokenForUserRequest, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.createTokenForUserWithHttpInfo(param.username, param.duration,  options).toPromise();
    }

    /**
     * Create an API Token for a specified user, valid for duration seconds.
     * Create API Token for User.
     * @param param the request object
     */
    public createTokenForUser(param: AccountManagerForAdminApiCreateTokenForUserRequest, options?: ConfigurationOptions): Promise<string> {
        return this.api.createTokenForUser(param.username, param.duration,  options).toPromise();
    }

    /**
     * Create user.
     * Create User
     * @param param the request object
     */
    public createUserWithHttpInfo(param: AccountManagerForAdminApiCreateUserRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.createUserWithHttpInfo(param.userFullDetailsDTO,  options).toPromise();
    }

    /**
     * Create user.
     * Create User
     * @param param the request object
     */
    public createUser(param: AccountManagerForAdminApiCreateUserRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.createUser(param.userFullDetailsDTO,  options).toPromise();
    }

    /**
     * Delete the specified API Token.
     * Delete API Token
     * @param param the request object
     */
    public deleteTokenForUserWithHttpInfo(param: AccountManagerForAdminApiDeleteTokenForUserRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.deleteTokenForUserWithHttpInfo(param.token,  options).toPromise();
    }

    /**
     * Delete the specified API Token.
     * Delete API Token
     * @param param the request object
     */
    public deleteTokenForUser(param: AccountManagerForAdminApiDeleteTokenForUserRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.deleteTokenForUser(param.token,  options).toPromise();
    }

    /**
     * Delete user by username.
     * Delete User
     * @param param the request object
     */
    public deleteUserWithHttpInfo(param: AccountManagerForAdminApiDeleteUserRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.deleteUserWithHttpInfo(param.username,  options).toPromise();
    }

    /**
     * Delete user by username.
     * Delete User
     * @param param the request object
     */
    public deleteUser(param: AccountManagerForAdminApiDeleteUserRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.deleteUser(param.username,  options).toPromise();
    }

    /**
     * Disable the specified API Token.
     * Disable API Token
     * @param param the request object
     */
    public disableTokenForUserWithHttpInfo(param: AccountManagerForAdminApiDisableTokenForUserRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.disableTokenForUserWithHttpInfo(param.token,  options).toPromise();
    }

    /**
     * Disable the specified API Token.
     * Disable API Token
     * @param param the request object
     */
    public disableTokenForUser(param: AccountManagerForAdminApiDisableTokenForUserRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.disableTokenForUser(param.token,  options).toPromise();
    }

    /**
     * Return detailed user information.
     * Get User Details
     * @param param the request object
     */
    public getDetailsOfUserWithHttpInfo(param: AccountManagerForAdminApiGetDetailsOfUserRequest, options?: ConfigurationOptions): Promise<HttpInfo<UserDetailsDTO>> {
        return this.api.getDetailsOfUserWithHttpInfo(param.username,  options).toPromise();
    }

    /**
     * Return detailed user information.
     * Get User Details
     * @param param the request object
     */
    public getDetailsOfUser(param: AccountManagerForAdminApiGetDetailsOfUserRequest, options?: ConfigurationOptions): Promise<UserDetailsDTO> {
        return this.api.getDetailsOfUser(param.username,  options).toPromise();
    }

    /**
     * Get the detailed user information corresponding to the API Token.
     * Get User by API Token
     * @param param the request object
     */
    public getUserByTokenWithHttpInfo(param: AccountManagerForAdminApiGetUserByTokenRequest, options?: ConfigurationOptions): Promise<HttpInfo<UserDetailsDTO>> {
        return this.api.getUserByTokenWithHttpInfo(param.token,  options).toPromise();
    }

    /**
     * Get the detailed user information corresponding to the API Token.
     * Get User by API Token
     * @param param the request object
     */
    public getUserByToken(param: AccountManagerForAdminApiGetUserByTokenRequest, options?: ConfigurationOptions): Promise<UserDetailsDTO> {
        return this.api.getUserByToken(param.token,  options).toPromise();
    }

    /**
     * List the user\'s permissions.
     * List User Permissions
     * @param param the request object
     */
    public listAuthoritiesOfUserWithHttpInfo(param: AccountManagerForAdminApiListAuthoritiesOfUserRequest, options?: ConfigurationOptions): Promise<HttpInfo<Set<string>>> {
        return this.api.listAuthoritiesOfUserWithHttpInfo(param.username,  options).toPromise();
    }

    /**
     * List the user\'s permissions.
     * List User Permissions
     * @param param the request object
     */
    public listAuthoritiesOfUser(param: AccountManagerForAdminApiListAuthoritiesOfUserRequest, options?: ConfigurationOptions): Promise<Set<string>> {
        return this.api.listAuthoritiesOfUser(param.username,  options).toPromise();
    }

    /**
     * Get the list of API Tokens of the user.
     * Get API Token of User
     * @param param the request object
     */
    public listTokensOfUserWithHttpInfo(param: AccountManagerForAdminApiListTokensOfUserRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<ApiTokenInfoDTO>>> {
        return this.api.listTokensOfUserWithHttpInfo(param.username,  options).toPromise();
    }

    /**
     * Get the list of API Tokens of the user.
     * Get API Token of User
     * @param param the request object
     */
    public listTokensOfUser(param: AccountManagerForAdminApiListTokensOfUserRequest, options?: ConfigurationOptions): Promise<Array<ApiTokenInfoDTO>> {
        return this.api.listTokensOfUser(param.username,  options).toPromise();
    }

    /**
     * Return user information by page, return the pageNum page, up to pageSize user information.
     * List User Information
     * @param param the request object
     */
    public listUsersWithHttpInfo(param: AccountManagerForAdminApiListUsersRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<UserBasicInfoDTO>>> {
        return this.api.listUsersWithHttpInfo(param.pageSize, param.pageNum,  options).toPromise();
    }

    /**
     * Return user information by page, return the pageNum page, up to pageSize user information.
     * List User Information
     * @param param the request object
     */
    public listUsers(param: AccountManagerForAdminApiListUsersRequest, options?: ConfigurationOptions): Promise<Array<UserBasicInfoDTO>> {
        return this.api.listUsers(param.pageSize, param.pageNum,  options).toPromise();
    }

    /**
     * Return user information by page, return the pageNum page, up to pageSize user information.
     * List User Information
     * @param param the request object
     */
    public listUsers1WithHttpInfo(param: AccountManagerForAdminApiListUsers1Request, options?: ConfigurationOptions): Promise<HttpInfo<Array<UserBasicInfoDTO>>> {
        return this.api.listUsers1WithHttpInfo(param.pageSize,  options).toPromise();
    }

    /**
     * Return user information by page, return the pageNum page, up to pageSize user information.
     * List User Information
     * @param param the request object
     */
    public listUsers1(param: AccountManagerForAdminApiListUsers1Request, options?: ConfigurationOptions): Promise<Array<UserBasicInfoDTO>> {
        return this.api.listUsers1(param.pageSize,  options).toPromise();
    }

    /**
     * Return user information by page, return the pageNum page, up to pageSize user information.
     * List User Information
     * @param param the request object
     */
    public listUsers2WithHttpInfo(param: AccountManagerForAdminApiListUsers2Request = {}, options?: ConfigurationOptions): Promise<HttpInfo<Array<UserBasicInfoDTO>>> {
        return this.api.listUsers2WithHttpInfo( options).toPromise();
    }

    /**
     * Return user information by page, return the pageNum page, up to pageSize user information.
     * List User Information
     * @param param the request object
     */
    public listUsers2(param: AccountManagerForAdminApiListUsers2Request = {}, options?: ConfigurationOptions): Promise<Array<UserBasicInfoDTO>> {
        return this.api.listUsers2( options).toPromise();
    }

    /**
     * Update the user\'s permission list.
     * Update User Permissions
     * @param param the request object
     */
    public updateAuthoritiesOfUserWithHttpInfo(param: AccountManagerForAdminApiUpdateAuthoritiesOfUserRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.updateAuthoritiesOfUserWithHttpInfo(param.username, param.requestBody,  options).toPromise();
    }

    /**
     * Update the user\'s permission list.
     * Update User Permissions
     * @param param the request object
     */
    public updateAuthoritiesOfUser(param: AccountManagerForAdminApiUpdateAuthoritiesOfUserRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.updateAuthoritiesOfUser(param.username, param.requestBody,  options).toPromise();
    }

    /**
     * Update user information.
     * Update User
     * @param param the request object
     */
    public updateUserWithHttpInfo(param: AccountManagerForAdminApiUpdateUserRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.updateUserWithHttpInfo(param.userFullDetailsDTO,  options).toPromise();
    }

    /**
     * Update user information.
     * Update User
     * @param param the request object
     */
    public updateUser(param: AccountManagerForAdminApiUpdateUserRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.updateUser(param.userFullDetailsDTO,  options).toPromise();
    }

}

import { ObservableAgentApi } from "./ObservableAPI.js";
import { AgentApiRequestFactory, AgentApiResponseProcessor} from "../apis/AgentApi.js";

export interface AgentApiBatchSearchAgentDetailsRequest {
    /**
     * Query conditions
     * @type Array&lt;AgentQueryDTO&gt;
     * @memberof AgentApibatchSearchAgentDetails
     */
    agentQueryDTO: Array<AgentQueryDTO>
}

export interface AgentApiBatchSearchAgentSummaryRequest {
    /**
     * Query conditions
     * @type Array&lt;AgentQueryDTO&gt;
     * @memberof AgentApibatchSearchAgentSummary
     */
    agentQueryDTO: Array<AgentQueryDTO>
}

export interface AgentApiCloneAgentRequest {
    /**
     * The referenced agentId
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof AgentApicloneAgent
     */
    agentId: number
}

export interface AgentApiCloneAgentsRequest {
    /**
     * List of agent information to be created
     * @type Array&lt;number&gt;
     * @memberof AgentApicloneAgents
     */
    requestBody: Array<number>
}

export interface AgentApiCountAgentsRequest {
    /**
     * Query conditions
     * @type AgentQueryDTO
     * @memberof AgentApicountAgents
     */
    agentQueryDTO: AgentQueryDTO
}

export interface AgentApiCreateAgentRequest {
    /**
     * Information of the agent to be created
     * @type AgentCreateDTO
     * @memberof AgentApicreateAgent
     */
    agentCreateDTO: AgentCreateDTO
}

export interface AgentApiCreateAgentsRequest {
    /**
     * List of agent information to be created
     * @type Array&lt;AgentCreateDTO&gt;
     * @memberof AgentApicreateAgents
     */
    agentCreateDTO: Array<AgentCreateDTO>
}

export interface AgentApiDeleteAgentRequest {
    /**
     * AgentId to be deleted
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof AgentApideleteAgent
     */
    agentId: number
}

export interface AgentApiDeleteAgentsRequest {
    /**
     * List of agentId to be deleted
     * @type Array&lt;number&gt;
     * @memberof AgentApideleteAgents
     */
    requestBody: Array<number>
}

export interface AgentApiGetAgentDetailsRequest {
    /**
     * AgentId to be obtained
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof AgentApigetAgentDetails
     */
    agentId: number
}

export interface AgentApiGetAgentSummaryRequest {
    /**
     * agentId to be obtained
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof AgentApigetAgentSummary
     */
    agentId: number
}

export interface AgentApiListAgentVersionsByNameRequest {
    /**
     * Agent name
     * Defaults to: undefined
     * @type string
     * @memberof AgentApilistAgentVersionsByName
     */
    name: string
}

export interface AgentApiPublishAgentRequest {
    /**
     * The agentId to be published
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof AgentApipublishAgent
     */
    agentId: number
    /**
     * Visibility: public | private | ...
     * Defaults to: undefined
     * @type string
     * @memberof AgentApipublishAgent
     */
    visibility: string
}

export interface AgentApiSearchAgentDetailsRequest {
    /**
     * Query conditions
     * @type AgentQueryDTO
     * @memberof AgentApisearchAgentDetails
     */
    agentQueryDTO: AgentQueryDTO
}

export interface AgentApiSearchAgentSummaryRequest {
    /**
     * Query conditions
     * @type AgentQueryDTO
     * @memberof AgentApisearchAgentSummary
     */
    agentQueryDTO: AgentQueryDTO
}

export interface AgentApiUpdateAgentRequest {
    /**
     * AgentId to be updated
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof AgentApiupdateAgent
     */
    agentId: number
    /**
     * Agent information to be updated
     * @type AgentUpdateDTO
     * @memberof AgentApiupdateAgent
     */
    agentUpdateDTO: AgentUpdateDTO
}

export class ObjectAgentApi {
    private api: ObservableAgentApi

    public constructor(configuration: Configuration, requestFactory?: AgentApiRequestFactory, responseProcessor?: AgentApiResponseProcessor) {
        this.api = new ObservableAgentApi(configuration, requestFactory, responseProcessor);
    }

    /**
     * Batch call shortcut for /api/v3/agent/details/search.
     * Batch Search Agent Details
     * @param param the request object
     */
    public batchSearchAgentDetailsWithHttpInfo(param: AgentApiBatchSearchAgentDetailsRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<Array<AgentDetailsDTO>>>> {
        return this.api.batchSearchAgentDetailsWithHttpInfo(param.agentQueryDTO,  options).toPromise();
    }

    /**
     * Batch call shortcut for /api/v3/agent/details/search.
     * Batch Search Agent Details
     * @param param the request object
     */
    public batchSearchAgentDetails(param: AgentApiBatchSearchAgentDetailsRequest, options?: ConfigurationOptions): Promise<Array<Array<AgentDetailsDTO>>> {
        return this.api.batchSearchAgentDetails(param.agentQueryDTO,  options).toPromise();
    }

    /**
     * Batch call shortcut for /api/v3/agent/search.
     * Batch Search Agent Summaries
     * @param param the request object
     */
    public batchSearchAgentSummaryWithHttpInfo(param: AgentApiBatchSearchAgentSummaryRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<Array<AgentSummaryDTO>>>> {
        return this.api.batchSearchAgentSummaryWithHttpInfo(param.agentQueryDTO,  options).toPromise();
    }

    /**
     * Batch call shortcut for /api/v3/agent/search.
     * Batch Search Agent Summaries
     * @param param the request object
     */
    public batchSearchAgentSummary(param: AgentApiBatchSearchAgentSummaryRequest, options?: ConfigurationOptions): Promise<Array<Array<AgentSummaryDTO>>> {
        return this.api.batchSearchAgentSummary(param.agentQueryDTO,  options).toPromise();
    }

    /**
     * Enter the agentId, generate a new record, the content is basically the same as the original agent, but the following fields are different: - Version number is 1 - Visibility is private - The parent agent is the source agentId - The creation time is the current moment.  - All statistical indicators are zeroed.  Return the new agentId.
     * Clone Agent
     * @param param the request object
     */
    public cloneAgentWithHttpInfo(param: AgentApiCloneAgentRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.cloneAgentWithHttpInfo(param.agentId,  options).toPromise();
    }

    /**
     * Enter the agentId, generate a new record, the content is basically the same as the original agent, but the following fields are different: - Version number is 1 - Visibility is private - The parent agent is the source agentId - The creation time is the current moment.  - All statistical indicators are zeroed.  Return the new agentId.
     * Clone Agent
     * @param param the request object
     */
    public cloneAgent(param: AgentApiCloneAgentRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.cloneAgent(param.agentId,  options).toPromise();
    }

    /**
     * Batch clone multiple agents. Ensure transactionality, return the agentId list after success.
     * Batch Clone Agents
     * @param param the request object
     */
    public cloneAgentsWithHttpInfo(param: AgentApiCloneAgentsRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<number>>> {
        return this.api.cloneAgentsWithHttpInfo(param.requestBody,  options).toPromise();
    }

    /**
     * Batch clone multiple agents. Ensure transactionality, return the agentId list after success.
     * Batch Clone Agents
     * @param param the request object
     */
    public cloneAgents(param: AgentApiCloneAgentsRequest, options?: ConfigurationOptions): Promise<Array<number>> {
        return this.api.cloneAgents(param.requestBody,  options).toPromise();
    }

    /**
     * Calculate the number of agents according to the specified query conditions.
     * Calculate Number of Agents
     * @param param the request object
     */
    public countAgentsWithHttpInfo(param: AgentApiCountAgentsRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.countAgentsWithHttpInfo(param.agentQueryDTO,  options).toPromise();
    }

    /**
     * Calculate the number of agents according to the specified query conditions.
     * Calculate Number of Agents
     * @param param the request object
     */
    public countAgents(param: AgentApiCountAgentsRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.countAgents(param.agentQueryDTO,  options).toPromise();
    }

    /**
     * Create a agent, ignore required fields: - Agent name - Agent configuration  Limitations: - Description: 300 characters - Configuration: 2000 characters - Example: 2000 characters - Tags: 5 - Parameters: 10
     * Create Agent
     * @param param the request object
     */
    public createAgentWithHttpInfo(param: AgentApiCreateAgentRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.createAgentWithHttpInfo(param.agentCreateDTO,  options).toPromise();
    }

    /**
     * Create a agent, ignore required fields: - Agent name - Agent configuration  Limitations: - Description: 300 characters - Configuration: 2000 characters - Example: 2000 characters - Tags: 5 - Parameters: 10
     * Create Agent
     * @param param the request object
     */
    public createAgent(param: AgentApiCreateAgentRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.createAgent(param.agentCreateDTO,  options).toPromise();
    }

    /**
     * Batch create multiple agents. Ensure transactionality, return the agentId list after success.
     * Batch Create Agents
     * @param param the request object
     */
    public createAgentsWithHttpInfo(param: AgentApiCreateAgentsRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<number>>> {
        return this.api.createAgentsWithHttpInfo(param.agentCreateDTO,  options).toPromise();
    }

    /**
     * Batch create multiple agents. Ensure transactionality, return the agentId list after success.
     * Batch Create Agents
     * @param param the request object
     */
    public createAgents(param: AgentApiCreateAgentsRequest, options?: ConfigurationOptions): Promise<Array<number>> {
        return this.api.createAgents(param.agentCreateDTO,  options).toPromise();
    }

    /**
     * Delete agent. Return success or failure.
     * Delete Agent
     * @param param the request object
     */
    public deleteAgentWithHttpInfo(param: AgentApiDeleteAgentRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.deleteAgentWithHttpInfo(param.agentId,  options).toPromise();
    }

    /**
     * Delete agent. Return success or failure.
     * Delete Agent
     * @param param the request object
     */
    public deleteAgent(param: AgentApiDeleteAgentRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.deleteAgent(param.agentId,  options).toPromise();
    }

    /**
     * Delete multiple agents. Ensure transactionality, return the list of successfully deleted agentId.
     * Batch Delete Agents
     * @param param the request object
     */
    public deleteAgentsWithHttpInfo(param: AgentApiDeleteAgentsRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<number>>> {
        return this.api.deleteAgentsWithHttpInfo(param.requestBody,  options).toPromise();
    }

    /**
     * Delete multiple agents. Ensure transactionality, return the list of successfully deleted agentId.
     * Batch Delete Agents
     * @param param the request object
     */
    public deleteAgents(param: AgentApiDeleteAgentsRequest, options?: ConfigurationOptions): Promise<Array<number>> {
        return this.api.deleteAgents(param.requestBody,  options).toPromise();
    }

    /**
     * Get agent detailed information.
     * Get Agent Details
     * @param param the request object
     */
    public getAgentDetailsWithHttpInfo(param: AgentApiGetAgentDetailsRequest, options?: ConfigurationOptions): Promise<HttpInfo<AgentDetailsDTO>> {
        return this.api.getAgentDetailsWithHttpInfo(param.agentId,  options).toPromise();
    }

    /**
     * Get agent detailed information.
     * Get Agent Details
     * @param param the request object
     */
    public getAgentDetails(param: AgentApiGetAgentDetailsRequest, options?: ConfigurationOptions): Promise<AgentDetailsDTO> {
        return this.api.getAgentDetails(param.agentId,  options).toPromise();
    }

    /**
     * Get agent summary information.
     * Get Agent Summary
     * @param param the request object
     */
    public getAgentSummaryWithHttpInfo(param: AgentApiGetAgentSummaryRequest, options?: ConfigurationOptions): Promise<HttpInfo<AgentSummaryDTO>> {
        return this.api.getAgentSummaryWithHttpInfo(param.agentId,  options).toPromise();
    }

    /**
     * Get agent summary information.
     * Get Agent Summary
     * @param param the request object
     */
    public getAgentSummary(param: AgentApiGetAgentSummaryRequest, options?: ConfigurationOptions): Promise<AgentSummaryDTO> {
        return this.api.getAgentSummary(param.agentId,  options).toPromise();
    }

    /**
     * List the versions and corresponding agentIds by agent name.
     * List Versions by Agent Name
     * @param param the request object
     */
    public listAgentVersionsByNameWithHttpInfo(param: AgentApiListAgentVersionsByNameRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<AgentItemForNameDTO>>> {
        return this.api.listAgentVersionsByNameWithHttpInfo(param.name,  options).toPromise();
    }

    /**
     * List the versions and corresponding agentIds by agent name.
     * List Versions by Agent Name
     * @param param the request object
     */
    public listAgentVersionsByName(param: AgentApiListAgentVersionsByNameRequest, options?: ConfigurationOptions): Promise<Array<AgentItemForNameDTO>> {
        return this.api.listAgentVersionsByName(param.name,  options).toPromise();
    }

    /**
     * Publish agent, draft content becomes formal content, version number increases by 1. After successful publication, a new agentId will be generated and returned. You need to specify the visibility for publication.
     * Publish Agent
     * @param param the request object
     */
    public publishAgentWithHttpInfo(param: AgentApiPublishAgentRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.publishAgentWithHttpInfo(param.agentId, param.visibility,  options).toPromise();
    }

    /**
     * Publish agent, draft content becomes formal content, version number increases by 1. After successful publication, a new agentId will be generated and returned. You need to specify the visibility for publication.
     * Publish Agent
     * @param param the request object
     */
    public publishAgent(param: AgentApiPublishAgentRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.publishAgent(param.agentId, param.visibility,  options).toPromise();
    }

    /**
     * Same as /api/v3/agent/search, but returns detailed information of the agent.
     * Search Agent Details
     * @param param the request object
     */
    public searchAgentDetailsWithHttpInfo(param: AgentApiSearchAgentDetailsRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<AgentDetailsDTO>>> {
        return this.api.searchAgentDetailsWithHttpInfo(param.agentQueryDTO,  options).toPromise();
    }

    /**
     * Same as /api/v3/agent/search, but returns detailed information of the agent.
     * Search Agent Details
     * @param param the request object
     */
    public searchAgentDetails(param: AgentApiSearchAgentDetailsRequest, options?: ConfigurationOptions): Promise<Array<AgentDetailsDTO>> {
        return this.api.searchAgentDetails(param.agentQueryDTO,  options).toPromise();
    }

    /**
     * Search agents: - Specifiable query fields, and relationship:   - Scope: private, public_org or public. Private can only search this account.   - Username: exact match, only valid when searching public, public_org. If not specified, search all users.   - Format: exact match, currently supported: langflow   - Tags: exact match (support and, or logic).   - Model type: exact match (support and, or logic).   - Name: left match.   - General: name, description, example, fuzzy match, one hit is enough; public scope + all user\'s general search does not guarantee timeliness. - A certain sorting rule can be specified, such as view count, reference count, rating, time, descending or ascending. - The search result is the agent summary content. - Support pagination.
     * Search Agent Summary
     * @param param the request object
     */
    public searchAgentSummaryWithHttpInfo(param: AgentApiSearchAgentSummaryRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<AgentSummaryDTO>>> {
        return this.api.searchAgentSummaryWithHttpInfo(param.agentQueryDTO,  options).toPromise();
    }

    /**
     * Search agents: - Specifiable query fields, and relationship:   - Scope: private, public_org or public. Private can only search this account.   - Username: exact match, only valid when searching public, public_org. If not specified, search all users.   - Format: exact match, currently supported: langflow   - Tags: exact match (support and, or logic).   - Model type: exact match (support and, or logic).   - Name: left match.   - General: name, description, example, fuzzy match, one hit is enough; public scope + all user\'s general search does not guarantee timeliness. - A certain sorting rule can be specified, such as view count, reference count, rating, time, descending or ascending. - The search result is the agent summary content. - Support pagination.
     * Search Agent Summary
     * @param param the request object
     */
    public searchAgentSummary(param: AgentApiSearchAgentSummaryRequest, options?: ConfigurationOptions): Promise<Array<AgentSummaryDTO>> {
        return this.api.searchAgentSummary(param.agentQueryDTO,  options).toPromise();
    }

    /**
     * Update agent, refer to /api/v3/agent/create, required field: agentId. Return success or failure.
     * Update Agent
     * @param param the request object
     */
    public updateAgentWithHttpInfo(param: AgentApiUpdateAgentRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.updateAgentWithHttpInfo(param.agentId, param.agentUpdateDTO,  options).toPromise();
    }

    /**
     * Update agent, refer to /api/v3/agent/create, required field: agentId. Return success or failure.
     * Update Agent
     * @param param the request object
     */
    public updateAgent(param: AgentApiUpdateAgentRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.updateAgent(param.agentId, param.agentUpdateDTO,  options).toPromise();
    }

}

import { ObservableAppConfigForAdminApi } from "./ObservableAPI.js";
import { AppConfigForAdminApiRequestFactory, AppConfigForAdminApiResponseProcessor} from "../apis/AppConfigForAdminApi.js";

export interface AppConfigForAdminApiGetDefaultConfigRequest {
}

export class ObjectAppConfigForAdminApi {
    private api: ObservableAppConfigForAdminApi

    public constructor(configuration: Configuration, requestFactory?: AppConfigForAdminApiRequestFactory, responseProcessor?: AppConfigForAdminApiResponseProcessor) {
        this.api = new ObservableAppConfigForAdminApi(configuration, requestFactory, responseProcessor);
    }

    /**
     * Get default configuration information of the application.
     * Get Default Config
     * @param param the request object
     */
    public getDefaultConfigWithHttpInfo(param: AppConfigForAdminApiGetDefaultConfigRequest = {}, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.getDefaultConfigWithHttpInfo( options).toPromise();
    }

    /**
     * Get default configuration information of the application.
     * Get Default Config
     * @param param the request object
     */
    public getDefaultConfig(param: AppConfigForAdminApiGetDefaultConfigRequest = {}, options?: ConfigurationOptions): Promise<string> {
        return this.api.getDefaultConfig( options).toPromise();
    }

}

import { ObservableAppMetaForAdminApi } from "./ObservableAPI.js";
import { AppMetaForAdminApiRequestFactory, AppMetaForAdminApiResponseProcessor} from "../apis/AppMetaForAdminApi.js";

export interface AppMetaForAdminApiGetAppMetaRequest {
}

export class ObjectAppMetaForAdminApi {
    private api: ObservableAppMetaForAdminApi

    public constructor(configuration: Configuration, requestFactory?: AppMetaForAdminApiRequestFactory, responseProcessor?: AppMetaForAdminApiResponseProcessor) {
        this.api = new ObservableAppMetaForAdminApi(configuration, requestFactory, responseProcessor);
    }

    /**
     * Get application information to accurately locate the corresponding project version.
     * Get Application Information
     * @param param the request object
     */
    public getAppMetaWithHttpInfo(param: AppMetaForAdminApiGetAppMetaRequest = {}, options?: ConfigurationOptions): Promise<HttpInfo<AppMetaDTO>> {
        return this.api.getAppMetaWithHttpInfo( options).toPromise();
    }

    /**
     * Get application information to accurately locate the corresponding project version.
     * Get Application Information
     * @param param the request object
     */
    public getAppMeta(param: AppMetaForAdminApiGetAppMetaRequest = {}, options?: ConfigurationOptions): Promise<AppMetaDTO> {
        return this.api.getAppMeta( options).toPromise();
    }

}

import { ObservableCharacterApi } from "./ObservableAPI.js";
import { CharacterApiRequestFactory, CharacterApiResponseProcessor} from "../apis/CharacterApi.js";

export interface CharacterApiAddCharacterBackendRequest {
    /**
     * The characterUid to be added a backend
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApiaddCharacterBackend
     */
    characterUid: string
    /**
     * The character backend to be added
     * @type CharacterBackendDTO
     * @memberof CharacterApiaddCharacterBackend
     */
    characterBackendDTO: CharacterBackendDTO
}

export interface CharacterApiBatchSearchCharacterDetailsRequest {
    /**
     * Query conditions
     * @type Array&lt;CharacterQueryDTO&gt;
     * @memberof CharacterApibatchSearchCharacterDetails
     */
    characterQueryDTO: Array<CharacterQueryDTO>
}

export interface CharacterApiBatchSearchCharacterSummaryRequest {
    /**
     * Query conditions
     * @type Array&lt;CharacterQueryDTO&gt;
     * @memberof CharacterApibatchSearchCharacterSummary
     */
    characterQueryDTO: Array<CharacterQueryDTO>
}

export interface CharacterApiCloneCharacterRequest {
    /**
     * The referenced characterId
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof CharacterApicloneCharacter
     */
    characterId: number
}

export interface CharacterApiCountCharactersRequest {
    /**
     * Query conditions
     * @type CharacterQueryDTO
     * @memberof CharacterApicountCharacters
     */
    characterQueryDTO: CharacterQueryDTO
}

export interface CharacterApiCountPublicCharactersRequest {
    /**
     * Query conditions
     * @type CharacterQueryDTO
     * @memberof CharacterApicountPublicCharacters
     */
    characterQueryDTO: CharacterQueryDTO
}

export interface CharacterApiCreateCharacterRequest {
    /**
     * Information of the character to be created
     * @type CharacterCreateDTO
     * @memberof CharacterApicreateCharacter
     */
    characterCreateDTO: CharacterCreateDTO
}

export interface CharacterApiDeleteCharacterRequest {
    /**
     * The characterId to be deleted
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof CharacterApideleteCharacter
     */
    characterId: number
}

export interface CharacterApiDeleteCharacterByNameRequest {
    /**
     * The character name to be deleted
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApideleteCharacterByName
     */
    name: string
}

export interface CharacterApiDeleteCharacterByUidRequest {
    /**
     * The character uid to be deleted
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApideleteCharacterByUid
     */
    characterUid: string
}

export interface CharacterApiDeleteCharacterDocumentRequest {
    /**
     * Document key
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApideleteCharacterDocument
     */
    key: string
}

export interface CharacterApiDeleteCharacterPictureRequest {
    /**
     * Image key
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApideleteCharacterPicture
     */
    key: string
}

export interface CharacterApiDeleteCharacterVideoRequest {
    /**
     * Video key
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApideleteCharacterVideo
     */
    key: string
}

export interface CharacterApiExistsCharacterNameRequest {
    /**
     * Name
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApiexistsCharacterName
     */
    name: string
}

export interface CharacterApiExportCharacterRequest {
    /**
     * Character identifier
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof CharacterApiexportCharacter
     */
    characterId: number
    /**
     * Include credentialless connector definitions (character owner only)
     * Defaults to: false
     * @type boolean
     * @memberof CharacterApiexportCharacter
     */
    includeConnectors?: boolean
    /**
     * Omit missing knowledge source documents and their RAG tasks; other validation still applies
     * Defaults to: false
     * @type boolean
     * @memberof CharacterApiexportCharacter
     */
    force?: boolean
}

export interface CharacterApiGetCharacterDetailsRequest {
    /**
     * CharacterId to be obtained
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof CharacterApigetCharacterDetails
     */
    characterId: number
}

export interface CharacterApiGetCharacterLatestIdByNameRequest {
    /**
     * Character name
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApigetCharacterLatestIdByName
     */
    name: string
}

export interface CharacterApiGetCharacterSummaryRequest {
    /**
     * CharacterId to be obtained
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof CharacterApigetCharacterSummary
     */
    characterId: number
}

export interface CharacterApiGetDefaultCharacterBackendRequest {
    /**
     * The characterUid to be queried
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApigetDefaultCharacterBackend
     */
    characterUid: string
}

export interface CharacterApiImportCharacterRequest {
    /**
     * Character avatar
     * Defaults to: undefined
     * @type HttpFile
     * @memberof CharacterApiimportCharacter
     */
    file: HttpFile
}

export interface CharacterApiListCharacterBackendIdsRequest {
    /**
     * The characterUid to be queried
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApilistCharacterBackendIds
     */
    characterUid: string
}

export interface CharacterApiListCharacterBackendsRequest {
    /**
     * The characterUid to be queried
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApilistCharacterBackends
     */
    characterUid: string
}

export interface CharacterApiListCharacterDocumentsRequest {
    /**
     * Character unique identifier
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApilistCharacterDocuments
     */
    characterUid: string
}

export interface CharacterApiListCharacterPicturesRequest {
    /**
     * Character unique identifier
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApilistCharacterPictures
     */
    characterUid: string
}

export interface CharacterApiListCharacterVersionsByNameRequest {
    /**
     * Character name
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApilistCharacterVersionsByName
     */
    name: string
}

export interface CharacterApiListCharacterVideosRequest {
    /**
     * Character unique identifier
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApilistCharacterVideos
     */
    characterUid: string
}

export interface CharacterApiNewCharacterNameRequest {
    /**
     * Desired name
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApinewCharacterName
     */
    desired: string
}

export interface CharacterApiPublishCharacterRequest {
    /**
     * The characterId to be published
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof CharacterApipublishCharacter
     */
    characterId: number
    /**
     * Visibility: public | private | ...
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApipublishCharacter
     */
    visibility: string
}

export interface CharacterApiPublishCharacter1Request {
    /**
     * The characterId to be published
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof CharacterApipublishCharacter1
     */
    characterId: number
}

export interface CharacterApiRemoveCharacterBackendRequest {
    /**
     * The characterBackendId to be removed
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApiremoveCharacterBackend
     */
    characterBackendId: string
}

export interface CharacterApiSearchCharacterDetailsRequest {
    /**
     * Query conditions
     * @type CharacterQueryDTO
     * @memberof CharacterApisearchCharacterDetails
     */
    characterQueryDTO: CharacterQueryDTO
}

export interface CharacterApiSearchCharacterSummaryRequest {
    /**
     * Query conditions
     * @type CharacterQueryDTO
     * @memberof CharacterApisearchCharacterSummary
     */
    characterQueryDTO: CharacterQueryDTO
}

export interface CharacterApiSearchPublicCharacterSummaryRequest {
    /**
     * Query conditions
     * @type CharacterQueryDTO
     * @memberof CharacterApisearchPublicCharacterSummary
     */
    characterQueryDTO: CharacterQueryDTO
}

export interface CharacterApiSetDefaultCharacterBackendRequest {
    /**
     * The characterBackendId to be set to default
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApisetDefaultCharacterBackend
     */
    characterBackendId: string
}

export interface CharacterApiUpdateCharacterRequest {
    /**
     * The characterId to be updated
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof CharacterApiupdateCharacter
     */
    characterId: number
    /**
     * The character information to be updated
     * @type CharacterUpdateDTO
     * @memberof CharacterApiupdateCharacter
     */
    characterUpdateDTO: CharacterUpdateDTO
}

export interface CharacterApiUpdateCharacterBackendRequest {
    /**
     * The characterBackendId to be updated
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApiupdateCharacterBackend
     */
    characterBackendId: string
    /**
     * The character backend configuration to be updated
     * @type CharacterBackendDTO
     * @memberof CharacterApiupdateCharacterBackend
     */
    characterBackendDTO: CharacterBackendDTO
}

export interface CharacterApiUploadCharacterAvatarRequest {
    /**
     * Character unique identifier
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApiuploadCharacterAvatar
     */
    characterUid: string
    /**
     * Character avatar
     * Defaults to: undefined
     * @type HttpFile
     * @memberof CharacterApiuploadCharacterAvatar
     */
    file: HttpFile
}

export interface CharacterApiUploadCharacterDocumentRequest {
    /**
     * Character unique identifier
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApiuploadCharacterDocument
     */
    characterUid: string
    /**
     * Character document
     * Defaults to: undefined
     * @type HttpFile
     * @memberof CharacterApiuploadCharacterDocument
     */
    file: HttpFile
}

export interface CharacterApiUploadCharacterPictureRequest {
    /**
     * Character unique identifier
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApiuploadCharacterPicture
     */
    characterUid: string
    /**
     * Character picture
     * Defaults to: undefined
     * @type HttpFile
     * @memberof CharacterApiuploadCharacterPicture
     */
    file: HttpFile
}

export interface CharacterApiUploadCharacterVideoRequest {
    /**
     * Character unique identifier
     * Defaults to: undefined
     * @type string
     * @memberof CharacterApiuploadCharacterVideo
     */
    characterUid: string
    /**
     * Character video
     * Defaults to: undefined
     * @type HttpFile
     * @memberof CharacterApiuploadCharacterVideo
     */
    file: HttpFile
}

export class ObjectCharacterApi {
    private api: ObservableCharacterApi

    public constructor(configuration: Configuration, requestFactory?: CharacterApiRequestFactory, responseProcessor?: CharacterApiResponseProcessor) {
        this.api = new ObservableCharacterApi(configuration, requestFactory, responseProcessor);
    }

    /**
     * Add a backend configuration for a character.
     * Add Character Backend
     * @param param the request object
     */
    public addCharacterBackendWithHttpInfo(param: CharacterApiAddCharacterBackendRequest, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.addCharacterBackendWithHttpInfo(param.characterUid, param.characterBackendDTO,  options).toPromise();
    }

    /**
     * Add a backend configuration for a character.
     * Add Character Backend
     * @param param the request object
     */
    public addCharacterBackend(param: CharacterApiAddCharacterBackendRequest, options?: ConfigurationOptions): Promise<string> {
        return this.api.addCharacterBackend(param.characterUid, param.characterBackendDTO,  options).toPromise();
    }

    /**
     * Batch call shortcut for /api/v3/character/details/search.
     * Batch Search Character Details
     * @param param the request object
     */
    public batchSearchCharacterDetailsWithHttpInfo(param: CharacterApiBatchSearchCharacterDetailsRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<Array<CharacterDetailsDTO>>>> {
        return this.api.batchSearchCharacterDetailsWithHttpInfo(param.characterQueryDTO,  options).toPromise();
    }

    /**
     * Batch call shortcut for /api/v3/character/details/search.
     * Batch Search Character Details
     * @param param the request object
     */
    public batchSearchCharacterDetails(param: CharacterApiBatchSearchCharacterDetailsRequest, options?: ConfigurationOptions): Promise<Array<Array<CharacterDetailsDTO>>> {
        return this.api.batchSearchCharacterDetails(param.characterQueryDTO,  options).toPromise();
    }

    /**
     * Batch call shortcut for /api/v3/character/search.
     * Batch Search Character Summaries
     * @param param the request object
     */
    public batchSearchCharacterSummaryWithHttpInfo(param: CharacterApiBatchSearchCharacterSummaryRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<Array<CharacterSummaryDTO>>>> {
        return this.api.batchSearchCharacterSummaryWithHttpInfo(param.characterQueryDTO,  options).toPromise();
    }

    /**
     * Batch call shortcut for /api/v3/character/search.
     * Batch Search Character Summaries
     * @param param the request object
     */
    public batchSearchCharacterSummary(param: CharacterApiBatchSearchCharacterSummaryRequest, options?: ConfigurationOptions): Promise<Array<Array<CharacterSummaryDTO>>> {
        return this.api.batchSearchCharacterSummary(param.characterQueryDTO,  options).toPromise();
    }

    /**
     * Enter the characterId, generate a new record, the content is basically the same as the original character, but the following fields are different: - Version number is 1 - Visibility is private - The parent character is the source characterId - The creation time is the current moment. - All statistical indicators are zeroed.  Return the new characterId.
     * Clone Character
     * @param param the request object
     */
    public cloneCharacterWithHttpInfo(param: CharacterApiCloneCharacterRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.cloneCharacterWithHttpInfo(param.characterId,  options).toPromise();
    }

    /**
     * Enter the characterId, generate a new record, the content is basically the same as the original character, but the following fields are different: - Version number is 1 - Visibility is private - The parent character is the source characterId - The creation time is the current moment. - All statistical indicators are zeroed.  Return the new characterId.
     * Clone Character
     * @param param the request object
     */
    public cloneCharacter(param: CharacterApiCloneCharacterRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.cloneCharacter(param.characterId,  options).toPromise();
    }

    /**
     * Calculate the number of characters according to the specified query conditions.
     * Calculate Number of Characters
     * @param param the request object
     */
    public countCharactersWithHttpInfo(param: CharacterApiCountCharactersRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.countCharactersWithHttpInfo(param.characterQueryDTO,  options).toPromise();
    }

    /**
     * Calculate the number of characters according to the specified query conditions.
     * Calculate Number of Characters
     * @param param the request object
     */
    public countCharacters(param: CharacterApiCountCharactersRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.countCharacters(param.characterQueryDTO,  options).toPromise();
    }

    /**
     * Calculate the number of characters according to the specified query conditions.
     * Calculate Number of Public Characters
     * @param param the request object
     */
    public countPublicCharactersWithHttpInfo(param: CharacterApiCountPublicCharactersRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.countPublicCharactersWithHttpInfo(param.characterQueryDTO,  options).toPromise();
    }

    /**
     * Calculate the number of characters according to the specified query conditions.
     * Calculate Number of Public Characters
     * @param param the request object
     */
    public countPublicCharacters(param: CharacterApiCountPublicCharactersRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.countPublicCharacters(param.characterQueryDTO,  options).toPromise();
    }

    /**
     * Create a character.
     * Create Character
     * @param param the request object
     */
    public createCharacterWithHttpInfo(param: CharacterApiCreateCharacterRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.createCharacterWithHttpInfo(param.characterCreateDTO,  options).toPromise();
    }

    /**
     * Create a character.
     * Create Character
     * @param param the request object
     */
    public createCharacter(param: CharacterApiCreateCharacterRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.createCharacter(param.characterCreateDTO,  options).toPromise();
    }

    /**
     * Delete character. Returns success or failure.
     * Delete Character
     * @param param the request object
     */
    public deleteCharacterWithHttpInfo(param: CharacterApiDeleteCharacterRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.deleteCharacterWithHttpInfo(param.characterId,  options).toPromise();
    }

    /**
     * Delete character. Returns success or failure.
     * Delete Character
     * @param param the request object
     */
    public deleteCharacter(param: CharacterApiDeleteCharacterRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.deleteCharacter(param.characterId,  options).toPromise();
    }

    /**
     * Delete character by name. return the list of successfully deleted characterIds.
     * Delete Character by Name
     * @param param the request object
     */
    public deleteCharacterByNameWithHttpInfo(param: CharacterApiDeleteCharacterByNameRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<number>>> {
        return this.api.deleteCharacterByNameWithHttpInfo(param.name,  options).toPromise();
    }

    /**
     * Delete character by name. return the list of successfully deleted characterIds.
     * Delete Character by Name
     * @param param the request object
     */
    public deleteCharacterByName(param: CharacterApiDeleteCharacterByNameRequest, options?: ConfigurationOptions): Promise<Array<number>> {
        return this.api.deleteCharacterByName(param.name,  options).toPromise();
    }

    /**
     * Delete character by uid. return the list of successfully deleted characterIds.
     * Delete Character by Uid
     * @param param the request object
     */
    public deleteCharacterByUidWithHttpInfo(param: CharacterApiDeleteCharacterByUidRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<number>>> {
        return this.api.deleteCharacterByUidWithHttpInfo(param.characterUid,  options).toPromise();
    }

    /**
     * Delete character by uid. return the list of successfully deleted characterIds.
     * Delete Character by Uid
     * @param param the request object
     */
    public deleteCharacterByUid(param: CharacterApiDeleteCharacterByUidRequest, options?: ConfigurationOptions): Promise<Array<number>> {
        return this.api.deleteCharacterByUid(param.characterUid,  options).toPromise();
    }

    /**
     * Delete a document of the character by key.
     * Delete Character Document
     * @param param the request object
     */
    public deleteCharacterDocumentWithHttpInfo(param: CharacterApiDeleteCharacterDocumentRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.deleteCharacterDocumentWithHttpInfo(param.key,  options).toPromise();
    }

    /**
     * Delete a document of the character by key.
     * Delete Character Document
     * @param param the request object
     */
    public deleteCharacterDocument(param: CharacterApiDeleteCharacterDocumentRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.deleteCharacterDocument(param.key,  options).toPromise();
    }

    /**
     * Delete a picture of the character by key.
     * Delete Character Picture
     * @param param the request object
     */
    public deleteCharacterPictureWithHttpInfo(param: CharacterApiDeleteCharacterPictureRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.deleteCharacterPictureWithHttpInfo(param.key,  options).toPromise();
    }

    /**
     * Delete a picture of the character by key.
     * Delete Character Picture
     * @param param the request object
     */
    public deleteCharacterPicture(param: CharacterApiDeleteCharacterPictureRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.deleteCharacterPicture(param.key,  options).toPromise();
    }

    /**
     * Delete a video of the character by key.
     * Delete Character Video
     * @param param the request object
     */
    public deleteCharacterVideoWithHttpInfo(param: CharacterApiDeleteCharacterVideoRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.deleteCharacterVideoWithHttpInfo(param.key,  options).toPromise();
    }

    /**
     * Delete a video of the character by key.
     * Delete Character Video
     * @param param the request object
     */
    public deleteCharacterVideo(param: CharacterApiDeleteCharacterVideoRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.deleteCharacterVideo(param.key,  options).toPromise();
    }

    /**
     * Check if the character name already exists.
     * Check If Character Name Exists
     * @param param the request object
     */
    public existsCharacterNameWithHttpInfo(param: CharacterApiExistsCharacterNameRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.existsCharacterNameWithHttpInfo(param.name,  options).toPromise();
    }

    /**
     * Check if the character name already exists.
     * Check If Character Name Exists
     * @param param the request object
     */
    public existsCharacterName(param: CharacterApiExistsCharacterNameRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.existsCharacterName(param.name,  options).toPromise();
    }

    /**
     * Export character configuration in tar.gz format, including settings, documents and pictures. Missing knowledge source documents return HTTP 409 with errorCode CHARACTER_EXPORT_DOCUMENTS_MISSING. Set force=true to omit missing documents and their RAG task definitions.
     * Export Character Configuration
     * @param param the request object
     */
    public exportCharacterWithHttpInfo(param: CharacterApiExportCharacterRequest, options?: ConfigurationOptions): Promise<HttpInfo<void>> {
        return this.api.exportCharacterWithHttpInfo(param.characterId, param.includeConnectors, param.force,  options).toPromise();
    }

    /**
     * Export character configuration in tar.gz format, including settings, documents and pictures. Missing knowledge source documents return HTTP 409 with errorCode CHARACTER_EXPORT_DOCUMENTS_MISSING. Set force=true to omit missing documents and their RAG task definitions.
     * Export Character Configuration
     * @param param the request object
     */
    public exportCharacter(param: CharacterApiExportCharacterRequest, options?: ConfigurationOptions): Promise<void> {
        return this.api.exportCharacter(param.characterId, param.includeConnectors, param.force,  options).toPromise();
    }

    /**
     * Get character detailed information.
     * Get Character Details
     * @param param the request object
     */
    public getCharacterDetailsWithHttpInfo(param: CharacterApiGetCharacterDetailsRequest, options?: ConfigurationOptions): Promise<HttpInfo<CharacterDetailsDTO>> {
        return this.api.getCharacterDetailsWithHttpInfo(param.characterId,  options).toPromise();
    }

    /**
     * Get character detailed information.
     * Get Character Details
     * @param param the request object
     */
    public getCharacterDetails(param: CharacterApiGetCharacterDetailsRequest, options?: ConfigurationOptions): Promise<CharacterDetailsDTO> {
        return this.api.getCharacterDetails(param.characterId,  options).toPromise();
    }

    /**
     * Get latest characterId by character name.
     * Get Latest Character Id by Name
     * @param param the request object
     */
    public getCharacterLatestIdByNameWithHttpInfo(param: CharacterApiGetCharacterLatestIdByNameRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.getCharacterLatestIdByNameWithHttpInfo(param.name,  options).toPromise();
    }

    /**
     * Get latest characterId by character name.
     * Get Latest Character Id by Name
     * @param param the request object
     */
    public getCharacterLatestIdByName(param: CharacterApiGetCharacterLatestIdByNameRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.getCharacterLatestIdByName(param.name,  options).toPromise();
    }

    /**
     * Get character summary information.
     * Get Character Summary
     * @param param the request object
     */
    public getCharacterSummaryWithHttpInfo(param: CharacterApiGetCharacterSummaryRequest, options?: ConfigurationOptions): Promise<HttpInfo<CharacterSummaryDTO>> {
        return this.api.getCharacterSummaryWithHttpInfo(param.characterId,  options).toPromise();
    }

    /**
     * Get character summary information.
     * Get Character Summary
     * @param param the request object
     */
    public getCharacterSummary(param: CharacterApiGetCharacterSummaryRequest, options?: ConfigurationOptions): Promise<CharacterSummaryDTO> {
        return this.api.getCharacterSummary(param.characterId,  options).toPromise();
    }

    /**
     * Get the default backend configuration.
     * Get Default Character Backend
     * @param param the request object
     */
    public getDefaultCharacterBackendWithHttpInfo(param: CharacterApiGetDefaultCharacterBackendRequest, options?: ConfigurationOptions): Promise<HttpInfo<CharacterBackendDetailsDTO>> {
        return this.api.getDefaultCharacterBackendWithHttpInfo(param.characterUid,  options).toPromise();
    }

    /**
     * Get the default backend configuration.
     * Get Default Character Backend
     * @param param the request object
     */
    public getDefaultCharacterBackend(param: CharacterApiGetDefaultCharacterBackendRequest, options?: ConfigurationOptions): Promise<CharacterBackendDetailsDTO> {
        return this.api.getDefaultCharacterBackend(param.characterUid,  options).toPromise();
    }

    /**
     * Import character configuration from a tar.gz file.
     * Import Character Configuration
     * @param param the request object
     */
    public importCharacterWithHttpInfo(param: CharacterApiImportCharacterRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.importCharacterWithHttpInfo(param.file,  options).toPromise();
    }

    /**
     * Import character configuration from a tar.gz file.
     * Import Character Configuration
     * @param param the request object
     */
    public importCharacter(param: CharacterApiImportCharacterRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.importCharacter(param.file,  options).toPromise();
    }

    /**
     * List character backend identifiers.
     * List Character Backend ids
     * @param param the request object
     */
    public listCharacterBackendIdsWithHttpInfo(param: CharacterApiListCharacterBackendIdsRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<string>>> {
        return this.api.listCharacterBackendIdsWithHttpInfo(param.characterUid,  options).toPromise();
    }

    /**
     * List character backend identifiers.
     * List Character Backend ids
     * @param param the request object
     */
    public listCharacterBackendIds(param: CharacterApiListCharacterBackendIdsRequest, options?: ConfigurationOptions): Promise<Array<string>> {
        return this.api.listCharacterBackendIds(param.characterUid,  options).toPromise();
    }

    /**
     * List character backends.
     * List Character Backends
     * @param param the request object
     */
    public listCharacterBackendsWithHttpInfo(param: CharacterApiListCharacterBackendsRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<CharacterBackendDetailsDTO>>> {
        return this.api.listCharacterBackendsWithHttpInfo(param.characterUid,  options).toPromise();
    }

    /**
     * List character backends.
     * List Character Backends
     * @param param the request object
     */
    public listCharacterBackends(param: CharacterApiListCharacterBackendsRequest, options?: ConfigurationOptions): Promise<Array<CharacterBackendDetailsDTO>> {
        return this.api.listCharacterBackends(param.characterUid,  options).toPromise();
    }

    /**
     * List documents of the character.
     * List Character Documents
     * @param param the request object
     */
    public listCharacterDocumentsWithHttpInfo(param: CharacterApiListCharacterDocumentsRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<string>>> {
        return this.api.listCharacterDocumentsWithHttpInfo(param.characterUid,  options).toPromise();
    }

    /**
     * List documents of the character.
     * List Character Documents
     * @param param the request object
     */
    public listCharacterDocuments(param: CharacterApiListCharacterDocumentsRequest, options?: ConfigurationOptions): Promise<Array<string>> {
        return this.api.listCharacterDocuments(param.characterUid,  options).toPromise();
    }

    /**
     * List pictures of the character.
     * List Character Pictures
     * @param param the request object
     */
    public listCharacterPicturesWithHttpInfo(param: CharacterApiListCharacterPicturesRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<string>>> {
        return this.api.listCharacterPicturesWithHttpInfo(param.characterUid,  options).toPromise();
    }

    /**
     * List pictures of the character.
     * List Character Pictures
     * @param param the request object
     */
    public listCharacterPictures(param: CharacterApiListCharacterPicturesRequest, options?: ConfigurationOptions): Promise<Array<string>> {
        return this.api.listCharacterPictures(param.characterUid,  options).toPromise();
    }

    /**
     * List the versions and corresponding characterIds by character name.
     * List Versions by Character Name
     * @param param the request object
     */
    public listCharacterVersionsByNameWithHttpInfo(param: CharacterApiListCharacterVersionsByNameRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<CharacterItemForNameDTO>>> {
        return this.api.listCharacterVersionsByNameWithHttpInfo(param.name,  options).toPromise();
    }

    /**
     * List the versions and corresponding characterIds by character name.
     * List Versions by Character Name
     * @param param the request object
     */
    public listCharacterVersionsByName(param: CharacterApiListCharacterVersionsByNameRequest, options?: ConfigurationOptions): Promise<Array<CharacterItemForNameDTO>> {
        return this.api.listCharacterVersionsByName(param.name,  options).toPromise();
    }

    /**
     * List videos of the character.
     * List Character Videos
     * @param param the request object
     */
    public listCharacterVideosWithHttpInfo(param: CharacterApiListCharacterVideosRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<string>>> {
        return this.api.listCharacterVideosWithHttpInfo(param.characterUid,  options).toPromise();
    }

    /**
     * List videos of the character.
     * List Character Videos
     * @param param the request object
     */
    public listCharacterVideos(param: CharacterApiListCharacterVideosRequest, options?: ConfigurationOptions): Promise<Array<string>> {
        return this.api.listCharacterVideos(param.characterUid,  options).toPromise();
    }

    /**
     * Create a new character name starting with a desired name.
     * Create New Character Name
     * @param param the request object
     */
    public newCharacterNameWithHttpInfo(param: CharacterApiNewCharacterNameRequest, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.newCharacterNameWithHttpInfo(param.desired,  options).toPromise();
    }

    /**
     * Create a new character name starting with a desired name.
     * Create New Character Name
     * @param param the request object
     */
    public newCharacterName(param: CharacterApiNewCharacterNameRequest, options?: ConfigurationOptions): Promise<string> {
        return this.api.newCharacterName(param.desired,  options).toPromise();
    }

    /**
     * Publish character, draft content becomes formal content, version number increases by 1. After successful publication, a new characterId will be generated and returned. You need to specify the visibility for publication.
     * Publish Character
     * @param param the request object
     */
    public publishCharacterWithHttpInfo(param: CharacterApiPublishCharacterRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.publishCharacterWithHttpInfo(param.characterId, param.visibility,  options).toPromise();
    }

    /**
     * Publish character, draft content becomes formal content, version number increases by 1. After successful publication, a new characterId will be generated and returned. You need to specify the visibility for publication.
     * Publish Character
     * @param param the request object
     */
    public publishCharacter(param: CharacterApiPublishCharacterRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.publishCharacter(param.characterId, param.visibility,  options).toPromise();
    }

    /**
     * Publish character, draft content becomes formal content, version number increases by 1. After successful publication, a new characterId will be generated and returned. You need to specify the visibility for publication.
     * Publish Character
     * @param param the request object
     */
    public publishCharacter1WithHttpInfo(param: CharacterApiPublishCharacter1Request, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.publishCharacter1WithHttpInfo(param.characterId,  options).toPromise();
    }

    /**
     * Publish character, draft content becomes formal content, version number increases by 1. After successful publication, a new characterId will be generated and returned. You need to specify the visibility for publication.
     * Publish Character
     * @param param the request object
     */
    public publishCharacter1(param: CharacterApiPublishCharacter1Request, options?: ConfigurationOptions): Promise<number> {
        return this.api.publishCharacter1(param.characterId,  options).toPromise();
    }

    /**
     * Remove a backend configuration.
     * Remove Character Backend
     * @param param the request object
     */
    public removeCharacterBackendWithHttpInfo(param: CharacterApiRemoveCharacterBackendRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.removeCharacterBackendWithHttpInfo(param.characterBackendId,  options).toPromise();
    }

    /**
     * Remove a backend configuration.
     * Remove Character Backend
     * @param param the request object
     */
    public removeCharacterBackend(param: CharacterApiRemoveCharacterBackendRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.removeCharacterBackend(param.characterBackendId,  options).toPromise();
    }

    /**
     * Same as /api/v3/character/search, but returns detailed information of the character.
     * Search Character Details
     * @param param the request object
     */
    public searchCharacterDetailsWithHttpInfo(param: CharacterApiSearchCharacterDetailsRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<CharacterDetailsDTO>>> {
        return this.api.searchCharacterDetailsWithHttpInfo(param.characterQueryDTO,  options).toPromise();
    }

    /**
     * Same as /api/v3/character/search, but returns detailed information of the character.
     * Search Character Details
     * @param param the request object
     */
    public searchCharacterDetails(param: CharacterApiSearchCharacterDetailsRequest, options?: ConfigurationOptions): Promise<Array<CharacterDetailsDTO>> {
        return this.api.searchCharacterDetails(param.characterQueryDTO,  options).toPromise();
    }

    /**
     * Search characters: - Specifiable query fields, and relationship:   - Scope: private, public_org or public. Private can only search this account.   - Username: exact match, only valid when searching public, public_org. If not specified, search all users.   - Tags: exact match (support and, or logic).   - Name: left match.   - Language, exact match.   - General: name, description, profile, chat style, experience, fuzzy match, one hit is enough; public scope + all user\'s general search does not guarantee timeliness. - A certain sorting rule can be specified, such as view count, reference count, rating, time, descending or ascending. - The search result is the character summary content. - Support pagination.
     * Search Character Summary
     * @param param the request object
     */
    public searchCharacterSummaryWithHttpInfo(param: CharacterApiSearchCharacterSummaryRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<CharacterSummaryDTO>>> {
        return this.api.searchCharacterSummaryWithHttpInfo(param.characterQueryDTO,  options).toPromise();
    }

    /**
     * Search characters: - Specifiable query fields, and relationship:   - Scope: private, public_org or public. Private can only search this account.   - Username: exact match, only valid when searching public, public_org. If not specified, search all users.   - Tags: exact match (support and, or logic).   - Name: left match.   - Language, exact match.   - General: name, description, profile, chat style, experience, fuzzy match, one hit is enough; public scope + all user\'s general search does not guarantee timeliness. - A certain sorting rule can be specified, such as view count, reference count, rating, time, descending or ascending. - The search result is the character summary content. - Support pagination.
     * Search Character Summary
     * @param param the request object
     */
    public searchCharacterSummary(param: CharacterApiSearchCharacterSummaryRequest, options?: ConfigurationOptions): Promise<Array<CharacterSummaryDTO>> {
        return this.api.searchCharacterSummary(param.characterQueryDTO,  options).toPromise();
    }

    /**
     * Search characters: - Specifiable query fields, and relationship:   - Scope: public(fixed).   - Username: exact match. If not specified, search all users.   - Tags: exact match (support and, or logic).   - Name: left match.   - Language, exact match.   - General: name, description, profile, chat style, experience, fuzzy match, one hit is enough; public scope + all user\'s general search does not guarantee timeliness. - A certain sorting rule can be specified, such as view count, reference count, rating, time, descending or ascending. - The search result is the character summary content. - Support pagination.
     * Search Public Character Summary
     * @param param the request object
     */
    public searchPublicCharacterSummaryWithHttpInfo(param: CharacterApiSearchPublicCharacterSummaryRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<CharacterSummaryDTO>>> {
        return this.api.searchPublicCharacterSummaryWithHttpInfo(param.characterQueryDTO,  options).toPromise();
    }

    /**
     * Search characters: - Specifiable query fields, and relationship:   - Scope: public(fixed).   - Username: exact match. If not specified, search all users.   - Tags: exact match (support and, or logic).   - Name: left match.   - Language, exact match.   - General: name, description, profile, chat style, experience, fuzzy match, one hit is enough; public scope + all user\'s general search does not guarantee timeliness. - A certain sorting rule can be specified, such as view count, reference count, rating, time, descending or ascending. - The search result is the character summary content. - Support pagination.
     * Search Public Character Summary
     * @param param the request object
     */
    public searchPublicCharacterSummary(param: CharacterApiSearchPublicCharacterSummaryRequest, options?: ConfigurationOptions): Promise<Array<CharacterSummaryDTO>> {
        return this.api.searchPublicCharacterSummary(param.characterQueryDTO,  options).toPromise();
    }

    /**
     * Set the default backend configuration.
     * Set Default Character Backend
     * @param param the request object
     */
    public setDefaultCharacterBackendWithHttpInfo(param: CharacterApiSetDefaultCharacterBackendRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.setDefaultCharacterBackendWithHttpInfo(param.characterBackendId,  options).toPromise();
    }

    /**
     * Set the default backend configuration.
     * Set Default Character Backend
     * @param param the request object
     */
    public setDefaultCharacterBackend(param: CharacterApiSetDefaultCharacterBackendRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.setDefaultCharacterBackend(param.characterBackendId,  options).toPromise();
    }

    /**
     * Update character, refer to /api/v3/character/create, required field: characterId. Returns success or failure.
     * Update Character
     * @param param the request object
     */
    public updateCharacterWithHttpInfo(param: CharacterApiUpdateCharacterRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.updateCharacterWithHttpInfo(param.characterId, param.characterUpdateDTO,  options).toPromise();
    }

    /**
     * Update character, refer to /api/v3/character/create, required field: characterId. Returns success or failure.
     * Update Character
     * @param param the request object
     */
    public updateCharacter(param: CharacterApiUpdateCharacterRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.updateCharacter(param.characterId, param.characterUpdateDTO,  options).toPromise();
    }

    /**
     * Update a backend configuration.
     * Update Character Backend
     * @param param the request object
     */
    public updateCharacterBackendWithHttpInfo(param: CharacterApiUpdateCharacterBackendRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.updateCharacterBackendWithHttpInfo(param.characterBackendId, param.characterBackendDTO,  options).toPromise();
    }

    /**
     * Update a backend configuration.
     * Update Character Backend
     * @param param the request object
     */
    public updateCharacterBackend(param: CharacterApiUpdateCharacterBackendRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.updateCharacterBackend(param.characterBackendId, param.characterBackendDTO,  options).toPromise();
    }

    /**
     * Upload an avatar of the character.
     * Upload Character Avatar
     * @param param the request object
     */
    public uploadCharacterAvatarWithHttpInfo(param: CharacterApiUploadCharacterAvatarRequest, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.uploadCharacterAvatarWithHttpInfo(param.characterUid, param.file,  options).toPromise();
    }

    /**
     * Upload an avatar of the character.
     * Upload Character Avatar
     * @param param the request object
     */
    public uploadCharacterAvatar(param: CharacterApiUploadCharacterAvatarRequest, options?: ConfigurationOptions): Promise<string> {
        return this.api.uploadCharacterAvatar(param.characterUid, param.file,  options).toPromise();
    }

    /**
     * Upload a document of the character.
     * Upload Character Document
     * @param param the request object
     */
    public uploadCharacterDocumentWithHttpInfo(param: CharacterApiUploadCharacterDocumentRequest, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.uploadCharacterDocumentWithHttpInfo(param.characterUid, param.file,  options).toPromise();
    }

    /**
     * Upload a document of the character.
     * Upload Character Document
     * @param param the request object
     */
    public uploadCharacterDocument(param: CharacterApiUploadCharacterDocumentRequest, options?: ConfigurationOptions): Promise<string> {
        return this.api.uploadCharacterDocument(param.characterUid, param.file,  options).toPromise();
    }

    /**
     * Upload a picture of the character.
     * Upload Character Picture
     * @param param the request object
     */
    public uploadCharacterPictureWithHttpInfo(param: CharacterApiUploadCharacterPictureRequest, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.uploadCharacterPictureWithHttpInfo(param.characterUid, param.file,  options).toPromise();
    }

    /**
     * Upload a picture of the character.
     * Upload Character Picture
     * @param param the request object
     */
    public uploadCharacterPicture(param: CharacterApiUploadCharacterPictureRequest, options?: ConfigurationOptions): Promise<string> {
        return this.api.uploadCharacterPicture(param.characterUid, param.file,  options).toPromise();
    }

    /**
     * Upload a video of the character.
     * Upload Character Video
     * @param param the request object
     */
    public uploadCharacterVideoWithHttpInfo(param: CharacterApiUploadCharacterVideoRequest, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.uploadCharacterVideoWithHttpInfo(param.characterUid, param.file,  options).toPromise();
    }

    /**
     * Upload a video of the character.
     * Upload Character Video
     * @param param the request object
     */
    public uploadCharacterVideo(param: CharacterApiUploadCharacterVideoRequest, options?: ConfigurationOptions): Promise<string> {
        return this.api.uploadCharacterVideo(param.characterUid, param.file,  options).toPromise();
    }

}

import { ObservableChatApi } from "./ObservableAPI.js";
import { ChatApiRequestFactory, ChatApiResponseProcessor} from "../apis/ChatApi.js";

export interface ChatApiClearMemoryRequest {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatApiclearMemory
     */
    chatId: string
}

export interface ChatApiDeleteChatRequest {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatApideleteChat
     */
    chatId: string
}

export interface ChatApiGetChatEmotionStateRequest {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatApigetChatEmotionState
     */
    chatId: string
}

export interface ChatApiGetDefaultChatIdRequest {
    /**
     * Character uid
     * Defaults to: undefined
     * @type string
     * @memberof ChatApigetDefaultChatId
     */
    characterUid: string
}

export interface ChatApiGetMemoryUsageRequest {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatApigetMemoryUsage
     */
    chatId: string
}

export interface ChatApiListChatsRequest {
}

export interface ChatApiListDebugMessagesRequest {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatApilistDebugMessages
     */
    chatId: string
    /**
     * Messages limit
     * Defaults to: undefined
     * @type number
     * @memberof ChatApilistDebugMessages
     */
    limit: number
    /**
     * Messages offset (from new to old)
     * Defaults to: undefined
     * @type number
     * @memberof ChatApilistDebugMessages
     */
    offset: number
}

export interface ChatApiListDebugMessages1Request {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatApilistDebugMessages1
     */
    chatId: string
    /**
     * Messages limit
     * Defaults to: undefined
     * @type number
     * @memberof ChatApilistDebugMessages1
     */
    limit: number
}

export interface ChatApiListDebugMessages2Request {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatApilistDebugMessages2
     */
    chatId: string
}

export interface ChatApiListMessagesRequest {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatApilistMessages
     */
    chatId: string
    /**
     * Messages limit
     * Defaults to: undefined
     * @type number
     * @memberof ChatApilistMessages
     */
    limit: number
    /**
     * Messages offset (from new to old)
     * Defaults to: undefined
     * @type number
     * @memberof ChatApilistMessages
     */
    offset: number
}

export interface ChatApiListMessages1Request {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatApilistMessages1
     */
    chatId: string
    /**
     * Messages limit
     * Defaults to: undefined
     * @type number
     * @memberof ChatApilistMessages1
     */
    limit: number
}

export interface ChatApiListMessages2Request {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatApilistMessages2
     */
    chatId: string
}

export interface ChatApiRollbackMessagesRequest {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatApirollbackMessages
     */
    chatId: string
    /**
     * Message count to be rolled back
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof ChatApirollbackMessages
     */
    count: number
}

export interface ChatApiSendAssistantRequest {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatApisendAssistant
     */
    chatId: string
    /**
     * Assistant uid
     * Defaults to: undefined
     * @type string
     * @memberof ChatApisendAssistant
     */
    assistantUid: string
}

export interface ChatApiSendMessageRequest {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatApisendMessage
     */
    chatId: string
    /**
     * Chat message
     * @type ChatMessageDTO
     * @memberof ChatApisendMessage
     */
    chatMessageDTO: ChatMessageDTO
}

export interface ChatApiStartChatRequest {
    /**
     * Parameters for starting a chat session
     * @type ChatCreateDTO
     * @memberof ChatApistartChat
     */
    chatCreateDTO: ChatCreateDTO
}

export interface ChatApiStreamSendAssistantRequest {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatApistreamSendAssistant
     */
    chatId: string
    /**
     * Assistant uid
     * Defaults to: undefined
     * @type string
     * @memberof ChatApistreamSendAssistant
     */
    assistantUid: string
}

export interface ChatApiStreamSendMessageRequest {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatApistreamSendMessage
     */
    chatId: string
    /**
     * Chat message
     * @type ChatMessageDTO
     * @memberof ChatApistreamSendMessage
     */
    chatMessageDTO: ChatMessageDTO
}

export interface ChatApiUpdateChatRequest {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatApiupdateChat
     */
    chatId: string
    /**
     * The chat session information to be updated
     * @type ChatUpdateDTO
     * @memberof ChatApiupdateChat
     */
    chatUpdateDTO: ChatUpdateDTO
}

export class ObjectChatApi {
    private api: ObservableChatApi

    public constructor(configuration: Configuration, requestFactory?: ChatApiRequestFactory, responseProcessor?: ChatApiResponseProcessor) {
        this.api = new ObservableChatApi(configuration, requestFactory, responseProcessor);
    }

    /**
     * Clear memory of the chat session.
     * Clear Memory
     * @param param the request object
     */
    public clearMemoryWithHttpInfo(param: ChatApiClearMemoryRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<ChatMessageRecordDTO>>> {
        return this.api.clearMemoryWithHttpInfo(param.chatId,  options).toPromise();
    }

    /**
     * Clear memory of the chat session.
     * Clear Memory
     * @param param the request object
     */
    public clearMemory(param: ChatApiClearMemoryRequest, options?: ConfigurationOptions): Promise<Array<ChatMessageRecordDTO>> {
        return this.api.clearMemory(param.chatId,  options).toPromise();
    }

    /**
     * Delete the chat session.
     * Delete Chat Session
     * @param param the request object
     */
    public deleteChatWithHttpInfo(param: ChatApiDeleteChatRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.deleteChatWithHttpInfo(param.chatId,  options).toPromise();
    }

    /**
     * Delete the chat session.
     * Delete Chat Session
     * @param param the request object
     */
    public deleteChat(param: ChatApiDeleteChatRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.deleteChat(param.chatId,  options).toPromise();
    }

    /**
     * Get public virtual character emotion state and explanation for the chat session. Returns 204 when emotion is disabled, not ready, or not public.
     * Get Chat Emotion State
     * @param param the request object
     */
    public getChatEmotionStateWithHttpInfo(param: ChatApiGetChatEmotionStateRequest, options?: ConfigurationOptions): Promise<HttpInfo<ChatEmotionStateDTO | undefined>> {
        return this.api.getChatEmotionStateWithHttpInfo(param.chatId,  options).toPromise();
    }

    /**
     * Get public virtual character emotion state and explanation for the chat session. Returns 204 when emotion is disabled, not ready, or not public.
     * Get Chat Emotion State
     * @param param the request object
     */
    public getChatEmotionState(param: ChatApiGetChatEmotionStateRequest, options?: ConfigurationOptions): Promise<ChatEmotionStateDTO | undefined> {
        return this.api.getChatEmotionState(param.chatId,  options).toPromise();
    }

    /**
     * Get default chat id of current user and the character.
     * Get Default Chat
     * @param param the request object
     */
    public getDefaultChatIdWithHttpInfo(param: ChatApiGetDefaultChatIdRequest, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.getDefaultChatIdWithHttpInfo(param.characterUid,  options).toPromise();
    }

    /**
     * Get default chat id of current user and the character.
     * Get Default Chat
     * @param param the request object
     */
    public getDefaultChatId(param: ChatApiGetDefaultChatIdRequest, options?: ConfigurationOptions): Promise<string> {
        return this.api.getDefaultChatId(param.characterUid,  options).toPromise();
    }

    /**
     * Get memory usage of a chat.
     * Get Memory Usage
     * @param param the request object
     */
    public getMemoryUsageWithHttpInfo(param: ChatApiGetMemoryUsageRequest, options?: ConfigurationOptions): Promise<HttpInfo<MemoryUsageDTO>> {
        return this.api.getMemoryUsageWithHttpInfo(param.chatId,  options).toPromise();
    }

    /**
     * Get memory usage of a chat.
     * Get Memory Usage
     * @param param the request object
     */
    public getMemoryUsage(param: ChatApiGetMemoryUsageRequest, options?: ConfigurationOptions): Promise<MemoryUsageDTO> {
        return this.api.getMemoryUsage(param.chatId,  options).toPromise();
    }

    /**
     * List chats of current user.
     * List Chats
     * @param param the request object
     */
    public listChatsWithHttpInfo(param: ChatApiListChatsRequest = {}, options?: ConfigurationOptions): Promise<HttpInfo<Array<ChatSessionDTO>>> {
        return this.api.listChatsWithHttpInfo( options).toPromise();
    }

    /**
     * List chats of current user.
     * List Chats
     * @param param the request object
     */
    public listChats(param: ChatApiListChatsRequest = {}, options?: ConfigurationOptions): Promise<Array<ChatSessionDTO>> {
        return this.api.listChats( options).toPromise();
    }

    /**
     * List debug messages of a chat.
     * List Chat Debug Messages
     * @param param the request object
     */
    public listDebugMessagesWithHttpInfo(param: ChatApiListDebugMessagesRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<ChatMessageRecordDTO>>> {
        return this.api.listDebugMessagesWithHttpInfo(param.chatId, param.limit, param.offset,  options).toPromise();
    }

    /**
     * List debug messages of a chat.
     * List Chat Debug Messages
     * @param param the request object
     */
    public listDebugMessages(param: ChatApiListDebugMessagesRequest, options?: ConfigurationOptions): Promise<Array<ChatMessageRecordDTO>> {
        return this.api.listDebugMessages(param.chatId, param.limit, param.offset,  options).toPromise();
    }

    /**
     * List debug messages of a chat.
     * List Chat Debug Messages
     * @param param the request object
     */
    public listDebugMessages1WithHttpInfo(param: ChatApiListDebugMessages1Request, options?: ConfigurationOptions): Promise<HttpInfo<Array<ChatMessageRecordDTO>>> {
        return this.api.listDebugMessages1WithHttpInfo(param.chatId, param.limit,  options).toPromise();
    }

    /**
     * List debug messages of a chat.
     * List Chat Debug Messages
     * @param param the request object
     */
    public listDebugMessages1(param: ChatApiListDebugMessages1Request, options?: ConfigurationOptions): Promise<Array<ChatMessageRecordDTO>> {
        return this.api.listDebugMessages1(param.chatId, param.limit,  options).toPromise();
    }

    /**
     * List debug messages of a chat.
     * List Chat Debug Messages
     * @param param the request object
     */
    public listDebugMessages2WithHttpInfo(param: ChatApiListDebugMessages2Request, options?: ConfigurationOptions): Promise<HttpInfo<Array<ChatMessageRecordDTO>>> {
        return this.api.listDebugMessages2WithHttpInfo(param.chatId,  options).toPromise();
    }

    /**
     * List debug messages of a chat.
     * List Chat Debug Messages
     * @param param the request object
     */
    public listDebugMessages2(param: ChatApiListDebugMessages2Request, options?: ConfigurationOptions): Promise<Array<ChatMessageRecordDTO>> {
        return this.api.listDebugMessages2(param.chatId,  options).toPromise();
    }

    /**
     * List messages of a chat.
     * List Chat Messages
     * @param param the request object
     */
    public listMessagesWithHttpInfo(param: ChatApiListMessagesRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<ChatMessageRecordDTO>>> {
        return this.api.listMessagesWithHttpInfo(param.chatId, param.limit, param.offset,  options).toPromise();
    }

    /**
     * List messages of a chat.
     * List Chat Messages
     * @param param the request object
     */
    public listMessages(param: ChatApiListMessagesRequest, options?: ConfigurationOptions): Promise<Array<ChatMessageRecordDTO>> {
        return this.api.listMessages(param.chatId, param.limit, param.offset,  options).toPromise();
    }

    /**
     * List messages of a chat.
     * List Chat Messages
     * @param param the request object
     */
    public listMessages1WithHttpInfo(param: ChatApiListMessages1Request, options?: ConfigurationOptions): Promise<HttpInfo<Array<ChatMessageRecordDTO>>> {
        return this.api.listMessages1WithHttpInfo(param.chatId, param.limit,  options).toPromise();
    }

    /**
     * List messages of a chat.
     * List Chat Messages
     * @param param the request object
     */
    public listMessages1(param: ChatApiListMessages1Request, options?: ConfigurationOptions): Promise<Array<ChatMessageRecordDTO>> {
        return this.api.listMessages1(param.chatId, param.limit,  options).toPromise();
    }

    /**
     * List messages of a chat.
     * List Chat Messages
     * @param param the request object
     */
    public listMessages2WithHttpInfo(param: ChatApiListMessages2Request, options?: ConfigurationOptions): Promise<HttpInfo<Array<ChatMessageRecordDTO>>> {
        return this.api.listMessages2WithHttpInfo(param.chatId,  options).toPromise();
    }

    /**
     * List messages of a chat.
     * List Chat Messages
     * @param param the request object
     */
    public listMessages2(param: ChatApiListMessages2Request, options?: ConfigurationOptions): Promise<Array<ChatMessageRecordDTO>> {
        return this.api.listMessages2(param.chatId,  options).toPromise();
    }

    /**
     * Rollback messages of a chat.
     * Rollback Chat Messages
     * @param param the request object
     */
    public rollbackMessagesWithHttpInfo(param: ChatApiRollbackMessagesRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<number>>> {
        return this.api.rollbackMessagesWithHttpInfo(param.chatId, param.count,  options).toPromise();
    }

    /**
     * Rollback messages of a chat.
     * Rollback Chat Messages
     * @param param the request object
     */
    public rollbackMessages(param: ChatApiRollbackMessagesRequest, options?: ConfigurationOptions): Promise<Array<number>> {
        return this.api.rollbackMessages(param.chatId, param.count,  options).toPromise();
    }

    /**
     * Send a message to assistant for a new chat message.
     * Send Assistant for Chat Message
     * @param param the request object
     */
    public sendAssistantWithHttpInfo(param: ChatApiSendAssistantRequest, options?: ConfigurationOptions): Promise<HttpInfo<LlmResultDTO>> {
        return this.api.sendAssistantWithHttpInfo(param.chatId, param.assistantUid,  options).toPromise();
    }

    /**
     * Send a message to assistant for a new chat message.
     * Send Assistant for Chat Message
     * @param param the request object
     */
    public sendAssistant(param: ChatApiSendAssistantRequest, options?: ConfigurationOptions): Promise<LlmResultDTO> {
        return this.api.sendAssistant(param.chatId, param.assistantUid,  options).toPromise();
    }

    /**
     * Send a chat message to character.
     * Send Chat Message
     * @param param the request object
     */
    public sendMessageWithHttpInfo(param: ChatApiSendMessageRequest, options?: ConfigurationOptions): Promise<HttpInfo<LlmResultDTO>> {
        return this.api.sendMessageWithHttpInfo(param.chatId, param.chatMessageDTO,  options).toPromise();
    }

    /**
     * Send a chat message to character.
     * Send Chat Message
     * @param param the request object
     */
    public sendMessage(param: ChatApiSendMessageRequest, options?: ConfigurationOptions): Promise<LlmResultDTO> {
        return this.api.sendMessage(param.chatId, param.chatMessageDTO,  options).toPromise();
    }

    /**
     * Start a chat session.
     * Start Chat Session
     * @param param the request object
     */
    public startChatWithHttpInfo(param: ChatApiStartChatRequest, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.startChatWithHttpInfo(param.chatCreateDTO,  options).toPromise();
    }

    /**
     * Start a chat session.
     * Start Chat Session
     * @param param the request object
     */
    public startChat(param: ChatApiStartChatRequest, options?: ConfigurationOptions): Promise<string> {
        return this.api.startChat(param.chatCreateDTO,  options).toPromise();
    }

    /**
     * Streams assistant suggestions using the versioned Hermes-style FreeChat run event contract. run.completed, run.failed or run.cancelled terminates the stream. Replaces the previous LlmResultDTO-only SSE contract.
     * Send Assistant for Chat Message by Streaming Back
     * @param param the request object
     */
    public streamSendAssistantWithHttpInfo(param: ChatApiStreamSendAssistantRequest, options?: ConfigurationOptions): Promise<HttpInfo<SseEmitter>> {
        return this.api.streamSendAssistantWithHttpInfo(param.chatId, param.assistantUid,  options).toPromise();
    }

    /**
     * Streams assistant suggestions using the versioned Hermes-style FreeChat run event contract. run.completed, run.failed or run.cancelled terminates the stream. Replaces the previous LlmResultDTO-only SSE contract.
     * Send Assistant for Chat Message by Streaming Back
     * @param param the request object
     */
    public streamSendAssistant(param: ChatApiStreamSendAssistantRequest, options?: ConfigurationOptions): Promise<SseEmitter> {
        return this.api.streamSendAssistant(param.chatId, param.assistantUid,  options).toPromise();
    }

    /**
     * Streams versioned Hermes-style FreeChat run, message, reasoning and tool events. run.completed, run.failed or run.cancelled terminates the stream. Replaces the previous LlmResultDTO-only SSE contract.
     * Send Chat Message by Streaming Back
     * @param param the request object
     */
    public streamSendMessageWithHttpInfo(param: ChatApiStreamSendMessageRequest, options?: ConfigurationOptions): Promise<HttpInfo<SseEmitter>> {
        return this.api.streamSendMessageWithHttpInfo(param.chatId, param.chatMessageDTO,  options).toPromise();
    }

    /**
     * Streams versioned Hermes-style FreeChat run, message, reasoning and tool events. run.completed, run.failed or run.cancelled terminates the stream. Replaces the previous LlmResultDTO-only SSE contract.
     * Send Chat Message by Streaming Back
     * @param param the request object
     */
    public streamSendMessage(param: ChatApiStreamSendMessageRequest, options?: ConfigurationOptions): Promise<SseEmitter> {
        return this.api.streamSendMessage(param.chatId, param.chatMessageDTO,  options).toPromise();
    }

    /**
     * Update the chat session.
     * Update Chat Session
     * @param param the request object
     */
    public updateChatWithHttpInfo(param: ChatApiUpdateChatRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.updateChatWithHttpInfo(param.chatId, param.chatUpdateDTO,  options).toPromise();
    }

    /**
     * Update the chat session.
     * Update Chat Session
     * @param param the request object
     */
    public updateChat(param: ChatApiUpdateChatRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.updateChat(param.chatId, param.chatUpdateDTO,  options).toPromise();
    }

}

import { ObservableChatRunsApi } from "./ObservableAPI.js";
import { ChatRunsApiRequestFactory, ChatRunsApiResponseProcessor} from "../apis/ChatRunsApi.js";

export interface ChatRunsApiAdmitChatRunRequest {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatRunsApiadmitChatRun
     */
    chatId: string
    /**
     *
     * @type RunCreateDTO
     * @memberof ChatRunsApiadmitChatRun
     */
    runCreateDTO: RunCreateDTO
}

export interface ChatRunsApiCancelChatRunRequest {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatRunsApicancelChatRun
     */
    chatId: string
    /**
     * Run identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatRunsApicancelChatRun
     */
    runId: string
    /**
     *
     * @type RunCancelDTO
     * @memberof ChatRunsApicancelChatRun
     */
    runCancelDTO?: RunCancelDTO
}

export interface ChatRunsApiGetChatRunSnapshotRequest {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatRunsApigetChatRunSnapshot
     */
    chatId: string
    /**
     * Run identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatRunsApigetChatRunSnapshot
     */
    runId: string
}

export interface ChatRunsApiStreamChatRunEventsRequest {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatRunsApistreamChatRunEvents
     */
    chatId: string
    /**
     * Run identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatRunsApistreamChatRunEvents
     */
    runId: string
    /**
     *
     * Defaults to: undefined
     * @type string
     * @memberof ChatRunsApistreamChatRunEvents
     */
    afterSeq?: string
    /**
     *
     * Defaults to: undefined
     * @type string
     * @memberof ChatRunsApistreamChatRunEvents
     */
    lastEventID?: string
}

export class ObjectChatRunsApi {
    private api: ObservableChatRunsApi

    public constructor(configuration: Configuration, requestFactory?: ChatRunsApiRequestFactory, responseProcessor?: ChatRunsApiResponseProcessor) {
        this.api = new ObservableChatRunsApi(configuration, requestFactory, responseProcessor);
    }

    /**
     * Idempotently creates or returns a foreground chat run scoped by (chatId, generation, clientRequestId).
     * Admit durable foreground chat run
     * @param param the request object
     */
    public admitChatRunWithHttpInfo(param: ChatRunsApiAdmitChatRunRequest, options?: ConfigurationOptions): Promise<HttpInfo<RunAdmissionDTO>> {
        return this.api.admitChatRunWithHttpInfo(param.chatId, param.runCreateDTO,  options).toPromise();
    }

    /**
     * Idempotently creates or returns a foreground chat run scoped by (chatId, generation, clientRequestId).
     * Admit durable foreground chat run
     * @param param the request object
     */
    public admitChatRun(param: ChatRunsApiAdmitChatRunRequest, options?: ConfigurationOptions): Promise<RunAdmissionDTO> {
        return this.api.admitChatRun(param.chatId, param.runCreateDTO,  options).toPromise();
    }

    /**
     * Requests idempotent cancellation fenced by expectedTargetVersion.
     * Cooperatively cancel a durable chat run
     * @param param the request object
     */
    public cancelChatRunWithHttpInfo(param: ChatRunsApiCancelChatRunRequest, options?: ConfigurationOptions): Promise<HttpInfo<RunSnapshotDTO>> {
        return this.api.cancelChatRunWithHttpInfo(param.chatId, param.runId, param.runCancelDTO,  options).toPromise();
    }

    /**
     * Requests idempotent cancellation fenced by expectedTargetVersion.
     * Cooperatively cancel a durable chat run
     * @param param the request object
     */
    public cancelChatRun(param: ChatRunsApiCancelChatRunRequest, options?: ConfigurationOptions): Promise<RunSnapshotDTO> {
        return this.api.cancelChatRun(param.chatId, param.runId, param.runCancelDTO,  options).toPromise();
    }

    /**
     * Returns the current durable state, sequence cursor, and result pointer of a chat run.
     * Get durable chat run snapshot
     * @param param the request object
     */
    public getChatRunSnapshotWithHttpInfo(param: ChatRunsApiGetChatRunSnapshotRequest, options?: ConfigurationOptions): Promise<HttpInfo<RunSnapshotDTO>> {
        return this.api.getChatRunSnapshotWithHttpInfo(param.chatId, param.runId,  options).toPromise();
    }

    /**
     * Returns the current durable state, sequence cursor, and result pointer of a chat run.
     * Get durable chat run snapshot
     * @param param the request object
     */
    public getChatRunSnapshot(param: ChatRunsApiGetChatRunSnapshotRequest, options?: ConfigurationOptions): Promise<RunSnapshotDTO> {
        return this.api.getChatRunSnapshot(param.chatId, param.runId,  options).toPromise();
    }

    /**
     * Replays durable checkpoints after afterSeq/Last-Event-ID and tails live deltas via Redis with zero MySQL polling.
     * Subscribe to durable chat run v2 SSE stream
     * @param param the request object
     */
    public streamChatRunEventsWithHttpInfo(param: ChatRunsApiStreamChatRunEventsRequest, options?: ConfigurationOptions): Promise<HttpInfo<SseEmitter>> {
        return this.api.streamChatRunEventsWithHttpInfo(param.chatId, param.runId, param.afterSeq, param.lastEventID,  options).toPromise();
    }

    /**
     * Replays durable checkpoints after afterSeq/Last-Event-ID and tails live deltas via Redis with zero MySQL polling.
     * Subscribe to durable chat run v2 SSE stream
     * @param param the request object
     */
    public streamChatRunEvents(param: ChatRunsApiStreamChatRunEventsRequest, options?: ConfigurationOptions): Promise<SseEmitter> {
        return this.api.streamChatRunEvents(param.chatId, param.runId, param.afterSeq, param.lastEventID,  options).toPromise();
    }

}

import { ObservableChatTasksApi } from "./ObservableAPI.js";
import { ChatTasksApiRequestFactory, ChatTasksApiResponseProcessor} from "../apis/ChatTasksApi.js";

export interface ChatTasksApiCreateChatTaskRequest {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatTasksApicreateChatTask
     */
    chatId: string
    /**
     *
     * @type TaskCreateDTO
     * @memberof ChatTasksApicreateChatTask
     */
    taskCreateDTO: TaskCreateDTO
}

export interface ChatTasksApiDecideChatTaskToolApprovalRequest {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatTasksApidecideChatTaskToolApproval
     */
    chatId: string
    /**
     * Task run identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatTasksApidecideChatTaskToolApproval
     */
    runId: string
    /**
     * Tool call identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatTasksApidecideChatTaskToolApproval
     */
    toolCallId: string
    /**
     *
     * @type ToolApprovalDecisionDTO
     * @memberof ChatTasksApidecideChatTaskToolApproval
     */
    toolApprovalDecisionDTO: ToolApprovalDecisionDTO
}

export interface ChatTasksApiRetargetChatTaskRequest {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatTasksApiretargetChatTask
     */
    chatId: string
    /**
     * Task run identifier
     * Defaults to: undefined
     * @type string
     * @memberof ChatTasksApiretargetChatTask
     */
    runId: string
    /**
     *
     * @type TaskRetargetDTO
     * @memberof ChatTasksApiretargetChatTask
     */
    taskRetargetDTO: TaskRetargetDTO
}

export class ObjectChatTasksApi {
    private api: ObservableChatTasksApi

    public constructor(configuration: Configuration, requestFactory?: ChatTasksApiRequestFactory, responseProcessor?: ChatTasksApiResponseProcessor) {
        this.api = new ObservableChatTasksApi(configuration, requestFactory, responseProcessor);
    }

    /**
     * Idempotently admits a detached TASK run and signals workers immediately via TaskWakeupBus.
     * Create detached background task
     * @param param the request object
     */
    public createChatTaskWithHttpInfo(param: ChatTasksApiCreateChatTaskRequest, options?: ConfigurationOptions): Promise<HttpInfo<TaskDTO>> {
        return this.api.createChatTaskWithHttpInfo(param.chatId, param.taskCreateDTO,  options).toPromise();
    }

    /**
     * Idempotently admits a detached TASK run and signals workers immediately via TaskWakeupBus.
     * Create detached background task
     * @param param the request object
     */
    public createChatTask(param: ChatTasksApiCreateChatTaskRequest, options?: ConfigurationOptions): Promise<TaskDTO> {
        return this.api.createChatTask(param.chatId, param.taskCreateDTO,  options).toPromise();
    }

    /**
     * Verifies owner, scope generation, targetVersion, approvalHash, and expiry; resumes task when cleared.
     * Approve or reject a paused task tool call
     * @param param the request object
     */
    public decideChatTaskToolApprovalWithHttpInfo(param: ChatTasksApiDecideChatTaskToolApprovalRequest, options?: ConfigurationOptions): Promise<HttpInfo<ToolApprovalDTO>> {
        return this.api.decideChatTaskToolApprovalWithHttpInfo(param.chatId, param.runId, param.toolCallId, param.toolApprovalDecisionDTO,  options).toPromise();
    }

    /**
     * Verifies owner, scope generation, targetVersion, approvalHash, and expiry; resumes task when cleared.
     * Approve or reject a paused task tool call
     * @param param the request object
     */
    public decideChatTaskToolApproval(param: ChatTasksApiDecideChatTaskToolApprovalRequest, options?: ConfigurationOptions): Promise<ToolApprovalDTO> {
        return this.api.decideChatTaskToolApproval(param.chatId, param.runId, param.toolCallId, param.toolApprovalDecisionDTO,  options).toPromise();
    }

    /**
     * Atomically increments targetVersion, supersedes older deliveries/pending calls, and wakes workers.
     * Retarget an active background task
     * @param param the request object
     */
    public retargetChatTaskWithHttpInfo(param: ChatTasksApiRetargetChatTaskRequest, options?: ConfigurationOptions): Promise<HttpInfo<TaskDTO>> {
        return this.api.retargetChatTaskWithHttpInfo(param.chatId, param.runId, param.taskRetargetDTO,  options).toPromise();
    }

    /**
     * Atomically increments targetVersion, supersedes older deliveries/pending calls, and wakes workers.
     * Retarget an active background task
     * @param param the request object
     */
    public retargetChatTask(param: ChatTasksApiRetargetChatTaskRequest, options?: ConfigurationOptions): Promise<TaskDTO> {
        return this.api.retargetChatTask(param.chatId, param.runId, param.taskRetargetDTO,  options).toPromise();
    }

}

import { ObservableConnectorApi } from "./ObservableAPI.js";
import { ConnectorApiRequestFactory, ConnectorApiResponseProcessor} from "../apis/ConnectorApi.js";

export interface ConnectorApiCreateConnectorRequest {
    /**
     *
     * @type ConnectorWriteDTO
     * @memberof ConnectorApicreateConnector
     */
    connectorWriteDTO: ConnectorWriteDTO
}

export interface ConnectorApiDeleteConnectorRequest {
    /**
     *
     * Defaults to: undefined
     * @type string
     * @memberof ConnectorApideleteConnector
     */
    connectorId: string
    /**
     *
     * Defaults to: undefined
     * @type string
     * @memberof ConnectorApideleteConnector
     */
    expectedRevision: string
}

export interface ConnectorApiGetConnectorRequest {
    /**
     *
     * Defaults to: undefined
     * @type string
     * @memberof ConnectorApigetConnector
     */
    connectorId: string
}

export interface ConnectorApiListConnectorsRequest {
}

export interface ConnectorApiTestConnectorRequest {
    /**
     *
     * Defaults to: undefined
     * @type string
     * @memberof ConnectorApitestConnector
     */
    connectorId: string
    /**
     *
     * Defaults to: undefined
     * @type string
     * @memberof ConnectorApitestConnector
     */
    expectedRevision: string
}

export interface ConnectorApiUpdateConnectorRequest {
    /**
     *
     * Defaults to: undefined
     * @type string
     * @memberof ConnectorApiupdateConnector
     */
    connectorId: string
    /**
     *
     * @type ConnectorWriteDTO
     * @memberof ConnectorApiupdateConnector
     */
    connectorWriteDTO: ConnectorWriteDTO
}

export class ObjectConnectorApi {
    private api: ObservableConnectorApi

    public constructor(configuration: Configuration, requestFactory?: ConnectorApiRequestFactory, responseProcessor?: ConnectorApiResponseProcessor) {
        this.api = new ObservableConnectorApi(configuration, requestFactory, responseProcessor);
    }

    /**
     * Validates syntax and stores encrypted header values without contacting the endpoint. Public address checks run before network use.
     * Create My Connector
     * @param param the request object
     */
    public createConnectorWithHttpInfo(param: ConnectorApiCreateConnectorRequest, options?: ConfigurationOptions): Promise<HttpInfo<ConnectorDetailsDTO>> {
        return this.api.createConnectorWithHttpInfo(param.connectorWriteDTO,  options).toPromise();
    }

    /**
     * Validates syntax and stores encrypted header values without contacting the endpoint. Public address checks run before network use.
     * Create My Connector
     * @param param the request object
     */
    public createConnector(param: ConnectorApiCreateConnectorRequest, options?: ConfigurationOptions): Promise<ConnectorDetailsDTO> {
        return this.api.createConnector(param.connectorWriteDTO,  options).toPromise();
    }

    /**
     * Delete My Connector
     * @param param the request object
     */
    public deleteConnectorWithHttpInfo(param: ConnectorApiDeleteConnectorRequest, options?: ConfigurationOptions): Promise<HttpInfo<void>> {
        return this.api.deleteConnectorWithHttpInfo(param.connectorId, param.expectedRevision,  options).toPromise();
    }

    /**
     * Delete My Connector
     * @param param the request object
     */
    public deleteConnector(param: ConnectorApiDeleteConnectorRequest, options?: ConfigurationOptions): Promise<void> {
        return this.api.deleteConnector(param.connectorId, param.expectedRevision,  options).toPromise();
    }

    /**
     * Returns metadata and header names, never header values.
     * Get My Connector
     * @param param the request object
     */
    public getConnectorWithHttpInfo(param: ConnectorApiGetConnectorRequest, options?: ConfigurationOptions): Promise<HttpInfo<ConnectorDetailsDTO>> {
        return this.api.getConnectorWithHttpInfo(param.connectorId,  options).toPromise();
    }

    /**
     * Returns metadata and header names, never header values.
     * Get My Connector
     * @param param the request object
     */
    public getConnector(param: ConnectorApiGetConnectorRequest, options?: ConfigurationOptions): Promise<ConnectorDetailsDTO> {
        return this.api.getConnector(param.connectorId,  options).toPromise();
    }

    /**
     * List My Connectors
     * @param param the request object
     */
    public listConnectorsWithHttpInfo(param: ConnectorApiListConnectorsRequest = {}, options?: ConfigurationOptions): Promise<HttpInfo<Array<ConnectorDetailsDTO>>> {
        return this.api.listConnectorsWithHttpInfo( options).toPromise();
    }

    /**
     * List My Connectors
     * @param param the request object
     */
    public listConnectors(param: ConnectorApiListConnectorsRequest = {}, options?: ConfigurationOptions): Promise<Array<ConnectorDetailsDTO>> {
        return this.api.listConnectors( options).toPromise();
    }

    /**
     * Initialize an owned HTTP or SSE MCP server and list its tools without executing any tool. Private addresses and redirects are rejected. The stored configuration revision must match.
     * Test My Connector
     * @param param the request object
     */
    public testConnectorWithHttpInfo(param: ConnectorApiTestConnectorRequest, options?: ConfigurationOptions): Promise<HttpInfo<ConnectorTestDTO>> {
        return this.api.testConnectorWithHttpInfo(param.connectorId, param.expectedRevision,  options).toPromise();
    }

    /**
     * Initialize an owned HTTP or SSE MCP server and list its tools without executing any tool. Private addresses and redirects are rejected. The stored configuration revision must match.
     * Test My Connector
     * @param param the request object
     */
    public testConnector(param: ConnectorApiTestConnectorRequest, options?: ConfigurationOptions): Promise<ConnectorTestDTO> {
        return this.api.testConnector(param.connectorId, param.expectedRevision,  options).toPromise();
    }

    /**
     * Replaces an expected revision. Explicitly retain unchanged header names; retained credentials cannot move to another origin.
     * Update My Connector
     * @param param the request object
     */
    public updateConnectorWithHttpInfo(param: ConnectorApiUpdateConnectorRequest, options?: ConfigurationOptions): Promise<HttpInfo<ConnectorDetailsDTO>> {
        return this.api.updateConnectorWithHttpInfo(param.connectorId, param.connectorWriteDTO,  options).toPromise();
    }

    /**
     * Replaces an expected revision. Explicitly retain unchanged header names; retained credentials cannot move to another origin.
     * Update My Connector
     * @param param the request object
     */
    public updateConnector(param: ConnectorApiUpdateConnectorRequest, options?: ConfigurationOptions): Promise<ConnectorDetailsDTO> {
        return this.api.updateConnector(param.connectorId, param.connectorWriteDTO,  options).toPromise();
    }

}

import { ObservableEncryptionManagerForAdminApi } from "./ObservableAPI.js";
import { EncryptionManagerForAdminApiRequestFactory, EncryptionManagerForAdminApiResponseProcessor} from "../apis/EncryptionManagerForAdminApi.js";

export interface EncryptionManagerForAdminApiEncryptTextRequest {
    /**
     * Text to be encrypted
     * Defaults to: undefined
     * @type string
     * @memberof EncryptionManagerForAdminApiencryptText
     */
    text: string
}

export class ObjectEncryptionManagerForAdminApi {
    private api: ObservableEncryptionManagerForAdminApi

    public constructor(configuration: Configuration, requestFactory?: EncryptionManagerForAdminApiRequestFactory, responseProcessor?: EncryptionManagerForAdminApiResponseProcessor) {
        this.api = new ObservableEncryptionManagerForAdminApi(configuration, requestFactory, responseProcessor);
    }

    /**
     * Encrypt a piece of text with the built-in key.
     * Encrypt Text
     * @param param the request object
     */
    public encryptTextWithHttpInfo(param: EncryptionManagerForAdminApiEncryptTextRequest, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.encryptTextWithHttpInfo(param.text,  options).toPromise();
    }

    /**
     * Encrypt a piece of text with the built-in key.
     * Encrypt Text
     * @param param the request object
     */
    public encryptText(param: EncryptionManagerForAdminApiEncryptTextRequest, options?: ConfigurationOptions): Promise<string> {
        return this.api.encryptText(param.text,  options).toPromise();
    }

}

import { ObservableInteractiveStatisticsApi } from "./ObservableAPI.js";
import { InteractiveStatisticsApiRequestFactory, InteractiveStatisticsApiResponseProcessor} from "../apis/InteractiveStatisticsApi.js";

export interface InteractiveStatisticsApiAddStatisticRequest {
    /**
     * Info type: prompt | agent | plugin | character
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApiaddStatistic
     */
    infoType: string
    /**
     * Unique resource identifier
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApiaddStatistic
     */
    infoId: string
    /**
     * Statistics type: view_count | refer_count | recommend_count | score
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApiaddStatistic
     */
    statsType: string
    /**
     * Delta in statistical value
     * Defaults to: undefined
     * @type number
     * @memberof InteractiveStatisticsApiaddStatistic
     */
    delta: number
}

export interface InteractiveStatisticsApiGetScoreRequest {
    /**
     * Info type: prompt | agent | plugin | character
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApigetScore
     */
    infoType: string
    /**
     * Unique resource identifier
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApigetScore
     */
    infoId: string
}

export interface InteractiveStatisticsApiGetStatisticRequest {
    /**
     * Info type: prompt | agent | plugin | character
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApigetStatistic
     */
    infoType: string
    /**
     * Unique resource identifier
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApigetStatistic
     */
    infoId: string
    /**
     * Statistics type: view_count | refer_count | recommend_count | score
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApigetStatistic
     */
    statsType: string
}

export interface InteractiveStatisticsApiGetStatisticsRequest {
    /**
     * Info type: prompt | agent | plugin | character
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApigetStatistics
     */
    infoType: string
    /**
     * Unique resource identifier
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApigetStatistics
     */
    infoId: string
}

export interface InteractiveStatisticsApiIncreaseStatisticRequest {
    /**
     * Info type: prompt | agent | plugin | character
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApiincreaseStatistic
     */
    infoType: string
    /**
     * Unique resource identifier
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApiincreaseStatistic
     */
    infoId: string
    /**
     * Statistics type: view_count | refer_count | recommend_count | score
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApiincreaseStatistic
     */
    statsType: string
}

export interface InteractiveStatisticsApiListAgentsByStatisticRequest {
    /**
     * Statistics type: view_count | refer_count | recommend_count | score
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistAgentsByStatistic
     */
    statsType: string
    /**
     * Maximum quantity
     * Defaults to: undefined
     * @type number
     * @memberof InteractiveStatisticsApilistAgentsByStatistic
     */
    pageSize: number
    /**
     * Current page number
     * Defaults to: undefined
     * @type number
     * @memberof InteractiveStatisticsApilistAgentsByStatistic
     */
    pageNum: number
    /**
     * Default is descending order, set asc&#x3D;1 for ascending order
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistAgentsByStatistic
     */
    asc?: string
}

export interface InteractiveStatisticsApiListAgentsByStatistic1Request {
    /**
     * Statistics type: view_count | refer_count | recommend_count | score
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistAgentsByStatistic1
     */
    statsType: string
    /**
     * Maximum quantity
     * Defaults to: undefined
     * @type number
     * @memberof InteractiveStatisticsApilistAgentsByStatistic1
     */
    pageSize: number
    /**
     * Default is descending order, set asc&#x3D;1 for ascending order
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistAgentsByStatistic1
     */
    asc?: string
}

export interface InteractiveStatisticsApiListAgentsByStatistic2Request {
    /**
     * Statistics type: view_count | refer_count | recommend_count | score
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistAgentsByStatistic2
     */
    statsType: string
    /**
     * Default is descending order, set asc&#x3D;1 for ascending order
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistAgentsByStatistic2
     */
    asc?: string
}

export interface InteractiveStatisticsApiListCharactersByStatisticRequest {
    /**
     * Statistics type: view_count | refer_count | recommend_count | score
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistCharactersByStatistic
     */
    statsType: string
    /**
     * Maximum quantity
     * Defaults to: undefined
     * @type number
     * @memberof InteractiveStatisticsApilistCharactersByStatistic
     */
    pageSize: number
    /**
     * Current page number
     * Defaults to: undefined
     * @type number
     * @memberof InteractiveStatisticsApilistCharactersByStatistic
     */
    pageNum: number
    /**
     * Default is descending order, set asc&#x3D;1 for ascending order
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistCharactersByStatistic
     */
    asc?: string
}

export interface InteractiveStatisticsApiListCharactersByStatistic1Request {
    /**
     * Statistics type: view_count | refer_count | recommend_count | score
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistCharactersByStatistic1
     */
    statsType: string
    /**
     * Maximum quantity
     * Defaults to: undefined
     * @type number
     * @memberof InteractiveStatisticsApilistCharactersByStatistic1
     */
    pageSize: number
    /**
     * Default is descending order, set asc&#x3D;1 for ascending order
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistCharactersByStatistic1
     */
    asc?: string
}

export interface InteractiveStatisticsApiListCharactersByStatistic2Request {
    /**
     * Statistics type: view_count | refer_count | recommend_count | score
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistCharactersByStatistic2
     */
    statsType: string
    /**
     * Default is descending order, set asc&#x3D;1 for ascending order
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistCharactersByStatistic2
     */
    asc?: string
}

export interface InteractiveStatisticsApiListHotTagsRequest {
    /**
     * Info type: prompt | agent | plugin | character
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistHotTags
     */
    infoType: string
    /**
     * Maximum quantity
     * Defaults to: undefined
     * @type number
     * @memberof InteractiveStatisticsApilistHotTags
     */
    pageSize: number
    /**
     * Key word
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistHotTags
     */
    text?: string
}

export interface InteractiveStatisticsApiListPluginsByStatisticRequest {
    /**
     * Statistics type: view_count | refer_count | recommend_count | score
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistPluginsByStatistic
     */
    statsType: string
    /**
     * Maximum quantity
     * Defaults to: undefined
     * @type number
     * @memberof InteractiveStatisticsApilistPluginsByStatistic
     */
    pageSize: number
    /**
     * Current page number
     * Defaults to: undefined
     * @type number
     * @memberof InteractiveStatisticsApilistPluginsByStatistic
     */
    pageNum: number
    /**
     * Default is descending order, set asc&#x3D;1 for ascending order
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistPluginsByStatistic
     */
    asc?: string
}

export interface InteractiveStatisticsApiListPluginsByStatistic1Request {
    /**
     * Statistics type: view_count | refer_count | recommend_count | score
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistPluginsByStatistic1
     */
    statsType: string
    /**
     * Maximum quantity
     * Defaults to: undefined
     * @type number
     * @memberof InteractiveStatisticsApilistPluginsByStatistic1
     */
    pageSize: number
    /**
     * Default is descending order, set asc&#x3D;1 for ascending order
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistPluginsByStatistic1
     */
    asc?: string
}

export interface InteractiveStatisticsApiListPluginsByStatistic2Request {
    /**
     * Statistics type: view_count | refer_count | recommend_count | score
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistPluginsByStatistic2
     */
    statsType: string
    /**
     * Default is descending order, set asc&#x3D;1 for ascending order
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistPluginsByStatistic2
     */
    asc?: string
}

export interface InteractiveStatisticsApiListPromptsByStatisticRequest {
    /**
     * Statistics type: view_count | refer_count | recommend_count | score
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistPromptsByStatistic
     */
    statsType: string
    /**
     * Maximum quantity
     * Defaults to: undefined
     * @type number
     * @memberof InteractiveStatisticsApilistPromptsByStatistic
     */
    pageSize: number
    /**
     * Current page number
     * Defaults to: undefined
     * @type number
     * @memberof InteractiveStatisticsApilistPromptsByStatistic
     */
    pageNum: number
    /**
     * Default is descending order, set asc&#x3D;1 for ascending order
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistPromptsByStatistic
     */
    asc?: string
}

export interface InteractiveStatisticsApiListPromptsByStatistic1Request {
    /**
     * Statistics type: view_count | refer_count | recommend_count | score
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistPromptsByStatistic1
     */
    statsType: string
    /**
     * Maximum quantity
     * Defaults to: undefined
     * @type number
     * @memberof InteractiveStatisticsApilistPromptsByStatistic1
     */
    pageSize: number
    /**
     * Default is descending order, set asc&#x3D;1 for ascending order
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistPromptsByStatistic1
     */
    asc?: string
}

export interface InteractiveStatisticsApiListPromptsByStatistic2Request {
    /**
     * Statistics type: view_count | refer_count | recommend_count | score
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistPromptsByStatistic2
     */
    statsType: string
    /**
     * Default is descending order, set asc&#x3D;1 for ascending order
     * Defaults to: undefined
     * @type string
     * @memberof InteractiveStatisticsApilistPromptsByStatistic2
     */
    asc?: string
}

export class ObjectInteractiveStatisticsApi {
    private api: ObservableInteractiveStatisticsApi

    public constructor(configuration: Configuration, requestFactory?: InteractiveStatisticsApiRequestFactory, responseProcessor?: InteractiveStatisticsApiResponseProcessor) {
        this.api = new ObservableInteractiveStatisticsApi(configuration, requestFactory, responseProcessor);
    }

    /**
     * Add the statistics of the corresponding metrics of the corresponding resources. The increment can be negative. Return the latest statistics.
     * Add Statistics
     * @param param the request object
     */
    public addStatisticWithHttpInfo(param: InteractiveStatisticsApiAddStatisticRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.addStatisticWithHttpInfo(param.infoType, param.infoId, param.statsType, param.delta,  options).toPromise();
    }

    /**
     * Add the statistics of the corresponding metrics of the corresponding resources. The increment can be negative. Return the latest statistics.
     * Add Statistics
     * @param param the request object
     */
    public addStatistic(param: InteractiveStatisticsApiAddStatisticRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.addStatistic(param.infoType, param.infoId, param.statsType, param.delta,  options).toPromise();
    }

    /**
     * Get the current user\'s score for the corresponding resource.
     * Get Score for Resource
     * @param param the request object
     */
    public getScoreWithHttpInfo(param: InteractiveStatisticsApiGetScoreRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.getScoreWithHttpInfo(param.infoType, param.infoId,  options).toPromise();
    }

    /**
     * Get the current user\'s score for the corresponding resource.
     * Get Score for Resource
     * @param param the request object
     */
    public getScore(param: InteractiveStatisticsApiGetScoreRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.getScore(param.infoType, param.infoId,  options).toPromise();
    }

    /**
     * Get the statistics of the corresponding metrics of the corresponding resources.
     * Get Statistics
     * @param param the request object
     */
    public getStatisticWithHttpInfo(param: InteractiveStatisticsApiGetStatisticRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.getStatisticWithHttpInfo(param.infoType, param.infoId, param.statsType,  options).toPromise();
    }

    /**
     * Get the statistics of the corresponding metrics of the corresponding resources.
     * Get Statistics
     * @param param the request object
     */
    public getStatistic(param: InteractiveStatisticsApiGetStatisticRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.getStatistic(param.infoType, param.infoId, param.statsType,  options).toPromise();
    }

    /**
     * Get all statistics of the corresponding resources.
     * Get All Statistics
     * @param param the request object
     */
    public getStatisticsWithHttpInfo(param: InteractiveStatisticsApiGetStatisticsRequest, options?: ConfigurationOptions): Promise<HttpInfo<InteractiveStatsDTO>> {
        return this.api.getStatisticsWithHttpInfo(param.infoType, param.infoId,  options).toPromise();
    }

    /**
     * Get all statistics of the corresponding resources.
     * Get All Statistics
     * @param param the request object
     */
    public getStatistics(param: InteractiveStatisticsApiGetStatisticsRequest, options?: ConfigurationOptions): Promise<InteractiveStatsDTO> {
        return this.api.getStatistics(param.infoType, param.infoId,  options).toPromise();
    }

    /**
     * Increase the statistics of the corresponding metrics of the corresponding resources by one. Return the latest statistics.
     * Increase Statistics
     * @param param the request object
     */
    public increaseStatisticWithHttpInfo(param: InteractiveStatisticsApiIncreaseStatisticRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.increaseStatisticWithHttpInfo(param.infoType, param.infoId, param.statsType,  options).toPromise();
    }

    /**
     * Increase the statistics of the corresponding metrics of the corresponding resources by one. Return the latest statistics.
     * Increase Statistics
     * @param param the request object
     */
    public increaseStatistic(param: InteractiveStatisticsApiIncreaseStatisticRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.increaseStatistic(param.infoType, param.infoId, param.statsType,  options).toPromise();
    }

    /**
     * List agents based on statistics, including interactive statistical data.
     * List Agents by Statistics
     * @param param the request object
     */
    public listAgentsByStatisticWithHttpInfo(param: InteractiveStatisticsApiListAgentsByStatisticRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<AgentSummaryStatsDTO>>> {
        return this.api.listAgentsByStatisticWithHttpInfo(param.statsType, param.pageSize, param.pageNum, param.asc,  options).toPromise();
    }

    /**
     * List agents based on statistics, including interactive statistical data.
     * List Agents by Statistics
     * @param param the request object
     */
    public listAgentsByStatistic(param: InteractiveStatisticsApiListAgentsByStatisticRequest, options?: ConfigurationOptions): Promise<Array<AgentSummaryStatsDTO>> {
        return this.api.listAgentsByStatistic(param.statsType, param.pageSize, param.pageNum, param.asc,  options).toPromise();
    }

    /**
     * List agents based on statistics, including interactive statistical data.
     * List Agents by Statistics
     * @param param the request object
     */
    public listAgentsByStatistic1WithHttpInfo(param: InteractiveStatisticsApiListAgentsByStatistic1Request, options?: ConfigurationOptions): Promise<HttpInfo<Array<AgentSummaryStatsDTO>>> {
        return this.api.listAgentsByStatistic1WithHttpInfo(param.statsType, param.pageSize, param.asc,  options).toPromise();
    }

    /**
     * List agents based on statistics, including interactive statistical data.
     * List Agents by Statistics
     * @param param the request object
     */
    public listAgentsByStatistic1(param: InteractiveStatisticsApiListAgentsByStatistic1Request, options?: ConfigurationOptions): Promise<Array<AgentSummaryStatsDTO>> {
        return this.api.listAgentsByStatistic1(param.statsType, param.pageSize, param.asc,  options).toPromise();
    }

    /**
     * List agents based on statistics, including interactive statistical data.
     * List Agents by Statistics
     * @param param the request object
     */
    public listAgentsByStatistic2WithHttpInfo(param: InteractiveStatisticsApiListAgentsByStatistic2Request, options?: ConfigurationOptions): Promise<HttpInfo<Array<AgentSummaryStatsDTO>>> {
        return this.api.listAgentsByStatistic2WithHttpInfo(param.statsType, param.asc,  options).toPromise();
    }

    /**
     * List agents based on statistics, including interactive statistical data.
     * List Agents by Statistics
     * @param param the request object
     */
    public listAgentsByStatistic2(param: InteractiveStatisticsApiListAgentsByStatistic2Request, options?: ConfigurationOptions): Promise<Array<AgentSummaryStatsDTO>> {
        return this.api.listAgentsByStatistic2(param.statsType, param.asc,  options).toPromise();
    }

    /**
     * List characters based on statistics, including interactive statistical data.
     * List Characters by Statistics
     * @param param the request object
     */
    public listCharactersByStatisticWithHttpInfo(param: InteractiveStatisticsApiListCharactersByStatisticRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<CharacterSummaryStatsDTO>>> {
        return this.api.listCharactersByStatisticWithHttpInfo(param.statsType, param.pageSize, param.pageNum, param.asc,  options).toPromise();
    }

    /**
     * List characters based on statistics, including interactive statistical data.
     * List Characters by Statistics
     * @param param the request object
     */
    public listCharactersByStatistic(param: InteractiveStatisticsApiListCharactersByStatisticRequest, options?: ConfigurationOptions): Promise<Array<CharacterSummaryStatsDTO>> {
        return this.api.listCharactersByStatistic(param.statsType, param.pageSize, param.pageNum, param.asc,  options).toPromise();
    }

    /**
     * List characters based on statistics, including interactive statistical data.
     * List Characters by Statistics
     * @param param the request object
     */
    public listCharactersByStatistic1WithHttpInfo(param: InteractiveStatisticsApiListCharactersByStatistic1Request, options?: ConfigurationOptions): Promise<HttpInfo<Array<CharacterSummaryStatsDTO>>> {
        return this.api.listCharactersByStatistic1WithHttpInfo(param.statsType, param.pageSize, param.asc,  options).toPromise();
    }

    /**
     * List characters based on statistics, including interactive statistical data.
     * List Characters by Statistics
     * @param param the request object
     */
    public listCharactersByStatistic1(param: InteractiveStatisticsApiListCharactersByStatistic1Request, options?: ConfigurationOptions): Promise<Array<CharacterSummaryStatsDTO>> {
        return this.api.listCharactersByStatistic1(param.statsType, param.pageSize, param.asc,  options).toPromise();
    }

    /**
     * List characters based on statistics, including interactive statistical data.
     * List Characters by Statistics
     * @param param the request object
     */
    public listCharactersByStatistic2WithHttpInfo(param: InteractiveStatisticsApiListCharactersByStatistic2Request, options?: ConfigurationOptions): Promise<HttpInfo<Array<CharacterSummaryStatsDTO>>> {
        return this.api.listCharactersByStatistic2WithHttpInfo(param.statsType, param.asc,  options).toPromise();
    }

    /**
     * List characters based on statistics, including interactive statistical data.
     * List Characters by Statistics
     * @param param the request object
     */
    public listCharactersByStatistic2(param: InteractiveStatisticsApiListCharactersByStatistic2Request, options?: ConfigurationOptions): Promise<Array<CharacterSummaryStatsDTO>> {
        return this.api.listCharactersByStatistic2(param.statsType, param.asc,  options).toPromise();
    }

    /**
     * Get popular tags for a specified info type.
     * Hot Tags
     * @param param the request object
     */
    public listHotTagsWithHttpInfo(param: InteractiveStatisticsApiListHotTagsRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<HotTagDTO>>> {
        return this.api.listHotTagsWithHttpInfo(param.infoType, param.pageSize, param.text,  options).toPromise();
    }

    /**
     * Get popular tags for a specified info type.
     * Hot Tags
     * @param param the request object
     */
    public listHotTags(param: InteractiveStatisticsApiListHotTagsRequest, options?: ConfigurationOptions): Promise<Array<HotTagDTO>> {
        return this.api.listHotTags(param.infoType, param.pageSize, param.text,  options).toPromise();
    }

    /**
     * List plugins based on statistics, including interactive statistical data.
     * List Plugins by Statistics
     * @param param the request object
     */
    public listPluginsByStatisticWithHttpInfo(param: InteractiveStatisticsApiListPluginsByStatisticRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<PluginSummaryStatsDTO>>> {
        return this.api.listPluginsByStatisticWithHttpInfo(param.statsType, param.pageSize, param.pageNum, param.asc,  options).toPromise();
    }

    /**
     * List plugins based on statistics, including interactive statistical data.
     * List Plugins by Statistics
     * @param param the request object
     */
    public listPluginsByStatistic(param: InteractiveStatisticsApiListPluginsByStatisticRequest, options?: ConfigurationOptions): Promise<Array<PluginSummaryStatsDTO>> {
        return this.api.listPluginsByStatistic(param.statsType, param.pageSize, param.pageNum, param.asc,  options).toPromise();
    }

    /**
     * List plugins based on statistics, including interactive statistical data.
     * List Plugins by Statistics
     * @param param the request object
     */
    public listPluginsByStatistic1WithHttpInfo(param: InteractiveStatisticsApiListPluginsByStatistic1Request, options?: ConfigurationOptions): Promise<HttpInfo<Array<PluginSummaryStatsDTO>>> {
        return this.api.listPluginsByStatistic1WithHttpInfo(param.statsType, param.pageSize, param.asc,  options).toPromise();
    }

    /**
     * List plugins based on statistics, including interactive statistical data.
     * List Plugins by Statistics
     * @param param the request object
     */
    public listPluginsByStatistic1(param: InteractiveStatisticsApiListPluginsByStatistic1Request, options?: ConfigurationOptions): Promise<Array<PluginSummaryStatsDTO>> {
        return this.api.listPluginsByStatistic1(param.statsType, param.pageSize, param.asc,  options).toPromise();
    }

    /**
     * List plugins based on statistics, including interactive statistical data.
     * List Plugins by Statistics
     * @param param the request object
     */
    public listPluginsByStatistic2WithHttpInfo(param: InteractiveStatisticsApiListPluginsByStatistic2Request, options?: ConfigurationOptions): Promise<HttpInfo<Array<PluginSummaryStatsDTO>>> {
        return this.api.listPluginsByStatistic2WithHttpInfo(param.statsType, param.asc,  options).toPromise();
    }

    /**
     * List plugins based on statistics, including interactive statistical data.
     * List Plugins by Statistics
     * @param param the request object
     */
    public listPluginsByStatistic2(param: InteractiveStatisticsApiListPluginsByStatistic2Request, options?: ConfigurationOptions): Promise<Array<PluginSummaryStatsDTO>> {
        return this.api.listPluginsByStatistic2(param.statsType, param.asc,  options).toPromise();
    }

    /**
     * List prompts based on statistics, including interactive statistical data.
     * List Prompts by Statistics
     * @param param the request object
     */
    public listPromptsByStatisticWithHttpInfo(param: InteractiveStatisticsApiListPromptsByStatisticRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<PromptSummaryStatsDTO>>> {
        return this.api.listPromptsByStatisticWithHttpInfo(param.statsType, param.pageSize, param.pageNum, param.asc,  options).toPromise();
    }

    /**
     * List prompts based on statistics, including interactive statistical data.
     * List Prompts by Statistics
     * @param param the request object
     */
    public listPromptsByStatistic(param: InteractiveStatisticsApiListPromptsByStatisticRequest, options?: ConfigurationOptions): Promise<Array<PromptSummaryStatsDTO>> {
        return this.api.listPromptsByStatistic(param.statsType, param.pageSize, param.pageNum, param.asc,  options).toPromise();
    }

    /**
     * List prompts based on statistics, including interactive statistical data.
     * List Prompts by Statistics
     * @param param the request object
     */
    public listPromptsByStatistic1WithHttpInfo(param: InteractiveStatisticsApiListPromptsByStatistic1Request, options?: ConfigurationOptions): Promise<HttpInfo<Array<PromptSummaryStatsDTO>>> {
        return this.api.listPromptsByStatistic1WithHttpInfo(param.statsType, param.pageSize, param.asc,  options).toPromise();
    }

    /**
     * List prompts based on statistics, including interactive statistical data.
     * List Prompts by Statistics
     * @param param the request object
     */
    public listPromptsByStatistic1(param: InteractiveStatisticsApiListPromptsByStatistic1Request, options?: ConfigurationOptions): Promise<Array<PromptSummaryStatsDTO>> {
        return this.api.listPromptsByStatistic1(param.statsType, param.pageSize, param.asc,  options).toPromise();
    }

    /**
     * List prompts based on statistics, including interactive statistical data.
     * List Prompts by Statistics
     * @param param the request object
     */
    public listPromptsByStatistic2WithHttpInfo(param: InteractiveStatisticsApiListPromptsByStatistic2Request, options?: ConfigurationOptions): Promise<HttpInfo<Array<PromptSummaryStatsDTO>>> {
        return this.api.listPromptsByStatistic2WithHttpInfo(param.statsType, param.asc,  options).toPromise();
    }

    /**
     * List prompts based on statistics, including interactive statistical data.
     * List Prompts by Statistics
     * @param param the request object
     */
    public listPromptsByStatistic2(param: InteractiveStatisticsApiListPromptsByStatistic2Request, options?: ConfigurationOptions): Promise<Array<PromptSummaryStatsDTO>> {
        return this.api.listPromptsByStatistic2(param.statsType, param.asc,  options).toPromise();
    }

}

import { ObservableLiveChatApi } from "./ObservableAPI.js";
import { LiveChatApiRequestFactory, LiveChatApiResponseProcessor} from "../apis/LiveChatApi.js";

export interface LiveChatApiAdmitLiveSessionRequest {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof LiveChatApiadmitLiveSession
     */
    chatId: string
    /**
     *
     * @type LiveAdmissionRequestDTO
     * @memberof LiveChatApiadmitLiveSession
     */
    liveAdmissionRequestDTO: LiveAdmissionRequestDTO
}

export interface LiveChatApiControlLiveSessionRequest {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof LiveChatApicontrolLiveSession
     */
    chatId: string
    /**
     * Live session identifier
     * Defaults to: undefined
     * @type string
     * @memberof LiveChatApicontrolLiveSession
     */
    liveId: string
    /**
     *
     * @type LiveControlRequestDTO
     * @memberof LiveChatApicontrolLiveSession
     */
    liveControlRequestDTO: LiveControlRequestDTO
}

export interface LiveChatApiStreamLiveEventsRequest {
    /**
     * Chat session identifier
     * Defaults to: undefined
     * @type string
     * @memberof LiveChatApistreamLiveEvents
     */
    chatId: string
    /**
     * Live session identifier
     * Defaults to: undefined
     * @type string
     * @memberof LiveChatApistreamLiveEvents
     */
    liveId: string
    /**
     *
     * Defaults to: undefined
     * @type string
     * @memberof LiveChatApistreamLiveEvents
     */
    afterSeq?: string
    /**
     *
     * Defaults to: undefined
     * @type string
     * @memberof LiveChatApistreamLiveEvents
     */
    lastEventID?: string
}

export class ObjectLiveChatApi {
    private api: ObservableLiveChatApi

    public constructor(configuration: Configuration, requestFactory?: LiveChatApiRequestFactory, responseProcessor?: LiveChatApiResponseProcessor) {
        this.api = new ObservableLiveChatApi(configuration, requestFactory, responseProcessor);
    }

    /**
     * Resolves 4-tier same-provider credentials and creator trial quota, reserves bounded duration slice, and returns short-lived connection material (never long-lived API keys).
     * Admit realtime Live voice/video session
     * @param param the request object
     */
    public admitLiveSessionWithHttpInfo(param: LiveChatApiAdmitLiveSessionRequest, options?: ConfigurationOptions): Promise<HttpInfo<LiveAdmissionDTO>> {
        return this.api.admitLiveSessionWithHttpInfo(param.chatId, param.liveAdmissionRequestDTO,  options).toPromise();
    }

    /**
     * Resolves 4-tier same-provider credentials and creator trial quota, reserves bounded duration slice, and returns short-lived connection material (never long-lived API keys).
     * Admit realtime Live voice/video session
     * @param param the request object
     */
    public admitLiveSession(param: LiveChatApiAdmitLiveSessionRequest, options?: ConfigurationOptions): Promise<LiveAdmissionDTO> {
        return this.api.admitLiveSession(param.chatId, param.liveAdmissionRequestDTO,  options).toPromise();
    }

    /**
     * Executes an independent control command: stopPlayback, cancelTask, modifyTask, mute, video, screen, or close.
     * Control realtime Live session
     * @param param the request object
     */
    public controlLiveSessionWithHttpInfo(param: LiveChatApiControlLiveSessionRequest, options?: ConfigurationOptions): Promise<HttpInfo<LiveControlAckDTO>> {
        return this.api.controlLiveSessionWithHttpInfo(param.chatId, param.liveId, param.liveControlRequestDTO,  options).toPromise();
    }

    /**
     * Executes an independent control command: stopPlayback, cancelTask, modifyTask, mute, video, screen, or close.
     * Control realtime Live session
     * @param param the request object
     */
    public controlLiveSession(param: LiveChatApiControlLiveSessionRequest, options?: ConfigurationOptions): Promise<LiveControlAckDTO> {
        return this.api.controlLiveSession(param.chatId, param.liveId, param.liveControlRequestDTO,  options).toPromise();
    }

    /**
     * Streams Live application metadata events (including live.quota_warning and live.quota_exhausted). Never forwards credentials or raw media.
     * Subscribe to Live metadata events
     * @param param the request object
     */
    public streamLiveEventsWithHttpInfo(param: LiveChatApiStreamLiveEventsRequest, options?: ConfigurationOptions): Promise<HttpInfo<SseEmitter>> {
        return this.api.streamLiveEventsWithHttpInfo(param.chatId, param.liveId, param.afterSeq, param.lastEventID,  options).toPromise();
    }

    /**
     * Streams Live application metadata events (including live.quota_warning and live.quota_exhausted). Never forwards credentials or raw media.
     * Subscribe to Live metadata events
     * @param param the request object
     */
    public streamLiveEvents(param: LiveChatApiStreamLiveEventsRequest, options?: ConfigurationOptions): Promise<SseEmitter> {
        return this.api.streamLiveEvents(param.chatId, param.liveId, param.afterSeq, param.lastEventID,  options).toPromise();
    }

}

import { ObservableOrganizationApi } from "./ObservableAPI.js";
import { OrganizationApiRequestFactory, OrganizationApiResponseProcessor} from "../apis/OrganizationApi.js";

export interface OrganizationApiGetOwnersRequest {
    /**
     * Whether to return virtual reported owners
     * Defaults to: undefined
     * @type string
     * @memberof OrganizationApigetOwners
     */
    all?: string
}

export interface OrganizationApiGetOwnersDotRequest {
    /**
     * Whether to return virtual reported owners
     * Defaults to: undefined
     * @type string
     * @memberof OrganizationApigetOwnersDot
     */
    all?: string
}

export interface OrganizationApiGetSubordinateOwnersRequest {
    /**
     * The account being queried, must be a subordinate account of the current account
     * Defaults to: undefined
     * @type string
     * @memberof OrganizationApigetSubordinateOwners
     */
    username: string
    /**
     * Whether to return virtual reported owners
     * Defaults to: undefined
     * @type string
     * @memberof OrganizationApigetSubordinateOwners
     */
    all?: string
}

export interface OrganizationApiGetSubordinateSubordinatesRequest {
    /**
     * The account being queried, must be a subordinate account of the current account
     * Defaults to: undefined
     * @type string
     * @memberof OrganizationApigetSubordinateSubordinates
     */
    username: string
    /**
     * Whether to return virtual managed subordinates
     * Defaults to: undefined
     * @type string
     * @memberof OrganizationApigetSubordinateSubordinates
     */
    all?: string
}

export interface OrganizationApiGetSubordinatesRequest {
    /**
     * Whether to return virtual managed subordinates
     * Defaults to: undefined
     * @type string
     * @memberof OrganizationApigetSubordinates
     */
    all?: string
}

export interface OrganizationApiGetSubordinatesDotRequest {
    /**
     * Whether to return virtual managed subordinates
     * Defaults to: undefined
     * @type string
     * @memberof OrganizationApigetSubordinatesDot
     */
    all?: string
}

export interface OrganizationApiListSubordinateAuthoritiesRequest {
    /**
     * Username
     * Defaults to: undefined
     * @type string
     * @memberof OrganizationApilistSubordinateAuthorities
     */
    username: string
}

export interface OrganizationApiRemoveSubordinateSubordinatesTreeRequest {
    /**
     * The account being operated, must be a subordinate account of the current account
     * Defaults to: undefined
     * @type string
     * @memberof OrganizationApiremoveSubordinateSubordinatesTree
     */
    username: string
}

export interface OrganizationApiUpdateSubordinateAuthoritiesRequest {
    /**
     * Username
     * Defaults to: undefined
     * @type string
     * @memberof OrganizationApiupdateSubordinateAuthorities
     */
    username: string
    /**
     * Permission list
     * @type Set&lt;string&gt;
     * @memberof OrganizationApiupdateSubordinateAuthorities
     */
    requestBody: Set<string>
}

export interface OrganizationApiUpdateSubordinateOwnersRequest {
    /**
     * The account being operated, must be a subordinate account of the current account
     * Defaults to: undefined
     * @type string
     * @memberof OrganizationApiupdateSubordinateOwners
     */
    username: string
    /**
     * The (direct) superior account of the subordinate account, all accounts must be subordinate accounts of the current account
     * @type Array&lt;string&gt;
     * @memberof OrganizationApiupdateSubordinateOwners
     */
    requestBody: Array<string>
}

export interface OrganizationApiUpdateSubordinateSubordinatesRequest {
    /**
     * The account being operated, must be a subordinate account of the current account
     * Defaults to: undefined
     * @type string
     * @memberof OrganizationApiupdateSubordinateSubordinates
     */
    username: string
    /**
     * The (direct) subordinate account of the subordinate account, all accounts must be subordinate accounts of the current account
     * @type Array&lt;string&gt;
     * @memberof OrganizationApiupdateSubordinateSubordinates
     */
    requestBody: Array<string>
}

export class ObjectOrganizationApi {
    private api: ObservableOrganizationApi

    public constructor(configuration: Configuration, requestFactory?: OrganizationApiRequestFactory, responseProcessor?: OrganizationApiResponseProcessor) {
        this.api = new ObservableOrganizationApi(configuration, requestFactory, responseProcessor);
    }

    /**
     * Get the superior relationships of the current account, including direct and indirect owners, by default does not include virtual reported owners, so there will be no circular relationship.<br/>By specifying all=1, virtual reported owners can be returned, in this case, there may be a circular relationship.
     * Get My Superior Relationship
     * @param param the request object
     */
    public getOwnersWithHttpInfo(param: OrganizationApiGetOwnersRequest = {}, options?: ConfigurationOptions): Promise<HttpInfo<Array<string>>> {
        return this.api.getOwnersWithHttpInfo(param.all,  options).toPromise();
    }

    /**
     * Get the superior relationships of the current account, including direct and indirect owners, by default does not include virtual reported owners, so there will be no circular relationship.<br/>By specifying all=1, virtual reported owners can be returned, in this case, there may be a circular relationship.
     * Get My Superior Relationship
     * @param param the request object
     */
    public getOwners(param: OrganizationApiGetOwnersRequest = {}, options?: ConfigurationOptions): Promise<Array<string>> {
        return this.api.getOwners(param.all,  options).toPromise();
    }

    /**
     * Same as /api/v3/org/owners, but returns a DOT format view, DOT reference: [graphviz](https://www.graphviz.org/)
     * Get DOT of Superior Relationship
     * @param param the request object
     */
    public getOwnersDotWithHttpInfo(param: OrganizationApiGetOwnersDotRequest = {}, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.getOwnersDotWithHttpInfo(param.all,  options).toPromise();
    }

    /**
     * Same as /api/v3/org/owners, but returns a DOT format view, DOT reference: [graphviz](https://www.graphviz.org/)
     * Get DOT of Superior Relationship
     * @param param the request object
     */
    public getOwnersDot(param: OrganizationApiGetOwnersDotRequest = {}, options?: ConfigurationOptions): Promise<string> {
        return this.api.getOwnersDot(param.all,  options).toPromise();
    }

    /**
     * Get the superior relationship of the subordinate account, including direct and indirect owners, default does not include virtual reported owners, so there will be no circular relationship.<br/> By specifying all=1, virtual reported owners can be returned, in this case, there may be a circular relationship.
     * Get Superior Relationship
     * @param param the request object
     */
    public getSubordinateOwnersWithHttpInfo(param: OrganizationApiGetSubordinateOwnersRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<string>>> {
        return this.api.getSubordinateOwnersWithHttpInfo(param.username, param.all,  options).toPromise();
    }

    /**
     * Get the superior relationship of the subordinate account, including direct and indirect owners, default does not include virtual reported owners, so there will be no circular relationship.<br/> By specifying all=1, virtual reported owners can be returned, in this case, there may be a circular relationship.
     * Get Superior Relationship
     * @param param the request object
     */
    public getSubordinateOwners(param: OrganizationApiGetSubordinateOwnersRequest, options?: ConfigurationOptions): Promise<Array<string>> {
        return this.api.getSubordinateOwners(param.username, param.all,  options).toPromise();
    }

    /**
     * Get the subordinate relationship of the subordinate account, including direct and indirect subordinates, default does not include virtual managed subordinates, so there will be no circular relationship.<br/>By specifying all=1, virtual managed subordinates can be returned, in this case, there may be a circular relationship.
     * Get Subordinate Relationship
     * @param param the request object
     */
    public getSubordinateSubordinatesWithHttpInfo(param: OrganizationApiGetSubordinateSubordinatesRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<string>>> {
        return this.api.getSubordinateSubordinatesWithHttpInfo(param.username, param.all,  options).toPromise();
    }

    /**
     * Get the subordinate relationship of the subordinate account, including direct and indirect subordinates, default does not include virtual managed subordinates, so there will be no circular relationship.<br/>By specifying all=1, virtual managed subordinates can be returned, in this case, there may be a circular relationship.
     * Get Subordinate Relationship
     * @param param the request object
     */
    public getSubordinateSubordinates(param: OrganizationApiGetSubordinateSubordinatesRequest, options?: ConfigurationOptions): Promise<Array<string>> {
        return this.api.getSubordinateSubordinates(param.username, param.all,  options).toPromise();
    }

    /**
     * Get the subordinate relationships of the current account, including direct and indirect subordinates, by default does not include virtual managed subordinates, so there will be no circular relationship.<br/>By specifying all=1, virtual managed subordinates can be returned, in this case, there may be a circular relationship.
     * Get My Subordinate Relationship
     * @param param the request object
     */
    public getSubordinatesWithHttpInfo(param: OrganizationApiGetSubordinatesRequest = {}, options?: ConfigurationOptions): Promise<HttpInfo<Array<string>>> {
        return this.api.getSubordinatesWithHttpInfo(param.all,  options).toPromise();
    }

    /**
     * Get the subordinate relationships of the current account, including direct and indirect subordinates, by default does not include virtual managed subordinates, so there will be no circular relationship.<br/>By specifying all=1, virtual managed subordinates can be returned, in this case, there may be a circular relationship.
     * Get My Subordinate Relationship
     * @param param the request object
     */
    public getSubordinates(param: OrganizationApiGetSubordinatesRequest = {}, options?: ConfigurationOptions): Promise<Array<string>> {
        return this.api.getSubordinates(param.all,  options).toPromise();
    }

    /**
     * Same as /api/v3/org/subordinates, but returns a DOT format view, DOT reference: [graphviz](https://www.graphviz.org/)
     * Get DOT of Subordinate Relationship
     * @param param the request object
     */
    public getSubordinatesDotWithHttpInfo(param: OrganizationApiGetSubordinatesDotRequest = {}, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.getSubordinatesDotWithHttpInfo(param.all,  options).toPromise();
    }

    /**
     * Same as /api/v3/org/subordinates, but returns a DOT format view, DOT reference: [graphviz](https://www.graphviz.org/)
     * Get DOT of Subordinate Relationship
     * @param param the request object
     */
    public getSubordinatesDot(param: OrganizationApiGetSubordinatesDotRequest = {}, options?: ConfigurationOptions): Promise<string> {
        return this.api.getSubordinatesDot(param.all,  options).toPromise();
    }

    /**
     * List the permission list of the subordinate account.
     * List Subordinate Permissions
     * @param param the request object
     */
    public listSubordinateAuthoritiesWithHttpInfo(param: OrganizationApiListSubordinateAuthoritiesRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<string>>> {
        return this.api.listSubordinateAuthoritiesWithHttpInfo(param.username,  options).toPromise();
    }

    /**
     * List the permission list of the subordinate account.
     * List Subordinate Permissions
     * @param param the request object
     */
    public listSubordinateAuthorities(param: OrganizationApiListSubordinateAuthoritiesRequest, options?: ConfigurationOptions): Promise<Array<string>> {
        return this.api.listSubordinateAuthorities(param.username,  options).toPromise();
    }

    /**
     * Fully delete the direct subordinate relationship of the subordinate account.
     * Clear Subordinate Relationship
     * @param param the request object
     */
    public removeSubordinateSubordinatesTreeWithHttpInfo(param: OrganizationApiRemoveSubordinateSubordinatesTreeRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.removeSubordinateSubordinatesTreeWithHttpInfo(param.username,  options).toPromise();
    }

    /**
     * Fully delete the direct subordinate relationship of the subordinate account.
     * Clear Subordinate Relationship
     * @param param the request object
     */
    public removeSubordinateSubordinatesTree(param: OrganizationApiRemoveSubordinateSubordinatesTreeRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.removeSubordinateSubordinatesTree(param.username,  options).toPromise();
    }

    /**
     * Update the permission list of the subordinate account, the granted permissions cannot be higher than the permissions owned by oneself, for example, a resource administrator cannot grant the role of an organization administrator to a subordinate account.
     * Update Subordinate Permissions
     * @param param the request object
     */
    public updateSubordinateAuthoritiesWithHttpInfo(param: OrganizationApiUpdateSubordinateAuthoritiesRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.updateSubordinateAuthoritiesWithHttpInfo(param.username, param.requestBody,  options).toPromise();
    }

    /**
     * Update the permission list of the subordinate account, the granted permissions cannot be higher than the permissions owned by oneself, for example, a resource administrator cannot grant the role of an organization administrator to a subordinate account.
     * Update Subordinate Permissions
     * @param param the request object
     */
    public updateSubordinateAuthorities(param: OrganizationApiUpdateSubordinateAuthoritiesRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.updateSubordinateAuthorities(param.username, param.requestBody,  options).toPromise();
    }

    /**
     * Fully update the direct superior relationship of the subordinate account (i.e., will delete the relationship that existed before but is not in this list), if there is a circular relationship, it will automatically be set as a virtual relationship.
     * Update Superior Relationship
     * @param param the request object
     */
    public updateSubordinateOwnersWithHttpInfo(param: OrganizationApiUpdateSubordinateOwnersRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.updateSubordinateOwnersWithHttpInfo(param.username, param.requestBody,  options).toPromise();
    }

    /**
     * Fully update the direct superior relationship of the subordinate account (i.e., will delete the relationship that existed before but is not in this list), if there is a circular relationship, it will automatically be set as a virtual relationship.
     * Update Superior Relationship
     * @param param the request object
     */
    public updateSubordinateOwners(param: OrganizationApiUpdateSubordinateOwnersRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.updateSubordinateOwners(param.username, param.requestBody,  options).toPromise();
    }

    /**
     * Fully update the direct subordinate relationship of the subordinate account (i.e., will delete the relationship that existed before but is not in this list), if there is a circular relationship, it will automatically be set as a virtual relationship.
     * Update Subordinate Relationship
     * @param param the request object
     */
    public updateSubordinateSubordinatesWithHttpInfo(param: OrganizationApiUpdateSubordinateSubordinatesRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.updateSubordinateSubordinatesWithHttpInfo(param.username, param.requestBody,  options).toPromise();
    }

    /**
     * Fully update the direct subordinate relationship of the subordinate account (i.e., will delete the relationship that existed before but is not in this list), if there is a circular relationship, it will automatically be set as a virtual relationship.
     * Update Subordinate Relationship
     * @param param the request object
     */
    public updateSubordinateSubordinates(param: OrganizationApiUpdateSubordinateSubordinatesRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.updateSubordinateSubordinates(param.username, param.requestBody,  options).toPromise();
    }

}

import { ObservablePluginApi } from "./ObservableAPI.js";
import { PluginApiRequestFactory, PluginApiResponseProcessor} from "../apis/PluginApi.js";

export interface PluginApiBatchSearchPluginDetailsRequest {
    /**
     * Query conditions
     * @type Array&lt;PluginQueryDTO&gt;
     * @memberof PluginApibatchSearchPluginDetails
     */
    pluginQueryDTO: Array<PluginQueryDTO>
}

export interface PluginApiBatchSearchPluginSummaryRequest {
    /**
     * Query conditions
     * @type Array&lt;PluginQueryDTO&gt;
     * @memberof PluginApibatchSearchPluginSummary
     */
    pluginQueryDTO: Array<PluginQueryDTO>
}

export interface PluginApiCountPluginsRequest {
    /**
     * Query conditions
     * @type PluginQueryDTO
     * @memberof PluginApicountPlugins
     */
    pluginQueryDTO: PluginQueryDTO
}

export interface PluginApiCreatePluginRequest {
    /**
     * Information of the plugin to be created
     * @type PluginCreateDTO
     * @memberof PluginApicreatePlugin
     */
    pluginCreateDTO: PluginCreateDTO
}

export interface PluginApiCreatePluginsRequest {
    /**
     * List of plugin information to be created
     * @type Array&lt;PluginCreateDTO&gt;
     * @memberof PluginApicreatePlugins
     */
    pluginCreateDTO: Array<PluginCreateDTO>
}

export interface PluginApiDeletePluginRequest {
    /**
     * The pluginId to be deleted
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof PluginApideletePlugin
     */
    pluginId: number
}

export interface PluginApiDeletePluginsRequest {
    /**
     * List of pluginIds to be deleted
     * @type Array&lt;number&gt;
     * @memberof PluginApideletePlugins
     */
    requestBody: Array<number>
}

export interface PluginApiGetPluginDetailsRequest {
    /**
     * PluginId to be obtained
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof PluginApigetPluginDetails
     */
    pluginId: number
}

export interface PluginApiGetPluginSummaryRequest {
    /**
     * PluginId to be obtained
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof PluginApigetPluginSummary
     */
    pluginId: number
}

export interface PluginApiRefreshPluginInfoRequest {
    /**
     * The pluginId to be fetched
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof PluginApirefreshPluginInfo
     */
    pluginId: number
}

export interface PluginApiSearchPluginDetailsRequest {
    /**
     * Query conditions
     * @type PluginQueryDTO
     * @memberof PluginApisearchPluginDetails
     */
    pluginQueryDTO: PluginQueryDTO
}

export interface PluginApiSearchPluginSummaryRequest {
    /**
     * Query conditions
     * @type PluginQueryDTO
     * @memberof PluginApisearchPluginSummary
     */
    pluginQueryDTO: PluginQueryDTO
}

export interface PluginApiUpdatePluginRequest {
    /**
     * The pluginId to be updated
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof PluginApiupdatePlugin
     */
    pluginId: number
    /**
     * The plugin information to be updated
     * @type PluginUpdateDTO
     * @memberof PluginApiupdatePlugin
     */
    pluginUpdateDTO: PluginUpdateDTO
}

export class ObjectPluginApi {
    private api: ObservablePluginApi

    public constructor(configuration: Configuration, requestFactory?: PluginApiRequestFactory, responseProcessor?: PluginApiResponseProcessor) {
        this.api = new ObservablePluginApi(configuration, requestFactory, responseProcessor);
    }

    /**
     * Batch call shortcut for /api/v3/plugin/details/search.
     * Batch Search Plugin Details
     * @param param the request object
     */
    public batchSearchPluginDetailsWithHttpInfo(param: PluginApiBatchSearchPluginDetailsRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<Array<PluginDetailsDTO>>>> {
        return this.api.batchSearchPluginDetailsWithHttpInfo(param.pluginQueryDTO,  options).toPromise();
    }

    /**
     * Batch call shortcut for /api/v3/plugin/details/search.
     * Batch Search Plugin Details
     * @param param the request object
     */
    public batchSearchPluginDetails(param: PluginApiBatchSearchPluginDetailsRequest, options?: ConfigurationOptions): Promise<Array<Array<PluginDetailsDTO>>> {
        return this.api.batchSearchPluginDetails(param.pluginQueryDTO,  options).toPromise();
    }

    /**
     * Batch call shortcut for /api/v3/plugin/search.
     * Batch Search Plugin Summaries
     * @param param the request object
     */
    public batchSearchPluginSummaryWithHttpInfo(param: PluginApiBatchSearchPluginSummaryRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<Array<PluginSummaryDTO>>>> {
        return this.api.batchSearchPluginSummaryWithHttpInfo(param.pluginQueryDTO,  options).toPromise();
    }

    /**
     * Batch call shortcut for /api/v3/plugin/search.
     * Batch Search Plugin Summaries
     * @param param the request object
     */
    public batchSearchPluginSummary(param: PluginApiBatchSearchPluginSummaryRequest, options?: ConfigurationOptions): Promise<Array<Array<PluginSummaryDTO>>> {
        return this.api.batchSearchPluginSummary(param.pluginQueryDTO,  options).toPromise();
    }

    /**
     * Calculate the number of plugins according to the specified query conditions.
     * Calculate Number of Plugins
     * @param param the request object
     */
    public countPluginsWithHttpInfo(param: PluginApiCountPluginsRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.countPluginsWithHttpInfo(param.pluginQueryDTO,  options).toPromise();
    }

    /**
     * Calculate the number of plugins according to the specified query conditions.
     * Calculate Number of Plugins
     * @param param the request object
     */
    public countPlugins(param: PluginApiCountPluginsRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.countPlugins(param.pluginQueryDTO,  options).toPromise();
    }

    /**
     * Create a plugin, required fields: - Plugin name - Plugin manifestInfo (URL or JSON) - Plugin apiInfo (URL or JSON)  Limitations: - Name: 100 characters - Example: 2000 characters - Tags: 5
     * Create Plugin
     * @param param the request object
     */
    public createPluginWithHttpInfo(param: PluginApiCreatePluginRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.createPluginWithHttpInfo(param.pluginCreateDTO,  options).toPromise();
    }

    /**
     * Create a plugin, required fields: - Plugin name - Plugin manifestInfo (URL or JSON) - Plugin apiInfo (URL or JSON)  Limitations: - Name: 100 characters - Example: 2000 characters - Tags: 5
     * Create Plugin
     * @param param the request object
     */
    public createPlugin(param: PluginApiCreatePluginRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.createPlugin(param.pluginCreateDTO,  options).toPromise();
    }

    /**
     * Batch create multiple plugins. Ensure transactionality, return the pluginId list after success.
     * Batch Create Plugins
     * @param param the request object
     */
    public createPluginsWithHttpInfo(param: PluginApiCreatePluginsRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<number>>> {
        return this.api.createPluginsWithHttpInfo(param.pluginCreateDTO,  options).toPromise();
    }

    /**
     * Batch create multiple plugins. Ensure transactionality, return the pluginId list after success.
     * Batch Create Plugins
     * @param param the request object
     */
    public createPlugins(param: PluginApiCreatePluginsRequest, options?: ConfigurationOptions): Promise<Array<number>> {
        return this.api.createPlugins(param.pluginCreateDTO,  options).toPromise();
    }

    /**
     * Delete plugin. Returns success or failure.
     * Delete Plugin
     * @param param the request object
     */
    public deletePluginWithHttpInfo(param: PluginApiDeletePluginRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.deletePluginWithHttpInfo(param.pluginId,  options).toPromise();
    }

    /**
     * Delete plugin. Returns success or failure.
     * Delete Plugin
     * @param param the request object
     */
    public deletePlugin(param: PluginApiDeletePluginRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.deletePlugin(param.pluginId,  options).toPromise();
    }

    /**
     * Delete multiple plugins. Ensure transactionality, return the list of successfully deleted pluginIds.
     * Batch Delete Plugins
     * @param param the request object
     */
    public deletePluginsWithHttpInfo(param: PluginApiDeletePluginsRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<number>>> {
        return this.api.deletePluginsWithHttpInfo(param.requestBody,  options).toPromise();
    }

    /**
     * Delete multiple plugins. Ensure transactionality, return the list of successfully deleted pluginIds.
     * Batch Delete Plugins
     * @param param the request object
     */
    public deletePlugins(param: PluginApiDeletePluginsRequest, options?: ConfigurationOptions): Promise<Array<number>> {
        return this.api.deletePlugins(param.requestBody,  options).toPromise();
    }

    /**
     * Get plugin detailed information.
     * Get Plugin Details
     * @param param the request object
     */
    public getPluginDetailsWithHttpInfo(param: PluginApiGetPluginDetailsRequest, options?: ConfigurationOptions): Promise<HttpInfo<PluginDetailsDTO>> {
        return this.api.getPluginDetailsWithHttpInfo(param.pluginId,  options).toPromise();
    }

    /**
     * Get plugin detailed information.
     * Get Plugin Details
     * @param param the request object
     */
    public getPluginDetails(param: PluginApiGetPluginDetailsRequest, options?: ConfigurationOptions): Promise<PluginDetailsDTO> {
        return this.api.getPluginDetails(param.pluginId,  options).toPromise();
    }

    /**
     * Get plugin summary information.
     * Get Plugin Summary
     * @param param the request object
     */
    public getPluginSummaryWithHttpInfo(param: PluginApiGetPluginSummaryRequest, options?: ConfigurationOptions): Promise<HttpInfo<PluginSummaryDTO>> {
        return this.api.getPluginSummaryWithHttpInfo(param.pluginId,  options).toPromise();
    }

    /**
     * Get plugin summary information.
     * Get Plugin Summary
     * @param param the request object
     */
    public getPluginSummary(param: PluginApiGetPluginSummaryRequest, options?: ConfigurationOptions): Promise<PluginSummaryDTO> {
        return this.api.getPluginSummary(param.pluginId,  options).toPromise();
    }

    /**
     * For online manifest, api-docs information provided at the time of entry, this interface can immediately refresh the information in the system cache (default cache time is 1 hour). Generally, there is no need to call, unless you know that the corresponding plugin platform has just updated the interface, and the business side wants to get the latest information immediately, then call this interface to delete the system cache.
     * Refresh Plugin Information
     * @param param the request object
     */
    public refreshPluginInfoWithHttpInfo(param: PluginApiRefreshPluginInfoRequest, options?: ConfigurationOptions): Promise<HttpInfo<void>> {
        return this.api.refreshPluginInfoWithHttpInfo(param.pluginId,  options).toPromise();
    }

    /**
     * For online manifest, api-docs information provided at the time of entry, this interface can immediately refresh the information in the system cache (default cache time is 1 hour). Generally, there is no need to call, unless you know that the corresponding plugin platform has just updated the interface, and the business side wants to get the latest information immediately, then call this interface to delete the system cache.
     * Refresh Plugin Information
     * @param param the request object
     */
    public refreshPluginInfo(param: PluginApiRefreshPluginInfoRequest, options?: ConfigurationOptions): Promise<void> {
        return this.api.refreshPluginInfo(param.pluginId,  options).toPromise();
    }

    /**
     * Same as /api/v3/plugin/search, but returns detailed information of the plugin.
     * Search Plugin Details
     * @param param the request object
     */
    public searchPluginDetailsWithHttpInfo(param: PluginApiSearchPluginDetailsRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<PluginDetailsDTO>>> {
        return this.api.searchPluginDetailsWithHttpInfo(param.pluginQueryDTO,  options).toPromise();
    }

    /**
     * Same as /api/v3/plugin/search, but returns detailed information of the plugin.
     * Search Plugin Details
     * @param param the request object
     */
    public searchPluginDetails(param: PluginApiSearchPluginDetailsRequest, options?: ConfigurationOptions): Promise<Array<PluginDetailsDTO>> {
        return this.api.searchPluginDetails(param.pluginQueryDTO,  options).toPromise();
    }

    /**
     * Search plugins: - Specifiable query fields, and relationship:   - Scope: private, public_org or public. Private can only search this account.   - Username: exact match, only valid when searching public, public_org. If not specified, search all users.   - Plugin information format: currently supported: dash_scope, open_ai.   - Interface information format: currently supported: openapi_v3.   - Tags: exact match (support and, or logic).   - Model type: exact match (support and, or logic).   - Name: left match.   - Provider: left match.   - General: name, provider information, manifest (real-time pull mode is not currently supported), fuzzy match, one hit is enough; public scope + all user\'s general search does not guarantee timeliness. - A certain sorting rule can be specified, such as view count, reference count, rating, time, descending or ascending. - The search result is the plugin summary content. - Support pagination.
     * Search Plugin Summary
     * @param param the request object
     */
    public searchPluginSummaryWithHttpInfo(param: PluginApiSearchPluginSummaryRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<PluginSummaryDTO>>> {
        return this.api.searchPluginSummaryWithHttpInfo(param.pluginQueryDTO,  options).toPromise();
    }

    /**
     * Search plugins: - Specifiable query fields, and relationship:   - Scope: private, public_org or public. Private can only search this account.   - Username: exact match, only valid when searching public, public_org. If not specified, search all users.   - Plugin information format: currently supported: dash_scope, open_ai.   - Interface information format: currently supported: openapi_v3.   - Tags: exact match (support and, or logic).   - Model type: exact match (support and, or logic).   - Name: left match.   - Provider: left match.   - General: name, provider information, manifest (real-time pull mode is not currently supported), fuzzy match, one hit is enough; public scope + all user\'s general search does not guarantee timeliness. - A certain sorting rule can be specified, such as view count, reference count, rating, time, descending or ascending. - The search result is the plugin summary content. - Support pagination.
     * Search Plugin Summary
     * @param param the request object
     */
    public searchPluginSummary(param: PluginApiSearchPluginSummaryRequest, options?: ConfigurationOptions): Promise<Array<PluginSummaryDTO>> {
        return this.api.searchPluginSummary(param.pluginQueryDTO,  options).toPromise();
    }

    /**
     * Update plugin, refer to /api/v3/plugin/create, required field: pluginId. Returns success or failure.
     * Update Plugin
     * @param param the request object
     */
    public updatePluginWithHttpInfo(param: PluginApiUpdatePluginRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.updatePluginWithHttpInfo(param.pluginId, param.pluginUpdateDTO,  options).toPromise();
    }

    /**
     * Update plugin, refer to /api/v3/plugin/create, required field: pluginId. Returns success or failure.
     * Update Plugin
     * @param param the request object
     */
    public updatePlugin(param: PluginApiUpdatePluginRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.updatePlugin(param.pluginId, param.pluginUpdateDTO,  options).toPromise();
    }

}

import { ObservablePromptApi } from "./ObservableAPI.js";
import { PromptApiRequestFactory, PromptApiResponseProcessor} from "../apis/PromptApi.js";

export interface PromptApiApplyPromptRefRequest {
    /**
     * Prompt record
     * @type PromptRefDTO
     * @memberof PromptApiapplyPromptRef
     */
    promptRefDTO: PromptRefDTO
}

export interface PromptApiApplyPromptTemplateRequest {
    /**
     * String type prompt template
     * @type PromptTemplateDTO
     * @memberof PromptApiapplyPromptTemplate
     */
    promptTemplateDTO: PromptTemplateDTO
}

export interface PromptApiBatchSearchPromptDetailsRequest {
    /**
     * Query conditions
     * @type Array&lt;PromptQueryDTO&gt;
     * @memberof PromptApibatchSearchPromptDetails
     */
    promptQueryDTO: Array<PromptQueryDTO>
}

export interface PromptApiBatchSearchPromptSummaryRequest {
    /**
     * Query conditions
     * @type Array&lt;PromptQueryDTO&gt;
     * @memberof PromptApibatchSearchPromptSummary
     */
    promptQueryDTO: Array<PromptQueryDTO>
}

export interface PromptApiClonePromptRequest {
    /**
     * The referenced promptId
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof PromptApiclonePrompt
     */
    promptId: number
}

export interface PromptApiClonePromptsRequest {
    /**
     * List of prompt information to be created
     * @type Array&lt;number&gt;
     * @memberof PromptApiclonePrompts
     */
    requestBody: Array<number>
}

export interface PromptApiCountPromptsRequest {
    /**
     * Query conditions
     * @type PromptQueryDTO
     * @memberof PromptApicountPrompts
     */
    promptQueryDTO: PromptQueryDTO
}

export interface PromptApiCountPublicPromptsRequest {
    /**
     * Query conditions
     * @type PromptQueryDTO
     * @memberof PromptApicountPublicPrompts
     */
    promptQueryDTO: PromptQueryDTO
}

export interface PromptApiCreatePromptRequest {
    /**
     * Information of the prompt to be created
     * @type PromptCreateDTO
     * @memberof PromptApicreatePrompt
     */
    promptCreateDTO: PromptCreateDTO
}

export interface PromptApiCreatePromptsRequest {
    /**
     * List of prompt information to be created
     * @type Array&lt;PromptCreateDTO&gt;
     * @memberof PromptApicreatePrompts
     */
    promptCreateDTO: Array<PromptCreateDTO>
}

export interface PromptApiDeletePromptRequest {
    /**
     * The promptId to be deleted
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof PromptApideletePrompt
     */
    promptId: number
}

export interface PromptApiDeletePromptByNameRequest {
    /**
     * The prompt name to be deleted
     * Defaults to: undefined
     * @type string
     * @memberof PromptApideletePromptByName
     */
    name: string
}

export interface PromptApiDeletePromptsRequest {
    /**
     * List of promptIds to be deleted
     * @type Array&lt;number&gt;
     * @memberof PromptApideletePrompts
     */
    requestBody: Array<number>
}

export interface PromptApiExistsPromptNameRequest {
    /**
     * Name
     * Defaults to: undefined
     * @type string
     * @memberof PromptApiexistsPromptName
     */
    name: string
}

export interface PromptApiGetPromptDetailsRequest {
    /**
     * PromptId to be obtained
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof PromptApigetPromptDetails
     */
    promptId: number
}

export interface PromptApiGetPromptSummaryRequest {
    /**
     * PromptId to be obtained
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof PromptApigetPromptSummary
     */
    promptId: number
}

export interface PromptApiListPromptVersionsByNameRequest {
    /**
     * Prompt name
     * Defaults to: undefined
     * @type string
     * @memberof PromptApilistPromptVersionsByName
     */
    name: string
}

export interface PromptApiNewPromptNameRequest {
    /**
     * Desired name
     * Defaults to: undefined
     * @type string
     * @memberof PromptApinewPromptName
     */
    desired: string
}

export interface PromptApiPublishPromptRequest {
    /**
     * The promptId to be published
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof PromptApipublishPrompt
     */
    promptId: number
    /**
     * Visibility: public | private | ...
     * Defaults to: undefined
     * @type string
     * @memberof PromptApipublishPrompt
     */
    visibility: string
}

export interface PromptApiSearchPromptDetailsRequest {
    /**
     * Query conditions
     * @type PromptQueryDTO
     * @memberof PromptApisearchPromptDetails
     */
    promptQueryDTO: PromptQueryDTO
}

export interface PromptApiSearchPromptSummaryRequest {
    /**
     * Query conditions
     * @type PromptQueryDTO
     * @memberof PromptApisearchPromptSummary
     */
    promptQueryDTO: PromptQueryDTO
}

export interface PromptApiSearchPublicPromptSummaryRequest {
    /**
     * Query conditions
     * @type PromptQueryDTO
     * @memberof PromptApisearchPublicPromptSummary
     */
    promptQueryDTO: PromptQueryDTO
}

export interface PromptApiSendPromptRequest {
    /**
     * Call parameters
     * @type PromptAiParamDTO
     * @memberof PromptApisendPrompt
     */
    promptAiParamDTO: PromptAiParamDTO
}

export interface PromptApiStreamSendPromptRequest {
    /**
     * Call parameters
     * @type PromptAiParamDTO
     * @memberof PromptApistreamSendPrompt
     */
    promptAiParamDTO: PromptAiParamDTO
}

export interface PromptApiUpdatePromptRequest {
    /**
     * The promptId to be updated
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof PromptApiupdatePrompt
     */
    promptId: number
    /**
     * The prompt information to be updated
     * @type PromptUpdateDTO
     * @memberof PromptApiupdatePrompt
     */
    promptUpdateDTO: PromptUpdateDTO
}

export class ObjectPromptApi {
    private api: ObservablePromptApi

    public constructor(configuration: Configuration, requestFactory?: PromptApiRequestFactory, responseProcessor?: PromptApiResponseProcessor) {
        this.api = new ObservablePromptApi(configuration, requestFactory, responseProcessor);
    }

    /**
     * Apply parameters to prompt record.
     * Apply Parameters to Prompt Record
     * @param param the request object
     */
    public applyPromptRefWithHttpInfo(param: PromptApiApplyPromptRefRequest, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.applyPromptRefWithHttpInfo(param.promptRefDTO,  options).toPromise();
    }

    /**
     * Apply parameters to prompt record.
     * Apply Parameters to Prompt Record
     * @param param the request object
     */
    public applyPromptRef(param: PromptApiApplyPromptRefRequest, options?: ConfigurationOptions): Promise<string> {
        return this.api.applyPromptRef(param.promptRefDTO,  options).toPromise();
    }

    /**
     * Apply parameters to prompt template.
     * Apply Parameters to Prompt Template
     * @param param the request object
     */
    public applyPromptTemplateWithHttpInfo(param: PromptApiApplyPromptTemplateRequest, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.applyPromptTemplateWithHttpInfo(param.promptTemplateDTO,  options).toPromise();
    }

    /**
     * Apply parameters to prompt template.
     * Apply Parameters to Prompt Template
     * @param param the request object
     */
    public applyPromptTemplate(param: PromptApiApplyPromptTemplateRequest, options?: ConfigurationOptions): Promise<string> {
        return this.api.applyPromptTemplate(param.promptTemplateDTO,  options).toPromise();
    }

    /**
     * Batch call shortcut for /api/v3/prompt/details/search.
     * Batch Search Prompt Details
     * @param param the request object
     */
    public batchSearchPromptDetailsWithHttpInfo(param: PromptApiBatchSearchPromptDetailsRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<Array<PromptDetailsDTO>>>> {
        return this.api.batchSearchPromptDetailsWithHttpInfo(param.promptQueryDTO,  options).toPromise();
    }

    /**
     * Batch call shortcut for /api/v3/prompt/details/search.
     * Batch Search Prompt Details
     * @param param the request object
     */
    public batchSearchPromptDetails(param: PromptApiBatchSearchPromptDetailsRequest, options?: ConfigurationOptions): Promise<Array<Array<PromptDetailsDTO>>> {
        return this.api.batchSearchPromptDetails(param.promptQueryDTO,  options).toPromise();
    }

    /**
     * Batch call shortcut for /api/v3/prompt/search.
     * Batch Search Prompt Summaries
     * @param param the request object
     */
    public batchSearchPromptSummaryWithHttpInfo(param: PromptApiBatchSearchPromptSummaryRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<Array<PromptSummaryDTO>>>> {
        return this.api.batchSearchPromptSummaryWithHttpInfo(param.promptQueryDTO,  options).toPromise();
    }

    /**
     * Batch call shortcut for /api/v3/prompt/search.
     * Batch Search Prompt Summaries
     * @param param the request object
     */
    public batchSearchPromptSummary(param: PromptApiBatchSearchPromptSummaryRequest, options?: ConfigurationOptions): Promise<Array<Array<PromptSummaryDTO>>> {
        return this.api.batchSearchPromptSummary(param.promptQueryDTO,  options).toPromise();
    }

    /**
     * Enter the promptId, generate a new record, the content is basically the same as the original prompt, but the following fields are different: - Version number is 1 - Visibility is private - The parent prompt is the source promptId - The creation time is the current moment. - All statistical indicators are zeroed.  Return the new promptId.
     * Clone Prompt
     * @param param the request object
     */
    public clonePromptWithHttpInfo(param: PromptApiClonePromptRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.clonePromptWithHttpInfo(param.promptId,  options).toPromise();
    }

    /**
     * Enter the promptId, generate a new record, the content is basically the same as the original prompt, but the following fields are different: - Version number is 1 - Visibility is private - The parent prompt is the source promptId - The creation time is the current moment. - All statistical indicators are zeroed.  Return the new promptId.
     * Clone Prompt
     * @param param the request object
     */
    public clonePrompt(param: PromptApiClonePromptRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.clonePrompt(param.promptId,  options).toPromise();
    }

    /**
     * Batch clone multiple prompts. Ensure transactionality, return the promptId list after success.
     * Batch Clone Prompts
     * @param param the request object
     */
    public clonePromptsWithHttpInfo(param: PromptApiClonePromptsRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<number>>> {
        return this.api.clonePromptsWithHttpInfo(param.requestBody,  options).toPromise();
    }

    /**
     * Batch clone multiple prompts. Ensure transactionality, return the promptId list after success.
     * Batch Clone Prompts
     * @param param the request object
     */
    public clonePrompts(param: PromptApiClonePromptsRequest, options?: ConfigurationOptions): Promise<Array<number>> {
        return this.api.clonePrompts(param.requestBody,  options).toPromise();
    }

    /**
     * Calculate the number of prompts according to the specified query conditions.
     * Calculate Number of Prompts
     * @param param the request object
     */
    public countPromptsWithHttpInfo(param: PromptApiCountPromptsRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.countPromptsWithHttpInfo(param.promptQueryDTO,  options).toPromise();
    }

    /**
     * Calculate the number of prompts according to the specified query conditions.
     * Calculate Number of Prompts
     * @param param the request object
     */
    public countPrompts(param: PromptApiCountPromptsRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.countPrompts(param.promptQueryDTO,  options).toPromise();
    }

    /**
     * Calculate the number of prompts according to the specified query conditions.
     * Calculate Number of Public Prompts
     * @param param the request object
     */
    public countPublicPromptsWithHttpInfo(param: PromptApiCountPublicPromptsRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.countPublicPromptsWithHttpInfo(param.promptQueryDTO,  options).toPromise();
    }

    /**
     * Calculate the number of prompts according to the specified query conditions.
     * Calculate Number of Public Prompts
     * @param param the request object
     */
    public countPublicPrompts(param: PromptApiCountPublicPromptsRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.countPublicPrompts(param.promptQueryDTO,  options).toPromise();
    }

    /**
     * Create a prompt, required fields: - Prompt name - Prompt content - Applicable model  Limitations: - Description: 300 characters - Template: 1000 characters - Example: 2000 characters - Tags: 5 - Parameters: 10
     * Create Prompt
     * @param param the request object
     */
    public createPromptWithHttpInfo(param: PromptApiCreatePromptRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.createPromptWithHttpInfo(param.promptCreateDTO,  options).toPromise();
    }

    /**
     * Create a prompt, required fields: - Prompt name - Prompt content - Applicable model  Limitations: - Description: 300 characters - Template: 1000 characters - Example: 2000 characters - Tags: 5 - Parameters: 10
     * Create Prompt
     * @param param the request object
     */
    public createPrompt(param: PromptApiCreatePromptRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.createPrompt(param.promptCreateDTO,  options).toPromise();
    }

    /**
     * Batch create multiple prompts. Ensure transactionality, return the promptId list after success.
     * Batch Create Prompts
     * @param param the request object
     */
    public createPromptsWithHttpInfo(param: PromptApiCreatePromptsRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<number>>> {
        return this.api.createPromptsWithHttpInfo(param.promptCreateDTO,  options).toPromise();
    }

    /**
     * Batch create multiple prompts. Ensure transactionality, return the promptId list after success.
     * Batch Create Prompts
     * @param param the request object
     */
    public createPrompts(param: PromptApiCreatePromptsRequest, options?: ConfigurationOptions): Promise<Array<number>> {
        return this.api.createPrompts(param.promptCreateDTO,  options).toPromise();
    }

    /**
     * Delete prompt. Returns success or failure.
     * Delete Prompt
     * @param param the request object
     */
    public deletePromptWithHttpInfo(param: PromptApiDeletePromptRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.deletePromptWithHttpInfo(param.promptId,  options).toPromise();
    }

    /**
     * Delete prompt. Returns success or failure.
     * Delete Prompt
     * @param param the request object
     */
    public deletePrompt(param: PromptApiDeletePromptRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.deletePrompt(param.promptId,  options).toPromise();
    }

    /**
     * Delete prompt by name. return the list of successfully deleted promptIds.
     * Delete Prompt by Name
     * @param param the request object
     */
    public deletePromptByNameWithHttpInfo(param: PromptApiDeletePromptByNameRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<number>>> {
        return this.api.deletePromptByNameWithHttpInfo(param.name,  options).toPromise();
    }

    /**
     * Delete prompt by name. return the list of successfully deleted promptIds.
     * Delete Prompt by Name
     * @param param the request object
     */
    public deletePromptByName(param: PromptApiDeletePromptByNameRequest, options?: ConfigurationOptions): Promise<Array<number>> {
        return this.api.deletePromptByName(param.name,  options).toPromise();
    }

    /**
     * Delete multiple prompts. Ensure transactionality, return the list of successfully deleted promptIds.
     * Batch Delete Prompts
     * @param param the request object
     */
    public deletePromptsWithHttpInfo(param: PromptApiDeletePromptsRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<number>>> {
        return this.api.deletePromptsWithHttpInfo(param.requestBody,  options).toPromise();
    }

    /**
     * Delete multiple prompts. Ensure transactionality, return the list of successfully deleted promptIds.
     * Batch Delete Prompts
     * @param param the request object
     */
    public deletePrompts(param: PromptApiDeletePromptsRequest, options?: ConfigurationOptions): Promise<Array<number>> {
        return this.api.deletePrompts(param.requestBody,  options).toPromise();
    }

    /**
     * Check if the prompt name already exists.
     * Check If Prompt Name Exists
     * @param param the request object
     */
    public existsPromptNameWithHttpInfo(param: PromptApiExistsPromptNameRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.existsPromptNameWithHttpInfo(param.name,  options).toPromise();
    }

    /**
     * Check if the prompt name already exists.
     * Check If Prompt Name Exists
     * @param param the request object
     */
    public existsPromptName(param: PromptApiExistsPromptNameRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.existsPromptName(param.name,  options).toPromise();
    }

    /**
     * Get prompt detailed information.
     * Get Prompt Details
     * @param param the request object
     */
    public getPromptDetailsWithHttpInfo(param: PromptApiGetPromptDetailsRequest, options?: ConfigurationOptions): Promise<HttpInfo<PromptDetailsDTO>> {
        return this.api.getPromptDetailsWithHttpInfo(param.promptId,  options).toPromise();
    }

    /**
     * Get prompt detailed information.
     * Get Prompt Details
     * @param param the request object
     */
    public getPromptDetails(param: PromptApiGetPromptDetailsRequest, options?: ConfigurationOptions): Promise<PromptDetailsDTO> {
        return this.api.getPromptDetails(param.promptId,  options).toPromise();
    }

    /**
     * Get prompt summary information.
     * Get Prompt Summary
     * @param param the request object
     */
    public getPromptSummaryWithHttpInfo(param: PromptApiGetPromptSummaryRequest, options?: ConfigurationOptions): Promise<HttpInfo<PromptSummaryDTO>> {
        return this.api.getPromptSummaryWithHttpInfo(param.promptId,  options).toPromise();
    }

    /**
     * Get prompt summary information.
     * Get Prompt Summary
     * @param param the request object
     */
    public getPromptSummary(param: PromptApiGetPromptSummaryRequest, options?: ConfigurationOptions): Promise<PromptSummaryDTO> {
        return this.api.getPromptSummary(param.promptId,  options).toPromise();
    }

    /**
     * List the versions and corresponding promptIds by prompt name.
     * List Versions by Prompt Name
     * @param param the request object
     */
    public listPromptVersionsByNameWithHttpInfo(param: PromptApiListPromptVersionsByNameRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<PromptItemForNameDTO>>> {
        return this.api.listPromptVersionsByNameWithHttpInfo(param.name,  options).toPromise();
    }

    /**
     * List the versions and corresponding promptIds by prompt name.
     * List Versions by Prompt Name
     * @param param the request object
     */
    public listPromptVersionsByName(param: PromptApiListPromptVersionsByNameRequest, options?: ConfigurationOptions): Promise<Array<PromptItemForNameDTO>> {
        return this.api.listPromptVersionsByName(param.name,  options).toPromise();
    }

    /**
     * Create a new prompt name starting with a desired name.
     * Create New Prompt Name
     * @param param the request object
     */
    public newPromptNameWithHttpInfo(param: PromptApiNewPromptNameRequest, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.newPromptNameWithHttpInfo(param.desired,  options).toPromise();
    }

    /**
     * Create a new prompt name starting with a desired name.
     * Create New Prompt Name
     * @param param the request object
     */
    public newPromptName(param: PromptApiNewPromptNameRequest, options?: ConfigurationOptions): Promise<string> {
        return this.api.newPromptName(param.desired,  options).toPromise();
    }

    /**
     * Publish prompt, draft content becomes formal content, version number increases by 1. After successful publication, a new promptId will be generated and returned. You need to specify the visibility for publication.
     * Publish Prompt
     * @param param the request object
     */
    public publishPromptWithHttpInfo(param: PromptApiPublishPromptRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.publishPromptWithHttpInfo(param.promptId, param.visibility,  options).toPromise();
    }

    /**
     * Publish prompt, draft content becomes formal content, version number increases by 1. After successful publication, a new promptId will be generated and returned. You need to specify the visibility for publication.
     * Publish Prompt
     * @param param the request object
     */
    public publishPrompt(param: PromptApiPublishPromptRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.publishPrompt(param.promptId, param.visibility,  options).toPromise();
    }

    /**
     * Same as /api/v3/prompt/search, but returns detailed information of the prompt.
     * Search Prompt Details
     * @param param the request object
     */
    public searchPromptDetailsWithHttpInfo(param: PromptApiSearchPromptDetailsRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<PromptDetailsDTO>>> {
        return this.api.searchPromptDetailsWithHttpInfo(param.promptQueryDTO,  options).toPromise();
    }

    /**
     * Same as /api/v3/prompt/search, but returns detailed information of the prompt.
     * Search Prompt Details
     * @param param the request object
     */
    public searchPromptDetails(param: PromptApiSearchPromptDetailsRequest, options?: ConfigurationOptions): Promise<Array<PromptDetailsDTO>> {
        return this.api.searchPromptDetails(param.promptQueryDTO,  options).toPromise();
    }

    /**
     * Search prompts: - Specifiable query fields, and relationship:   - Scope: private, public_org or public. Private can only search this account.   - Username: exact match, only valid when searching public, public_org. If not specified, search all users.   - Tags: exact match (support and, or logic).   - Model type: exact match (support and, or logic).   - Name: left match.   - Type, exact match: string (default) | chat.   - Language, exact match.   - General: name, description, template, example, fuzzy match, one hit is enough; public scope + all user\'s general search does not guarantee timeliness. - A certain sorting rule can be specified, such as view count, reference count, rating, time, descending or ascending. - The search result is the prompt summary content. - Support pagination.
     * Search Prompt Summary
     * @param param the request object
     */
    public searchPromptSummaryWithHttpInfo(param: PromptApiSearchPromptSummaryRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<PromptSummaryDTO>>> {
        return this.api.searchPromptSummaryWithHttpInfo(param.promptQueryDTO,  options).toPromise();
    }

    /**
     * Search prompts: - Specifiable query fields, and relationship:   - Scope: private, public_org or public. Private can only search this account.   - Username: exact match, only valid when searching public, public_org. If not specified, search all users.   - Tags: exact match (support and, or logic).   - Model type: exact match (support and, or logic).   - Name: left match.   - Type, exact match: string (default) | chat.   - Language, exact match.   - General: name, description, template, example, fuzzy match, one hit is enough; public scope + all user\'s general search does not guarantee timeliness. - A certain sorting rule can be specified, such as view count, reference count, rating, time, descending or ascending. - The search result is the prompt summary content. - Support pagination.
     * Search Prompt Summary
     * @param param the request object
     */
    public searchPromptSummary(param: PromptApiSearchPromptSummaryRequest, options?: ConfigurationOptions): Promise<Array<PromptSummaryDTO>> {
        return this.api.searchPromptSummary(param.promptQueryDTO,  options).toPromise();
    }

    /**
     * Search prompts: - Specifiable query fields, and relationship:   - Scope: public(fixed).   - Username: exact match. If not specified, search all users.   - Tags: exact match (support and, or logic).   - Model type: exact match (support and, or logic).   - Name: left match.   - Type, exact match: string (default) | chat.   - Language, exact match.   - General: name, description, template, example, fuzzy match, one hit is enough; public scope + all user\'s general search does not guarantee timeliness. - A certain sorting rule can be specified, such as view count, reference count, rating, time, descending or ascending. - The search result is the prompt summary content. - Support pagination.
     * Search Public Prompt Summary
     * @param param the request object
     */
    public searchPublicPromptSummaryWithHttpInfo(param: PromptApiSearchPublicPromptSummaryRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<PromptSummaryDTO>>> {
        return this.api.searchPublicPromptSummaryWithHttpInfo(param.promptQueryDTO,  options).toPromise();
    }

    /**
     * Search prompts: - Specifiable query fields, and relationship:   - Scope: public(fixed).   - Username: exact match. If not specified, search all users.   - Tags: exact match (support and, or logic).   - Model type: exact match (support and, or logic).   - Name: left match.   - Type, exact match: string (default) | chat.   - Language, exact match.   - General: name, description, template, example, fuzzy match, one hit is enough; public scope + all user\'s general search does not guarantee timeliness. - A certain sorting rule can be specified, such as view count, reference count, rating, time, descending or ascending. - The search result is the prompt summary content. - Support pagination.
     * Search Public Prompt Summary
     * @param param the request object
     */
    public searchPublicPromptSummary(param: PromptApiSearchPublicPromptSummaryRequest, options?: ConfigurationOptions): Promise<Array<PromptSummaryDTO>> {
        return this.api.searchPublicPromptSummary(param.promptQueryDTO,  options).toPromise();
    }

    /**
     * Send the prompt to the AI service. Note that if the embedding model is called, the return is an embedding array, placed in the details field of the result; the original text is in the text field of the result.
     * Send Prompt
     * @param param the request object
     */
    public sendPromptWithHttpInfo(param: PromptApiSendPromptRequest, options?: ConfigurationOptions): Promise<HttpInfo<LlmResultDTO>> {
        return this.api.sendPromptWithHttpInfo(param.promptAiParamDTO,  options).toPromise();
    }

    /**
     * Send the prompt to the AI service. Note that if the embedding model is called, the return is an embedding array, placed in the details field of the result; the original text is in the text field of the result.
     * Send Prompt
     * @param param the request object
     */
    public sendPrompt(param: PromptApiSendPromptRequest, options?: ConfigurationOptions): Promise<LlmResultDTO> {
        return this.api.sendPrompt(param.promptAiParamDTO,  options).toPromise();
    }

    /**
     * Refer to /api/v3/prompt/send, stream back chunks of the response.
     * Send Prompt by Streaming Back
     * @param param the request object
     */
    public streamSendPromptWithHttpInfo(param: PromptApiStreamSendPromptRequest, options?: ConfigurationOptions): Promise<HttpInfo<SseEmitter>> {
        return this.api.streamSendPromptWithHttpInfo(param.promptAiParamDTO,  options).toPromise();
    }

    /**
     * Refer to /api/v3/prompt/send, stream back chunks of the response.
     * Send Prompt by Streaming Back
     * @param param the request object
     */
    public streamSendPrompt(param: PromptApiStreamSendPromptRequest, options?: ConfigurationOptions): Promise<SseEmitter> {
        return this.api.streamSendPrompt(param.promptAiParamDTO,  options).toPromise();
    }

    /**
     * Update prompt, refer to /api/v3/prompt/create, required field: promptId. Returns success or failure.
     * Update Prompt
     * @param param the request object
     */
    public updatePromptWithHttpInfo(param: PromptApiUpdatePromptRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.updatePromptWithHttpInfo(param.promptId, param.promptUpdateDTO,  options).toPromise();
    }

    /**
     * Update prompt, refer to /api/v3/prompt/create, required field: promptId. Returns success or failure.
     * Update Prompt
     * @param param the request object
     */
    public updatePrompt(param: PromptApiUpdatePromptRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.updatePrompt(param.promptId, param.promptUpdateDTO,  options).toPromise();
    }

}

import { ObservablePromptTaskApi } from "./ObservableAPI.js";
import { PromptTaskApiRequestFactory, PromptTaskApiResponseProcessor} from "../apis/PromptTaskApi.js";

export interface PromptTaskApiCreatePromptTaskRequest {
    /**
     * The prompt task to be added
     * @type PromptTaskDTO
     * @memberof PromptTaskApicreatePromptTask
     */
    promptTaskDTO: PromptTaskDTO
}

export interface PromptTaskApiDeletePromptTaskRequest {
    /**
     * The promptTaskId to be deleted
     * Defaults to: undefined
     * @type string
     * @memberof PromptTaskApideletePromptTask
     */
    promptTaskId: string
}

export interface PromptTaskApiGetPromptTaskRequest {
    /**
     * The promptTaskId to be queried
     * Defaults to: undefined
     * @type string
     * @memberof PromptTaskApigetPromptTask
     */
    promptTaskId: string
}

export interface PromptTaskApiUpdatePromptTaskRequest {
    /**
     * The promptTaskId to be updated
     * Defaults to: undefined
     * @type string
     * @memberof PromptTaskApiupdatePromptTask
     */
    promptTaskId: string
    /**
     * The prompt task info to be updated
     * @type PromptTaskDTO
     * @memberof PromptTaskApiupdatePromptTask
     */
    promptTaskDTO: PromptTaskDTO
}

export class ObjectPromptTaskApi {
    private api: ObservablePromptTaskApi

    public constructor(configuration: Configuration, requestFactory?: PromptTaskApiRequestFactory, responseProcessor?: PromptTaskApiResponseProcessor) {
        this.api = new ObservablePromptTaskApi(configuration, requestFactory, responseProcessor);
    }

    /**
     * Create a prompt task.
     * Create Prompt Task
     * @param param the request object
     */
    public createPromptTaskWithHttpInfo(param: PromptTaskApiCreatePromptTaskRequest, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.createPromptTaskWithHttpInfo(param.promptTaskDTO,  options).toPromise();
    }

    /**
     * Create a prompt task.
     * Create Prompt Task
     * @param param the request object
     */
    public createPromptTask(param: PromptTaskApiCreatePromptTaskRequest, options?: ConfigurationOptions): Promise<string> {
        return this.api.createPromptTask(param.promptTaskDTO,  options).toPromise();
    }

    /**
     * Delete a prompt task.
     * Delete Prompt Task
     * @param param the request object
     */
    public deletePromptTaskWithHttpInfo(param: PromptTaskApiDeletePromptTaskRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.deletePromptTaskWithHttpInfo(param.promptTaskId,  options).toPromise();
    }

    /**
     * Delete a prompt task.
     * Delete Prompt Task
     * @param param the request object
     */
    public deletePromptTask(param: PromptTaskApiDeletePromptTaskRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.deletePromptTask(param.promptTaskId,  options).toPromise();
    }

    /**
     * Get the prompt task details.
     * Get Prompt Task
     * @param param the request object
     */
    public getPromptTaskWithHttpInfo(param: PromptTaskApiGetPromptTaskRequest, options?: ConfigurationOptions): Promise<HttpInfo<PromptTaskDetailsDTO>> {
        return this.api.getPromptTaskWithHttpInfo(param.promptTaskId,  options).toPromise();
    }

    /**
     * Get the prompt task details.
     * Get Prompt Task
     * @param param the request object
     */
    public getPromptTask(param: PromptTaskApiGetPromptTaskRequest, options?: ConfigurationOptions): Promise<PromptTaskDetailsDTO> {
        return this.api.getPromptTask(param.promptTaskId,  options).toPromise();
    }

    /**
     * Update a prompt task.
     * Update Prompt Task
     * @param param the request object
     */
    public updatePromptTaskWithHttpInfo(param: PromptTaskApiUpdatePromptTaskRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.updatePromptTaskWithHttpInfo(param.promptTaskId, param.promptTaskDTO,  options).toPromise();
    }

    /**
     * Update a prompt task.
     * Update Prompt Task
     * @param param the request object
     */
    public updatePromptTask(param: PromptTaskApiUpdatePromptTaskRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.updatePromptTask(param.promptTaskId, param.promptTaskDTO,  options).toPromise();
    }

}

import { ObservableRagApi } from "./ObservableAPI.js";
import { RagApiRequestFactory, RagApiResponseProcessor} from "../apis/RagApi.js";

export interface RagApiCancelRagTaskRequest {
    /**
     * The taskId to be canceled
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof RagApicancelRagTask
     */
    taskId: number
}

export interface RagApiCreateRagTaskRequest {
    /**
     * The characterUid to be added a RAG task
     * Defaults to: undefined
     * @type string
     * @memberof RagApicreateRagTask
     */
    characterUid: string
    /**
     * The RAG task to be added
     * @type RagTaskDTO
     * @memberof RagApicreateRagTask
     */
    ragTaskDTO: RagTaskDTO
}

export interface RagApiDeleteRagTaskRequest {
    /**
     * The taskId to be deleted
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof RagApideleteRagTask
     */
    taskId: number
}

export interface RagApiGetRagTaskRequest {
    /**
     * The taskId to be queried
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof RagApigetRagTask
     */
    taskId: number
}

export interface RagApiGetRagTaskStatusRequest {
    /**
     * The taskId to be queried status
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof RagApigetRagTaskStatus
     */
    taskId: number
}

export interface RagApiListRagTasksRequest {
    /**
     * The characterUid to be queried
     * Defaults to: undefined
     * @type string
     * @memberof RagApilistRagTasks
     */
    characterUid: string
}

export interface RagApiStartRagTaskRequest {
    /**
     * The taskId to be started
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof RagApistartRagTask
     */
    taskId: number
}

export interface RagApiUpdateRagTaskRequest {
    /**
     * The taskId to be updated
     * Minimum: 0
     * Defaults to: undefined
     * @type number
     * @memberof RagApiupdateRagTask
     */
    taskId: number
    /**
     * The prompt task info to be updated
     * @type RagTaskDTO
     * @memberof RagApiupdateRagTask
     */
    ragTaskDTO: RagTaskDTO
}

export class ObjectRagApi {
    private api: ObservableRagApi

    public constructor(configuration: Configuration, requestFactory?: RagApiRequestFactory, responseProcessor?: RagApiResponseProcessor) {
        this.api = new ObservableRagApi(configuration, requestFactory, responseProcessor);
    }

    /**
     * Cancel a RAG task.
     * Cancel RAG Task
     * @param param the request object
     */
    public cancelRagTaskWithHttpInfo(param: RagApiCancelRagTaskRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.cancelRagTaskWithHttpInfo(param.taskId,  options).toPromise();
    }

    /**
     * Cancel a RAG task.
     * Cancel RAG Task
     * @param param the request object
     */
    public cancelRagTask(param: RagApiCancelRagTaskRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.cancelRagTask(param.taskId,  options).toPromise();
    }

    /**
     * Create a RAG task.
     * Create RAG Task
     * @param param the request object
     */
    public createRagTaskWithHttpInfo(param: RagApiCreateRagTaskRequest, options?: ConfigurationOptions): Promise<HttpInfo<number>> {
        return this.api.createRagTaskWithHttpInfo(param.characterUid, param.ragTaskDTO,  options).toPromise();
    }

    /**
     * Create a RAG task.
     * Create RAG Task
     * @param param the request object
     */
    public createRagTask(param: RagApiCreateRagTaskRequest, options?: ConfigurationOptions): Promise<number> {
        return this.api.createRagTask(param.characterUid, param.ragTaskDTO,  options).toPromise();
    }

    /**
     * Delete a RAG task.
     * Delete RAG Task
     * @param param the request object
     */
    public deleteRagTaskWithHttpInfo(param: RagApiDeleteRagTaskRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.deleteRagTaskWithHttpInfo(param.taskId,  options).toPromise();
    }

    /**
     * Delete a RAG task.
     * Delete RAG Task
     * @param param the request object
     */
    public deleteRagTask(param: RagApiDeleteRagTaskRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.deleteRagTask(param.taskId,  options).toPromise();
    }

    /**
     * Get the RAG task details.
     * Get RAG Task
     * @param param the request object
     */
    public getRagTaskWithHttpInfo(param: RagApiGetRagTaskRequest, options?: ConfigurationOptions): Promise<HttpInfo<RagTaskDetailsDTO>> {
        return this.api.getRagTaskWithHttpInfo(param.taskId,  options).toPromise();
    }

    /**
     * Get the RAG task details.
     * Get RAG Task
     * @param param the request object
     */
    public getRagTask(param: RagApiGetRagTaskRequest, options?: ConfigurationOptions): Promise<RagTaskDetailsDTO> {
        return this.api.getRagTask(param.taskId,  options).toPromise();
    }

    /**
     * Get the RAG task execution status: pending | running | succeeded | failed | canceled.
     * Get RAG Task Status
     * @param param the request object
     */
    public getRagTaskStatusWithHttpInfo(param: RagApiGetRagTaskStatusRequest, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.getRagTaskStatusWithHttpInfo(param.taskId,  options).toPromise();
    }

    /**
     * Get the RAG task execution status: pending | running | succeeded | failed | canceled.
     * Get RAG Task Status
     * @param param the request object
     */
    public getRagTaskStatus(param: RagApiGetRagTaskStatusRequest, options?: ConfigurationOptions): Promise<string> {
        return this.api.getRagTaskStatus(param.taskId,  options).toPromise();
    }

    /**
     * List the RAG tasks by characterId.
     * List RAG Tasks
     * @param param the request object
     */
    public listRagTasksWithHttpInfo(param: RagApiListRagTasksRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<RagTaskDetailsDTO>>> {
        return this.api.listRagTasksWithHttpInfo(param.characterUid,  options).toPromise();
    }

    /**
     * List the RAG tasks by characterId.
     * List RAG Tasks
     * @param param the request object
     */
    public listRagTasks(param: RagApiListRagTasksRequest, options?: ConfigurationOptions): Promise<Array<RagTaskDetailsDTO>> {
        return this.api.listRagTasks(param.characterUid,  options).toPromise();
    }

    /**
     * Start a RAG task.
     * Start RAG Task
     * @param param the request object
     */
    public startRagTaskWithHttpInfo(param: RagApiStartRagTaskRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.startRagTaskWithHttpInfo(param.taskId,  options).toPromise();
    }

    /**
     * Start a RAG task.
     * Start RAG Task
     * @param param the request object
     */
    public startRagTask(param: RagApiStartRagTaskRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.startRagTask(param.taskId,  options).toPromise();
    }

    /**
     * Update a RAG task.
     * Update RAG Task
     * @param param the request object
     */
    public updateRagTaskWithHttpInfo(param: RagApiUpdateRagTaskRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.updateRagTaskWithHttpInfo(param.taskId, param.ragTaskDTO,  options).toPromise();
    }

    /**
     * Update a RAG task.
     * Update RAG Task
     * @param param the request object
     */
    public updateRagTask(param: RagApiUpdateRagTaskRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.updateRagTask(param.taskId, param.ragTaskDTO,  options).toPromise();
    }

}

import { ObservableSkillApi } from "./ObservableAPI.js";
import { SkillApiRequestFactory, SkillApiResponseProcessor} from "../apis/SkillApi.js";

export interface SkillApiConfirmSkillRequest {
    /**
     *
     * Defaults to: undefined
     * @type string
     * @memberof SkillApiconfirmSkill
     */
    draftId: string
    /**
     *
     * @type SkillConfirmDTO
     * @memberof SkillApiconfirmSkill
     */
    skillConfirmDTO: SkillConfirmDTO
}

export interface SkillApiDeleteSkillRequest {
    /**
     *
     * Defaults to: undefined
     * @type string
     * @memberof SkillApideleteSkill
     */
    skillId: string
    /**
     *
     * Defaults to: undefined
     * @type string
     * @memberof SkillApideleteSkill
     */
    expectedRevision: string
}

export interface SkillApiGetSkillRequest {
    /**
     *
     * Defaults to: undefined
     * @type string
     * @memberof SkillApigetSkill
     */
    skillId: string
}

export interface SkillApiGetSkillAllowedHostsRequest {
}

export interface SkillApiListSkillsRequest {
}

export interface SkillApiPrepareSkillRequest {
    /**
     *
     * @type SkillInstallDTO
     * @memberof SkillApiprepareSkill
     */
    skillInstallDTO: SkillInstallDTO
}

export interface SkillApiUpdateSkillRequest {
    /**
     *
     * Defaults to: undefined
     * @type string
     * @memberof SkillApiupdateSkill
     */
    skillId: string
    /**
     *
     * @type SkillUpdateDTO
     * @memberof SkillApiupdateSkill
     */
    skillUpdateDTO: SkillUpdateDTO
}

export class ObjectSkillApi {
    private api: ObservableSkillApi

    public constructor(configuration: Configuration, requestFactory?: SkillApiRequestFactory, responseProcessor?: SkillApiResponseProcessor) {
        this.api = new ObservableSkillApi(configuration, requestFactory, responseProcessor);
    }

    /**
     * Publish an unexpired reviewed draft belonging to the authenticated user. Confirmation is single-use and bound to its exact content digest.
     * Confirm Skill Installation
     * @param param the request object
     */
    public confirmSkillWithHttpInfo(param: SkillApiConfirmSkillRequest, options?: ConfigurationOptions): Promise<HttpInfo<SkillDetailsDTO>> {
        return this.api.confirmSkillWithHttpInfo(param.draftId, param.skillConfirmDTO,  options).toPromise();
    }

    /**
     * Publish an unexpired reviewed draft belonging to the authenticated user. Confirmation is single-use and bound to its exact content digest.
     * Confirm Skill Installation
     * @param param the request object
     */
    public confirmSkill(param: SkillApiConfirmSkillRequest, options?: ConfigurationOptions): Promise<SkillDetailsDTO> {
        return this.api.confirmSkill(param.draftId, param.skillConfirmDTO,  options).toPromise();
    }

    /**
     * Revoke an owned skill at its expected revision; characters cannot continue loading it.
     * Delete My Skill
     * @param param the request object
     */
    public deleteSkillWithHttpInfo(param: SkillApiDeleteSkillRequest, options?: ConfigurationOptions): Promise<HttpInfo<void>> {
        return this.api.deleteSkillWithHttpInfo(param.skillId, param.expectedRevision,  options).toPromise();
    }

    /**
     * Revoke an owned skill at its expected revision; characters cannot continue loading it.
     * Delete My Skill
     * @param param the request object
     */
    public deleteSkill(param: SkillApiDeleteSkillRequest, options?: ConfigurationOptions): Promise<void> {
        return this.api.deleteSkill(param.skillId, param.expectedRevision,  options).toPromise();
    }

    /**
     * Read a complete skill document set owned by the authenticated user.
     * Get My Skill
     * @param param the request object
     */
    public getSkillWithHttpInfo(param: SkillApiGetSkillRequest, options?: ConfigurationOptions): Promise<HttpInfo<SkillDetailsDTO>> {
        return this.api.getSkillWithHttpInfo(param.skillId,  options).toPromise();
    }

    /**
     * Read a complete skill document set owned by the authenticated user.
     * Get My Skill
     * @param param the request object
     */
    public getSkill(param: SkillApiGetSkillRequest, options?: ConfigurationOptions): Promise<SkillDetailsDTO> {
        return this.api.getSkill(param.skillId,  options).toPromise();
    }

    /**
     * Return the effective source hostname allowlist for skill imports. An empty list disables URL imports. GitHub repository and ClawHub skill links use fixed provider APIs to import a pinned document bundle; other allowed sources must return raw text or Markdown.
     * Get Allowed Skill Source Hosts
     * @param param the request object
     */
    public getSkillAllowedHostsWithHttpInfo(param: SkillApiGetSkillAllowedHostsRequest = {}, options?: ConfigurationOptions): Promise<HttpInfo<Array<string>>> {
        return this.api.getSkillAllowedHostsWithHttpInfo( options).toPromise();
    }

    /**
     * Return the effective source hostname allowlist for skill imports. An empty list disables URL imports. GitHub repository and ClawHub skill links use fixed provider APIs to import a pinned document bundle; other allowed sources must return raw text or Markdown.
     * Get Allowed Skill Source Hosts
     * @param param the request object
     */
    public getSkillAllowedHosts(param: SkillApiGetSkillAllowedHostsRequest = {}, options?: ConfigurationOptions): Promise<Array<string>> {
        return this.api.getSkillAllowedHosts( options).toPromise();
    }

    /**
     * List only the authenticated user\'s installed skills.
     * List My Skills
     * @param param the request object
     */
    public listSkillsWithHttpInfo(param: SkillApiListSkillsRequest = {}, options?: ConfigurationOptions): Promise<HttpInfo<Array<SkillSummaryDTO>>> {
        return this.api.listSkillsWithHttpInfo( options).toPromise();
    }

    /**
     * List only the authenticated user\'s installed skills.
     * List My Skills
     * @param param the request object
     */
    public listSkills(param: SkillApiListSkillsRequest = {}, options?: ConfigurationOptions): Promise<Array<SkillSummaryDTO>> {
        return this.api.listSkills( options).toPromise();
    }

    /**
     * Analyze an approved source URL with the server-configured LLM, import a pinned GitHub or ClawHub skill bundle or a raw document, and validate and review every file. Also accepts pasted/uploaded text bundles. Publication requires explicit confirmation of the returned digest.
     * Prepare Skill Installation
     * @param param the request object
     */
    public prepareSkillWithHttpInfo(param: SkillApiPrepareSkillRequest, options?: ConfigurationOptions): Promise<HttpInfo<SkillDraftDTO>> {
        return this.api.prepareSkillWithHttpInfo(param.skillInstallDTO,  options).toPromise();
    }

    /**
     * Analyze an approved source URL with the server-configured LLM, import a pinned GitHub or ClawHub skill bundle or a raw document, and validate and review every file. Also accepts pasted/uploaded text bundles. Publication requires explicit confirmation of the returned digest.
     * Prepare Skill Installation
     * @param param the request object
     */
    public prepareSkill(param: SkillApiPrepareSkillRequest, options?: ConfigurationOptions): Promise<SkillDraftDTO> {
        return this.api.prepareSkill(param.skillInstallDTO,  options).toPromise();
    }

    /**
     * Rebuild, validate and review the complete document set before atomically replacing the expected revision. Rejection leaves the installed revision unchanged.
     * Update My Skill
     * @param param the request object
     */
    public updateSkillWithHttpInfo(param: SkillApiUpdateSkillRequest, options?: ConfigurationOptions): Promise<HttpInfo<SkillDetailsDTO>> {
        return this.api.updateSkillWithHttpInfo(param.skillId, param.skillUpdateDTO,  options).toPromise();
    }

    /**
     * Rebuild, validate and review the complete document set before atomically replacing the expected revision. Rejection leaves the installed revision unchanged.
     * Update My Skill
     * @param param the request object
     */
    public updateSkill(param: SkillApiUpdateSkillRequest, options?: ConfigurationOptions): Promise<SkillDetailsDTO> {
        return this.api.updateSkill(param.skillId, param.skillUpdateDTO,  options).toPromise();
    }

}

import { ObservableTagManagerForBizAdminApi } from "./ObservableAPI.js";
import { TagManagerForBizAdminApiRequestFactory, TagManagerForBizAdminApiResponseProcessor} from "../apis/TagManagerForBizAdminApi.js";

export interface TagManagerForBizAdminApiCreateTagRequest {
    /**
     * Tag type (prompt, agent, plugin...)
     * Defaults to: undefined
     * @type string
     * @memberof TagManagerForBizAdminApicreateTag
     */
    referType: string
    /**
     * Resource identifier of the tag
     * Defaults to: undefined
     * @type string
     * @memberof TagManagerForBizAdminApicreateTag
     */
    referId: string
    /**
     * Tag content
     * Defaults to: undefined
     * @type string
     * @memberof TagManagerForBizAdminApicreateTag
     */
    tag: string
}

export interface TagManagerForBizAdminApiDeleteTagRequest {
    /**
     * Tag type (prompt, agent, plugin...)
     * Defaults to: undefined
     * @type string
     * @memberof TagManagerForBizAdminApideleteTag
     */
    referType: string
    /**
     * Resource identifier of the tag
     * Defaults to: undefined
     * @type string
     * @memberof TagManagerForBizAdminApideleteTag
     */
    referId: string
    /**
     * Tag content
     * Defaults to: undefined
     * @type string
     * @memberof TagManagerForBizAdminApideleteTag
     */
    tag: string
}

export class ObjectTagManagerForBizAdminApi {
    private api: ObservableTagManagerForBizAdminApi

    public constructor(configuration: Configuration, requestFactory?: TagManagerForBizAdminApiRequestFactory, responseProcessor?: TagManagerForBizAdminApiResponseProcessor) {
        this.api = new ObservableTagManagerForBizAdminApi(configuration, requestFactory, responseProcessor);
    }

    /**
     * Create a tag, tags created by the administrator cannot be deleted by ordinary users.
     * Create Tag
     * @param param the request object
     */
    public createTagWithHttpInfo(param: TagManagerForBizAdminApiCreateTagRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.createTagWithHttpInfo(param.referType, param.referId, param.tag,  options).toPromise();
    }

    /**
     * Create a tag, tags created by the administrator cannot be deleted by ordinary users.
     * Create Tag
     * @param param the request object
     */
    public createTag(param: TagManagerForBizAdminApiCreateTagRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.createTag(param.referType, param.referId, param.tag,  options).toPromise();
    }

    /**
     * Delete a tag, any tag created by anyone can be deleted.
     * Delete Tag
     * @param param the request object
     */
    public deleteTagWithHttpInfo(param: TagManagerForBizAdminApiDeleteTagRequest, options?: ConfigurationOptions): Promise<HttpInfo<boolean>> {
        return this.api.deleteTagWithHttpInfo(param.referType, param.referId, param.tag,  options).toPromise();
    }

    /**
     * Delete a tag, any tag created by anyone can be deleted.
     * Delete Tag
     * @param param the request object
     */
    public deleteTag(param: TagManagerForBizAdminApiDeleteTagRequest, options?: ConfigurationOptions): Promise<boolean> {
        return this.api.deleteTag(param.referType, param.referId, param.tag,  options).toPromise();
    }

}

import { ObservableTelegramManagerForAdminApi } from "./ObservableAPI.js";
import { TelegramManagerForAdminApiRequestFactory, TelegramManagerForAdminApiResponseProcessor} from "../apis/TelegramManagerForAdminApi.js";

export interface TelegramManagerForAdminApiFindTelegramChatRequest {
    /**
     * Character backend identifier
     * Defaults to: undefined
     * @type string
     * @memberof TelegramManagerForAdminApifindTelegramChat
     */
    backendId: string
    /**
     * Telegram chat id
     * Defaults to: undefined
     * @type number
     * @memberof TelegramManagerForAdminApifindTelegramChat
     */
    tgChatId: number
}

export interface TelegramManagerForAdminApiListTelegramMessagesRequest {
    /**
     * tg_chat.chat_id
     * Defaults to: undefined
     * @type string
     * @memberof TelegramManagerForAdminApilistTelegramMessages
     */
    chatId: string
    /**
     * Max rows to return (default 100)
     * Defaults to: undefined
     * @type number
     * @memberof TelegramManagerForAdminApilistTelegramMessages
     */
    limit?: number
    /**
     * Row offset (default 0)
     * Defaults to: undefined
     * @type number
     * @memberof TelegramManagerForAdminApilistTelegramMessages
     */
    offset?: number
}

export class ObjectTelegramManagerForAdminApi {
    private api: ObservableTelegramManagerForAdminApi

    public constructor(configuration: Configuration, requestFactory?: TelegramManagerForAdminApiRequestFactory, responseProcessor?: TelegramManagerForAdminApiResponseProcessor) {
        this.api = new ObservableTelegramManagerForAdminApi(configuration, requestFactory, responseProcessor);
    }

    /**
     * Look up the FreeChat chat_id bound to a Telegram (backend, tg_chat_id) pair.
     * Find Telegram Chat
     * @param param the request object
     */
    public findTelegramChatWithHttpInfo(param: TelegramManagerForAdminApiFindTelegramChatRequest, options?: ConfigurationOptions): Promise<HttpInfo<string>> {
        return this.api.findTelegramChatWithHttpInfo(param.backendId, param.tgChatId,  options).toPromise();
    }

    /**
     * Look up the FreeChat chat_id bound to a Telegram (backend, tg_chat_id) pair.
     * Find Telegram Chat
     * @param param the request object
     */
    public findTelegramChat(param: TelegramManagerForAdminApiFindTelegramChatRequest, options?: ConfigurationOptions): Promise<string> {
        return this.api.findTelegramChat(param.backendId, param.tgChatId,  options).toPromise();
    }

    /**
     * List Telegram messages recorded against the given tg_chat.chat_id, newest first.
     * List Telegram Messages
     * @param param the request object
     */
    public listTelegramMessagesWithHttpInfo(param: TelegramManagerForAdminApiListTelegramMessagesRequest, options?: ConfigurationOptions): Promise<HttpInfo<Array<TgMessageDTO>>> {
        return this.api.listTelegramMessagesWithHttpInfo(param.chatId, param.limit, param.offset,  options).toPromise();
    }

    /**
     * List Telegram messages recorded against the given tg_chat.chat_id, newest first.
     * List Telegram Messages
     * @param param the request object
     */
    public listTelegramMessages(param: TelegramManagerForAdminApiListTelegramMessagesRequest, options?: ConfigurationOptions): Promise<Array<TgMessageDTO>> {
        return this.api.listTelegramMessages(param.chatId, param.limit, param.offset,  options).toPromise();
    }

}
