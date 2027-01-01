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
import fun.freechat.client.model.VoiceOptionDTO;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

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
 * Realtime Live model capability descriptor
 */
@javax.annotation.Generated(value = "org.openapitools.codegen.languages.JavaClientCodegen", comments = "Generator version: 7.26.0")
public class LiveModelCapabilityDTO {
  public static final String SERIALIZED_NAME_MODEL_ID = "modelId";
  @SerializedName(SERIALIZED_NAME_MODEL_ID)
  @javax.annotation.Nullable
  private String modelId;

  public static final String SERIALIZED_NAME_PROVIDER = "provider";
  @SerializedName(SERIALIZED_NAME_PROVIDER)
  @javax.annotation.Nullable
  private String provider;

  public static final String SERIALIZED_NAME_NAME = "name";
  @SerializedName(SERIALIZED_NAME_NAME)
  @javax.annotation.Nullable
  private String name;

  public static final String SERIALIZED_NAME_TYPE = "type";
  @SerializedName(SERIALIZED_NAME_TYPE)
  @javax.annotation.Nullable
  private String type;

  public static final String SERIALIZED_NAME_DEFAULT_BASE_URL = "defaultBaseUrl";
  @SerializedName(SERIALIZED_NAME_DEFAULT_BASE_URL)
  @javax.annotation.Nullable
  private String defaultBaseUrl;

  public static final String SERIALIZED_NAME_SUPPORTS_AUDIO_INPUT = "supportsAudioInput";
  @SerializedName(SERIALIZED_NAME_SUPPORTS_AUDIO_INPUT)
  @javax.annotation.Nullable
  private Boolean supportsAudioInput;

  public static final String SERIALIZED_NAME_SUPPORTS_VIDEO_INPUT = "supportsVideoInput";
  @SerializedName(SERIALIZED_NAME_SUPPORTS_VIDEO_INPUT)
  @javax.annotation.Nullable
  private Boolean supportsVideoInput;

  public static final String SERIALIZED_NAME_SUPPORTS_SCREEN_SHARE = "supportsScreenShare";
  @SerializedName(SERIALIZED_NAME_SUPPORTS_SCREEN_SHARE)
  @javax.annotation.Nullable
  private Boolean supportsScreenShare;

  public static final String SERIALIZED_NAME_SUPPORTS_CLIENT_DELEGATION = "supportsClientDelegation";
  @SerializedName(SERIALIZED_NAME_SUPPORTS_CLIENT_DELEGATION)
  @javax.annotation.Nullable
  private Boolean supportsClientDelegation;

  public static final String SERIALIZED_NAME_VOICES = "voices";
  @SerializedName(SERIALIZED_NAME_VOICES)
  @javax.annotation.Nullable
  private List<VoiceOptionDTO> voices = new ArrayList<>();

  public static final String SERIALIZED_NAME_SPEECH_EAGERNESS_OPTIONS = "speechEagernessOptions";
  @SerializedName(SERIALIZED_NAME_SPEECH_EAGERNESS_OPTIONS)
  @javax.annotation.Nullable
  private List<String> speechEagernessOptions = new ArrayList<>();

  public static final String SERIALIZED_NAME_DEFAULT_VOICE = "defaultVoice";
  @SerializedName(SERIALIZED_NAME_DEFAULT_VOICE)
  @javax.annotation.Nullable
  private String defaultVoice;

  public static final String SERIALIZED_NAME_DEFAULT_SPEECH_EAGERNESS = "defaultSpeechEagerness";
  @SerializedName(SERIALIZED_NAME_DEFAULT_SPEECH_EAGERNESS)
  @javax.annotation.Nullable
  private String defaultSpeechEagerness;

  public LiveModelCapabilityDTO() {
  }

  public LiveModelCapabilityDTO modelId(@javax.annotation.Nullable String modelId) {
    this.modelId = modelId;
    return this;
  }

  /**
   * Model identifier (ModelType.LIVE)
   * @return modelId
   */
  @javax.annotation.Nullable
  public String getModelId() {
    return modelId;
  }

