/*
 * FreeChat OpenAPI Definition
 * # FreeChat: Create Friends for Yourself with AI  English | [中文版](https://github.com/freechat-fun/freechat/blob/main/README.zh-CN.md)  ## Introduction Welcome! FreeChat aims to build a cloud-native, robust, and quickly commercializable enterprise-level AI virtual character platform.  It also serves as a prompt engineering platform.  It is recommended to run [Ollama](https://ollama.com/) + FreeChat locally to test your models. See the instructions below for [running locally](#running-locally)  ## Features - Primarily uses Java and emphasizes **security, robustness, scalability, traceability, and maintainability**. - Boasts **account systems and permission management**, supporting OAuth2 authentication, organizations, and fine-grained permission constraints. - Extensively employs distributed technologies, caching, and a **durable Chat Harness** to support **high concurrency** access. - Supports major **multi-provider LLMs** including **OpenAI**, **Google AI (Gemini)**, **Alibaba Cloud DashScope (Qwen)**, and local **Ollama** models. - Provides flexible character customization options, supports direct intervention in prompts, and supports **configuring multiple backends for each character**. - **Offers a comprehensive range of Open APIs (v3)**, with [more than 180 methods](https://freechat.fun/w/docs) and Java/Python/TypeScript SDKs, enabling easy construction of systems for end-users. - Supports **full-duplex realtime voice & video calls (Live)** with streaming captions, camera/screen sharing, and interruption across **OpenAI Realtime**, **Google Gemini Live**, and **DashScope Realtime**. - Supports **standalone image generation models** (DashScope Qwen-Image, OpenAI GPT-Image, Google Gemini Image) for dynamic character photo generation and mixed text-and-image replies. - Supports **tools, skills**, and **connectors (MCP)**. - Supports setting **RAG** (Retrieval Augmented Generation) for characters. - Supports **long-term memory and preset memory** for characters. - Supports characters evoking **proactive chat**. - Supports **multi-tenant quota limits** (chat messages/tokens and Live call trial duration). - Supports characters **importing and exporting**. - Supports **character-to-character chats**. - Supports chatting with characters via **Telegram** (and custom messaging channels). - Supports individual **debugging and sharing prompts**.  To connect another messaging service, see the [channel plugin developer guide](docs/channel-plugins.md).  ## Snapshots ### On PC #### Home Page ![Home Page Snapshot](https://freechat.fun/img/snapshot_w1.jpg) #### Chat View ![Chat View Snapshot](https://freechat.fun/img/snapshot_w2.jpg) #### Live View ![Live View Snapshot](https://freechat.fun/img/snapshot_w3.jpg)  ### On Mobile ![Chat Snapshot 1](https://freechat.fun/img/snapshot_m1.jpg) ![Chat Snapshot 2](https://freechat.fun/img/snapshot_m2.jpg)<br /> ![Chat Snapshot 3](https://freechat.fun/img/snapshot_m3.jpg) ![Chat Snapshot 4](https://freechat.fun/img/snapshot_m4.jpg)  ## Character Design ```mermaid flowchart TD     A(Character) --> B(Profile)     A --> C(Knowledge/RAG)     A --> D(Album)     A --> E(Backend-1)     A --> F(Backend-n...)     E --> G(Message Window)     E --> H(Long Term Memory Settings)     E --> I(Quota Limit)     E --> J(Chat/Greeting Prompt Tasks)     E --> P(Album / Image / Live)     E --> L(Moderation Settings)     J --> M(Model & Parameters)     J --> N(API Keys)     J --> O(Prompt Reference)     O --> R(Template)     O --> S(Variables)     O --> T(Version)     O --> U(...)     style L stroke-dasharray: 5, 5 ```  After setting up an unified persona and knowledge for a character, different backends can be configured. For example, different model may be adopted for different users based on cost considerations.  ## How to Play ### Online Website You can visit [freechat.fun](https://freechat.fun) to experience FreeChat. Share your designed AI character!  ### Running in a Kubernetes Cluster FreeChat is dedicated to the principles of cloud-native design. If you have a Kubernetes cluster, you can deploy FreeChat to your environment by following these steps:  1. Put the Kubernetes configuration file in the `configs/helm/` directory, named `kube-private.conf`. 2. Place the Helm configuration file in the same directory, named `values-private.yaml`. Make sure to reference the default `values.yaml` and customize the variables as needed. 3. Switch to the `scripts/` directory. 4. If needed, run `install-in.sh` to deploy `ingress-nginx` on the Kubernetes cluster. 5. If needed, run `install-cm.sh` to deploy `cert-manager` on the Kubernetes cluster, which automatically issues certificates for domains specified in `ingress.hosts`. 6. Run `install.sh` script to install FreeChat and its dependencies. 7. FreeChat aims to provide Open API services. If you like the interactive experience of [freechat.fun](https://freechat.fun), run `install-web.sh` to deploy the front-end application. 8. Run `restart.sh` to restart the service. 9. If you modified any Helm configuration files, use `upgrade.sh` to update the corresponding Kubernetes resources. 10. To remove specific resources, run the `uninstall*.sh` script corresponding to the resource you want to uninstall.  As a cloud-native application, the services FreeChat relies on are obtained and deployed to your cluster through the helm repository.  If you prefer cloud services with SLA (Service Level Agreement) guarantees, simply make the relevant settings in `configs/helm/values-private.yaml`: ```yaml mysql:   enabled: false   url: <your mysql url>   auth:     rootPassword: <your mysql root password>     username: <your mysql username>     password: <your mysql password for the username>  redis:   enabled: false   url: <your redis url>   auth:     password: <your redis password>   milvus:   enabled: false   url: <your milvus url>   milvus:     auth:       token: <your milvus api-key> ```  With this, FreeChat will not automatically install these services, but rather use the configuration information to connect directly.  If your Kubernetes cluster does not have a standalone monitoring system, you can enable the following switch. This will install Prometheus and Grafana services in the same namespace, dedicated to monitoring the status of the services under the FreeChat application: ```yaml prometheus:   enabled: true grafana:   enabled: true ```  ### Running Locally You can also run FreeChat locally. Currently supported on MacOS and Linux (although only tested on MacOS). You need to install the Docker toolset and have a network that can access [Docker Hub](https://hub.docker.com/).  Once ready, enter the `scripts/` directory and run `local-run.sh`, which will download and run the necessary docker containers. After a successful startup, you can access `http://localhost` via a browser to see the locally running freechat.fun. The built-in administrator username and password are \"admin:freechat\". Use `local-run.sh --help` to view the supported options of the script. Good luck!  ### Running in an IDE To run FreeChat in an IDE, you need to start all dependent services first but do not need to run the container for the FreeChat application itself. You can execute the `scripts/local-deps.sh` script to start services like `MySQL`, `Redis`, `Milvus`, etc., locally. Once done, open and debug `freechat-start/src/main/java/fun/freechat/Application.java`。Make sure you have set the following startup VM options: ```shell -Dspring.config.location=classpath:/application.yml \\ -DAPP_HOME=local-data/freechat \\ -Dspring.profiles.active=local ```  ### Use SDK #### Java - **Dependency** ```xml <dependency>   <groupId>fun.freechat</groupId>   <artifactId>freechat-sdk</artifactId>   <version>${freechat-sdk.version}</version> </dependency> ```  - **Example** ```java import fun.freechat.client.ApiClient; import fun.freechat.client.ApiException; import fun.freechat.client.Configuration; import fun.freechat.client.api.AccountApi; import fun.freechat.client.auth.ApiKeyAuth; import fun.freechat.client.model.UserDetailsDTO;  public class AccountClientExample {     public static void main(String[] args) {         ApiClient defaultClient = Configuration.getDefaultApiClient();         defaultClient.setBasePath(\"https://freechat.fun\");                  // Configure HTTP bearer authorization: bearerAuth         HttpBearerAuth bearerAuth = (HttpBearerAuth) defaultClient.getAuthentication(\"bearerAuth\");         bearerAuth.setBearerToken(\"FREECHAT_TOKEN\");          AccountApi apiInstance = new AccountApi(defaultClient);         try {             UserDetailsDTO result = apiInstance.getUserDetails();             System.out.println(result);         } catch (ApiException e) {             e.printStackTrace();         }     } } ```  #### Python - **Installation** ```shell pip install freechat-sdk ```  - **Example** ```python import freechat_sdk from freechat_sdk.rest import ApiException from pprint import pprint  # Defining the host is optional and defaults to https://freechat.fun # See configuration.py for a list of all supported configuration parameters. configuration = freechat_sdk.Configuration(     host = \"https://freechat.fun\" )  # Configure Bearer authorization: bearerAuth configuration = freechat_sdk.Configuration(     access_token = os.environ[\"FREECHAT_TOKEN\"] )  # Enter a context with an instance of the API client with freechat_sdk.ApiClient(configuration) as api_client:     # Create an instance of the API class     api_instance = freechat_sdk.AccountApi(api_client)      try:         details = api_instance.get_user_details()         pprint(details)     except ApiException as e:         print(\"Exception when calling AccountClient->get_user_details: %s\\n\" % e) ```  #### TypeScript - **Installation** ```shell npm install freechat-sdk --save ```  - **Example**  Refer to [FreeChatApiContext.tsx](https://github.com/freechat-fun/freechat/blob/main/freechat-web/src/contexts/FreeChatApiProvider.tsx)  ## System Dependencies | | Projects | ---- | ---- | Application Framework | [Spring Boot](https://spring.io/projects/spring-boot/) | LLM Framework | [LangChain4j](https://docs.langchain4j.dev/) | Model Providers | [Ollama](https://ollama.com/), [OpenAI](https://platform.openai.com/), [Google AI](https://ai.google.dev/), [DashScope(Alibaba)](https://dashscope.aliyun.com/) | Channels | [Telegram](https://github.com/rubenlagus/TelegramBots) | Database Systems | [MySQL](https://www.mysql.com/), [Redis](https://redis.io/), [Milvus](https://milvus.io/) | Monitoring & Alerting | [Kube State Metrics](https://kubernetes.io/docs/concepts/cluster-administration/kube-state-metrics/), [Prometheus](https://prometheus.io/), [Promtail](https://grafana.com/docs/loki/latest/send-data/promtail/), [Loki](https://grafana.com/oss/loki/), [Grafana](https://grafana.com/) | OpenAPI Tools | [Springdoc-openapi](https://springdoc.org/), [OpenAPI Generator](https://github.com/OpenAPITools/openapi-generator), [OpenAPI Explorer](https://github.com/Authress-Engineering/openapi-explorer)  ## Collaboration ### Application Integration The FreeChat system is entirely oriented towards Open APIs. The site [freechat.fun](https://freechat.fun) is developed using its TypeScript SDK and hardly depends on private interfaces. You can use these online interfaces to develop your own applications or sites, making them fit your preferences. Currently, the online FreeChat service is completely free and there are no current plans for charging.  ### Model Integration FreeChat aims to explore AI virtual character technology with anthropomorphic characteristics. If you are researching this area and hope FreeChat supports your model, please contact us. We look forward to AI technology helping people create their own \"soul mates\" in the future.
 *
 * The version of the OpenAPI document: 3.0.0
 *
 *
 * NOTE: This class is auto generated by OpenAPI Generator (https://openapi-generator.tech).
 * https://openapi-generator.tech
 * Do not edit the class manually.
 */


