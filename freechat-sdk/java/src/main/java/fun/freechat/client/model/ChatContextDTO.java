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
 * Chat context
 */
@javax.annotation.Generated(value = "org.openapitools.codegen.languages.JavaClientCodegen", comments = "Generator version: 7.26.0")
public class ChatContextDTO {
  public static final String SERIALIZED_NAME_REQUEST_ID = "requestId";
  @SerializedName(SERIALIZED_NAME_REQUEST_ID)
  @javax.annotation.Nullable
  private String requestId;

  public static final String SERIALIZED_NAME_CHAT_ID = "chatId";
  @SerializedName(SERIALIZED_NAME_CHAT_ID)
  @javax.annotation.Nullable
  private String chatId;

  public static final String SERIALIZED_NAME_GMT_CREATE = "gmtCreate";
  @SerializedName(SERIALIZED_NAME_GMT_CREATE)
  @javax.annotation.Nullable
  private OffsetDateTime gmtCreate;

  public static final String SERIALIZED_NAME_GMT_MODIFIED = "gmtModified";
  @SerializedName(SERIALIZED_NAME_GMT_MODIFIED)
  @javax.annotation.Nullable
  private OffsetDateTime gmtModified;

  public static final String SERIALIZED_NAME_GMT_READ = "gmtRead";
  @SerializedName(SERIALIZED_NAME_GMT_READ)
  @javax.annotation.Nullable
  private OffsetDateTime gmtRead;

  public static final String SERIALIZED_NAME_USER_NICKNAME = "userNickname";
  @SerializedName(SERIALIZED_NAME_USER_NICKNAME)
  @javax.annotation.Nullable
  private String userNickname;

  public static final String SERIALIZED_NAME_USER_PROFILE = "userProfile";
  @SerializedName(SERIALIZED_NAME_USER_PROFILE)
  @javax.annotation.Nullable
  private String userProfile;

  public static final String SERIALIZED_NAME_CHARACTER_NICKNAME = "characterNickname";
  @SerializedName(SERIALIZED_NAME_CHARACTER_NICKNAME)
  @javax.annotation.Nullable
  private String characterNickname;

  public static final String SERIALIZED_NAME_ABOUT = "about";
  @SerializedName(SERIALIZED_NAME_ABOUT)
  @javax.annotation.Nullable
  private String about;

  public static final String SERIALIZED_NAME_BACKEND_ID = "backendId";
  @SerializedName(SERIALIZED_NAME_BACKEND_ID)
  @javax.annotation.Nonnull
  private String backendId;

  public static final String SERIALIZED_NAME_API_KEY_NAME = "apiKeyName";
  @SerializedName(SERIALIZED_NAME_API_KEY_NAME)
  @javax.annotation.Nullable
  private String apiKeyName;

  public static final String SERIALIZED_NAME_API_KEY_VALUE = "apiKeyValue";
  @SerializedName(SERIALIZED_NAME_API_KEY_VALUE)
  @javax.annotation.Nullable
  private String apiKeyValue;

  public static final String SERIALIZED_NAME_QUOTA = "quota";
  @SerializedName(SERIALIZED_NAME_QUOTA)
  @javax.annotation.Nullable
  private Long quota;

  public static final String SERIALIZED_NAME_QUOTA_TYPE = "quotaType";
  @SerializedName(SERIALIZED_NAME_QUOTA_TYPE)
  @javax.annotation.Nullable
  private String quotaType;

  public static final String SERIALIZED_NAME_LIVE_API_KEY_NAME = "liveApiKeyName";
  @SerializedName(SERIALIZED_NAME_LIVE_API_KEY_NAME)
  @javax.annotation.Nullable
  private String liveApiKeyName;

  public static final String SERIALIZED_NAME_LIVE_API_KEY_VALUE = "liveApiKeyValue";
  @SerializedName(SERIALIZED_NAME_LIVE_API_KEY_VALUE)
  @javax.annotation.Nullable
  private String liveApiKeyValue;

  public static final String SERIALIZED_NAME_LIVE_QUOTA = "liveQuota";
  @SerializedName(SERIALIZED_NAME_LIVE_QUOTA)
  @javax.annotation.Nullable
  private Long liveQuota;