  public void setModelId(@javax.annotation.Nullable String modelId) {
    this.modelId = modelId;
  }


  public LiveModelCapabilityDTO provider(@javax.annotation.Nullable String provider) {
    this.provider = provider;
    return this;
  }

  /**
   * Model provider
   * @return provider
   */
  @javax.annotation.Nullable
  public String getProvider() {
    return provider;
  }

  public void setProvider(@javax.annotation.Nullable String provider) {
    this.provider = provider;
  }


  public LiveModelCapabilityDTO name(@javax.annotation.Nullable String name) {
    this.name = name;
    return this;
  }

  /**
   * Model display name
   * @return name
   */
  @javax.annotation.Nullable
  public String getName() {
    return name;
  }

  public void setName(@javax.annotation.Nullable String name) {
    this.name = name;
  }


  public LiveModelCapabilityDTO type(@javax.annotation.Nullable String type) {
    this.type = type;
    return this;
  }

  /**
   * Model type (live)
   * @return type
   */
  @javax.annotation.Nullable
  public String getType() {
    return type;
  }

  public void setType(@javax.annotation.Nullable String type) {
    this.type = type;
  }


  public LiveModelCapabilityDTO defaultBaseUrl(@javax.annotation.Nullable String defaultBaseUrl) {
    this.defaultBaseUrl = defaultBaseUrl;
    return this;
  }

  /**
   * Default HTTPS API baseUrl for this provider
   * @return defaultBaseUrl
   */
  @javax.annotation.Nullable
  public String getDefaultBaseUrl() {
    return defaultBaseUrl;
  }

  public void setDefaultBaseUrl(@javax.annotation.Nullable String defaultBaseUrl) {
    this.defaultBaseUrl = defaultBaseUrl;
  }


  public LiveModelCapabilityDTO supportsAudioInput(@javax.annotation.Nullable Boolean supportsAudioInput) {
    this.supportsAudioInput = supportsAudioInput;
    return this;
  }

  /**
   * Whether audio input is supported
   * @return supportsAudioInput
   */
  @javax.annotation.Nullable
  public Boolean isSupportsAudioInput() {
    return supportsAudioInput;
  }

  public void setSupportsAudioInput(@javax.annotation.Nullable Boolean supportsAudioInput) {
    this.supportsAudioInput = supportsAudioInput;
  }


  public LiveModelCapabilityDTO supportsVideoInput(@javax.annotation.Nullable Boolean supportsVideoInput) {
    this.supportsVideoInput = supportsVideoInput;
    return this;
  }

  /**
   * Whether camera video input is supported
   * @return supportsVideoInput
   */
  @javax.annotation.Nullable
  public Boolean isSupportsVideoInput() {
    return supportsVideoInput;
  }

  public void setSupportsVideoInput(@javax.annotation.Nullable Boolean supportsVideoInput) {
    this.supportsVideoInput = supportsVideoInput;
  }


  public LiveModelCapabilityDTO supportsScreenShare(@javax.annotation.Nullable Boolean supportsScreenShare) {
    this.supportsScreenShare = supportsScreenShare;
    return this;
  }

  /**
   * Whether screen share input is supported
   * @return supportsScreenShare
   */
  @javax.annotation.Nullable
  public Boolean isSupportsScreenShare() {
    return supportsScreenShare;
  }

  public void setSupportsScreenShare(@javax.annotation.Nullable Boolean supportsScreenShare) {
    this.supportsScreenShare = supportsScreenShare;
  }


  public LiveModelCapabilityDTO supportsClientDelegation(@javax.annotation.Nullable Boolean supportsClientDelegation) {
    this.supportsClientDelegation = supportsClientDelegation;
    return this;
  }

  /**
   * Whether client delegation is supported
   * @return supportsClientDelegation
   */
  @javax.annotation.Nullable
  public Boolean isSupportsClientDelegation() {
    return supportsClientDelegation;
  }

  public void setSupportsClientDelegation(@javax.annotation.Nullable Boolean supportsClientDelegation) {
    this.supportsClientDelegation = supportsClientDelegation;
  }