package fun.freechat.client.model;

import java.util.Objects;
import com.google.gson.TypeAdapter;
import com.google.gson.annotations.JsonAdapter;
import com.google.gson.annotations.SerializedName;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.Arrays;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonNull;
import com.google.gson.JsonParseException;
import com.google.gson.TypeAdapterFactory;
import com.google.gson.reflect.TypeToken;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import fun.freechat.client.JSON;

/**
 * Character backend detailed information
 */
@javax.annotation.Generated(value = "org.openapitools.codegen.languages.JavaClientCodegen", comments = "Generator version: 7.26.0")
public class CharacterBackendDetailsDTO {
  public static final String SERIALIZED_NAME_REQUEST_ID = "requestId";
  @SerializedName(SERIALIZED_NAME_REQUEST_ID)
  @javax.annotation.Nullable
  private String requestId;

  public static final String SERIALIZED_NAME_BACKEND_ID = "backendId";
  @SerializedName(SERIALIZED_NAME_BACKEND_ID)
  @javax.annotation.Nullable
  private String backendId;

  public static final String SERIALIZED_NAME_GMT_CREATE = "gmtCreate";
  @SerializedName(SERIALIZED_NAME_GMT_CREATE)
  @javax.annotation.Nullable
  private OffsetDateTime gmtCreate;

  public static final String SERIALIZED_NAME_GMT_MODIFIED = "gmtModified";
  @SerializedName(SERIALIZED_NAME_GMT_MODIFIED)
  @javax.annotation.Nullable
  private OffsetDateTime gmtModified;

  public static final String SERIALIZED_NAME_CHARACTER_UID = "characterUid";
  @SerializedName(SERIALIZED_NAME_CHARACTER_UID)
  @javax.annotation.Nullable
  private String characterUid;

  public static final String SERIALIZED_NAME_IS_DEFAULT = "isDefault";
  @SerializedName(SERIALIZED_NAME_IS_DEFAULT)
  @javax.annotation.Nullable
  private Boolean isDefault;

  public static final String SERIALIZED_NAME_CHAT_PROMPT_TASK_ID = "chatPromptTaskId";
  @SerializedName(SERIALIZED_NAME_CHAT_PROMPT_TASK_ID)
  @javax.annotation.Nullable
  private String chatPromptTaskId;

  public static final String SERIALIZED_NAME_GREETING_PROMPT_TASK_ID = "greetingPromptTaskId";
  @SerializedName(SERIALIZED_NAME_GREETING_PROMPT_TASK_ID)
  @javax.annotation.Nullable
  private String greetingPromptTaskId;

  public static final String SERIALIZED_NAME_MODERATION_MODEL_ID = "moderationModelId";
  @SerializedName(SERIALIZED_NAME_MODERATION_MODEL_ID)
  @javax.annotation.Nullable
  private String moderationModelId;

  public static final String SERIALIZED_NAME_MODERATION_API_KEY_NAME = "moderationApiKeyName";
  @SerializedName(SERIALIZED_NAME_MODERATION_API_KEY_NAME)
  @javax.annotation.Nullable
  private String moderationApiKeyName;

  public static final String SERIALIZED_NAME_MODERATION_API_KEY_VALUE = "moderationApiKeyValue";
  @SerializedName(SERIALIZED_NAME_MODERATION_API_KEY_VALUE)
  @javax.annotation.Nullable
  private String moderationApiKeyValue;

