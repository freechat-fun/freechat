/**
 * FreeChat OpenAPI Definition
 * # FreeChat: Create Friends for Yourself with AI  English | [中文版](https://github.com/freechat-fun/freechat/blob/main/README.zh-CN.md)  ## Introduction Welcome! FreeChat aims to build a cloud-native, robust, and quickly commercializable enterprise-level AI virtual character platform.  It also serves as a prompt engineering platform.  It is recommended to run [Ollama](https://ollama.com/) + FreeChat locally to test your models. See the instructions below for [running locally](#running-locally)  ## Features - Primarily uses Java and emphasizes **security, robustness, scalability, traceability, and maintainability**. - Boasts **account systems and permission management**, supporting OAuth2 authentication, organizations, and fine-grained permission constraints. - Extensively employs distributed technologies, caching, and a **durable Chat Harness** to support **high concurrency** access. - Supports major **multi-provider LLMs** including **OpenAI**, **Google AI (Gemini)**, **Alibaba Cloud DashScope (Qwen)**, and local **Ollama** models. - Provides flexible character customization options, supports direct intervention in prompts, and supports **configuring multiple backends for each character**. - **Offers a comprehensive range of Open APIs (v3)**, with [more than 180 methods](https://freechat.fun/w/docs) and Java/Python/TypeScript SDKs, enabling easy construction of systems for end-users. - Supports **full-duplex realtime voice & video calls (Live)** with streaming captions, camera/screen sharing, and interruption across **OpenAI Realtime**, **Google Gemini Live**, and **DashScope Realtime**. - Supports **standalone image generation models** (DashScope Qwen-Image, OpenAI GPT-Image, Google Gemini Image) for dynamic character photo generation and mixed text-and-image replies. - Supports **tools, skills**, and **connectors (MCP)**. - Supports setting **RAG** (Retrieval Augmented Generation) for characters. - Supports **long-term memory and preset memory** for characters. - Supports characters evoking **proactive chat**. - Supports **multi-tenant quota limits** (chat messages/tokens and Live call trial duration). - Supports characters **importing and exporting**. - Supports **character-to-character chats**. - Supports chatting with characters via **Telegram** (and custom messaging channels). - Supports individual **debugging and sharing prompts**.  To connect another messaging service, see the [channel plugin developer guide](docs/channel-plugins.md).  ## Snapshots ### On PC #### Home Page ![Home Page Snapshot](https://freechat.fun/img/snapshot_w1.jpg) #### Chat View ![Chat View Snapshot](https://freechat.fun/img/snapshot_w2.jpg) #### Live View ![Live View Snapshot](https://freechat.fun/img/snapshot_w3.jpg)  ### On Mobile ![Chat Snapshot 1](https://freechat.fun/img/snapshot_m1.jpg) ![Chat Snapshot 2](https://freechat.fun/img/snapshot_m2.jpg)<br /> ![Chat Snapshot 3](https://freechat.fun/img/snapshot_m3.jpg) ![Chat Snapshot 4](https://freechat.fun/img/snapshot_m4.jpg)  ## Character Design ```mermaid flowchart TD     A(Character) --> B(Profile)     A --> C(Knowledge/RAG)     A --> D(Album)     A --> E(Backend-1)     A --> F(Backend-n...)     E --> G(Message Window)     E --> H(Long Term Memory Settings)     E --> I(Quota Limit)     E --> J(Chat/Greeting Prompt Tasks)     E --> P(Album / Image / Live)     E --> L(Moderation Settings)     J --> M(Model & Parameters)     J --> N(API Keys)     J --> O(Prompt Reference)     O --> R(Template)     O --> S(Variables)     O --> T(Version)     O --> U(...)     style L stroke-dasharray: 5, 5 ```  After setting up an unified persona and knowledge for a character, different backends can be configured. For example, different model may be adopted for different users based on cost considerations.  ## How to Play ### Online Website You can visit [freechat.fun](https://freechat.fun) to experience FreeChat. Share your designed AI character!  ### Running in a Kubernetes Cluster FreeChat is dedicated to the principles of cloud-native design. If you have a Kubernetes cluster, you can deploy FreeChat to your environment by following these steps:  1. Put the Kubernetes configuration file in the `configs/helm/` directory, named `kube-private.conf`. 2. Place the Helm configuration file in the same directory, named `values-private.yaml`. Make sure to reference the default `values.yaml` and customize the variables as needed. 3. Switch to the `scripts/` directory. 4. If needed, run `install-in.sh` to deploy `ingress-nginx` on the Kubernetes cluster. 5. If needed, run `install-cm.sh` to deploy `cert-manager` on the Kubernetes cluster, which automatically issues certificates for domains specified in `ingress.hosts`. 6. Run `install.sh` script to install FreeChat and its dependencies. 7. FreeChat aims to provide Open API services. If you like the interactive experience of [freechat.fun](https://freechat.fun), run `install-web.sh` to deploy the front-end application. 8. Run `restart.sh` to restart the service. 9. If you modified any Helm configuration files, use `upgrade.sh` to update the corresponding Kubernetes resources. 10. To remove specific resources, run the `uninstall*.sh` script corresponding to the resource you want to uninstall.  As a cloud-native application, the services FreeChat relies on are obtained and deployed to your cluster through the helm repository.  If you prefer cloud services with SLA (Service Level Agreement) guarantees, simply make the relevant settings in `configs/helm/values-private.yaml`: ```yaml mysql:   enabled: false   url: <your mysql url>   auth:     rootPassword: <your mysql root password>     username: <your mysql username>     password: <your mysql password for the username>  redis:   enabled: false   url: <your redis url>   auth:     password: <your redis password>   milvus:   enabled: false   url: <your milvus url>   milvus:     auth:       token: <your milvus api-key> ```  With this, FreeChat will not automatically install these services, but rather use the configuration information to connect directly.  If your Kubernetes cluster does not have a standalone monitoring system, you can enable the following switch. This will install Prometheus and Grafana services in the same namespace, dedicated to monitoring the status of the services under the FreeChat application: ```yaml prometheus:   enabled: true grafana:   enabled: true ```  ### Running Locally You can also run FreeChat locally. Currently supported on MacOS and Linux (although only tested on MacOS). You need to install the Docker toolset and have a network that can access [Docker Hub](https://hub.docker.com/).  Once ready, enter the `scripts/` directory and run `local-run.sh`, which will download and run the necessary docker containers. After a successful startup, you can access `http://localhost` via a browser to see the locally running freechat.fun. The built-in administrator username and password are \"admin:freechat\". Use `local-run.sh --help` to view the supported options of the script. Good luck!  ### Running in an IDE To run FreeChat in an IDE, you need to start all dependent services first but do not need to run the container for the FreeChat application itself. You can execute the `scripts/local-deps.sh` script to start services like `MySQL`, `Redis`, `Milvus`, etc., locally. Once done, open and debug `freechat-start/src/main/java/fun/freechat/Application.java`。Make sure you have set the following startup VM options: ```shell -Dspring.config.location=classpath:/application.yml \\ -DAPP_HOME=local-data/freechat \\ -Dspring.profiles.active=local ```  ### Use SDK #### Java - **Dependency** ```xml <dependency>   <groupId>fun.freechat</groupId>   <artifactId>freechat-sdk</artifactId>   <version>${freechat-sdk.version}</version> </dependency> ```  - **Example** ```java import fun.freechat.client.ApiClient; import fun.freechat.client.ApiException; import fun.freechat.client.Configuration; import fun.freechat.client.api.AccountApi; import fun.freechat.client.auth.ApiKeyAuth; import fun.freechat.client.model.UserDetailsDTO;  public class AccountClientExample {     public static void main(String[] args) {         ApiClient defaultClient = Configuration.getDefaultApiClient();         defaultClient.setBasePath(\"https://freechat.fun\");                  // Configure HTTP bearer authorization: bearerAuth         HttpBearerAuth bearerAuth = (HttpBearerAuth) defaultClient.getAuthentication(\"bearerAuth\");         bearerAuth.setBearerToken(\"FREECHAT_TOKEN\");          AccountApi apiInstance = new AccountApi(defaultClient);         try {             UserDetailsDTO result = apiInstance.getUserDetails();             System.out.println(result);         } catch (ApiException e) {             e.printStackTrace();         }     } } ```  #### Python - **Installation** ```shell pip install freechat-sdk ```  - **Example** ```python import freechat_sdk from freechat_sdk.rest import ApiException from pprint import pprint  # Defining the host is optional and defaults to https://freechat.fun # See configuration.py for a list of all supported configuration parameters. configuration = freechat_sdk.Configuration(     host = \"https://freechat.fun\" )  # Configure Bearer authorization: bearerAuth configuration = freechat_sdk.Configuration(     access_token = os.environ[\"FREECHAT_TOKEN\"] )  # Enter a context with an instance of the API client with freechat_sdk.ApiClient(configuration) as api_client:     # Create an instance of the API class     api_instance = freechat_sdk.AccountApi(api_client)      try:         details = api_instance.get_user_details()         pprint(details)     except ApiException as e:         print(\"Exception when calling AccountClient->get_user_details: %s\\n\" % e) ```  #### TypeScript - **Installation** ```shell npm install freechat-sdk --save ```  - **Example**  Refer to [FreeChatApiContext.tsx](https://github.com/freechat-fun/freechat/blob/main/freechat-web/src/contexts/FreeChatApiProvider.tsx)  ## System Dependencies | | Projects | ---- | ---- | Application Framework | [Spring Boot](https://spring.io/projects/spring-boot/) | LLM Framework | [LangChain4j](https://docs.langchain4j.dev/) | Model Providers | [Ollama](https://ollama.com/), [OpenAI](https://platform.openai.com/), [Google AI](https://ai.google.dev/), [DashScope(Alibaba)](https://dashscope.aliyun.com/) | Channels | [Telegram](https://github.com/rubenlagus/TelegramBots) | Database Systems | [MySQL](https://www.mysql.com/), [Redis](https://redis.io/), [Milvus](https://milvus.io/) | Monitoring & Alerting | [Kube State Metrics](https://kubernetes.io/docs/concepts/cluster-administration/kube-state-metrics/), [Prometheus](https://prometheus.io/), [Promtail](https://grafana.com/docs/loki/latest/send-data/promtail/), [Loki](https://grafana.com/oss/loki/), [Grafana](https://grafana.com/) | OpenAPI Tools | [Springdoc-openapi](https://springdoc.org/), [OpenAPI Generator](https://github.com/OpenAPITools/openapi-generator), [OpenAPI Explorer](https://github.com/Authress-Engineering/openapi-explorer)  ## Collaboration ### Application Integration The FreeChat system is entirely oriented towards Open APIs. The site [freechat.fun](https://freechat.fun) is developed using its TypeScript SDK and hardly depends on private interfaces. You can use these online interfaces to develop your own applications or sites, making them fit your preferences. Currently, the online FreeChat service is completely free and there are no current plans for charging.  ### Model Integration FreeChat aims to explore AI virtual character technology with anthropomorphic characteristics. If you are researching this area and hope FreeChat supports your model, please contact us. We look forward to AI technology helping people create their own \"soul mates\" in the future.
 *
 * OpenAPI spec version: 3.1.0-beta
 *
 *
 * NOTE: This class is auto generated by OpenAPI Generator (https://openapi-generator.tech).
 * https://openapi-generator.tech
 * Do not edit the class manually.
 */