  public LiveModelCapabilityDTO voices(@javax.annotation.Nullable List<VoiceOptionDTO> voices) {
    this.voices = voices;
    return this;
  }

  public LiveModelCapabilityDTO addVoicesItem(VoiceOptionDTO voicesItem) {
    if (this.voices == null) {
      this.voices = new ArrayList<>();
    }
    this.voices.add(voicesItem);
    return this;
  }

  /**
   * Available voices with language tags
   * @return voices
   */
  @javax.annotation.Nullable
  public List<VoiceOptionDTO> getVoices() {
    return voices;
  }

  public void setVoices(@javax.annotation.Nullable List<VoiceOptionDTO> voices) {
    this.voices = voices;
  }


  public LiveModelCapabilityDTO speechEagernessOptions(@javax.annotation.Nullable List<String> speechEagernessOptions) {
    this.speechEagernessOptions = speechEagernessOptions;
    return this;
  }

  public LiveModelCapabilityDTO addSpeechEagernessOptionsItem(String speechEagernessOptionsItem) {
    if (this.speechEagernessOptions == null) {
      this.speechEagernessOptions = new ArrayList<>();
    }
    this.speechEagernessOptions.add(speechEagernessOptionsItem);
    return this;
  }

  /**
   * Supported speechEagerness options: low | medium | high
   * @return speechEagernessOptions
   */
  @javax.annotation.Nullable
  public List<String> getSpeechEagernessOptions() {
    return speechEagernessOptions;
  }

  public void setSpeechEagernessOptions(@javax.annotation.Nullable List<String> speechEagernessOptions) {
    this.speechEagernessOptions = speechEagernessOptions;
  }


  public LiveModelCapabilityDTO defaultVoice(@javax.annotation.Nullable String defaultVoice) {
    this.defaultVoice = defaultVoice;
    return this;
  }

  /**
   * Default voice identifier
   * @return defaultVoice
   */
  @javax.annotation.Nullable
  public String getDefaultVoice() {
    return defaultVoice;
  }

  public void setDefaultVoice(@javax.annotation.Nullable String defaultVoice) {
    this.defaultVoice = defaultVoice;
  }


  public LiveModelCapabilityDTO defaultSpeechEagerness(@javax.annotation.Nullable String defaultSpeechEagerness) {
    this.defaultSpeechEagerness = defaultSpeechEagerness;
    return this;
  }

  /**
   * Default speechEagerness
   * @return defaultSpeechEagerness
   */
  @javax.annotation.Nullable
  public String getDefaultSpeechEagerness() {
    return defaultSpeechEagerness;
  }