  public static final String SERIALIZED_NAME_MODERATION_PARAMS = "moderationParams";
  @SerializedName(SERIALIZED_NAME_MODERATION_PARAMS)
  @javax.annotation.Nullable
  private String moderationParams;

  public static final String SERIALIZED_NAME_IMAGE_MODEL_ID = "imageModelId";
  @SerializedName(SERIALIZED_NAME_IMAGE_MODEL_ID)
  @javax.annotation.Nullable
  private String imageModelId;

  public static final String SERIALIZED_NAME_IMAGE_API_KEY_NAME = "imageApiKeyName";
  @SerializedName(SERIALIZED_NAME_IMAGE_API_KEY_NAME)
  @javax.annotation.Nullable
  private String imageApiKeyName;

  public static final String SERIALIZED_NAME_IMAGE_API_KEY_VALUE = "imageApiKeyValue";
  @SerializedName(SERIALIZED_NAME_IMAGE_API_KEY_VALUE)
  @javax.annotation.Nullable
  private String imageApiKeyValue;

  public static final String SERIALIZED_NAME_IMAGE_PARAMS = "imageParams";
  @SerializedName(SERIALIZED_NAME_IMAGE_PARAMS)
  @javax.annotation.Nullable
  private String imageParams;

  public static final String SERIALIZED_NAME_MESSAGE_WINDOW_SIZE = "messageWindowSize";
  @SerializedName(SERIALIZED_NAME_MESSAGE_WINDOW_SIZE)
  @javax.annotation.Nullable
  private Integer messageWindowSize;

  public static final String SERIALIZED_NAME_LONG_TERM_MEMORY_WINDOW_SIZE = "longTermMemoryWindowSize";
  @SerializedName(SERIALIZED_NAME_LONG_TERM_MEMORY_WINDOW_SIZE)
  @javax.annotation.Nullable
  private Integer longTermMemoryWindowSize;

  public static final String SERIALIZED_NAME_PROACTIVE_CHAT_WAITING_TIME = "proactiveChatWaitingTime";
  @SerializedName(SERIALIZED_NAME_PROACTIVE_CHAT_WAITING_TIME)
  @javax.annotation.Nullable
  private Integer proactiveChatWaitingTime;

  public static final String SERIALIZED_NAME_INIT_QUOTA = "initQuota";
  @SerializedName(SERIALIZED_NAME_INIT_QUOTA)
  @javax.annotation.Nullable
  private Long initQuota;

  public static final String SERIALIZED_NAME_QUOTA_TYPE = "quotaType";
  @SerializedName(SERIALIZED_NAME_QUOTA_TYPE)
  @javax.annotation.Nullable
  private String quotaType;

  public static final String SERIALIZED_NAME_ENABLE_ALBUM_TOOL = "enableAlbumTool";
  @SerializedName(SERIALIZED_NAME_ENABLE_ALBUM_TOOL)
  @javax.annotation.Nullable
  private Boolean enableAlbumTool;

  public static final String SERIALIZED_NAME_ENABLE_LIVE = "enableLive";
  @SerializedName(SERIALIZED_NAME_ENABLE_LIVE)
  @javax.annotation.Nullable
  private Boolean enableLive;

  public static final String SERIALIZED_NAME_LIVE_MODEL_ID = "liveModelId";
  @SerializedName(SERIALIZED_NAME_LIVE_MODEL_ID)
  @javax.annotation.Nullable
  private String liveModelId;

  public static final String SERIALIZED_NAME_LIVE_API_KEY_NAME = "liveApiKeyName";
  @SerializedName(SERIALIZED_NAME_LIVE_API_KEY_NAME)
  @javax.annotation.Nullable
  private String liveApiKeyName;

  public static final String SERIALIZED_NAME_LIVE_API_KEY_VALUE = "liveApiKeyValue";
  @SerializedName(SERIALIZED_NAME_LIVE_API_KEY_VALUE)
  @javax.annotation.Nullable
  private String liveApiKeyValue;

  public static final String SERIALIZED_NAME_LIVE_PARAMS = "liveParams";
  @SerializedName(SERIALIZED_NAME_LIVE_PARAMS)
  @javax.annotation.Nullable
  private String liveParams;

  public static final String SERIALIZED_NAME_LIVE_INIT_QUOTA = "liveInitQuota";
  @SerializedName(SERIALIZED_NAME_LIVE_INIT_QUOTA)
  @javax.annotation.Nullable
  private Long liveInitQuota;

  public static final String SERIALIZED_NAME_LIVE_QUOTA_TYPE = "liveQuotaType";
  @SerializedName(SERIALIZED_NAME_LIVE_QUOTA_TYPE)
  @javax.annotation.Nullable
  private String liveQuotaType;

  public static final String SERIALIZED_NAME_TG_BOT_ID = "tgBotId";
  @SerializedName(SERIALIZED_NAME_TG_BOT_ID)
  @javax.annotation.Nullable
  private Long tgBotId;

  public static final String SERIALIZED_NAME_TG_BOT_TOKEN = "tgBotToken";
  @SerializedName(SERIALIZED_NAME_TG_BOT_TOKEN)
  @javax.annotation.Nullable
  private String tgBotToken;

  public static final String SERIALIZED_NAME_TG_BOT_USERNAME = "tgBotUsername";
  @SerializedName(SERIALIZED_NAME_TG_BOT_USERNAME)
  @javax.annotation.Nullable
  private String tgBotUsername;

  public static final String SERIALIZED_NAME_TG_BOT_LINK = "tgBotLink";
  @SerializedName(SERIALIZED_NAME_TG_BOT_LINK)
  @javax.annotation.Nullable
  private String tgBotLink;

  public CharacterBackendDetailsDTO() {
  }

  public CharacterBackendDetailsDTO requestId(@javax.annotation.Nullable String requestId) {
    this.requestId = requestId;
    return this;
  }

  /**
   * Request identifier
   * @return requestId
   */
  @javax.annotation.Nullable
  public String getRequestId() {
    return requestId;
  }

  public void setRequestId(@javax.annotation.Nullable String requestId) {
    this.requestId = requestId;
  }


  public CharacterBackendDetailsDTO backendId(@javax.annotation.Nullable String backendId) {
    this.backendId = backendId;
    return this;
  }

  /**
   * Character backend identifier
   * @return backendId
   */
  @javax.annotation.Nullable
  public String getBackendId() {
    return backendId;
  }

  public void setBackendId(@javax.annotation.Nullable String backendId) {
    this.backendId = backendId;
  }


  public CharacterBackendDetailsDTO gmtCreate(@javax.annotation.Nullable OffsetDateTime gmtCreate) {
    this.gmtCreate = gmtCreate;
    return this;
  }

  /**
   * Creation time
   * @return gmtCreate
   */
  @javax.annotation.Nullable
  public OffsetDateTime getGmtCreate() {
    return gmtCreate;
  }

  public void setGmtCreate(@javax.annotation.Nullable OffsetDateTime gmtCreate) {
    this.gmtCreate = gmtCreate;
  }


  public CharacterBackendDetailsDTO gmtModified(@javax.annotation.Nullable OffsetDateTime gmtModified) {
    this.gmtModified = gmtModified;
    return this;
  }

  /**
   * Modification time
   * @return gmtModified
   */
  @javax.annotation.Nullable
  public OffsetDateTime getGmtModified() {
    return gmtModified;
  }