  public static final String SERIALIZED_NAME_LIVE_QUOTA_TYPE = "liveQuotaType";
  @SerializedName(SERIALIZED_NAME_LIVE_QUOTA_TYPE)
  @javax.annotation.Nullable
  private String liveQuotaType;

  public static final String SERIALIZED_NAME_IMAGE_API_KEY_NAME = "imageApiKeyName";
  @SerializedName(SERIALIZED_NAME_IMAGE_API_KEY_NAME)
  @javax.annotation.Nullable
  private String imageApiKeyName;

  public static final String SERIALIZED_NAME_IMAGE_API_KEY_VALUE = "imageApiKeyValue";
  @SerializedName(SERIALIZED_NAME_IMAGE_API_KEY_VALUE)
  @javax.annotation.Nullable
  private String imageApiKeyValue;

  public static final String SERIALIZED_NAME_EXT = "ext";
  @SerializedName(SERIALIZED_NAME_EXT)
  @javax.annotation.Nullable
  private String ext;

  public ChatContextDTO() {
  }

  public ChatContextDTO requestId(@javax.annotation.Nullable String requestId) {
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


  public ChatContextDTO chatId(@javax.annotation.Nullable String chatId) {
    this.chatId = chatId;
    return this;
  }

  /**
   * Chat identifier
   * @return chatId
   */
  @javax.annotation.Nullable
  public String getChatId() {
    return chatId;
  }

  public void setChatId(@javax.annotation.Nullable String chatId) {
    this.chatId = chatId;
  }


  public ChatContextDTO gmtCreate(@javax.annotation.Nullable OffsetDateTime gmtCreate) {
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


  public ChatContextDTO gmtModified(@javax.annotation.Nullable OffsetDateTime gmtModified) {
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


  public ChatContextDTO gmtRead(@javax.annotation.Nullable OffsetDateTime gmtRead) {
    this.gmtRead = gmtRead;
    return this;
  }

  /**
   * Read time
   * @return gmtRead
   */
  @javax.annotation.Nullable
  public OffsetDateTime getGmtRead() {
    return gmtRead;
  }

  public void setGmtRead(@javax.annotation.Nullable OffsetDateTime gmtRead) {
    this.gmtRead = gmtRead;
  }


  public ChatContextDTO userNickname(@javax.annotation.Nullable String userNickname) {
    this.userNickname = userNickname;
    return this;
  }

  /**
   * User nickname for this session
   * @return userNickname
   */
  @javax.annotation.Nullable
  public String getUserNickname() {
    return userNickname;
  }

  public void setUserNickname(@javax.annotation.Nullable String userNickname) {
    this.userNickname = userNickname;
  }


  public ChatContextDTO userProfile(@javax.annotation.Nullable String userProfile) {
    this.userProfile = userProfile;
    return this;
  }

  /**
   * User profile for this session
   * @return userProfile
   */
  @javax.annotation.Nullable
  public String getUserProfile() {
    return userProfile;
  }

  public void setUserProfile(@javax.annotation.Nullable String userProfile) {
    this.userProfile = userProfile;
  }


  public ChatContextDTO characterNickname(@javax.annotation.Nullable String characterNickname) {
    this.characterNickname = characterNickname;
    return this;
  }

  /**
   * Character nickname for this session
   * @return characterNickname
   */
  @javax.annotation.Nullable
  public String getCharacterNickname() {
    return characterNickname;
  }

  public void setCharacterNickname(@javax.annotation.Nullable String characterNickname) {
    this.characterNickname = characterNickname;
  }


  public ChatContextDTO about(@javax.annotation.Nullable String about) {
    this.about = about;
    return this;
  }

  /**
   * Anything about this session
   * @return about
   */
  @javax.annotation.Nullable
  public String getAbout() {
    return about;
  }

  public void setAbout(@javax.annotation.Nullable String about) {
    this.about = about;
  }


  public ChatContextDTO backendId(@javax.annotation.Nonnull String backendId) {
    this.backendId = backendId;
    return this;
  }

  /**
   * Character backend for this session
   * @return backendId
   */
  @javax.annotation.Nonnull
  public String getBackendId() {
    return backendId;
  }

  public void setBackendId(@javax.annotation.Nonnull String backendId) {
    this.backendId = backendId;
  }


  public ChatContextDTO apiKeyName(@javax.annotation.Nullable String apiKeyName) {
    this.apiKeyName = apiKeyName;
    return this;
  }

  /**
   * API-KEY name, priority: apiKeyName &gt; apiKeyValue
   * @return apiKeyName
   */
  @javax.annotation.Nullable
  public String getApiKeyName() {
    return apiKeyName;
  }

  public void setApiKeyName(@javax.annotation.Nullable String apiKeyName) {
    this.apiKeyName = apiKeyName;
  }


  public ChatContextDTO apiKeyValue(@javax.annotation.Nullable String apiKeyValue) {
    this.apiKeyValue = apiKeyValue;
    return this;
  }

  /**
   * API-KEY value
   * @return apiKeyValue
   */
  @javax.annotation.Nullable
  public String getApiKeyValue() {
    return apiKeyValue;
  }

  public void setApiKeyValue(@javax.annotation.Nullable String apiKeyValue) {
    this.apiKeyValue = apiKeyValue;
  }


  public ChatContextDTO quota(@javax.annotation.Nullable Long quota) {
    this.quota = quota;
    return this;
  }

  /**
   * Quota of this chat
   * @return quota
   */
  @javax.annotation.Nullable
  public Long getQuota() {
    return quota;
  }

  public void setQuota(@javax.annotation.Nullable Long quota) {
    this.quota = quota;
  }


  public ChatContextDTO quotaType(@javax.annotation.Nullable String quotaType) {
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


  public ChatContextDTO liveApiKeyName(@javax.annotation.Nullable String liveApiKeyName) {
    this.liveApiKeyName = liveApiKeyName;
    return this;
  }

  /**
   * Live API-KEY name for chatter BYOK
   * @return liveApiKeyName
   */
  @javax.annotation.Nullable
  public String getLiveApiKeyName() {
    return liveApiKeyName;
  }

  public void setLiveApiKeyName(@javax.annotation.Nullable String liveApiKeyName) {
    this.liveApiKeyName = liveApiKeyName;
  }


  public ChatContextDTO liveApiKeyValue(@javax.annotation.Nullable String liveApiKeyValue) {
    this.liveApiKeyValue = liveApiKeyValue;
    return this;
  }

  /**
   * Masked Live API-KEY value for chatter BYOK
   * @return liveApiKeyValue
   */
  @javax.annotation.Nullable
  public String getLiveApiKeyValue() {
    return liveApiKeyValue;
  }

  public void setLiveApiKeyValue(@javax.annotation.Nullable String liveApiKeyValue) {
    this.liveApiKeyValue = liveApiKeyValue;
  }


  public ChatContextDTO liveQuota(@javax.annotation.Nullable Long liveQuota) {
    this.liveQuota = liveQuota;
    return this;
  }

  /**
   * Live trial quota of this chat in seconds
   * @return liveQuota
   */
  @javax.annotation.Nullable
  public Long getLiveQuota() {
    return liveQuota;
  }

  public void setLiveQuota(@javax.annotation.Nullable Long liveQuota) {
    this.liveQuota = liveQuota;
  }


  public ChatContextDTO liveQuotaType(@javax.annotation.Nullable String liveQuotaType) {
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


  public ChatContextDTO imageApiKeyName(@javax.annotation.Nullable String imageApiKeyName) {
    this.imageApiKeyName = imageApiKeyName;
    return this;
  }

  /**
   * Image model API-KEY name for chatter BYOK
   * @return imageApiKeyName
   */
  @javax.annotation.Nullable
  public String getImageApiKeyName() {
    return imageApiKeyName;
  }

  public void setImageApiKeyName(@javax.annotation.Nullable String imageApiKeyName) {
    this.imageApiKeyName = imageApiKeyName;
  }


  public ChatContextDTO imageApiKeyValue(@javax.annotation.Nullable String imageApiKeyValue) {
    this.imageApiKeyValue = imageApiKeyValue;
    return this;
  }

  /**
   * Masked Image model API-KEY value for chatter BYOK
   * @return imageApiKeyValue
   */
  @javax.annotation.Nullable
  public String getImageApiKeyValue() {
    return imageApiKeyValue;
  }

  public void setImageApiKeyValue(@javax.annotation.Nullable String imageApiKeyValue) {
    this.imageApiKeyValue = imageApiKeyValue;
  }


  public ChatContextDTO ext(@javax.annotation.Nullable String ext) {
    this.ext = ext;
    return this;
  }

  /**
   * Extra info for this session
   * @return ext
   */
  @javax.annotation.Nullable
  public String getExt() {
    return ext;
  }

  public void setExt(@javax.annotation.Nullable String ext) {
    this.ext = ext;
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
   * @return the ChatContextDTO instance itself
   */
  public ChatContextDTO putAdditionalProperty(String key, Object value) {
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
    ChatContextDTO chatContextDTO = (ChatContextDTO) o;
    return Objects.equals(this.requestId, chatContextDTO.requestId) &&
        Objects.equals(this.chatId, chatContextDTO.chatId) &&
        Objects.equals(this.gmtCreate, chatContextDTO.gmtCreate) &&
        Objects.equals(this.gmtModified, chatContextDTO.gmtModified) &&
        Objects.equals(this.gmtRead, chatContextDTO.gmtRead) &&
        Objects.equals(this.userNickname, chatContextDTO.userNickname) &&
        Objects.equals(this.userProfile, chatContextDTO.userProfile) &&
        Objects.equals(this.characterNickname, chatContextDTO.characterNickname) &&
        Objects.equals(this.about, chatContextDTO.about) &&
        Objects.equals(this.backendId, chatContextDTO.backendId) &&
        Objects.equals(this.apiKeyName, chatContextDTO.apiKeyName) &&
        Objects.equals(this.apiKeyValue, chatContextDTO.apiKeyValue) &&
        Objects.equals(this.quota, chatContextDTO.quota) &&
        Objects.equals(this.quotaType, chatContextDTO.quotaType) &&
        Objects.equals(this.liveApiKeyName, chatContextDTO.liveApiKeyName) &&
        Objects.equals(this.liveApiKeyValue, chatContextDTO.liveApiKeyValue) &&
        Objects.equals(this.liveQuota, chatContextDTO.liveQuota) &&
        Objects.equals(this.liveQuotaType, chatContextDTO.liveQuotaType) &&
        Objects.equals(this.imageApiKeyName, chatContextDTO.imageApiKeyName) &&
        Objects.equals(this.imageApiKeyValue, chatContextDTO.imageApiKeyValue) &&
        Objects.equals(this.ext, chatContextDTO.ext)&&
        Objects.equals(this.additionalProperties, chatContextDTO.additionalProperties);
  }

  @Override
  public int hashCode() {
    return Objects.hash(requestId, chatId, gmtCreate, gmtModified, gmtRead, userNickname, userProfile, characterNickname, about, backendId, apiKeyName, apiKeyValue, quota, quotaType, liveApiKeyName, liveApiKeyValue, liveQuota, liveQuotaType, imageApiKeyName, imageApiKeyValue, ext, additionalProperties);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class ChatContextDTO {\n");
    sb.append("    requestId: ").append(toIndentedString(requestId)).append("\n");
    sb.append("    chatId: ").append(toIndentedString(chatId)).append("\n");
    sb.append("    gmtCreate: ").append(toIndentedString(gmtCreate)).append("\n");
    sb.append("    gmtModified: ").append(toIndentedString(gmtModified)).append("\n");
    sb.append("    gmtRead: ").append(toIndentedString(gmtRead)).append("\n");
    sb.append("    userNickname: ").append(toIndentedString(userNickname)).append("\n");
    sb.append("    userProfile: ").append(toIndentedString(userProfile)).append("\n");
    sb.append("    characterNickname: ").append(toIndentedString(characterNickname)).append("\n");
    sb.append("    about: ").append(toIndentedString(about)).append("\n");
    sb.append("    backendId: ").append(toIndentedString(backendId)).append("\n");
    sb.append("    apiKeyName: ").append(toIndentedString(apiKeyName)).append("\n");
    sb.append("    apiKeyValue: ").append(toIndentedString(apiKeyValue)).append("\n");
    sb.append("    quota: ").append(toIndentedString(quota)).append("\n");
    sb.append("    quotaType: ").append(toIndentedString(quotaType)).append("\n");
    sb.append("    liveApiKeyName: ").append(toIndentedString(liveApiKeyName)).append("\n");
    sb.append("    liveApiKeyValue: ").append(toIndentedString(liveApiKeyValue)).append("\n");
    sb.append("    liveQuota: ").append(toIndentedString(liveQuota)).append("\n");
    sb.append("    liveQuotaType: ").append(toIndentedString(liveQuotaType)).append("\n");
    sb.append("    imageApiKeyName: ").append(toIndentedString(imageApiKeyName)).append("\n");
    sb.append("    imageApiKeyValue: ").append(toIndentedString(imageApiKeyValue)).append("\n");
    sb.append("    ext: ").append(toIndentedString(ext)).append("\n");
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
    openapiFields = new HashSet<String>(Arrays.asList("requestId", "chatId", "gmtCreate", "gmtModified", "gmtRead", "userNickname", "userProfile", "characterNickname", "about", "backendId", "apiKeyName", "apiKeyValue", "quota", "quotaType", "liveApiKeyName", "liveApiKeyValue", "liveQuota", "liveQuotaType", "imageApiKeyName", "imageApiKeyValue", "ext"));

    // a set of required properties/fields (JSON key names)
    openapiRequiredFields = new HashSet<String>(Arrays.asList("backendId"));
  }

  /**
   * Validates the JSON Element and throws an exception if issues found
   *
   * @param jsonElement JSON Element
   * @throws IOException if the JSON Element is invalid with respect to ChatContextDTO
   */
  public static void validateJsonElement(JsonElement jsonElement) throws IOException {
      if (jsonElement == null) {
        if (!ChatContextDTO.openapiRequiredFields.isEmpty()) { // has required fields but JSON element is null
          throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "The required field(s) %s in ChatContextDTO is not found in the empty JSON string", ChatContextDTO.openapiRequiredFields.toString()));
        }
      }

      // check to make sure all required properties/fields are present in the JSON string
      for (String requiredField : ChatContextDTO.openapiRequiredFields) {
        if (jsonElement.getAsJsonObject().get(requiredField) == null) {
          throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "The required field `%s` is not found in the JSON string: %s", requiredField, jsonElement.toString()));
        }
      }
        JsonObject jsonObj = jsonElement.getAsJsonObject();
      if ((jsonObj.get("requestId") != null && !jsonObj.get("requestId").isJsonNull()) && !jsonObj.get("requestId").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `requestId` to be a primitive type in the JSON string but got `%s`", jsonObj.get("requestId").toString()));
      }
      if ((jsonObj.get("chatId") != null && !jsonObj.get("chatId").isJsonNull()) && !jsonObj.get("chatId").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `chatId` to be a primitive type in the JSON string but got `%s`", jsonObj.get("chatId").toString()));
      }
      if ((jsonObj.get("userNickname") != null && !jsonObj.get("userNickname").isJsonNull()) && !jsonObj.get("userNickname").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `userNickname` to be a primitive type in the JSON string but got `%s`", jsonObj.get("userNickname").toString()));
      }
      if ((jsonObj.get("userProfile") != null && !jsonObj.get("userProfile").isJsonNull()) && !jsonObj.get("userProfile").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `userProfile` to be a primitive type in the JSON string but got `%s`", jsonObj.get("userProfile").toString()));
      }
      if ((jsonObj.get("characterNickname") != null && !jsonObj.get("characterNickname").isJsonNull()) && !jsonObj.get("characterNickname").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `characterNickname` to be a primitive type in the JSON string but got `%s`", jsonObj.get("characterNickname").toString()));
      }
      if ((jsonObj.get("about") != null && !jsonObj.get("about").isJsonNull()) && !jsonObj.get("about").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `about` to be a primitive type in the JSON string but got `%s`", jsonObj.get("about").toString()));
      }
      if (!jsonObj.get("backendId").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `backendId` to be a primitive type in the JSON string but got `%s`", jsonObj.get("backendId").toString()));
      }
      if ((jsonObj.get("apiKeyName") != null && !jsonObj.get("apiKeyName").isJsonNull()) && !jsonObj.get("apiKeyName").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `apiKeyName` to be a primitive type in the JSON string but got `%s`", jsonObj.get("apiKeyName").toString()));
      }
      if ((jsonObj.get("apiKeyValue") != null && !jsonObj.get("apiKeyValue").isJsonNull()) && !jsonObj.get("apiKeyValue").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `apiKeyValue` to be a primitive type in the JSON string but got `%s`", jsonObj.get("apiKeyValue").toString()));
      }
      if ((jsonObj.get("quotaType") != null && !jsonObj.get("quotaType").isJsonNull()) && !jsonObj.get("quotaType").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `quotaType` to be a primitive type in the JSON string but got `%s`", jsonObj.get("quotaType").toString()));
      }
      if ((jsonObj.get("liveApiKeyName") != null && !jsonObj.get("liveApiKeyName").isJsonNull()) && !jsonObj.get("liveApiKeyName").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `liveApiKeyName` to be a primitive type in the JSON string but got `%s`", jsonObj.get("liveApiKeyName").toString()));
      }
      if ((jsonObj.get("liveApiKeyValue") != null && !jsonObj.get("liveApiKeyValue").isJsonNull()) && !jsonObj.get("liveApiKeyValue").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `liveApiKeyValue` to be a primitive type in the JSON string but got `%s`", jsonObj.get("liveApiKeyValue").toString()));
      }
      if ((jsonObj.get("liveQuotaType") != null && !jsonObj.get("liveQuotaType").isJsonNull()) && !jsonObj.get("liveQuotaType").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `liveQuotaType` to be a primitive type in the JSON string but got `%s`", jsonObj.get("liveQuotaType").toString()));
      }
      if ((jsonObj.get("imageApiKeyName") != null && !jsonObj.get("imageApiKeyName").isJsonNull()) && !jsonObj.get("imageApiKeyName").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `imageApiKeyName` to be a primitive type in the JSON string but got `%s`", jsonObj.get("imageApiKeyName").toString()));
      }
      if ((jsonObj.get("imageApiKeyValue") != null && !jsonObj.get("imageApiKeyValue").isJsonNull()) && !jsonObj.get("imageApiKeyValue").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `imageApiKeyValue` to be a primitive type in the JSON string but got `%s`", jsonObj.get("imageApiKeyValue").toString()));
      }
      if ((jsonObj.get("ext") != null && !jsonObj.get("ext").isJsonNull()) && !jsonObj.get("ext").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `ext` to be a primitive type in the JSON string but got `%s`", jsonObj.get("ext").toString()));
      }
  }

  public static class CustomTypeAdapterFactory implements TypeAdapterFactory {
    @SuppressWarnings("unchecked")
    @Override
    public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> type) {
       if (!ChatContextDTO.class.isAssignableFrom(type.getRawType())) {
         return null; // this class only serializes 'ChatContextDTO' and its subtypes
       }
       final TypeAdapter<JsonElement> elementAdapter = gson.getAdapter(JsonElement.class);
       final TypeAdapter<ChatContextDTO> thisAdapter
                        = gson.getDelegateAdapter(this, TypeToken.get(ChatContextDTO.class));

       return (TypeAdapter<T>) new TypeAdapter<ChatContextDTO>() {
           @Override
           public void write(JsonWriter out, ChatContextDTO value) throws IOException {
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
           public ChatContextDTO read(JsonReader in) throws IOException {
             JsonElement jsonElement = elementAdapter.read(in);
             validateJsonElement(jsonElement);
             JsonObject jsonObj = jsonElement.getAsJsonObject();
             // store additional fields in the deserialized instance
             ChatContextDTO instance = thisAdapter.fromJsonTree(jsonObj);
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
   * Create an instance of ChatContextDTO given an JSON string
   *
   * @param jsonString JSON string
   * @return An instance of ChatContextDTO
   * @throws IOException if the JSON string is invalid with respect to ChatContextDTO
   */
  public static ChatContextDTO fromJson(String jsonString) throws IOException {
    return JSON.getGson().fromJson(jsonString, ChatContextDTO.class);
  }

  /**
   * Convert an instance of ChatContextDTO to an JSON string
   *
   * @return JSON string
   */
  public String toJson() {
    return JSON.getGson().toJson(this);
  }
}