import { HttpFile } from '../http/http.js';

/**
* Character backend detailed information
*/
export class CharacterBackendDetailsDTO {
    /**
    * Request identifier
    */
    'requestId'?: string;
    /**
    * Character backend identifier
    */
    'backendId'?: string;
    /**
    * Creation time
    */
    'gmtCreate'?: Date;
    /**
    * Modification time
    */
    'gmtModified'?: Date;
    /**
    * Character immutable identifier
    */
    'characterUid'?: string;
    /**
    * Whether it is the default backend
    */
    'isDefault'?: boolean;
    /**
    * Prompt task identifier for chat
    */
    'chatPromptTaskId'?: string;
    /**
    * Prompt task identifier for greeting
    */
    'greetingPromptTaskId'?: string;
    /**
    * Moderation model for the character\'s response
    */
    'moderationModelId'?: string;
    /**
    * Api key name for moderation model
    */
    'moderationApiKeyName'?: string;
    /**
    * Api key value for moderation model
    */
    'moderationApiKeyValue'?: string;
    /**
    * Parameters for moderation model
    */
    'moderationParams'?: string;
    /**
    * Image model for the character
    */
    'imageModelId'?: string;
    /**
    * Api key name for image model
    */
    'imageApiKeyName'?: string;
    /**
    * Api key value for image model
    */
    'imageApiKeyValue'?: string;
    /**
    * Parameters for image model
    */
    'imageParams'?: string;
    /**
    * Max messages in the character\'s memory
    */
    'messageWindowSize'?: number;
    /**
    * Max turns (a turn includes a user message and a character reply) in the character\'s long term memory
    */
    'longTermMemoryWindowSize'?: number;
    /**
    * Minutes to wait for a proactive chat
    */
    'proactiveChatWaitingTime'?: number;
    /**
    * Initial quota when opening a chat
    */
    'initQuota'?: number;
    /**
    * Quota type: messages | tokens | none (not limited)
    */
    'quotaType'?: string;
    /**
    * Enable character album image retrieval tool
    */
    'enableAlbumTool'?: boolean;
    /**
    * Enable character homeostatic emotion feature
    */
    'enableEmotion'?: boolean;
    /**
    * Whether emotion state & explanation are visible to chat users
    */
    'emotionPublic'?: boolean;
    /**
    * Decision model identifier for emotion encoding
    */
    'emotionModelId'?: string;
    /**
    * Api key name for emotion decision model
    */
    'emotionApiKeyName'?: string;
    /**
    * Masked api key value for emotion decision model
    */
    'emotionApiKeyValue'?: string;
    /**
    * Parameters JSON for emotion decision model
    */
    'emotionParams'?: string;
    /**
    * Enable realtime voice/video Live feature
    */
    'enableLive'?: boolean;
    /**
    * Realtime Live model identifier
    */
    'liveModelId'?: string;
    /**
    * Api key name for realtime Live model
    */
    'liveApiKeyName'?: string;
    /**
    * Masked api key value for realtime Live model
    */
    'liveApiKeyValue'?: string;
    /**
    * Controlled parameters JSON for realtime Live model
    */
    'liveParams'?: string;
    /**
    * Initial Live trial quota in seconds
    */
    'liveInitQuota'?: number;
    /**
    * Live quota type: seconds | none
    */
    'liveQuotaType'?: string;
    /**
    * Telegram-assigned bot id
    */
    'tgBotId'?: number;
    /**
    * Telegram bot token issued by BotFather
    */
    'tgBotToken'?: string;
    /**
    * Telegram bot username resolved via getMe (null when bot not active)
    */
    'tgBotUsername'?: string;
    /**
    * Telegram invite link in the form https://t.me/<username> (null when bot not active)
    */
    'tgBotLink'?: string;