  public void setGmtModified(@javax.annotation.Nullable OffsetDateTime gmtModified) {
    this.gmtModified = gmtModified;
  }


  public CharacterBackendDetailsDTO characterUid(@javax.annotation.Nullable String characterUid) {
    this.characterUid = characterUid;
    return this;
  }

  /**
   * Character immutable identifier
   * @return characterUid
   */
  @javax.annotation.Nullable
  public String getCharacterUid() {
    return characterUid;
  }

  public void setCharacterUid(@javax.annotation.Nullable String characterUid) {
    this.characterUid = characterUid;
  }


  public CharacterBackendDetailsDTO isDefault(@javax.annotation.Nullable Boolean isDefault) {
    this.isDefault = isDefault;
    return this;
  }

  /**
   * Whether it is the default backend
   * @return isDefault
   */
  @javax.annotation.Nullable
  public Boolean isIsDefault() {
    return isDefault;
  }

  public void setIsDefault(@javax.annotation.Nullable Boolean isDefault) {
    this.isDefault = isDefault;
  }


  public CharacterBackendDetailsDTO chatPromptTaskId(@javax.annotation.Nullable String chatPromptTaskId) {
    this.chatPromptTaskId = chatPromptTaskId;
    return this;
  }

  /**
   * Prompt task identifier for chat
   * @return chatPromptTaskId
   */
  @javax.annotation.Nullable
  public String getChatPromptTaskId() {
    return chatPromptTaskId;
  }

  public void setChatPromptTaskId(@javax.annotation.Nullable String chatPromptTaskId) {
    this.chatPromptTaskId = chatPromptTaskId;
  }


  public CharacterBackendDetailsDTO greetingPromptTaskId(@javax.annotation.Nullable String greetingPromptTaskId) {
    this.greetingPromptTaskId = greetingPromptTaskId;
    return this;
  }

  /**
   * Prompt task identifier for greeting
   * @return greetingPromptTaskId
   */
  @javax.annotation.Nullable
  public String getGreetingPromptTaskId() {
    return greetingPromptTaskId;
  }

  public void setGreetingPromptTaskId(@javax.annotation.Nullable String greetingPromptTaskId) {
    this.greetingPromptTaskId = greetingPromptTaskId;
  }


  public CharacterBackendDetailsDTO moderationModelId(@javax.annotation.Nullable String moderationModelId) {
    this.moderationModelId = moderationModelId;
    return this;
  }

  /**
   * Moderation model for the character&#39;s response
   * @return moderationModelId
   */
  @javax.annotation.Nullable
  public String getModerationModelId() {
    return moderationModelId;
  }

  public void setModerationModelId(@javax.annotation.Nullable String moderationModelId) {
    this.moderationModelId = moderationModelId;
  }


  public CharacterBackendDetailsDTO moderationApiKeyName(@javax.annotation.Nullable String moderationApiKeyName) {
    this.moderationApiKeyName = moderationApiKeyName;
    return this;
  }

  /**
   * Api key name for moderation model
   * @return moderationApiKeyName
   */
  @javax.annotation.Nullable
  public String getModerationApiKeyName() {
    return moderationApiKeyName;
  }

  public void setModerationApiKeyName(@javax.annotation.Nullable String moderationApiKeyName) {
    this.moderationApiKeyName = moderationApiKeyName;
  }


  public CharacterBackendDetailsDTO moderationApiKeyValue(@javax.annotation.Nullable String moderationApiKeyValue) {
    this.moderationApiKeyValue = moderationApiKeyValue;
    return this;
  }

  /**
   * Api key value for moderation model
   * @return moderationApiKeyValue
   */
  @javax.annotation.Nullable
  public String getModerationApiKeyValue() {
    return moderationApiKeyValue;
  }

  public void setModerationApiKeyValue(@javax.annotation.Nullable String moderationApiKeyValue) {
    this.moderationApiKeyValue = moderationApiKeyValue;
  }


  public CharacterBackendDetailsDTO moderationParams(@javax.annotation.Nullable String moderationParams) {
    this.moderationParams = moderationParams;
    return this;
  }

  /**
   * Parameters for moderation model
   * @return moderationParams
   */
  @javax.annotation.Nullable
  public String getModerationParams() {
    return moderationParams;
  }

  public void setModerationParams(@javax.annotation.Nullable String moderationParams) {
    this.moderationParams = moderationParams;
  }


  public CharacterBackendDetailsDTO imageModelId(@javax.annotation.Nullable String imageModelId) {
    this.imageModelId = imageModelId;
    return this;
  }

  /**
   * Image model for the character
   * @return imageModelId
   */
  @javax.annotation.Nullable
  public String getImageModelId() {
    return imageModelId;
  }

  public void setImageModelId(@javax.annotation.Nullable String imageModelId) {
    this.imageModelId = imageModelId;
  }


  public CharacterBackendDetailsDTO imageApiKeyName(@javax.annotation.Nullable String imageApiKeyName) {
    this.imageApiKeyName = imageApiKeyName;
    return this;
  }

  /**
   * Api key name for image model
   * @return imageApiKeyName
   */
  @javax.annotation.Nullable
  public String getImageApiKeyName() {
    return imageApiKeyName;
  }

  public void setImageApiKeyName(@javax.annotation.Nullable String imageApiKeyName) {
    this.imageApiKeyName = imageApiKeyName;
  }


  public CharacterBackendDetailsDTO imageApiKeyValue(@javax.annotation.Nullable String imageApiKeyValue) {
    this.imageApiKeyValue = imageApiKeyValue;
    return this;
  }

  /**
   * Api key value for image model
   * @return imageApiKeyValue
   */
  @javax.annotation.Nullable
  public String getImageApiKeyValue() {
    return imageApiKeyValue;
  }

  public void setImageApiKeyValue(@javax.annotation.Nullable String imageApiKeyValue) {
    this.imageApiKeyValue = imageApiKeyValue;
  }


  public CharacterBackendDetailsDTO imageParams(@javax.annotation.Nullable String imageParams) {
    this.imageParams = imageParams;
    return this;
  }

  /**
   * Parameters for image model
   * @return imageParams
   */
  @javax.annotation.Nullable
  public String getImageParams() {
    return imageParams;
  }

  public void setImageParams(@javax.annotation.Nullable String imageParams) {
    this.imageParams = imageParams;
  }


  public CharacterBackendDetailsDTO messageWindowSize(@javax.annotation.Nullable Integer messageWindowSize) {
    this.messageWindowSize = messageWindowSize;
    return this;
  }

  /**
   * Max messages in the character&#39;s memory
   * @return messageWindowSize
   */
  @javax.annotation.Nullable
  public Integer getMessageWindowSize() {
    return messageWindowSize;
  }

  public void setMessageWindowSize(@javax.annotation.Nullable Integer messageWindowSize) {
    this.messageWindowSize = messageWindowSize;
  }


  public CharacterBackendDetailsDTO longTermMemoryWindowSize(@javax.annotation.Nullable Integer longTermMemoryWindowSize) {
    this.longTermMemoryWindowSize = longTermMemoryWindowSize;
    return this;
  }

  /**
   * Max turns (a turn includes a user message and a character reply) in the character&#39;s long term memory
   * @return longTermMemoryWindowSize
   */
  @javax.annotation.Nullable
  public Integer getLongTermMemoryWindowSize() {
    return longTermMemoryWindowSize;
  }

  public void setLongTermMemoryWindowSize(@javax.annotation.Nullable Integer longTermMemoryWindowSize) {
    this.longTermMemoryWindowSize = longTermMemoryWindowSize;
  }


