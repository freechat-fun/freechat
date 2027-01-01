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
import fun.freechat.client.model.CharacterSummaryDTO;
import fun.freechat.client.model.ChatContextDTO;
import fun.freechat.client.model.ChatMessageRecordDTO;
import java.io.IOException;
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
 * Chat session
 */
@javax.annotation.Generated(value = "org.openapitools.codegen.languages.JavaClientCodegen", comments = "Generator version: 7.26.0")
public class ChatSessionDTO {
  public static final String SERIALIZED_NAME_CONTEXT = "context";
  @SerializedName(SERIALIZED_NAME_CONTEXT)
  @javax.annotation.Nullable
  private ChatContextDTO context;

  public static final String SERIALIZED_NAME_CHARACTER = "character";
  @SerializedName(SERIALIZED_NAME_CHARACTER)
  @javax.annotation.Nullable
  private CharacterSummaryDTO character;

  public static final String SERIALIZED_NAME_PROVIDER = "provider";
  @SerializedName(SERIALIZED_NAME_PROVIDER)
  @javax.annotation.Nullable
  private String provider;

  public static final String SERIALIZED_NAME_LATEST_MESSAGE_RECORD = "latestMessageRecord";
  @SerializedName(SERIALIZED_NAME_LATEST_MESSAGE_RECORD)
  @javax.annotation.Nullable
  private ChatMessageRecordDTO latestMessageRecord;

  public static final String SERIALIZED_NAME_PROACTIVE_CHAT_WAITING_TIME = "proactiveChatWaitingTime";
  @SerializedName(SERIALIZED_NAME_PROACTIVE_CHAT_WAITING_TIME)
  @javax.annotation.Nullable
  private Integer proactiveChatWaitingTime;

  public static final String SERIALIZED_NAME_SENDER_STATUS = "senderStatus";
  @SerializedName(SERIALIZED_NAME_SENDER_STATUS)
  @javax.annotation.Nullable
  private String senderStatus;

  public static final String SERIALIZED_NAME_IS_DEBUG_ENABLED = "isDebugEnabled";
  @SerializedName(SERIALIZED_NAME_IS_DEBUG_ENABLED)
  @javax.annotation.Nullable
  private Boolean isDebugEnabled;

  public static final String SERIALIZED_NAME_IS_CUSTOMIZED_API_KEY_ENABLED = "isCustomizedApiKeyEnabled";
  @SerializedName(SERIALIZED_NAME_IS_CUSTOMIZED_API_KEY_ENABLED)
  @javax.annotation.Nullable
  private Boolean isCustomizedApiKeyEnabled;

  public static final String SERIALIZED_NAME_IS_LIVE_ENABLED = "isLiveEnabled";
  @SerializedName(SERIALIZED_NAME_IS_LIVE_ENABLED)
  @javax.annotation.Nullable
  private Boolean isLiveEnabled;

  public static final String SERIALIZED_NAME_LIVE_PROVIDER = "liveProvider";
  @SerializedName(SERIALIZED_NAME_LIVE_PROVIDER)
  @javax.annotation.Nullable
  private String liveProvider;

  public static final String SERIALIZED_NAME_LIVE_VIDEO_ENABLED = "liveVideoEnabled";
  @SerializedName(SERIALIZED_NAME_LIVE_VIDEO_ENABLED)
  @javax.annotation.Nullable
  private Boolean liveVideoEnabled;

  public static final String SERIALIZED_NAME_LIVE_SCREEN_ENABLED = "liveScreenEnabled";
  @SerializedName(SERIALIZED_NAME_LIVE_SCREEN_ENABLED)
  @javax.annotation.Nullable
  private Boolean liveScreenEnabled;

  public static final String SERIALIZED_NAME_IS_CUSTOMIZED_LIVE_API_KEY_ENABLED = "isCustomizedLiveApiKeyEnabled";
  @SerializedName(SERIALIZED_NAME_IS_CUSTOMIZED_LIVE_API_KEY_ENABLED)
  @javax.annotation.Nullable
  private Boolean isCustomizedLiveApiKeyEnabled;

  public static final String SERIALIZED_NAME_IS_IMAGE_ENABLED = "isImageEnabled";
  @SerializedName(SERIALIZED_NAME_IS_IMAGE_ENABLED)
  @javax.annotation.Nullable
  private Boolean isImageEnabled;

  public static final String SERIALIZED_NAME_IMAGE_PROVIDER = "imageProvider";
  @SerializedName(SERIALIZED_NAME_IMAGE_PROVIDER)
  @javax.annotation.Nullable
  private String imageProvider;