  public void setDefaultSpeechEagerness(@javax.annotation.Nullable String defaultSpeechEagerness) {
    this.defaultSpeechEagerness = defaultSpeechEagerness;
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
   * @return the LiveModelCapabilityDTO instance itself
   */
  public LiveModelCapabilityDTO putAdditionalProperty(String key, Object value) {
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
    LiveModelCapabilityDTO liveModelCapabilityDTO = (LiveModelCapabilityDTO) o;
    return Objects.equals(this.modelId, liveModelCapabilityDTO.modelId) &&
        Objects.equals(this.provider, liveModelCapabilityDTO.provider) &&
        Objects.equals(this.name, liveModelCapabilityDTO.name) &&
        Objects.equals(this.type, liveModelCapabilityDTO.type) &&
        Objects.equals(this.defaultBaseUrl, liveModelCapabilityDTO.defaultBaseUrl) &&
        Objects.equals(this.supportsAudioInput, liveModelCapabilityDTO.supportsAudioInput) &&
        Objects.equals(this.supportsVideoInput, liveModelCapabilityDTO.supportsVideoInput) &&
        Objects.equals(this.supportsScreenShare, liveModelCapabilityDTO.supportsScreenShare) &&
        Objects.equals(this.supportsClientDelegation, liveModelCapabilityDTO.supportsClientDelegation) &&
        Objects.equals(this.voices, liveModelCapabilityDTO.voices) &&
        Objects.equals(this.speechEagernessOptions, liveModelCapabilityDTO.speechEagernessOptions) &&
        Objects.equals(this.defaultVoice, liveModelCapabilityDTO.defaultVoice) &&
        Objects.equals(this.defaultSpeechEagerness, liveModelCapabilityDTO.defaultSpeechEagerness)&&
        Objects.equals(this.additionalProperties, liveModelCapabilityDTO.additionalProperties);
  }

  @Override
  public int hashCode() {
    return Objects.hash(modelId, provider, name, type, defaultBaseUrl, supportsAudioInput, supportsVideoInput, supportsScreenShare, supportsClientDelegation, voices, speechEagernessOptions, defaultVoice, defaultSpeechEagerness, additionalProperties);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class LiveModelCapabilityDTO {\n");
    sb.append("    modelId: ").append(toIndentedString(modelId)).append("\n");
    sb.append("    provider: ").append(toIndentedString(provider)).append("\n");
    sb.append("    name: ").append(toIndentedString(name)).append("\n");
    sb.append("    type: ").append(toIndentedString(type)).append("\n");
    sb.append("    defaultBaseUrl: ").append(toIndentedString(defaultBaseUrl)).append("\n");
    sb.append("    supportsAudioInput: ").append(toIndentedString(supportsAudioInput)).append("\n");
    sb.append("    supportsVideoInput: ").append(toIndentedString(supportsVideoInput)).append("\n");
    sb.append("    supportsScreenShare: ").append(toIndentedString(supportsScreenShare)).append("\n");
    sb.append("    supportsClientDelegation: ").append(toIndentedString(supportsClientDelegation)).append("\n");
    sb.append("    voices: ").append(toIndentedString(voices)).append("\n");
    sb.append("    speechEagernessOptions: ").append(toIndentedString(speechEagernessOptions)).append("\n");
    sb.append("    defaultVoice: ").append(toIndentedString(defaultVoice)).append("\n");
    sb.append("    defaultSpeechEagerness: ").append(toIndentedString(defaultSpeechEagerness)).append("\n");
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
    openapiFields = new HashSet<String>(Arrays.asList("modelId", "provider", "name", "type", "defaultBaseUrl", "supportsAudioInput", "supportsVideoInput", "supportsScreenShare", "supportsClientDelegation", "voices", "speechEagernessOptions", "defaultVoice", "defaultSpeechEagerness"));

    // a set of required properties/fields (JSON key names)
    openapiRequiredFields = new HashSet<String>(0);
  }

  /**
   * Validates the JSON Element and throws an exception if issues found
   *
   * @param jsonElement JSON Element
   * @throws IOException if the JSON Element is invalid with respect to LiveModelCapabilityDTO
   */
  public static void validateJsonElement(JsonElement jsonElement) throws IOException {
      if (jsonElement == null) {
        if (!LiveModelCapabilityDTO.openapiRequiredFields.isEmpty()) { // has required fields but JSON element is null
          throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "The required field(s) %s in LiveModelCapabilityDTO is not found in the empty JSON string", LiveModelCapabilityDTO.openapiRequiredFields.toString()));
        }
      }
        JsonObject jsonObj = jsonElement.getAsJsonObject();
      if ((jsonObj.get("modelId") != null && !jsonObj.get("modelId").isJsonNull()) && !jsonObj.get("modelId").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `modelId` to be a primitive type in the JSON string but got `%s`", jsonObj.get("modelId").toString()));
      }
      if ((jsonObj.get("provider") != null && !jsonObj.get("provider").isJsonNull()) && !jsonObj.get("provider").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `provider` to be a primitive type in the JSON string but got `%s`", jsonObj.get("provider").toString()));
      }
      if ((jsonObj.get("name") != null && !jsonObj.get("name").isJsonNull()) && !jsonObj.get("name").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `name` to be a primitive type in the JSON string but got `%s`", jsonObj.get("name").toString()));
      }
      if ((jsonObj.get("type") != null && !jsonObj.get("type").isJsonNull()) && !jsonObj.get("type").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `type` to be a primitive type in the JSON string but got `%s`", jsonObj.get("type").toString()));
      }
      if ((jsonObj.get("defaultBaseUrl") != null && !jsonObj.get("defaultBaseUrl").isJsonNull()) && !jsonObj.get("defaultBaseUrl").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `defaultBaseUrl` to be a primitive type in the JSON string but got `%s`", jsonObj.get("defaultBaseUrl").toString()));
      }
      if (jsonObj.get("voices") != null && !jsonObj.get("voices").isJsonNull()) {
        JsonArray jsonArrayvoices = jsonObj.getAsJsonArray("voices");
        if (jsonArrayvoices != null) {
          // ensure the json data is an array
          if (!jsonObj.get("voices").isJsonArray()) {
            throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `voices` to be an array in the JSON string but got `%s`", jsonObj.get("voices").toString()));
          }

          // validate the optional field `voices` (array)
          for (int i = 0; i < jsonArrayvoices.size(); i++) {
            VoiceOptionDTO.validateJsonElement(jsonArrayvoices.get(i));
          };
        }
      }
      // ensure the optional json data is an array if present
      if (jsonObj.get("speechEagernessOptions") != null && !jsonObj.get("speechEagernessOptions").isJsonNull() && !jsonObj.get("speechEagernessOptions").isJsonArray()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `speechEagernessOptions` to be an array in the JSON string but got `%s`", jsonObj.get("speechEagernessOptions").toString()));
      }
      if ((jsonObj.get("defaultVoice") != null && !jsonObj.get("defaultVoice").isJsonNull()) && !jsonObj.get("defaultVoice").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `defaultVoice` to be a primitive type in the JSON string but got `%s`", jsonObj.get("defaultVoice").toString()));
      }
      if ((jsonObj.get("defaultSpeechEagerness") != null && !jsonObj.get("defaultSpeechEagerness").isJsonNull()) && !jsonObj.get("defaultSpeechEagerness").isJsonPrimitive()) {
        throw new IllegalArgumentException(String.format(java.util.Locale.ROOT, "Expected the field `defaultSpeechEagerness` to be a primitive type in the JSON string but got `%s`", jsonObj.get("defaultSpeechEagerness").toString()));
      }
  }