  public CharacterBackendDetailsDTO proactiveChatWaitingTime(@javax.annotation.Nullable Integer proactiveChatWaitingTime) {
    this.proactiveChatWaitingTime = proactiveChatWaitingTime;
    return this;
  }

  /**
   * Minutes to wait for a proactive chat
   * @return proactiveChatWaitingTime
   */
  @javax.annotation.Nullable
  public Integer getProactiveChatWaitingTime() {
    return proactiveChatWaitingTime;
  }

  public void setProactiveChatWaitingTime(@javax.annotation.Nullable Integer proactiveChatWaitingTime) {
    this.proactiveChatWaitingTime = proactiveChatWaitingTime;
  }


  public CharacterBackendDetailsDTO initQuota(@javax.annotation.Nullable Long initQuota) {
    this.initQuota = initQuota;
    return this;
  }

  /**
   * Initial quota when opening a chat
   * @return initQuota
   */
  @javax.annotation.Nullable
  public Long getInitQuota() {
    return initQuota;
  }

  public void setInitQuota(@javax.annotation.Nullable Long initQuota) {
    this.initQuota = initQuota;
  }


  public CharacterBackendDetailsDTO quotaType(@javax.annotation.Nullable String quotaType) {
    this.quotaType = quotaType;
    return this;
  }

  /**
   * Quota type: messages | tokens | none (not limited)
   * @return quotaType
   */
  @javax.annotation.Nullable
  public String getQuotaType() {
    return quotaType;
  }

  public void setQuotaType(@javax.annotation.Nullable String quotaType) {
    this.quotaType = quotaType;
  }


  public CharacterBackendDetailsDTO enableAlbumTool(@javax.annotation.Nullable Boolean enableAlbumTool) {
    this.enableAlbumTool = enableAlbumTool;
    return this;
  }

  /**
   * Enable character album image retrieval tool
   * @return enableAlbumTool
   */
  @javax.annotation.Nullable
  public Boolean isEnableAlbumTool() {
    return enableAlbumTool;
  }

  public void setEnableAlbumTool(@javax.annotation.Nullable Boolean enableAlbumTool) {
    this.enableAlbumTool = enableAlbumTool;
  }


  public CharacterBackendDetailsDTO enableLive(@javax.annotation.Nullable Boolean enableLive) {
    this.enableLive = enableLive;
    return this;
  }

  /**
   * Enable realtime voice/video Live feature
   * @return enableLive
   */
  @javax.annotation.Nullable
  public Boolean isEnableLive() {
    return enableLive;
  }

  public void setEnableLive(@javax.annotation.Nullable Boolean enableLive) {
    this.enableLive = enableLive;
  }


  public CharacterBackendDetailsDTO liveModelId(@javax.annotation.Nullable String liveModelId) {
    this.liveModelId = liveModelId;
    return this;
  }

  /**
   * Realtime Live model identifier
   * @return liveModelId
   */
  @javax.annotation.Nullable
  public String getLiveModelId() {
    return liveModelId;
  }

  public void setLiveModelId(@javax.annotation.Nullable String liveModelId) {
    this.liveModelId = liveModelId;
  }


  public CharacterBackendDetailsDTO liveApiKeyName(@javax.annotation.Nullable String liveApiKeyName) {
    this.liveApiKeyName = liveApiKeyName;
    return this;
  }

  /**
   * Api key name for realtime Live model
   * @return liveApiKeyName
   */
  @javax.annotation.Nullable
  public String getLiveApiKeyName() {
    return liveApiKeyName;
  }

  public void setLiveApiKeyName(@javax.annotation.Nullable String liveApiKeyName) {
    this.liveApiKeyName = liveApiKeyName;
  }


  public CharacterBackendDetailsDTO liveApiKeyValue(@javax.annotation.Nullable String liveApiKeyValue) {
    this.liveApiKeyValue = liveApiKeyValue;
    return this;
  }

  /**
   * Masked api key value for realtime Live model
   * @return liveApiKeyValue
   */
  @javax.annotation.Nullable
  public String getLiveApiKeyValue() {
    return liveApiKeyValue;
  }

  public void setLiveApiKeyValue(@javax.annotation.Nullable String liveApiKeyValue) {
    this.liveApiKeyValue = liveApiKeyValue;
  }


  public CharacterBackendDetailsDTO liveParams(@javax.annotation.Nullable String liveParams) {
    this.liveParams = liveParams;
    return this;
  }

  /**
   * Controlled parameters JSON for realtime Live model
   * @return liveParams
   */
  @javax.annotation.Nullable
  public String getLiveParams() {
    return liveParams;
  }

  public void setLiveParams(@javax.annotation.Nullable String liveParams) {
    this.liveParams = liveParams;
  }


  public CharacterBackendDetailsDTO liveInitQuota(@javax.annotation.Nullable Long liveInitQuota) {
    this.liveInitQuota = liveInitQuota;
    return this;
  }

  /**
   * Initial Live trial quota in seconds
   * @return liveInitQuota
   */
  @javax.annotation.Nullable
  public Long getLiveInitQuota() {
    return liveInitQuota;
  }

  public void setLiveInitQuota(@javax.annotation.Nullable Long liveInitQuota) {
    this.liveInitQuota = liveInitQuota;
  }


  public CharacterBackendDetailsDTO liveQuotaType(@javax.annotation.Nullable String liveQuotaType) {
    this.liveQuotaType = liveQuotaType;
    return this;
  }

  /**
   * Live quota type: seconds | none
   * @return liveQuotaType
   */
  @javax.annotation.Nullable
  public String getLiveQuotaType() {
    return liveQuotaType;
  }

  public void setLiveQuotaType(@javax.annotation.Nullable String liveQuotaType) {
    this.liveQuotaType = liveQuotaType;
  }


  public CharacterBackendDetailsDTO tgBotId(@javax.annotation.Nullable Long tgBotId) {
    this.tgBotId = tgBotId;
    return this;
  }

  /**
   * Telegram-assigned bot id
   * @return tgBotId
   */
  @javax.annotation.Nullable
  public Long getTgBotId() {
    return tgBotId;
  }

  public void setTgBotId(@javax.annotation.Nullable Long tgBotId) {
    this.tgBotId = tgBotId;
  }


  public CharacterBackendDetailsDTO tgBotToken(@javax.annotation.Nullable String tgBotToken) {
    this.tgBotToken = tgBotToken;
    return this;
  }

  /**
   * Telegram bot token issued by BotFather
   * @return tgBotToken
   */
  @javax.annotation.Nullable
  public String getTgBotToken() {
    return tgBotToken;
  }

  public void setTgBotToken(@javax.annotation.Nullable String tgBotToken) {
    this.tgBotToken = tgBotToken;
  }


  public CharacterBackendDetailsDTO tgBotUsername(@javax.annotation.Nullable String tgBotUsername) {
    this.tgBotUsername = tgBotUsername;
    return this;
  }

  /**
   * Telegram bot username resolved via getMe (null when bot not active)
   * @return tgBotUsername
   */
  @javax.annotation.Nullable
  public String getTgBotUsername() {
    return tgBotUsername;
  }

  public void setTgBotUsername(@javax.annotation.Nullable String tgBotUsername) {
    this.tgBotUsername = tgBotUsername;
  }