  public static final String SERIALIZED_NAME_IS_CUSTOMIZED_IMAGE_API_KEY_ENABLED = "isCustomizedImageApiKeyEnabled";
  @SerializedName(SERIALIZED_NAME_IS_CUSTOMIZED_IMAGE_API_KEY_ENABLED)
  @javax.annotation.Nullable
  private Boolean isCustomizedImageApiKeyEnabled;

  public ChatSessionDTO() {
  }

  public ChatSessionDTO context(@javax.annotation.Nullable ChatContextDTO context) {
    this.context = context;
    return this;
  }

  /**
   * Chat context
   * @return context
   */
  @javax.annotation.Nullable
  public ChatContextDTO getContext() {
    return context;
  }

  public void setContext(@javax.annotation.Nullable ChatContextDTO context) {
    this.context = context;
  }


  public ChatSessionDTO character(@javax.annotation.Nullable CharacterSummaryDTO character) {
    this.character = character;
    return this;
  }

  /**
   * Character summary info
   * @return character
   */
  @javax.annotation.Nullable
  public CharacterSummaryDTO getCharacter() {
    return character;
  }

  public void setCharacter(@javax.annotation.Nullable CharacterSummaryDTO character) {
    this.character = character;
  }


  public ChatSessionDTO provider(@javax.annotation.Nullable String provider) {
    this.provider = provider;
    return this;
  }

  /**
   * Model provider: hugging_face | open_ai | google_ai | dash_scope | ollama | unknown
   * @return provider
   */
  @javax.annotation.Nullable
  public String getProvider() {
    return provider;
  }

  public void setProvider(@javax.annotation.Nullable String provider) {
    this.provider = provider;
  }


  public ChatSessionDTO latestMessageRecord(@javax.annotation.Nullable ChatMessageRecordDTO latestMessageRecord) {
    this.latestMessageRecord = latestMessageRecord;
    return this;
  }

  /**
   * Latest message record
   * @return latestMessageRecord
   */
  @javax.annotation.Nullable
  public ChatMessageRecordDTO getLatestMessageRecord() {
    return latestMessageRecord;
  }

  public void setLatestMessageRecord(@javax.annotation.Nullable ChatMessageRecordDTO latestMessageRecord) {
    this.latestMessageRecord = latestMessageRecord;
  }