    static readonly discriminator: string | undefined = undefined;

    static readonly mapping: {[index: string]: string} | undefined = undefined;

    static readonly attributeTypeMap: Array<{name: string, baseName: string, type: string, format: string}> = [
        {
            "name": "requestId",
            "baseName": "requestId",
            "type": "string",
            "format": ""
        },
        {
            "name": "backendId",
            "baseName": "backendId",
            "type": "string",
            "format": ""
        },
        {
            "name": "gmtCreate",
            "baseName": "gmtCreate",
            "type": "Date",
            "format": "date-time"
        },
        {
            "name": "gmtModified",
            "baseName": "gmtModified",
            "type": "Date",
            "format": "date-time"
        },
        {
            "name": "characterUid",
            "baseName": "characterUid",
            "type": "string",
            "format": ""
        },
        {
            "name": "isDefault",
            "baseName": "isDefault",
            "type": "boolean",
            "format": ""
        },
        {
            "name": "chatPromptTaskId",
            "baseName": "chatPromptTaskId",
            "type": "string",
            "format": ""
        },
        {
            "name": "greetingPromptTaskId",
            "baseName": "greetingPromptTaskId",
            "type": "string",
            "format": ""
        },
        {
            "name": "moderationModelId",
            "baseName": "moderationModelId",
            "type": "string",
            "format": ""
        },
        {
            "name": "moderationApiKeyName",
            "baseName": "moderationApiKeyName",
            "type": "string",
            "format": ""
        },
        {
            "name": "moderationApiKeyValue",
            "baseName": "moderationApiKeyValue",
            "type": "string",
            "format": ""
        },
        {
            "name": "moderationParams",
            "baseName": "moderationParams",
            "type": "string",
            "format": ""
        },
        {
            "name": "imageModelId",
            "baseName": "imageModelId",
            "type": "string",
            "format": ""
        },
        {
            "name": "imageApiKeyName",
            "baseName": "imageApiKeyName",
            "type": "string",
            "format": ""
        },
        {
            "name": "imageApiKeyValue",
            "baseName": "imageApiKeyValue",
            "type": "string",
            "format": ""
        },
        {
            "name": "imageParams",
            "baseName": "imageParams",
            "type": "string",
            "format": ""
        },
        {
            "name": "messageWindowSize",
            "baseName": "messageWindowSize",
            "type": "number",
            "format": "int32"
        },
        {
            "name": "longTermMemoryWindowSize",
            "baseName": "longTermMemoryWindowSize",
            "type": "number",
            "format": "int32"
        },
        {
            "name": "proactiveChatWaitingTime",
            "baseName": "proactiveChatWaitingTime",
            "type": "number",
            "format": "int32"
        },
        {
            "name": "initQuota",
            "baseName": "initQuota",
            "type": "number",
            "format": "int64"
        },
        {
            "name": "quotaType",
            "baseName": "quotaType",
            "type": "string",
            "format": ""
        },
        {
            "name": "enableAlbumTool",
            "baseName": "enableAlbumTool",
            "type": "boolean",
            "format": ""
        },
        {
            "name": "enableEmotion",
            "baseName": "enableEmotion",
            "type": "boolean",
            "format": ""
        },
        {
            "name": "emotionPublic",
            "baseName": "emotionPublic",
            "type": "boolean",
            "format": ""
        },
        {
            "name": "emotionModelId",
            "baseName": "emotionModelId",
            "type": "string",
            "format": ""
        },
        {
            "name": "emotionApiKeyName",
            "baseName": "emotionApiKeyName",
            "type": "string",
            "format": ""
        },
        {
            "name": "emotionApiKeyValue",
            "baseName": "emotionApiKeyValue",
            "type": "string",
            "format": ""
        },
        {
            "name": "emotionParams",
            "baseName": "emotionParams",
            "type": "string",
            "format": ""
        },
        {
            "name": "enableLive",
            "baseName": "enableLive",
            "type": "boolean",
            "format": ""
        },
        {
            "name": "liveModelId",
            "baseName": "liveModelId",
            "type": "string",
            "format": ""
        },
        {
            "name": "liveApiKeyName",
            "baseName": "liveApiKeyName",
            "type": "string",
            "format": ""
        },
        {
            "name": "liveApiKeyValue",
            "baseName": "liveApiKeyValue",
            "type": "string",
            "format": ""
        },
        {
            "name": "liveParams",
            "baseName": "liveParams",
            "type": "string",
            "format": ""
        },
        {
            "name": "liveInitQuota",
            "baseName": "liveInitQuota",
            "type": "number",
            "format": "int64"
        },
        {
            "name": "liveQuotaType",
            "baseName": "liveQuotaType",
            "type": "string",
            "format": ""
        },
        {
            "name": "tgBotId",
            "baseName": "tgBotId",
            "type": "number",
            "format": "int64"
        },
        {
            "name": "tgBotToken",
            "baseName": "tgBotToken",
            "type": "string",
            "format": ""
        },
        {
            "name": "tgBotUsername",
            "baseName": "tgBotUsername",
            "type": "string",
            "format": ""
        },
        {
            "name": "tgBotLink",
            "baseName": "tgBotLink",
            "type": "string",
            "format": ""
        }    ];

    static getAttributeTypeMap() {
        return CharacterBackendDetailsDTO.attributeTypeMap;
    }

    public constructor() {
    }
}