  public CharacterBackendDetailsDTO tgBotLink(@javax.annotation.Nullable String tgBotLink) {
    this.tgBotLink = tgBotLink;
    return this;
  }

  /**
   * Telegram invite link in the form https://t.me/&lt;username&gt; (null when bot not active)
   * @return tgBotLink
   */
  @javax.annotation.Nullable
  public String getTgBotLink() {
    return tgBotLink;
  }

  public void setTgBotLink(@javax.annotation.Nullable String tgBotLink) {
    this.tgBotLink = tgBotLink;
  }

  /**
   * A container for additional, undeclared properties.
   * This is a holder for any undeclared properties as specified with
   * the 'additionalProperties' keyword in the OAS document.
   */
  private Map<String, Object> additionalProperties;

  /**
   * Set the additional (undeclared) property with the specified name and value.
   * If the property does not already exist, create it otherwise replace it.
   *
   * @param key name of the property
   * @param value value of the property
   * @return the CharacterBackendDetailsDTO instance itself
   */
  public CharacterBackendDetailsDTO putAdditionalProperty(String key, Object value) {
    if (this.additionalProperties == null) {
        this.additionalProperties = new HashMap<String, Object>();
    }
    this.additionalProperties.put(key, value);
    return this;
  }

  /**
   * Return the additional (undeclared) property.
   *
   * @return a map of objects
   */
  public Map<String, Object> getAdditionalProperties() {
    return additionalProperties;
  }