  public ChatSessionDTO proactiveChatWaitingTime(@javax.annotation.Nullable Integer proactiveChatWaitingTime) {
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


  public ChatSessionDTO senderStatus(@javax.annotation.Nullable String senderStatus) {
    this.senderStatus = senderStatus;
    return this;
  }

  /**
   * Sender status: online | offline | invisible
   * @return senderStatus
   */
  @javax.annotation.Nullable
  public String getSenderStatus() {
    return senderStatus;
  }

  public void setSenderStatus(@javax.annotation.Nullable String senderStatus) {
    this.senderStatus = senderStatus;
  }


  public ChatSessionDTO isDebugEnabled(@javax.annotation.Nullable Boolean isDebugEnabled) {
    this.isDebugEnabled = isDebugEnabled;
    return this;
  }

  /**
   * Is it possible to debug
   * @return isDebugEnabled
   */
  @javax.annotation.Nullable
  public Boolean isIsDebugEnabled() {
    return isDebugEnabled;
  }

  public void setIsDebugEnabled(@javax.annotation.Nullable Boolean isDebugEnabled) {
    this.isDebugEnabled = isDebugEnabled;
  }


  public ChatSessionDTO isCustomizedApiKeyEnabled(@javax.annotation.Nullable Boolean isCustomizedApiKeyEnabled) {
    this.isCustomizedApiKeyEnabled = isCustomizedApiKeyEnabled;
    return this;
  }

  /**
   * Is it possible to customize api-key
   * @return isCustomizedApiKeyEnabled
   */
  @javax.annotation.Nullable
  public Boolean isIsCustomizedApiKeyEnabled() {
    return isCustomizedApiKeyEnabled;
  }

  public void setIsCustomizedApiKeyEnabled(@javax.annotation.Nullable Boolean isCustomizedApiKeyEnabled) {
    this.isCustomizedApiKeyEnabled = isCustomizedApiKeyEnabled;
  }


  public ChatSessionDTO isLiveEnabled(@javax.annotation.Nullable Boolean isLiveEnabled) {
    this.isLiveEnabled = isLiveEnabled;
    return this;
  }

  /**
   * Enable realtime Live voice/video feature or not
   * @return isLiveEnabled
   */
  @javax.annotation.Nullable
  public Boolean isIsLiveEnabled() {
    return isLiveEnabled;
  }

  public void setIsLiveEnabled(@javax.annotation.Nullable Boolean isLiveEnabled) {
    this.isLiveEnabled = isLiveEnabled;
  }


  public ChatSessionDTO liveProvider(@javax.annotation.Nullable String liveProvider) {
    this.liveProvider = liveProvider;
    return this;
  }

  /**
   * Realtime Live model provider (read-only; never exposes secrets)
   * @return liveProvider
   */
  @javax.annotation.Nullable
  public String getLiveProvider() {
    return liveProvider;
  }

  public void setLiveProvider(@javax.annotation.Nullable String liveProvider) {
    this.liveProvider = liveProvider;
  }


  public ChatSessionDTO liveVideoEnabled(@javax.annotation.Nullable Boolean liveVideoEnabled) {
    this.liveVideoEnabled = liveVideoEnabled;
    return this;
  }

  /**
   * Whether realtime Live video input is enabled on this backend
   * @return liveVideoEnabled
   */
  @javax.annotation.Nullable
  public Boolean isLiveVideoEnabled() {
    return liveVideoEnabled;
  }

  public void setLiveVideoEnabled(@javax.annotation.Nullable Boolean liveVideoEnabled) {
    this.liveVideoEnabled = liveVideoEnabled;
  }


  public ChatSessionDTO liveScreenEnabled(@javax.annotation.Nullable Boolean liveScreenEnabled) {
    this.liveScreenEnabled = liveScreenEnabled;
    return this;
  }

  /**
   * Whether realtime Live screen share is enabled on this backend
   * @return liveScreenEnabled
   */
  @javax.annotation.Nullable
  public Boolean isLiveScreenEnabled() {
    return liveScreenEnabled;
  }

  public void setLiveScreenEnabled(@javax.annotation.Nullable Boolean liveScreenEnabled) {
    this.liveScreenEnabled = liveScreenEnabled;
  }


  public ChatSessionDTO isCustomizedLiveApiKeyEnabled(@javax.annotation.Nullable Boolean isCustomizedLiveApiKeyEnabled) {
    this.isCustomizedLiveApiKeyEnabled = isCustomizedLiveApiKeyEnabled;
    return this;
  }

  /**
   * Whether chatter can supply their own Live API Key (BYOK)
   * @return isCustomizedLiveApiKeyEnabled
   */
  @javax.annotation.Nullable
  public Boolean isIsCustomizedLiveApiKeyEnabled() {
    return isCustomizedLiveApiKeyEnabled;
  }

  public void setIsCustomizedLiveApiKeyEnabled(@javax.annotation.Nullable Boolean isCustomizedLiveApiKeyEnabled) {
    this.isCustomizedLiveApiKeyEnabled = isCustomizedLiveApiKeyEnabled;
  }


  public ChatSessionDTO isImageEnabled(@javax.annotation.Nullable Boolean isImageEnabled) {
    this.isImageEnabled = isImageEnabled;
    return this;
  }

  /**
   * Enable image generation model or not
   * @return isImageEnabled
   */
  @javax.annotation.Nullable
  public Boolean isIsImageEnabled() {
    return isImageEnabled;
  }

  public void setIsImageEnabled(@javax.annotation.Nullable Boolean isImageEnabled) {
    this.isImageEnabled = isImageEnabled;
  }


  public ChatSessionDTO imageProvider(@javax.annotation.Nullable String imageProvider) {
    this.imageProvider = imageProvider;
    return this;
  }

  /**
   * Image generation model provider (read-only; never exposes secrets)
   * @return imageProvider
   */
  @javax.annotation.Nullable
  public String getImageProvider() {
    return imageProvider;
  }

  public void setImageProvider(@javax.annotation.Nullable String imageProvider) {
    this.imageProvider = imageProvider;
  }


  public ChatSessionDTO isCustomizedImageApiKeyEnabled(@javax.annotation.Nullable Boolean isCustomizedImageApiKeyEnabled) {
    this.isCustomizedImageApiKeyEnabled = isCustomizedImageApiKeyEnabled;
    return this;
  }

  /**
   * Whether chatter can supply their own Image API Key (BYOK)
   * @return isCustomizedImageApiKeyEnabled
   */
  @javax.annotation.Nullable
  public Boolean isIsCustomizedImageApiKeyEnabled() {
    return isCustomizedImageApiKeyEnabled;
  }

  public void setIsCustomizedImageApiKeyEnabled(@javax.annotation.Nullable Boolean isCustomizedImageApiKeyEnabled) {
    this.isCustomizedImageApiKeyEnabled = isCustomizedImageApiKeyEnabled;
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
   * @return the ChatSessionDTO instance itself
   */
  public ChatSessionDTO putAdditionalProperty(String key, Object value) {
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
    ChatSessionDTO chatSessionDTO = (ChatSessionDTO) o;
    return Objects.equals(this.context, chatSessionDTO.context) &&
        Objects.equals(this.character, chatSessionDTO.character) &&
        Objects.equals(this.provider, chatSessionDTO.provider) &&
        Objects.equals(this.latestMessageRecord, chatSessionDTO.latestMessageRecord) &&
        Objects.equals(this.proactiveChatWaitingTime, chatSessionDTO.proactiveChatWaitingTime) &&
        Objects.equals(this.senderStatus, chatSessionDTO.senderStatus) &&
        Objects.equals(this.isDebugEnabled, chatSessionDTO.isDebugEnabled) &&
        Objects.equals(this.isCustomizedApiKeyEnabled, chatSessionDTO.isCustomizedApiKeyEnabled) &&
        Objects.equals(this.isLiveEnabled, chatSessionDTO.isLiveEnabled) &&
        Objects.equals(this.liveProvider, chatSessionDTO.liveProvider) &&
        Objects.equals(this.liveVideoEnabled, chatSessionDTO.liveVideoEnabled) &&
        Objects.equals(this.liveScreenEnabled, chatSessionDTO.liveScreenEnabled) &&
        Objects.equals(this.isCustomizedLiveApiKeyEnabled, chatSessionDTO.isCustomizedLiveApiKeyEnabled) &&
        Objects.equals(this.isImageEnabled, chatSessionDTO.isImageEnabled) &&
        Objects.equals(this.imageProvider, chatSessionDTO.imageProvider) &&
        Objects.equals(this.isCustomizedImageApiKeyEnabled, chatSessionDTO.isCustomizedImageApiKeyEnabled)&&
        Objects.equals(this.additionalProperties, chatSessionDTO.additionalProperties);
  }

  @Override
  public int hashCode() {
    return Objects.hash(context, character, provider, latestMessageRecord, proactiveChatWaitingTime, senderStatus, isDebugEnabled, isCustomizedApiKeyEnabled, isLiveEnabled, liveProvider, liveVideoEnabled, liveScreenEnabled, isCustomizedLiveApiKeyEnabled, isImageEnabled, imageProvider, isCustomizedImageApiKeyEnabled, additionalProperties);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class ChatSessionDTO {\n");
    sb.append("    context: ").append(toIndentedString(context)).append("\n");
    sb.append("    character: ").append(toIndentedString(character)).append("\n");
    sb.append("    provider: ").append(toIndentedString(provider)).append("\n");
    sb.append("    latestMessageRecord: ").append(toIndentedString(latestMessageRecord)).append("\n");
    sb.append("    proactiveChatWaitingTime: ").append(toIndentedString(proactiveChatWaitingTime)).append("\n");
    sb.append("    senderStatus: ").append(toIndentedString(senderStatus)).append("\n");
    sb.append("    isDebugEnabled: ").append(toIndentedString(isDebugEnabled)).append("\n");
    sb.append("    isCustomizedApiKeyEnabled: ").append(toIndentedString(isCustomizedApiKeyEnabled)).append("\n");
    sb.append("    isLiveEnabled: ").append(toIndentedString(isLiveEnabled)).append("\n");
    sb.append("    liveProvider: ").append(toIndentedString(liveProvider)).append("\n");
    sb.append("    liveVideoEnabled: ").append(toIndentedString(liveVideoEnabled)).append("\n");
    sb.append("    liveScreenEnabled: ").append(toIndentedString(liveScreenEnabled)).append("\n");
    sb.append("    isCustomizedLiveApiKeyEnabled: ").append(toIndentedString(isCustomizedLiveApiKeyEnabled)).append("\n");
    sb.append("    isImageEnabled: ").append(toIndentedString(isImageEnabled)).append("\n");
    sb.append("    imageProvider: ").append(toIndentedString(imageProvider)).append("\n");
    sb.append("    isCustomizedImageApiKeyEnabled: ").append(toIndentedString(isCustomizedImageApiKeyEnabled)).append("\n");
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
    openapiFields = new HashSet<String>(Arrays.asList("context", "character", "provider", "latestMessageRecord", "proactiveChatWaitingTime", "senderStatus", "isDebugEnabled", "isCustomizedApiKeyEnabled", "isLiveEnabled", "liveProvider", "liveVideoEnabled", "liveScreenEnabled", "isCustomizedLiveApiKeyEnabled", "isImageEnabled", "imageProvider", "isCustomizedImageApiKeyEnabled"));

    // a set of required properties/fields (JSON key names)
    openapiRequiredFields = new HashSet<String>(0);
  }

  /**
   * Validates the JSON Element and throws an exception if issues found
   *
   * @param jsonElement JSON Element
   * @throws IOException if the JSON Element is invalid with respect to ChatSessionDTO
   */
  public static void validateJsonElement(JsonElement jsonElement) throws IOException {
      if (jsonElement == null) {
        if (!ChatSessionDTO.openapiRequiredFields.isEmpty()) { // has required fields but JSON element is null
          throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "The required field(s) %s in ChatSessionDTO is not found in the empty JSON string", ChatSessionDTO.openapiRequiredFields.toString()));
        }
      }
        JsonObject jsonObj = jsonElement.getAsJsonObject();
      // validate the optional field `context`
      if (jsonObj.get("context") != null && !jsonObj.get("context").isJsonNull()) {
        ChatContextDTO.validateJsonElement(jsonObj.get("context"));
      }
      // validate the optional field `character`
      if (jsonObj.get("character") != null && !jsonObj.get("character").isJsonNull()) {
        CharacterSummaryDTO.validateJsonElement(jsonObj.get("character"));
      }
      if ((jsonObj.get("provider") != null && !jsonObj.get("provider").isJsonNull()) && !jsonObj.get("provider").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `provider` to be a primitive type in the JSON string but got `%s`", jsonObj.get("provider").toString()));
      }
      // validate the optional field `latestMessageRecord`
      if (jsonObj.get("latestMessageRecord") != null && !jsonObj.get("latestMessageRecord").isJsonNull()) {
        ChatMessageRecordDTO.validateJsonElement(jsonObj.get("latestMessageRecord"));
      }
      if ((jsonObj.get("senderStatus") != null && !jsonObj.get("senderStatus").isJsonNull()) && !jsonObj.get("senderStatus").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `senderStatus` to be a primitive type in the JSON string but got `%s`", jsonObj.get("senderStatus").toString()));
      }
      if ((jsonObj.get("liveProvider") != null && !jsonObj.get("liveProvider").isJsonNull()) && !jsonObj.get("liveProvider").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `liveProvider` to be a primitive type in the JSON string but got `%s`", jsonObj.get("liveProvider").toString()));
      }
      if ((jsonObj.get("imageProvider") != null && !jsonObj.get("imageProvider").isJsonNull()) && !jsonObj.get("imageProvider").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `imageProvider` to be a primitive type in the JSON string but got `%s`", jsonObj.get("imageProvider").toString()));
      }
  }

  public static class CustomTypeAdapterFactory implements TypeAdapterFactory {
    @SuppressWarnings("unchecked")
    @Override
    public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> type) {
       if (!ChatSessionDTO.class.isAssignableFrom(type.getRawType())) {
         return null; // this class only serializes 'ChatSessionDTO' and its subtypes
       }
       final TypeAdapter<JsonElement> elementAdapter = gson.getAdapter(JsonElement.class);
       final TypeAdapter<ChatSessionDTO> thisAdapter
                        = gson.getDelegateAdapter(this, TypeToken.get(ChatSessionDTO.class));

       return (TypeAdapter<T>) new TypeAdapter<ChatSessionDTO>() {
           @Override
           public void write(JsonWriter out, ChatSessionDTO value) throws IOException {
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
           public ChatSessionDTO read(JsonReader in) throws IOException {
             JsonElement jsonElement = elementAdapter.read(in);
             validateJsonElement(jsonElement);
             JsonObject jsonObj = jsonElement.getAsJsonObject();
             // store additional fields in the deserialized instance
             ChatSessionDTO instance = thisAdapter.fromJsonTree(jsonObj);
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
   * Create an instance of ChatSessionDTO given an JSON string
   *
   * @param jsonString JSON string
   * @return An instance of ChatSessionDTO
   * @throws IOException if the JSON string is invalid with respect to ChatSessionDTO
   */
  public static ChatSessionDTO fromJson(String jsonString) throws IOException {
    return JSON.getGson().fromJson(jsonString, ChatSessionDTO.class);
  }

  /**
   * Convert an instance of ChatSessionDTO to an JSON string
   *
   * @return JSON string
   */
  public String toJson() {
    return JSON.getGson().toJson(this);
  }
}