  public static class CustomTypeAdapterFactory implements TypeAdapterFactory {
    @SuppressWarnings("unchecked")
    @Override
    public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> type) {
       if (!LiveModelCapabilityDTO.class.isAssignableFrom(type.getRawType())) {
         return null; // this class only serializes 'LiveModelCapabilityDTO' and its subtypes
       }
       final TypeAdapter<JsonElement> elementAdapter = gson.getAdapter(JsonElement.class);
       final TypeAdapter<LiveModelCapabilityDTO> thisAdapter
                        = gson.getDelegateAdapter(this, TypeToken.get(LiveModelCapabilityDTO.class));

       return (TypeAdapter<T>) new TypeAdapter<LiveModelCapabilityDTO>() {
           @Override
           public void write(JsonWriter out, LiveModelCapabilityDTO value) throws IOException {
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
           public LiveModelCapabilityDTO read(JsonReader in) throws IOException {
             JsonElement jsonElement = elementAdapter.read(in);
             validateJsonElement(jsonElement);
             JsonObject jsonObj = jsonElement.getAsJsonObject();
             // store additional fields in the deserialized instance
             LiveModelCapabilityDTO instance = thisAdapter.fromJsonTree(jsonObj);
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
   * Create an instance of LiveModelCapabilityDTO given an JSON string
   *
   * @param jsonString JSON string
   * @return An instance of LiveModelCapabilityDTO
   * @throws IOException if the JSON string is invalid with respect to LiveModelCapabilityDTO
   */
  public static LiveModelCapabilityDTO fromJson(String jsonString) throws IOException {
    return JSON.getGson().fromJson(jsonString, LiveModelCapabilityDTO.class);
  }

  /**
   * Convert an instance of LiveModelCapabilityDTO to an JSON string
   *
   * @return JSON string
   */
  public String toJson() {
    return JSON.getGson().toJson(this);
  }
}