  /**
   * Return the additional (undeclared) property with the specified name.
   *
   * @param key name of the property
   * @return an object
   */
  public Object getAdditionalProperty(String key) {
    if (this.additionalProperties == null) {
        return null;
    }
    return this.additionalProperties.get(key);
  }


  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    CharacterBackendDetailsDTO characterBackendDetailsDTO = (CharacterBackendDetailsDTO) o;
    return Objects.equals(this.requestId, characterBackendDetailsDTO.requestId) &&
        Objects.equals(this.backendId, characterBackendDetailsDTO.backendId) &&
        Objects.equals(this.gmtCreate, characterBackendDetailsDTO.gmtCreate) &&
        Objects.equals(this.gmtModified, characterBackendDetailsDTO.gmtModified) &&
        Objects.equals(this.characterUid, characterBackendDetailsDTO.characterUid) &&
        Objects.equals(this.isDefault, characterBackendDetailsDTO.isDefault) &&
        Objects.equals(this.chatPromptTaskId, characterBackendDetailsDTO.chatPromptTaskId) &&
        Objects.equals(this.greetingPromptTaskId, characterBackendDetailsDTO.greetingPromptTaskId) &&
        Objects.equals(this.moderationModelId, characterBackendDetailsDTO.moderationModelId) &&
        Objects.equals(this.moderationApiKeyName, characterBackendDetailsDTO.moderationApiKeyName) &&
        Objects.equals(this.moderationApiKeyValue, characterBackendDetailsDTO.moderationApiKeyValue) &&
        Objects.equals(this.moderationParams, characterBackendDetailsDTO.moderationParams) &&
        Objects.equals(this.imageModelId, characterBackendDetailsDTO.imageModelId) &&
        Objects.equals(this.imageApiKeyName, characterBackendDetailsDTO.imageApiKeyName) &&
        Objects.equals(this.imageApiKeyValue, characterBackendDetailsDTO.imageApiKeyValue) &&
        Objects.equals(this.imageParams, characterBackendDetailsDTO.imageParams) &&
        Objects.equals(this.messageWindowSize, characterBackendDetailsDTO.messageWindowSize) &&
        Objects.equals(this.longTermMemoryWindowSize, characterBackendDetailsDTO.longTermMemoryWindowSize) &&
        Objects.equals(this.proactiveChatWaitingTime, characterBackendDetailsDTO.proactiveChatWaitingTime) &&
        Objects.equals(this.initQuota, characterBackendDetailsDTO.initQuota) &&
        Objects.equals(this.quotaType, characterBackendDetailsDTO.quotaType) &&
        Objects.equals(this.enableAlbumTool, characterBackendDetailsDTO.enableAlbumTool) &&
        Objects.equals(this.enableLive, characterBackendDetailsDTO.enableLive) &&
        Objects.equals(this.liveModelId, characterBackendDetailsDTO.liveModelId) &&
        Objects.equals(this.liveApiKeyName, characterBackendDetailsDTO.liveApiKeyName) &&
        Objects.equals(this.liveApiKeyValue, characterBackendDetailsDTO.liveApiKeyValue) &&
        Objects.equals(this.liveParams, characterBackendDetailsDTO.liveParams) &&
        Objects.equals(this.liveInitQuota, characterBackendDetailsDTO.liveInitQuota) &&
        Objects.equals(this.liveQuotaType, characterBackendDetailsDTO.liveQuotaType) &&
        Objects.equals(this.tgBotId, characterBackendDetailsDTO.tgBotId) &&
        Objects.equals(this.tgBotToken, characterBackendDetailsDTO.tgBotToken) &&
        Objects.equals(this.tgBotUsername, characterBackendDetailsDTO.tgBotUsername) &&
        Objects.equals(this.tgBotLink, characterBackendDetailsDTO.tgBotLink)&&
        Objects.equals(this.additionalProperties, characterBackendDetailsDTO.additionalProperties);
  }

  @Override
  public int hashCode() {
    return Objects.hash(requestId, backendId, gmtCreate, gmtModified, characterUid, isDefault, chatPromptTaskId, greetingPromptTaskId, moderationModelId, moderationApiKeyName, moderationApiKeyValue, moderationParams, imageModelId, imageApiKeyName, imageApiKeyValue, imageParams, messageWindowSize, longTermMemoryWindowSize, proactiveChatWaitingTime, initQuota, quotaType, enableAlbumTool, enableLive, liveModelId, liveApiKeyName, liveApiKeyValue, liveParams, liveInitQuota, liveQuotaType, tgBotId, tgBotToken, tgBotUsername, tgBotLink, additionalProperties);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class CharacterBackendDetailsDTO {\n");
    sb.append("    requestId: ").append(toIndentedString(requestId)).append("\n");
    sb.append("    backendId: ").append(toIndentedString(backendId)).append("\n");
    sb.append("    gmtCreate: ").append(toIndentedString(gmtCreate)).append("\n");
    sb.append("    gmtModified: ").append(toIndentedString(gmtModified)).append("\n");
    sb.append("    characterUid: ").append(toIndentedString(characterUid)).append("\n");
    sb.append("    isDefault: ").append(toIndentedString(isDefault)).append("\n");
    sb.append("    chatPromptTaskId: ").append(toIndentedString(chatPromptTaskId)).append("\n");
    sb.append("    greetingPromptTaskId: ").append(toIndentedString(greetingPromptTaskId)).append("\n");
    sb.append("    moderationModelId: ").append(toIndentedString(moderationModelId)).append("\n");
    sb.append("    moderationApiKeyName: ").append(toIndentedString(moderationApiKeyName)).append("\n");
    sb.append("    moderationApiKeyValue: ").append(toIndentedString(moderationApiKeyValue)).append("\n");
    sb.append("    moderationParams: ").append(toIndentedString(moderationParams)).append("\n");
    sb.append("    imageModelId: ").append(toIndentedString(imageModelId)).append("\n");
    sb.append("    imageApiKeyName: ").append(toIndentedString(imageApiKeyName)).append("\n");
    sb.append("    imageApiKeyValue: ").append(toIndentedString(imageApiKeyValue)).append("\n");
    sb.append("    imageParams: ").append(toIndentedString(imageParams)).append("\n");
    sb.append("    messageWindowSize: ").append(toIndentedString(messageWindowSize)).append("\n");
    sb.append("    longTermMemoryWindowSize: ").append(toIndentedString(longTermMemoryWindowSize)).append("\n");
    sb.append("    proactiveChatWaitingTime: ").append(toIndentedString(proactiveChatWaitingTime)).append("\n");
    sb.append("    initQuota: ").append(toIndentedString(initQuota)).append("\n");
    sb.append("    quotaType: ").append(toIndentedString(quotaType)).append("\n");
    sb.append("    enableAlbumTool: ").append(toIndentedString(enableAlbumTool)).append("\n");
    sb.append("    enableLive: ").append(toIndentedString(enableLive)).append("\n");
    sb.append("    liveModelId: ").append(toIndentedString(liveModelId)).append("\n");
    sb.append("    liveApiKeyName: ").append(toIndentedString(liveApiKeyName)).append("\n");
    sb.append("    liveApiKeyValue: ").append(toIndentedString(liveApiKeyValue)).append("\n");
    sb.append("    liveParams: ").append(toIndentedString(liveParams)).append("\n");
    sb.append("    liveInitQuota: ").append(toIndentedString(liveInitQuota)).append("\n");
    sb.append("    liveQuotaType: ").append(toIndentedString(liveQuotaType)).append("\n");
    sb.append("    tgBotId: ").append(toIndentedString(tgBotId)).append("\n");
    sb.append("    tgBotToken: ").append(toIndentedString(tgBotToken)).append("\n");
    sb.append("    tgBotUsername: ").append(toIndentedString(tgBotUsername)).append("\n");
    sb.append("    tgBotLink: ").append(toIndentedString(tgBotLink)).append("\n");
    sb.append("    additionalProperties: ").append(toIndentedString(additionalProperties)).append("\n");
    sb.append("}");
    return sb.toString();
  }

  /**
   * Convert the given object to string with each line indented by 4 spaces
   * (except the first line).
   */
  private String toIndentedString(Object o) {
    return o == null ? "null" : o.toString().replace("\n", "\n    ");
  }


  public static HashSet<String> openapiFields;
  public static HashSet<String> openapiRequiredFields;

  static {
    // a set of all properties/fields (JSON key names)
    openapiFields = new HashSet<String>(Arrays.asList("requestId", "backendId", "gmtCreate", "gmtModified", "characterUid", "isDefault", "chatPromptTaskId", "greetingPromptTaskId", "moderationModelId", "moderationApiKeyName", "moderationApiKeyValue", "moderationParams", "imageModelId", "imageApiKeyName", "imageApiKeyValue", "imageParams", "messageWindowSize", "longTermMemoryWindowSize", "proactiveChatWaitingTime", "initQuota", "quotaType", "enableAlbumTool", "enableLive", "liveModelId", "liveApiKeyName", "liveApiKeyValue", "liveParams", "liveInitQuota", "liveQuotaType", "tgBotId", "tgBotToken", "tgBotUsername", "tgBotLink"));

    // a set of required properties/fields (JSON key names)
    openapiRequiredFields = new HashSet<String>(0);
  }

  /**
   * Validates the JSON Element and throws an exception if issues found
   *
   * @param jsonElement JSON Element
   * @throws IOException if the JSON Element is invalid with respect to CharacterBackendDetailsDTO
   */
  public static void validateJsonElement(JsonElement jsonElement) throws IOException {
      if (jsonElement == null) {
        if (!CharacterBackendDetailsDTO.openapiRequiredFields.isEmpty()) { // has required fields but JSON element is null
          throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "The required field(s) %s in CharacterBackendDetailsDTO is not found in the empty JSON string", CharacterBackendDetailsDTO.openapiRequiredFields.toString()));
        }
      }
        JsonObject jsonObj = jsonElement.getAsJsonObject();
      if ((jsonObj.get("requestId") != null && !jsonObj.get("requestId").isJsonNull()) && !jsonObj.get("requestId").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `requestId` to be a primitive type in the JSON string but got `%s`", jsonObj.get("requestId").toString()));
      }
      if ((jsonObj.get("backendId") != null && !jsonObj.get("backendId").isJsonNull()) && !jsonObj.get("backendId").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `backendId` to be a primitive type in the JSON string but got `%s`", jsonObj.get("backendId").toString()));
      }
      if ((jsonObj.get("characterUid") != null && !jsonObj.get("characterUid").isJsonNull()) && !jsonObj.get("characterUid").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `characterUid` to be a primitive type in the JSON string but got `%s`", jsonObj.get("characterUid").toString()));
      }
      if ((jsonObj.get("chatPromptTaskId") != null && !jsonObj.get("chatPromptTaskId").isJsonNull()) && !jsonObj.get("chatPromptTaskId").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `chatPromptTaskId` to be a primitive type in the JSON string but got `%s`", jsonObj.get("chatPromptTaskId").toString()));
      }
      if ((jsonObj.get("greetingPromptTaskId") != null && !jsonObj.get("greetingPromptTaskId").isJsonNull()) && !jsonObj.get("greetingPromptTaskId").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `greetingPromptTaskId` to be a primitive type in the JSON string but got `%s`", jsonObj.get("greetingPromptTaskId").toString()));
      }
      if ((jsonObj.get("moderationModelId") != null && !jsonObj.get("moderationModelId").isJsonNull()) && !jsonObj.get("moderationModelId").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `moderationModelId` to be a primitive type in the JSON string but got `%s`", jsonObj.get("moderationModelId").toString()));
      }
      if ((jsonObj.get("moderationApiKeyName") != null && !jsonObj.get("moderationApiKeyName").isJsonNull()) && !jsonObj.get("moderationApiKeyName").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `moderationApiKeyName` to be a primitive type in the JSON string but got `%s`", jsonObj.get("moderationApiKeyName").toString()));
      }
      if ((jsonObj.get("moderationApiKeyValue") != null && !jsonObj.get("moderationApiKeyValue").isJsonNull()) && !jsonObj.get("moderationApiKeyValue").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `moderationApiKeyValue` to be a primitive type in the JSON string but got `%s`", jsonObj.get("moderationApiKeyValue").toString()));
      }
      if ((jsonObj.get("moderationParams") != null && !jsonObj.get("moderationParams").isJsonNull()) && !jsonObj.get("moderationParams").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `moderationParams` to be a primitive type in the JSON string but got `%s`", jsonObj.get("moderationParams").toString()));
      }
      if ((jsonObj.get("imageModelId") != null && !jsonObj.get("imageModelId").isJsonNull()) && !jsonObj.get("imageModelId").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `imageModelId` to be a primitive type in the JSON string but got `%s`", jsonObj.get("imageModelId").toString()));
      }
      if ((jsonObj.get("imageApiKeyName") != null && !jsonObj.get("imageApiKeyName").isJsonNull()) && !jsonObj.get("imageApiKeyName").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `imageApiKeyName` to be a primitive type in the JSON string but got `%s`", jsonObj.get("imageApiKeyName").toString()));
      }
      if ((jsonObj.get("imageApiKeyValue") != null && !jsonObj.get("imageApiKeyValue").isJsonNull()) && !jsonObj.get("imageApiKeyValue").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `imageApiKeyValue` to be a primitive type in the JSON string but got `%s`", jsonObj.get("imageApiKeyValue").toString()));
      }
      if ((jsonObj.get("imageParams") != null && !jsonObj.get("imageParams").isJsonNull()) && !jsonObj.get("imageParams").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `imageParams` to be a primitive type in the JSON string but got `%s`", jsonObj.get("imageParams").toString()));
      }
      if ((jsonObj.get("quotaType") != null && !jsonObj.get("quotaType").isJsonNull()) && !jsonObj.get("quotaType").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `quotaType` to be a primitive type in the JSON string but got `%s`", jsonObj.get("quotaType").toString()));
      }
      if ((jsonObj.get("liveModelId") != null && !jsonObj.get("liveModelId").isJsonNull()) && !jsonObj.get("liveModelId").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `liveModelId` to be a primitive type in the JSON string but got `%s`", jsonObj.get("liveModelId").toString()));
      }
      if ((jsonObj.get("liveApiKeyName") != null && !jsonObj.get("liveApiKeyName").isJsonNull()) && !jsonObj.get("liveApiKeyName").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `liveApiKeyName` to be a primitive type in the JSON string but got `%s`", jsonObj.get("liveApiKeyName").toString()));
      }
      if ((jsonObj.get("liveApiKeyValue") != null && !jsonObj.get("liveApiKeyValue").isJsonNull()) && !jsonObj.get("liveApiKeyValue").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `liveApiKeyValue` to be a primitive type in the JSON string but got `%s`", jsonObj.get("liveApiKeyValue").toString()));
      }
      if ((jsonObj.get("liveParams") != null && !jsonObj.get("liveParams").isJsonNull()) && !jsonObj.get("liveParams").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `liveParams` to be a primitive type in the JSON string but got `%s`", jsonObj.get("liveParams").toString()));
      }
      if ((jsonObj.get("liveQuotaType") != null && !jsonObj.get("liveQuotaType").isJsonNull()) && !jsonObj.get("liveQuotaType").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `liveQuotaType` to be a primitive type in the JSON string but got `%s`", jsonObj.get("liveQuotaType").toString()));
      }
      if ((jsonObj.get("tgBotToken") != null && !jsonObj.get("tgBotToken").isJsonNull()) && !jsonObj.get("tgBotToken").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `tgBotToken` to be a primitive type in the JSON string but got `%s`", jsonObj.get("tgBotToken").toString()));
      }
      if ((jsonObj.get("tgBotUsername") != null && !jsonObj.get("tgBotUsername").isJsonNull()) && !jsonObj.get("tgBotUsername").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `tgBotUsername` to be a primitive type in the JSON string but got `%s`", jsonObj.get("tgBotUsername").toString()));
      }
      if ((jsonObj.get("tgBotLink") != null && !jsonObj.get("tgBotLink").isJsonNull()) && !jsonObj.get("tgBotLink").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `tgBotLink` to be a primitive type in the JSON string but got `%s`", jsonObj.get("tgBotLink").toString()));
      }
  }

  public static class CustomTypeAdapterFactory implements TypeAdapterFactory {
    @SuppressWarnings("unchecked")
    @Override
    public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> type) {
       if (!CharacterBackendDetailsDTO.class.isAssignableFrom(type.getRawType())) {
         return null; // this class only serializes 'CharacterBackendDetailsDTO' and its subtypes
       }
       final TypeAdapter<JsonElement> elementAdapter = gson.getAdapter(JsonElement.class);
       final TypeAdapter<CharacterBackendDetailsDTO> thisAdapter
                        = gson.getDelegateAdapter(this, TypeToken.get(CharacterBackendDetailsDTO.class));

       return (TypeAdapter<T>) new TypeAdapter<CharacterBackendDetailsDTO>() {
           @Override
           public void write(JsonWriter out, CharacterBackendDetailsDTO value) throws IOException {
             JsonObject obj = thisAdapter.toJsonTree(value).getAsJsonObject();
             obj.remove("additionalProperties");
             // serialize additional properties
             if (value.getAdditionalProperties() != null) {
               for (Map.Entry<String, Object> entry : value.getAdditionalProperties().entrySet()) {
                 if (entry.getValue() instanceof String)
                   obj.addProperty(entry.getKey(), (String) entry.getValue());
                 else if (entry.getValue() instanceof Number)
                   obj.addProperty(entry.getKey(), (Number) entry.getValue());
                 else if (entry.getValue() instanceof Boolean)
                   obj.addProperty(entry.getKey(), (Boolean) entry.getValue());
                 else if (entry.getValue() instanceof Character)
                   obj.addProperty(entry.getKey(), (Character) entry.getValue());
                 else {
                   JsonElement jsonElement = gson.toJsonTree(entry.getValue());
                   if (jsonElement.isJsonNull()) {
                     obj.add(entry.getKey(), JsonNull.INSTANCE);
                   } else if (jsonElement.isJsonArray()) {
                     obj.add(entry.getKey(), jsonElement.getAsJsonArray());
                   } else {
                     obj.add(entry.getKey(), jsonElement.getAsJsonObject());
                   }
                 }
               }
             }
             elementAdapter.write(out, obj);
           }

           @Override
           public CharacterBackendDetailsDTO read(JsonReader in) throws IOException {
             JsonElement jsonElement = elementAdapter.read(in);
             validateJsonElement(jsonElement);
             JsonObject jsonObj = jsonElement.getAsJsonObject();
             // store additional fields in the deserialized instance
             CharacterBackendDetailsDTO instance = thisAdapter.fromJsonTree(jsonObj);
             for (Map.Entry<String, JsonElement> entry : jsonObj.entrySet()) {
               if (!openapiFields.contains(entry.getKey())) {
                 if (entry.getValue().isJsonPrimitive()) { // primitive type
                   if (entry.getValue().getAsJsonPrimitive().isString())
                     instance.putAdditionalProperty(entry.getKey(), entry.getValue().getAsString());
                   else if (entry.getValue().getAsJsonPrimitive().isNumber())
                     instance.putAdditionalProperty(entry.getKey(), entry.getValue().getAsNumber());
                   else if (entry.getValue().getAsJsonPrimitive().isBoolean())
                     instance.putAdditionalProperty(entry.getKey(), entry.getValue().getAsBoolean());
                   else
                     throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "The field `%s` has unknown primitive type. Value: %s", entry.getKey(), entry.getValue().toString()));
                 } else if (entry.getValue().isJsonArray()) {
                     instance.putAdditionalProperty(entry.getKey(), gson.fromJson(entry.getValue(), List.class));
                 } else { // JSON object
                     instance.putAdditionalProperty(entry.getKey(), gson.fromJson(entry.getValue(), HashMap.class));
                 }
               }
             }
             return instance;
           }

       }.nullSafe();
    }
  }

  /**
   * Create an instance of CharacterBackendDetailsDTO given an JSON string
   *
   * @param jsonString JSON string
   * @return An instance of CharacterBackendDetailsDTO
   * @throws IOException if the JSON string is invalid with respect to CharacterBackendDetailsDTO
   */
  public static CharacterBackendDetailsDTO fromJson(String jsonString) throws IOException {
    return JSON.getGson().fromJson(jsonString, CharacterBackendDetailsDTO.class);
  }

  /**
   * Convert an instance of CharacterBackendDetailsDTO to an JSON string
   *
   * @return JSON string
   */
  public String toJson() {
    return JSON.getGson().toJson(this);
  }
}

