# freechat-sdk
# FreeChat: Create Friends for Yourself with AI

English | [中文版](https://github.com/freechat-fun/freechat/blob/main/README.zh-CN.md)

## Introduction
Welcome! FreeChat aims to build a cloud-native, robust, and quickly commercializable enterprise-level AI virtual character platform.

It also serves as a prompt engineering platform.

It is recommended to run [Ollama](https://ollama.com/) + FreeChat locally to test your models. See the instructions below for [running locally](#running-locally)

## Features
- Primarily uses Java and emphasizes **security, robustness, scalability, traceability, and maintainability**.
- Boasts **account systems and permission management**, supporting OAuth2 authentication, organizations, and fine-grained permission constraints.
- Extensively employs distributed technologies, caching, and a **durable Chat Harness** to support **high concurrency** access.
- Supports major **multi-provider LLMs** including **OpenAI**, **Google AI (Gemini)**, **Alibaba Cloud DashScope (Qwen)**, and local **Ollama** models.
- Provides flexible character customization options, supports direct intervention in prompts, and supports **configuring multiple backends for each character**.
- **Offers a comprehensive range of Open APIs (v3)**, with [more than 180 methods](https://freechat.fun/w/docs) and Java/Python/TypeScript SDKs, enabling easy construction of systems for end-users.
- Supports **full-duplex realtime voice & video calls (Live)** with streaming captions, camera/screen sharing, and interruption across **OpenAI Realtime**, **Google Gemini Live**, and **DashScope Realtime**.
- Supports **standalone image generation models** (DashScope Qwen-Image, OpenAI GPT-Image, Google Gemini Image) for dynamic character photo generation and mixed text-and-image replies.
- Supports **tools, skills**, and **connectors (MCP)**.
- Supports setting **RAG** (Retrieval Augmented Generation) for characters.
- Supports **long-term memory and preset memory** for characters.
- Supports characters evoking **proactive chat**.
- Supports **multi-tenant quota limits** (chat messages/tokens and Live call trial duration).
- Supports characters **importing and exporting**.
- Supports **character-to-character chats**.
- Supports chatting with characters via **Telegram** (and custom messaging channels).
- Supports individual **debugging and sharing prompts**.

To connect another messaging service, see the [channel plugin developer guide](docs/channel-plugins.md).

## Snapshots
### On PC
#### Home Page
![Home Page Snapshot](https://freechat.fun/img/snapshot_w1.jpg)
#### Chat View
![Chat View Snapshot](https://freechat.fun/img/snapshot_w2.jpg)
#### Live View
![Live View Snapshot](https://freechat.fun/img/snapshot_w3.jpg)

### On Mobile
![Chat Snapshot 1](https://freechat.fun/img/snapshot_m1.jpg) ![Chat Snapshot 2](https://freechat.fun/img/snapshot_m2.jpg)<br />
![Chat Snapshot 3](https://freechat.fun/img/snapshot_m3.jpg) ![Chat Snapshot 4](https://freechat.fun/img/snapshot_m4.jpg)

## Character Design
```mermaid
flowchart TD
    A(Character) --> B(Profile)
    A --> C(Knowledge/RAG)
    A --> D(Album)
    A --> E(Backend-1)
    A --> F(Backend-n...)
    E --> G(Message Window)
    E --> H(Long Term Memory Settings)
    E --> I(Quota Limit)
    E --> J(Chat/Greeting Prompt Tasks)
    E --> P(Album / Image / Live)
    E --> L(Moderation Settings)
    J --> M(Model & Parameters)
    J --> N(API Keys)
    J --> O(Prompt Reference)
    O --> R(Template)
    O --> S(Variables)
    O --> T(Version)
    O --> U(...)
    style L stroke-dasharray: 5, 5
```

After setting up an unified persona and knowledge for a character, different backends can be configured. For example, different model may be adopted for different users based on cost considerations.

## How to Play
### Online Website
You can visit [freechat.fun](https://freechat.fun) to experience FreeChat. Share your designed AI character!

### Running in a Kubernetes Cluster
FreeChat is dedicated to the principles of cloud-native design. If you have a Kubernetes cluster, you can deploy FreeChat to your environment by following these steps:

1. Put the Kubernetes configuration file in the `configs/helm/` directory, named `kube-private.conf`.
2. Place the Helm configuration file in the same directory, named `values-private.yaml`. Make sure to reference the default `values.yaml` and customize the variables as needed.
3. Switch to the `scripts/` directory.
4. If needed, run `install-in.sh` to deploy `ingress-nginx` on the Kubernetes cluster.
5. If needed, run `install-cm.sh` to deploy `cert-manager` on the Kubernetes cluster, which automatically issues certificates for domains specified in `ingress.hosts`.
6. Run `install.sh` script to install FreeChat and its dependencies.
7. FreeChat aims to provide Open API services. If you like the interactive experience of [freechat.fun](https://freechat.fun), run `install-web.sh` to deploy the front-end application.
8. Run `restart.sh` to restart the service.
9. If you modified any Helm configuration files, use `upgrade.sh` to update the corresponding Kubernetes resources.
10. To remove specific resources, run the `uninstall*.sh` script corresponding to the resource you want to uninstall.

As a cloud-native application, the services FreeChat relies on are obtained and deployed to your cluster through the helm repository.

If you prefer cloud services with SLA (Service Level Agreement) guarantees, simply make the relevant settings in `configs/helm/values-private.yaml`:
```yaml
mysql:
  enabled: false
  url: <your mysql url>
  auth:
    rootPassword: <your mysql root password>
    username: <your mysql username>
    password: <your mysql password for the username>

redis:
  enabled: false
  url: <your redis url>
  auth:
    password: <your redis password>


milvus:
  enabled: false
  url: <your milvus url>
  milvus:
    auth:
      token: <your milvus api-key>
```

With this, FreeChat will not automatically install these services, but rather use the configuration information to connect directly.

If your Kubernetes cluster does not have a standalone monitoring system, you can enable the following switch. This will install Prometheus and Grafana services in the same namespace, dedicated to monitoring the status of the services under the FreeChat application:
```yaml
prometheus:
  enabled: true
grafana:
  enabled: true
```

### Running Locally
You can also run FreeChat locally. Currently supported on MacOS and Linux (although only tested on MacOS). You need to install the Docker toolset and have a network that can access [Docker Hub](https://hub.docker.com/).

Once ready, enter the `scripts/` directory and run `local-run.sh`, which will download and run the necessary docker containers. After a successful startup, you can access `http://localhost` via a browser to see the locally running freechat.fun. The built-in administrator username and password are \"admin:freechat\". Use `local-run.sh --help` to view the supported options of the script. Good luck!

### Running in an IDE
To run FreeChat in an IDE, you need to start all dependent services first but do not need to run the container for the FreeChat application itself. You can execute the `scripts/local-deps.sh` script to start services like `MySQL`, `Redis`, `Milvus`, etc., locally. Once done, open and debug `freechat-start/src/main/java/fun/freechat/Application.java`。Make sure you have set the following startup VM options:
```shell
-Dspring.config.location=classpath:/application.yml \\
-DAPP_HOME=local-data/freechat \\
-Dspring.profiles.active=local
```

### Use SDK
#### Java
- **Dependency**
```xml
<dependency>
  <groupId>fun.freechat</groupId>
  <artifactId>freechat-sdk</artifactId>
  <version>${freechat-sdk.version}</version>
</dependency>
```

- **Example**
```java
import fun.freechat.client.ApiClient;
import fun.freechat.client.ApiException;
import fun.freechat.client.Configuration;
import fun.freechat.client.api.AccountApi;
import fun.freechat.client.auth.ApiKeyAuth;
import fun.freechat.client.model.UserDetailsDTO;

public class AccountClientExample {
    public static void main(String[] args) {
        ApiClient defaultClient = Configuration.getDefaultApiClient();
        defaultClient.setBasePath(\"https://freechat.fun\");
        
        // Configure HTTP bearer authorization: bearerAuth
        HttpBearerAuth bearerAuth = (HttpBearerAuth) defaultClient.getAuthentication(\"bearerAuth\");
        bearerAuth.setBearerToken(\"FREECHAT_TOKEN\");

        AccountApi apiInstance = new AccountApi(defaultClient);
        try {
            UserDetailsDTO result = apiInstance.getUserDetails();
            System.out.println(result);
        } catch (ApiException e) {
            e.printStackTrace();
        }
    }
}
```

#### Python
- **Installation**
```shell
pip install freechat-sdk
```

- **Example**
```python
import freechat_sdk
from freechat_sdk.rest import ApiException
from pprint import pprint

# Defining the host is optional and defaults to https://freechat.fun
# See configuration.py for a list of all supported configuration parameters.
configuration = freechat_sdk.Configuration(
    host = \"https://freechat.fun\"
)

# Configure Bearer authorization: bearerAuth
configuration = freechat_sdk.Configuration(
    access_token = os.environ[\"FREECHAT_TOKEN\"]
)

# Enter a context with an instance of the API client
with freechat_sdk.ApiClient(configuration) as api_client:
    # Create an instance of the API class
    api_instance = freechat_sdk.AccountApi(api_client)

    try:
        details = api_instance.get_user_details()
        pprint(details)
    except ApiException as e:
        print(\"Exception when calling AccountClient->get_user_details: %s\\n\" % e)
```

#### TypeScript
- **Installation**
```shell
npm install freechat-sdk --save
```

- **Example**

Refer to [FreeChatApiContext.tsx](https://github.com/freechat-fun/freechat/blob/main/freechat-web/src/contexts/FreeChatApiProvider.tsx)

## System Dependencies
| | Projects
| ---- | ----
| Application Framework | [Spring Boot](https://spring.io/projects/spring-boot/)
| LLM Framework | [LangChain4j](https://docs.langchain4j.dev/)
| Model Providers | [Ollama](https://ollama.com/), [OpenAI](https://platform.openai.com/), [Google AI](https://ai.google.dev/), [DashScope(Alibaba)](https://dashscope.aliyun.com/)
| Channels | [Telegram](https://github.com/rubenlagus/TelegramBots)
| Database Systems | [MySQL](https://www.mysql.com/), [Redis](https://redis.io/), [Milvus](https://milvus.io/)
| Monitoring & Alerting | [Kube State Metrics](https://kubernetes.io/docs/concepts/cluster-administration/kube-state-metrics/), [Prometheus](https://prometheus.io/), [Promtail](https://grafana.com/docs/loki/latest/send-data/promtail/), [Loki](https://grafana.com/oss/loki/), [Grafana](https://grafana.com/)
| OpenAPI Tools | [Springdoc-openapi](https://springdoc.org/), [OpenAPI Generator](https://github.com/OpenAPITools/openapi-generator), [OpenAPI Explorer](https://github.com/Authress-Engineering/openapi-explorer)

## Collaboration
### Application Integration
The FreeChat system is entirely oriented towards Open APIs. The site [freechat.fun](https://freechat.fun) is developed using its TypeScript SDK and hardly depends on private interfaces. You can use these online interfaces to develop your own applications or sites, making them fit your preferences. Currently, the online FreeChat service is completely free and there are no current plans for charging.

### Model Integration
FreeChat aims to explore AI virtual character technology with anthropomorphic characteristics. If you are researching this area and hope FreeChat supports your model, please contact us. We look forward to AI technology helping people create their own \"soul mates\" in the future.


This Python package is automatically generated by the [OpenAPI Generator](https://openapi-generator.tech) project:

- API version: 3.0.0
- Package version: 3.0.0
- Generator version: 7.26.0
- Build package: org.openapitools.codegen.languages.PythonClientCodegen

## Requirements.

Python 3.10+

Packaging uses standard `[project]` metadata and `[dependency-groups]` (PEP 621/735).
Install the package with `python -m pip install .`; install development dependencies
with Poetry 2.2 or newer using `poetry install`, or pip 25.1 or newer using
`python -m pip install --group dev`. The latter installs the group, not the package.

## Installation & Usage
### pip install

If the python package is hosted on a repository, you can install directly using:

```sh
pip install git+https://github.com/freechat-fun/freechat.git
```
(you may need to run `pip` with root permission: `sudo pip install git+https://github.com/freechat-fun/freechat.git`)

Then import the package:
```python
import freechat_sdk
```

### Setuptools

Install via [Setuptools](http://pypi.python.org/pypi/setuptools).

```sh
python setup.py install --user
```
(or `sudo python setup.py install` to install the package for all users)

Then import the package:
```python
import freechat_sdk
```

### Tests

Execute `pytest` to run the tests.

## Getting Started

Please follow the [installation procedure](#installation--usage) and then run the following:

```python

import freechat_sdk
from freechat_sdk.rest import ApiException
from pprint import pprint

# Defining the host is optional and defaults to http://127.0.0.1:8080
# See configuration.py for a list of all supported configuration parameters.
configuration = freechat_sdk.Configuration(
    host = "http://127.0.0.1:8080"
)

# The client must configure the authentication and authorization parameters
# in accordance with the API server security policy.
# Examples for each auth method are provided below, use the example that
# satisfies your auth use case.

# Configure Bearer authorization: bearerAuth
configuration = freechat_sdk.Configuration(
    access_token = os.environ["BEARER_TOKEN"]
)


# Enter a context with an instance of the API client
with freechat_sdk.ApiClient(configuration) as api_client:
    # Create an instance of the API class
    api_instance = freechat_sdk.AIServiceApi(api_client)
    ai_api_key_create_dto = freechat_sdk.AiApiKeyCreateDTO() # AiApiKeyCreateDTO | Model call credential information

    try:
        # Add Model Provider Credential
        api_response = api_instance.add_ai_api_key(ai_api_key_create_dto)
        print("The response of AIServiceApi->add_ai_api_key:\n")
        pprint(api_response)
    except ApiException as e:
        print("Exception when calling AIServiceApi->add_ai_api_key: %s\n" % e)

```

## Documentation for API Endpoints

All URIs are relative to *http://127.0.0.1:8080*

Class | Method | HTTP request | Description
------------ | ------------- | ------------- | -------------
*AIServiceApi* | [**add_ai_api_key**](docs/AIServiceApi.md#add_ai_api_key) | **POST** /api/v3/ai/apikey | Add Model Provider Credential
*AIServiceApi* | [**delete_ai_api_key**](docs/AIServiceApi.md#delete_ai_api_key) | **DELETE** /api/v3/ai/apikey/{id} | Delete Credential of Model Provider
*AIServiceApi* | [**disable_ai_api_key**](docs/AIServiceApi.md#disable_ai_api_key) | **PUT** /api/v3/ai/apikey/disable/{id} | Disable Model Provider Credential
*AIServiceApi* | [**enable_ai_api_key**](docs/AIServiceApi.md#enable_ai_api_key) | **PUT** /api/v3/ai/apikey/enable/{id} | Enable Model Provider Credential
*AIServiceApi* | [**get_ai_api_key**](docs/AIServiceApi.md#get_ai_api_key) | **GET** /api/v3/ai/apikey/{id} | Get credential of Model Provider
*AIServiceApi* | [**list_ai_api_keys**](docs/AIServiceApi.md#list_ai_api_keys) | **GET** /api/v3/ai/apikeys/{provider} | List Credentials of Model Provider
*AIServiceApi* | [**list_live_capabilities**](docs/AIServiceApi.md#list_live_capabilities) | **GET** /api/v3/ai/live/capabilities | List Realtime Live Model Capabilities
*AccountApi* | [**create_token**](docs/AccountApi.md#create_token) | **POST** /api/v3/account/token/{duration} | Create API Token
*AccountApi* | [**create_token1**](docs/AccountApi.md#create_token1) | **POST** /api/v3/account/token | Create API Token
*AccountApi* | [**delete_token**](docs/AccountApi.md#delete_token) | **DELETE** /api/v3/account/token/{token} | Delete API Token
*AccountApi* | [**delete_token_by_id**](docs/AccountApi.md#delete_token_by_id) | **DELETE** /api/v3/account/token/id/{id} | Delete API Token by Id
*AccountApi* | [**disable_token**](docs/AccountApi.md#disable_token) | **PUT** /api/v3/account/token/{token} | Disable API Token
*AccountApi* | [**disable_token_by_id**](docs/AccountApi.md#disable_token_by_id) | **PUT** /api/v3/account/token/id/{id} | Disable API Token by Id
*AccountApi* | [**get_token_by_id**](docs/AccountApi.md#get_token_by_id) | **GET** /api/v3/account/token/id/{id} | Get API Token by Id
*AccountApi* | [**get_user_basic**](docs/AccountApi.md#get_user_basic) | **GET** /api/v3/account/basic/{username} | Get User Basic Information
*AccountApi* | [**get_user_basic1**](docs/AccountApi.md#get_user_basic1) | **GET** /api/v3/account/basic | Get User Basic Information
*AccountApi* | [**get_user_details**](docs/AccountApi.md#get_user_details) | **GET** /api/v3/account/details | Get User Details
*AccountApi* | [**list_tokens**](docs/AccountApi.md#list_tokens) | **GET** /api/v3/account/tokens | List API Tokens
*AccountApi* | [**update_user_info**](docs/AccountApi.md#update_user_info) | **PUT** /api/v3/account/details | Update User Details
*AccountApi* | [**upload_user_picture**](docs/AccountApi.md#upload_user_picture) | **POST** /api/v3/account/picture | Upload User Picture
*AccountManagerForAdminApi* | [**create_token_for_user**](docs/AccountManagerForAdminApi.md#create_token_for_user) | **POST** /api/v3/admin/token/{username}/{duration} | Create API Token for User.
*AccountManagerForAdminApi* | [**create_user**](docs/AccountManagerForAdminApi.md#create_user) | **POST** /api/v3/admin/user | Create User
*AccountManagerForAdminApi* | [**delete_token_for_user**](docs/AccountManagerForAdminApi.md#delete_token_for_user) | **DELETE** /api/v3/admin/token/{token} | Delete API Token
*AccountManagerForAdminApi* | [**delete_user**](docs/AccountManagerForAdminApi.md#delete_user) | **DELETE** /api/v3/admin/user/{username} | Delete User
*AccountManagerForAdminApi* | [**disable_token_for_user**](docs/AccountManagerForAdminApi.md#disable_token_for_user) | **PUT** /api/v3/admin/token/{token} | Disable API Token
*AccountManagerForAdminApi* | [**get_details_of_user**](docs/AccountManagerForAdminApi.md#get_details_of_user) | **GET** /api/v3/admin/user/{username} | Get User Details
*AccountManagerForAdminApi* | [**get_user_by_token**](docs/AccountManagerForAdminApi.md#get_user_by_token) | **GET** /api/v3/admin/tokenBy/{token} | Get User by API Token
*AccountManagerForAdminApi* | [**list_authorities_of_user**](docs/AccountManagerForAdminApi.md#list_authorities_of_user) | **GET** /api/v3/admin/authority/{username} | List User Permissions
*AccountManagerForAdminApi* | [**list_tokens_of_user**](docs/AccountManagerForAdminApi.md#list_tokens_of_user) | **GET** /api/v3/admin/token/{username} | Get API Token of User
*AccountManagerForAdminApi* | [**list_users**](docs/AccountManagerForAdminApi.md#list_users) | **GET** /api/v3/admin/users/{pageSize}/{pageNum} | List User Information
*AccountManagerForAdminApi* | [**list_users1**](docs/AccountManagerForAdminApi.md#list_users1) | **GET** /api/v3/admin/users/{pageSize} | List User Information
*AccountManagerForAdminApi* | [**list_users2**](docs/AccountManagerForAdminApi.md#list_users2) | **GET** /api/v3/admin/users | List User Information
*AccountManagerForAdminApi* | [**update_authorities_of_user**](docs/AccountManagerForAdminApi.md#update_authorities_of_user) | **PUT** /api/v3/admin/authority/{username} | Update User Permissions
*AccountManagerForAdminApi* | [**update_user**](docs/AccountManagerForAdminApi.md#update_user) | **PUT** /api/v3/admin/user | Update User
*AgentApi* | [**batch_search_agent_details**](docs/AgentApi.md#batch_search_agent_details) | **POST** /api/v3/agent/batch/details/search | Batch Search Agent Details
*AgentApi* | [**batch_search_agent_summary**](docs/AgentApi.md#batch_search_agent_summary) | **POST** /api/v3/agent/batch/search | Batch Search Agent Summaries
*AgentApi* | [**clone_agent**](docs/AgentApi.md#clone_agent) | **POST** /api/v3/agent/clone/{agentId} | Clone Agent
*AgentApi* | [**clone_agents**](docs/AgentApi.md#clone_agents) | **POST** /api/v3/agent/batch/clone | Batch Clone Agents
*AgentApi* | [**count_agents**](docs/AgentApi.md#count_agents) | **POST** /api/v3/agent/count | Calculate Number of Agents
*AgentApi* | [**create_agent**](docs/AgentApi.md#create_agent) | **POST** /api/v3/agent | Create Agent
*AgentApi* | [**create_agents**](docs/AgentApi.md#create_agents) | **POST** /api/v3/agent/batch | Batch Create Agents
*AgentApi* | [**delete_agent**](docs/AgentApi.md#delete_agent) | **DELETE** /api/v3/agent/{agentId} | Delete Agent
*AgentApi* | [**delete_agents**](docs/AgentApi.md#delete_agents) | **DELETE** /api/v3/agent/batch/delete | Batch Delete Agents
*AgentApi* | [**get_agent_details**](docs/AgentApi.md#get_agent_details) | **GET** /api/v3/agent/details/{agentId} | Get Agent Details
*AgentApi* | [**get_agent_summary**](docs/AgentApi.md#get_agent_summary) | **GET** /api/v3/agent/summary/{agentId} | Get Agent Summary
*AgentApi* | [**list_agent_versions_by_name**](docs/AgentApi.md#list_agent_versions_by_name) | **POST** /api/v3/agent/versions/{name} | List Versions by Agent Name
*AgentApi* | [**publish_agent**](docs/AgentApi.md#publish_agent) | **POST** /api/v3/agent/publish/{agentId}/{visibility} | Publish Agent
*AgentApi* | [**search_agent_details**](docs/AgentApi.md#search_agent_details) | **POST** /api/v3/agent/details/search | Search Agent Details
*AgentApi* | [**search_agent_summary**](docs/AgentApi.md#search_agent_summary) | **POST** /api/v3/agent/search | Search Agent Summary
*AgentApi* | [**update_agent**](docs/AgentApi.md#update_agent) | **PUT** /api/v3/agent/{agentId} | Update Agent
*AppConfigForAdminApi* | [**get_default_config**](docs/AppConfigForAdminApi.md#get_default_config) | **GET** /api/v3/admin/app/configs/default | Get Default Config
*AppMetaForAdminApi* | [**get_app_meta**](docs/AppMetaForAdminApi.md#get_app_meta) | **GET** /api/v3/admin/app/meta | Get Application Information
*CharacterApi* | [**add_character_backend**](docs/CharacterApi.md#add_character_backend) | **POST** /api/v3/character/backend/{characterUid} | Add Character Backend
*CharacterApi* | [**batch_search_character_details**](docs/CharacterApi.md#batch_search_character_details) | **POST** /api/v3/character/batch/details/search | Batch Search Character Details
*CharacterApi* | [**batch_search_character_summary**](docs/CharacterApi.md#batch_search_character_summary) | **POST** /api/v3/character/batch/search | Batch Search Character Summaries
*CharacterApi* | [**clone_character**](docs/CharacterApi.md#clone_character) | **POST** /api/v3/character/clone/{characterId} | Clone Character
*CharacterApi* | [**count_characters**](docs/CharacterApi.md#count_characters) | **POST** /api/v3/character/count | Calculate Number of Characters
*CharacterApi* | [**count_public_characters**](docs/CharacterApi.md#count_public_characters) | **POST** /api/v3/public/character/count | Calculate Number of Public Characters
*CharacterApi* | [**create_character**](docs/CharacterApi.md#create_character) | **POST** /api/v3/character | Create Character
*CharacterApi* | [**delete_character**](docs/CharacterApi.md#delete_character) | **DELETE** /api/v3/character/{characterId} | Delete Character
*CharacterApi* | [**delete_character_by_name**](docs/CharacterApi.md#delete_character_by_name) | **DELETE** /api/v3/character/name/{name} | Delete Character by Name
*CharacterApi* | [**delete_character_by_uid**](docs/CharacterApi.md#delete_character_by_uid) | **DELETE** /api/v3/character/uid/{characterUid} | Delete Character by Uid
*CharacterApi* | [**delete_character_document**](docs/CharacterApi.md#delete_character_document) | **DELETE** /api/v3/character/document/{key} | Delete Character Document
*CharacterApi* | [**delete_character_picture**](docs/CharacterApi.md#delete_character_picture) | **DELETE** /api/v3/character/picture/{key} | Delete Character Picture
*CharacterApi* | [**delete_character_video**](docs/CharacterApi.md#delete_character_video) | **DELETE** /api/v3/character/video/{key} | Delete Character Video
*CharacterApi* | [**exists_character_name**](docs/CharacterApi.md#exists_character_name) | **GET** /api/v3/character/exists/name/{name} | Check If Character Name Exists
*CharacterApi* | [**export_character**](docs/CharacterApi.md#export_character) | **GET** /api/v3/character/export/{characterId} | Export Character Configuration
*CharacterApi* | [**get_character_details**](docs/CharacterApi.md#get_character_details) | **GET** /api/v3/character/details/{characterId} | Get Character Details
*CharacterApi* | [**get_character_latest_id_by_name**](docs/CharacterApi.md#get_character_latest_id_by_name) | **POST** /api/v3/character/latest/{name} | Get Latest Character Id by Name
*CharacterApi* | [**get_character_summary**](docs/CharacterApi.md#get_character_summary) | **GET** /api/v3/character/summary/{characterId} | Get Character Summary
*CharacterApi* | [**get_default_character_backend**](docs/CharacterApi.md#get_default_character_backend) | **GET** /api/v3/character/backend/default/{characterUid} | Get Default Character Backend
*CharacterApi* | [**import_character**](docs/CharacterApi.md#import_character) | **POST** /api/v3/character/import | Import Character Configuration
*CharacterApi* | [**list_character_backend_ids**](docs/CharacterApi.md#list_character_backend_ids) | **GET** /api/v3/character/backend/ids/{characterUid} | List Character Backend ids
*CharacterApi* | [**list_character_backends**](docs/CharacterApi.md#list_character_backends) | **GET** /api/v3/character/backends/{characterUid} | List Character Backends
*CharacterApi* | [**list_character_documents**](docs/CharacterApi.md#list_character_documents) | **GET** /api/v3/character/documents/{characterUid} | List Character Documents
*CharacterApi* | [**list_character_pictures**](docs/CharacterApi.md#list_character_pictures) | **GET** /api/v3/character/pictures/{characterUid} | List Character Pictures
*CharacterApi* | [**list_character_versions_by_name**](docs/CharacterApi.md#list_character_versions_by_name) | **POST** /api/v3/character/versions/{name} | List Versions by Character Name
*CharacterApi* | [**list_character_videos**](docs/CharacterApi.md#list_character_videos) | **GET** /api/v3/character/videos/{characterUid} | List Character Videos
*CharacterApi* | [**new_character_name**](docs/CharacterApi.md#new_character_name) | **GET** /api/v3/character/create/name/{desired} | Create New Character Name
*CharacterApi* | [**publish_character**](docs/CharacterApi.md#publish_character) | **POST** /api/v3/character/publish/{characterId}/{visibility} | Publish Character
*CharacterApi* | [**publish_character1**](docs/CharacterApi.md#publish_character1) | **POST** /api/v3/character/publish/{characterId} | Publish Character
*CharacterApi* | [**remove_character_backend**](docs/CharacterApi.md#remove_character_backend) | **DELETE** /api/v3/character/backend/{characterBackendId} | Remove Character Backend
*CharacterApi* | [**search_character_details**](docs/CharacterApi.md#search_character_details) | **POST** /api/v3/character/details/search | Search Character Details
*CharacterApi* | [**search_character_summary**](docs/CharacterApi.md#search_character_summary) | **POST** /api/v3/character/search | Search Character Summary
*CharacterApi* | [**search_public_character_summary**](docs/CharacterApi.md#search_public_character_summary) | **POST** /api/v3/public/character/search | Search Public Character Summary
*CharacterApi* | [**set_default_character_backend**](docs/CharacterApi.md#set_default_character_backend) | **PUT** /api/v3/character/backend/default/{characterBackendId} | Set Default Character Backend
*CharacterApi* | [**update_character**](docs/CharacterApi.md#update_character) | **PUT** /api/v3/character/{characterId} | Update Character
*CharacterApi* | [**update_character_backend**](docs/CharacterApi.md#update_character_backend) | **PUT** /api/v3/character/backend/{characterBackendId} | Update Character Backend
*CharacterApi* | [**upload_character_avatar**](docs/CharacterApi.md#upload_character_avatar) | **POST** /api/v3/character/avatar/{characterUid} | Upload Character Avatar
*CharacterApi* | [**upload_character_document**](docs/CharacterApi.md#upload_character_document) | **POST** /api/v3/character/document/{characterUid} | Upload Character Document
*CharacterApi* | [**upload_character_picture**](docs/CharacterApi.md#upload_character_picture) | **POST** /api/v3/character/picture/{characterUid} | Upload Character Picture
*CharacterApi* | [**upload_character_video**](docs/CharacterApi.md#upload_character_video) | **POST** /api/v3/character/video/{characterUid} | Upload Character Video
*ChatApi* | [**clear_memory**](docs/ChatApi.md#clear_memory) | **DELETE** /api/v3/chat/memory/{chatId} | Clear Memory
*ChatApi* | [**delete_chat**](docs/ChatApi.md#delete_chat) | **DELETE** /api/v3/chat/{chatId} | Delete Chat Session
*ChatApi* | [**get_default_chat_id**](docs/ChatApi.md#get_default_chat_id) | **GET** /api/v3/chat/{characterUid} | Get Default Chat
*ChatApi* | [**get_memory_usage**](docs/ChatApi.md#get_memory_usage) | **GET** /api/v3/chat/memory/usage/{chatId} | Get Memory Usage
*ChatApi* | [**list_chats**](docs/ChatApi.md#list_chats) | **GET** /api/v3/chat | List Chats
*ChatApi* | [**list_debug_messages**](docs/ChatApi.md#list_debug_messages) | **GET** /api/v3/chat/messages/debug/{chatId}/{limit}/{offset} | List Chat Debug Messages
*ChatApi* | [**list_debug_messages1**](docs/ChatApi.md#list_debug_messages1) | **GET** /api/v3/chat/messages/debug/{chatId}/{limit} | List Chat Debug Messages
*ChatApi* | [**list_debug_messages2**](docs/ChatApi.md#list_debug_messages2) | **GET** /api/v3/chat/messages/debug/{chatId} | List Chat Debug Messages
*ChatApi* | [**list_messages**](docs/ChatApi.md#list_messages) | **GET** /api/v3/chat/messages/{chatId}/{limit}/{offset} | List Chat Messages
*ChatApi* | [**list_messages1**](docs/ChatApi.md#list_messages1) | **GET** /api/v3/chat/messages/{chatId}/{limit} | List Chat Messages
*ChatApi* | [**list_messages2**](docs/ChatApi.md#list_messages2) | **GET** /api/v3/chat/messages/{chatId} | List Chat Messages
*ChatApi* | [**rollback_messages**](docs/ChatApi.md#rollback_messages) | **POST** /api/v3/chat/messages/rollback/{chatId}/{count} | Rollback Chat Messages
*ChatApi* | [**send_assistant**](docs/ChatApi.md#send_assistant) | **GET** /api/v3/chat/send/assistant/{chatId}/{assistantUid} | Send Assistant for Chat Message
*ChatApi* | [**send_message**](docs/ChatApi.md#send_message) | **POST** /api/v3/chat/send/{chatId} | Send Chat Message
*ChatApi* | [**start_chat**](docs/ChatApi.md#start_chat) | **POST** /api/v3/chat | Start Chat Session
*ChatApi* | [**stream_send_assistant**](docs/ChatApi.md#stream_send_assistant) | **GET** /api/v3/chat/send/stream/assistant/{chatId}/{assistantUid} | Send Assistant for Chat Message by Streaming Back
*ChatApi* | [**stream_send_message**](docs/ChatApi.md#stream_send_message) | **POST** /api/v3/chat/send/stream/{chatId} | Send Chat Message by Streaming Back
*ChatApi* | [**update_chat**](docs/ChatApi.md#update_chat) | **PUT** /api/v3/chat/{chatId} | Update Chat Session
*ChatRunsApi* | [**admit_chat_run**](docs/ChatRunsApi.md#admit_chat_run) | **POST** /api/v3/chat/runs/{chatId} | Admit durable foreground chat run
*ChatRunsApi* | [**cancel_chat_run**](docs/ChatRunsApi.md#cancel_chat_run) | **POST** /api/v3/chat/runs/{chatId}/{runId}/cancel | Cooperatively cancel a durable chat run
*ChatRunsApi* | [**get_chat_run_snapshot**](docs/ChatRunsApi.md#get_chat_run_snapshot) | **GET** /api/v3/chat/runs/{chatId}/{runId} | Get durable chat run snapshot
*ChatRunsApi* | [**stream_chat_run_events**](docs/ChatRunsApi.md#stream_chat_run_events) | **GET** /api/v3/chat/runs/{chatId}/{runId}/events | Subscribe to durable chat run v2 SSE stream
*ChatTasksApi* | [**create_chat_task**](docs/ChatTasksApi.md#create_chat_task) | **POST** /api/v3/chat/tasks/{chatId} | Create detached background task
*ChatTasksApi* | [**decide_chat_task_tool_approval**](docs/ChatTasksApi.md#decide_chat_task_tool_approval) | **POST** /api/v3/chat/tasks/{chatId}/{runId}/approvals/{toolCallId} | Approve or reject a paused task tool call
*ChatTasksApi* | [**retarget_chat_task**](docs/ChatTasksApi.md#retarget_chat_task) | **PUT** /api/v3/chat/tasks/{chatId}/{runId} | Retarget an active background task
*ConnectorApi* | [**create_connector**](docs/ConnectorApi.md#create_connector) | **POST** /api/v3/connector | Create My Connector
*ConnectorApi* | [**delete_connector**](docs/ConnectorApi.md#delete_connector) | **DELETE** /api/v3/connector/{connectorId} | Delete My Connector
*ConnectorApi* | [**get_connector**](docs/ConnectorApi.md#get_connector) | **GET** /api/v3/connector/{connectorId} | Get My Connector
*ConnectorApi* | [**list_connectors**](docs/ConnectorApi.md#list_connectors) | **GET** /api/v3/connector | List My Connectors
*ConnectorApi* | [**test_connector**](docs/ConnectorApi.md#test_connector) | **POST** /api/v3/connector/{connectorId}/test | Test My Connector
*ConnectorApi* | [**update_connector**](docs/ConnectorApi.md#update_connector) | **PUT** /api/v3/connector/{connectorId} | Update My Connector
*EncryptionManagerForAdminApi* | [**encrypt_text**](docs/EncryptionManagerForAdminApi.md#encrypt_text) | **GET** /api/v3/admin/encryption/encrypt/{text} | Encrypt Text
*InteractiveStatisticsApi* | [**add_statistic**](docs/InteractiveStatisticsApi.md#add_statistic) | **POST** /api/v3/stats/{infoType}/{infoId}/{statsType}/{delta} | Add Statistics
*InteractiveStatisticsApi* | [**get_score**](docs/InteractiveStatisticsApi.md#get_score) | **GET** /api/v3/public/score/{infoType}/{infoId} | Get Score for Resource
*InteractiveStatisticsApi* | [**get_statistic**](docs/InteractiveStatisticsApi.md#get_statistic) | **GET** /api/v3/public/stats/{infoType}/{infoId}/{statsType} | Get Statistics
*InteractiveStatisticsApi* | [**get_statistics**](docs/InteractiveStatisticsApi.md#get_statistics) | **GET** /api/v3/public/stats/{infoType}/{infoId} | Get All Statistics
*InteractiveStatisticsApi* | [**increase_statistic**](docs/InteractiveStatisticsApi.md#increase_statistic) | **POST** /api/v3/stats/{infoType}/{infoId}/{statsType} | Increase Statistics
*InteractiveStatisticsApi* | [**list_agents_by_statistic**](docs/InteractiveStatisticsApi.md#list_agents_by_statistic) | **GET** /api/v3/public/stats/agents/by/{statsType}/{pageSize}/{pageNum} | List Agents by Statistics
*InteractiveStatisticsApi* | [**list_agents_by_statistic1**](docs/InteractiveStatisticsApi.md#list_agents_by_statistic1) | **GET** /api/v3/public/stats/agents/by/{statsType}/{pageSize} | List Agents by Statistics
*InteractiveStatisticsApi* | [**list_agents_by_statistic2**](docs/InteractiveStatisticsApi.md#list_agents_by_statistic2) | **GET** /api/v3/public/stats/agents/by/{statsType} | List Agents by Statistics
*InteractiveStatisticsApi* | [**list_characters_by_statistic**](docs/InteractiveStatisticsApi.md#list_characters_by_statistic) | **GET** /api/v3/public/stats/characters/by/{statsType}/{pageSize}/{pageNum} | List Characters by Statistics
*InteractiveStatisticsApi* | [**list_characters_by_statistic1**](docs/InteractiveStatisticsApi.md#list_characters_by_statistic1) | **GET** /api/v3/public/stats/characters/by/{statsType}/{pageSize} | List Characters by Statistics
*InteractiveStatisticsApi* | [**list_characters_by_statistic2**](docs/InteractiveStatisticsApi.md#list_characters_by_statistic2) | **GET** /api/v3/public/stats/characters/by/{statsType} | List Characters by Statistics
*InteractiveStatisticsApi* | [**list_hot_tags**](docs/InteractiveStatisticsApi.md#list_hot_tags) | **GET** /api/v3/public/tags/hot/{infoType}/{pageSize} | Hot Tags
*InteractiveStatisticsApi* | [**list_plugins_by_statistic**](docs/InteractiveStatisticsApi.md#list_plugins_by_statistic) | **GET** /api/v3/public/stats/plugins/by/{statsType}/{pageSize}/{pageNum} | List Plugins by Statistics
*InteractiveStatisticsApi* | [**list_plugins_by_statistic1**](docs/InteractiveStatisticsApi.md#list_plugins_by_statistic1) | **GET** /api/v3/public/stats/plugins/by/{statsType}/{pageSize} | List Plugins by Statistics
*InteractiveStatisticsApi* | [**list_plugins_by_statistic2**](docs/InteractiveStatisticsApi.md#list_plugins_by_statistic2) | **GET** /api/v3/public/stats/plugins/by/{statsType} | List Plugins by Statistics
*InteractiveStatisticsApi* | [**list_prompts_by_statistic**](docs/InteractiveStatisticsApi.md#list_prompts_by_statistic) | **GET** /api/v3/public/stats/prompts/by/{statsType}/{pageSize}/{pageNum} | List Prompts by Statistics
*InteractiveStatisticsApi* | [**list_prompts_by_statistic1**](docs/InteractiveStatisticsApi.md#list_prompts_by_statistic1) | **GET** /api/v3/public/stats/prompts/by/{statsType}/{pageSize} | List Prompts by Statistics
*InteractiveStatisticsApi* | [**list_prompts_by_statistic2**](docs/InteractiveStatisticsApi.md#list_prompts_by_statistic2) | **GET** /api/v3/public/stats/prompts/by/{statsType} | List Prompts by Statistics
*LiveChatApi* | [**admit_live_session**](docs/LiveChatApi.md#admit_live_session) | **POST** /api/v3/chat/live/{chatId} | Admit realtime Live voice/video session
*LiveChatApi* | [**control_live_session**](docs/LiveChatApi.md#control_live_session) | **POST** /api/v3/chat/live/{chatId}/{liveId}/control | Control realtime Live session
*LiveChatApi* | [**stream_live_events**](docs/LiveChatApi.md#stream_live_events) | **GET** /api/v3/chat/live/{chatId}/{liveId}/events | Subscribe to Live metadata events
*OrganizationApi* | [**get_owners**](docs/OrganizationApi.md#get_owners) | **GET** /api/v3/org/owners | Get My Superior Relationship
*OrganizationApi* | [**get_owners_dot**](docs/OrganizationApi.md#get_owners_dot) | **GET** /api/v3/org/owners/dot | Get DOT of Superior Relationship
*OrganizationApi* | [**get_subordinate_owners**](docs/OrganizationApi.md#get_subordinate_owners) | **GET** /api/v3/org/manage/{username}/owners | Get Superior Relationship
*OrganizationApi* | [**get_subordinate_subordinates**](docs/OrganizationApi.md#get_subordinate_subordinates) | **GET** /api/v3/org/manage/{username}/subordinates | Get Subordinate Relationship
*OrganizationApi* | [**get_subordinates**](docs/OrganizationApi.md#get_subordinates) | **GET** /api/v3/org/subordinates | Get My Subordinate Relationship
*OrganizationApi* | [**get_subordinates_dot**](docs/OrganizationApi.md#get_subordinates_dot) | **GET** /api/v3/org/subordinates/dot | Get DOT of Subordinate Relationship
*OrganizationApi* | [**list_subordinate_authorities**](docs/OrganizationApi.md#list_subordinate_authorities) | **GET** /api/v3/org/authority/{username} | List Subordinate Permissions
*OrganizationApi* | [**remove_subordinate_subordinates_tree**](docs/OrganizationApi.md#remove_subordinate_subordinates_tree) | **DELETE** /api/v3/org/manage/{username}/subordinates | Clear Subordinate Relationship
*OrganizationApi* | [**update_subordinate_authorities**](docs/OrganizationApi.md#update_subordinate_authorities) | **PUT** /api/v3/org/authority/{username} | Update Subordinate Permissions
*OrganizationApi* | [**update_subordinate_owners**](docs/OrganizationApi.md#update_subordinate_owners) | **PUT** /api/v3/org/manage/{username}/owners | Update Superior Relationship
*OrganizationApi* | [**update_subordinate_subordinates**](docs/OrganizationApi.md#update_subordinate_subordinates) | **PUT** /api/v3/org/manage/{username}/subordinates | Update Subordinate Relationship
*PluginApi* | [**batch_search_plugin_details**](docs/PluginApi.md#batch_search_plugin_details) | **POST** /api/v3/plugin/batch/details/search | Batch Search Plugin Details
*PluginApi* | [**batch_search_plugin_summary**](docs/PluginApi.md#batch_search_plugin_summary) | **POST** /api/v3/plugin/batch/search | Batch Search Plugin Summaries
*PluginApi* | [**count_plugins**](docs/PluginApi.md#count_plugins) | **POST** /api/v3/plugin/count | Calculate Number of Plugins
*PluginApi* | [**create_plugin**](docs/PluginApi.md#create_plugin) | **POST** /api/v3/plugin | Create Plugin
*PluginApi* | [**create_plugins**](docs/PluginApi.md#create_plugins) | **POST** /api/v3/plugin/batch | Batch Create Plugins
*PluginApi* | [**delete_plugin**](docs/PluginApi.md#delete_plugin) | **DELETE** /api/v3/plugin/{pluginId} | Delete Plugin
*PluginApi* | [**delete_plugins**](docs/PluginApi.md#delete_plugins) | **DELETE** /api/v3/plugin/batch | Batch Delete Plugins
*PluginApi* | [**get_plugin_details**](docs/PluginApi.md#get_plugin_details) | **GET** /api/v3/plugin/details/{pluginId} | Get Plugin Details
*PluginApi* | [**get_plugin_summary**](docs/PluginApi.md#get_plugin_summary) | **GET** /api/v3/plugin/summary/{pluginId} | Get Plugin Summary
*PluginApi* | [**refresh_plugin_info**](docs/PluginApi.md#refresh_plugin_info) | **PUT** /api/v3/plugin/refresh/{pluginId} | Refresh Plugin Information
*PluginApi* | [**search_plugin_details**](docs/PluginApi.md#search_plugin_details) | **POST** /api/v3/plugin/details/search | Search Plugin Details
*PluginApi* | [**search_plugin_summary**](docs/PluginApi.md#search_plugin_summary) | **POST** /api/v3/plugin/search | Search Plugin Summary
*PluginApi* | [**update_plugin**](docs/PluginApi.md#update_plugin) | **PUT** /api/v3/plugin/{pluginId} | Update Plugin
*PromptApi* | [**apply_prompt_ref**](docs/PromptApi.md#apply_prompt_ref) | **POST** /api/v3/prompt/apply/ref | Apply Parameters to Prompt Record
*PromptApi* | [**apply_prompt_template**](docs/PromptApi.md#apply_prompt_template) | **POST** /api/v3/prompt/apply/template | Apply Parameters to Prompt Template
*PromptApi* | [**batch_search_prompt_details**](docs/PromptApi.md#batch_search_prompt_details) | **POST** /api/v3/prompt/batch/details/search | Batch Search Prompt Details
*PromptApi* | [**batch_search_prompt_summary**](docs/PromptApi.md#batch_search_prompt_summary) | **POST** /api/v3/prompt/batch/search | Batch Search Prompt Summaries
*PromptApi* | [**clone_prompt**](docs/PromptApi.md#clone_prompt) | **POST** /api/v3/prompt/clone/{promptId} | Clone Prompt
*PromptApi* | [**clone_prompts**](docs/PromptApi.md#clone_prompts) | **POST** /api/v3/prompt/batch/clone | Batch Clone Prompts
*PromptApi* | [**count_prompts**](docs/PromptApi.md#count_prompts) | **POST** /api/v3/prompt/count | Calculate Number of Prompts
*PromptApi* | [**count_public_prompts**](docs/PromptApi.md#count_public_prompts) | **POST** /api/v3/public/prompt/count | Calculate Number of Public Prompts
*PromptApi* | [**create_prompt**](docs/PromptApi.md#create_prompt) | **POST** /api/v3/prompt | Create Prompt
*PromptApi* | [**create_prompts**](docs/PromptApi.md#create_prompts) | **POST** /api/v3/prompt/batch | Batch Create Prompts
*PromptApi* | [**delete_prompt**](docs/PromptApi.md#delete_prompt) | **DELETE** /api/v3/prompt/{promptId} | Delete Prompt
*PromptApi* | [**delete_prompt_by_name**](docs/PromptApi.md#delete_prompt_by_name) | **DELETE** /api/v3/prompt/name/{name} | Delete Prompt by Name
*PromptApi* | [**delete_prompts**](docs/PromptApi.md#delete_prompts) | **DELETE** /api/v3/prompt/batch | Batch Delete Prompts
*PromptApi* | [**exists_prompt_name**](docs/PromptApi.md#exists_prompt_name) | **GET** /api/v3/prompt/exists/name/{name} | Check If Prompt Name Exists
*PromptApi* | [**get_prompt_details**](docs/PromptApi.md#get_prompt_details) | **GET** /api/v3/prompt/details/{promptId} | Get Prompt Details
*PromptApi* | [**get_prompt_summary**](docs/PromptApi.md#get_prompt_summary) | **GET** /api/v3/prompt/summary/{promptId} | Get Prompt Summary
*PromptApi* | [**list_prompt_versions_by_name**](docs/PromptApi.md#list_prompt_versions_by_name) | **POST** /api/v3/prompt/versions/{name} | List Versions by Prompt Name
*PromptApi* | [**new_prompt_name**](docs/PromptApi.md#new_prompt_name) | **GET** /api/v3/prompt/create/name/{desired} | Create New Prompt Name
*PromptApi* | [**publish_prompt**](docs/PromptApi.md#publish_prompt) | **POST** /api/v3/prompt/publish/{promptId}/{visibility} | Publish Prompt
*PromptApi* | [**search_prompt_details**](docs/PromptApi.md#search_prompt_details) | **POST** /api/v3/prompt/details/search | Search Prompt Details
*PromptApi* | [**search_prompt_summary**](docs/PromptApi.md#search_prompt_summary) | **POST** /api/v3/prompt/search | Search Prompt Summary
*PromptApi* | [**search_public_prompt_summary**](docs/PromptApi.md#search_public_prompt_summary) | **POST** /api/v3/public/prompt/search | Search Public Prompt Summary
*PromptApi* | [**send_prompt**](docs/PromptApi.md#send_prompt) | **POST** /api/v3/prompt/send | Send Prompt
*PromptApi* | [**stream_send_prompt**](docs/PromptApi.md#stream_send_prompt) | **POST** /api/v3/prompt/send/stream | Send Prompt by Streaming Back
*PromptApi* | [**update_prompt**](docs/PromptApi.md#update_prompt) | **PUT** /api/v3/prompt/{promptId} | Update Prompt
*PromptTaskApi* | [**create_prompt_task**](docs/PromptTaskApi.md#create_prompt_task) | **POST** /api/v3/prompt/task | Create Prompt Task
*PromptTaskApi* | [**delete_prompt_task**](docs/PromptTaskApi.md#delete_prompt_task) | **DELETE** /api/v3/prompt/task/{promptTaskId} | Delete Prompt Task
*PromptTaskApi* | [**get_prompt_task**](docs/PromptTaskApi.md#get_prompt_task) | **GET** /api/v3/prompt/task/{promptTaskId} | Get Prompt Task
*PromptTaskApi* | [**update_prompt_task**](docs/PromptTaskApi.md#update_prompt_task) | **PUT** /api/v3/prompt/task/{promptTaskId} | Update Prompt Task
*RagApi* | [**cancel_rag_task**](docs/RagApi.md#cancel_rag_task) | **POST** /api/v3/rag/task/cancel/{taskId} | Cancel RAG Task
*RagApi* | [**create_rag_task**](docs/RagApi.md#create_rag_task) | **POST** /api/v3/rag/task/{characterUid} | Create RAG Task
*RagApi* | [**delete_rag_task**](docs/RagApi.md#delete_rag_task) | **DELETE** /api/v3/rag/task/{taskId} | Delete RAG Task
*RagApi* | [**get_rag_task**](docs/RagApi.md#get_rag_task) | **GET** /api/v3/rag/task/{taskId} | Get RAG Task
*RagApi* | [**get_rag_task_status**](docs/RagApi.md#get_rag_task_status) | **GET** /api/v3/rag/task/status/{taskId} | Get RAG Task Status
*RagApi* | [**list_rag_tasks**](docs/RagApi.md#list_rag_tasks) | **GET** /api/v3/rag/tasks/{characterUid} | List RAG Tasks
*RagApi* | [**start_rag_task**](docs/RagApi.md#start_rag_task) | **POST** /api/v3/rag/task/start/{taskId} | Start RAG Task
*RagApi* | [**update_rag_task**](docs/RagApi.md#update_rag_task) | **PUT** /api/v3/rag/task/{taskId} | Update RAG Task
*SkillApi* | [**confirm_skill**](docs/SkillApi.md#confirm_skill) | **POST** /api/v3/skill/install/{draftId} | Confirm Skill Installation
*SkillApi* | [**delete_skill**](docs/SkillApi.md#delete_skill) | **DELETE** /api/v3/skill/{skillId} | Delete My Skill
*SkillApi* | [**get_skill**](docs/SkillApi.md#get_skill) | **GET** /api/v3/skill/{skillId} | Get My Skill
*SkillApi* | [**get_skill_allowed_hosts**](docs/SkillApi.md#get_skill_allowed_hosts) | **GET** /api/v3/skill/sources/allowed-hosts | Get Allowed Skill Source Hosts
*SkillApi* | [**list_skills**](docs/SkillApi.md#list_skills) | **GET** /api/v3/skill | List My Skills
*SkillApi* | [**prepare_skill**](docs/SkillApi.md#prepare_skill) | **POST** /api/v3/skill/install | Prepare Skill Installation
*SkillApi* | [**update_skill**](docs/SkillApi.md#update_skill) | **PUT** /api/v3/skill/{skillId} | Update My Skill
*TagManagerForBizAdminApi* | [**create_tag**](docs/TagManagerForBizAdminApi.md#create_tag) | **POST** /api/v3/biz/admin/tag/{referType}/{referId}/{tag} | Create Tag
*TagManagerForBizAdminApi* | [**delete_tag**](docs/TagManagerForBizAdminApi.md#delete_tag) | **DELETE** /api/v3/biz/admin/tag/{referType}/{referId}/{tag} | Delete Tag
*TelegramManagerForAdminApi* | [**find_telegram_chat**](docs/TelegramManagerForAdminApi.md#find_telegram_chat) | **GET** /api/v3/admin/chat/tg/{backendId}/{tgChatId} | Find Telegram Chat
*TelegramManagerForAdminApi* | [**list_telegram_messages**](docs/TelegramManagerForAdminApi.md#list_telegram_messages) | **GET** /api/v3/admin/chat/tg/messages/{chatId} | List Telegram Messages


## Documentation For Models

 - [AgentCreateDTO](docs/AgentCreateDTO.md)
 - [AgentDetailsDTO](docs/AgentDetailsDTO.md)
 - [AgentItemForNameDTO](docs/AgentItemForNameDTO.md)
 - [AgentQueryDTO](docs/AgentQueryDTO.md)
 - [AgentQueryWhere](docs/AgentQueryWhere.md)
 - [AgentSummaryDTO](docs/AgentSummaryDTO.md)
 - [AgentSummaryStatsDTO](docs/AgentSummaryStatsDTO.md)
 - [AgentUpdateDTO](docs/AgentUpdateDTO.md)
 - [AiApiKeyCreateDTO](docs/AiApiKeyCreateDTO.md)
 - [AiApiKeyInfoDTO](docs/AiApiKeyInfoDTO.md)
 - [AiModelInfoDTO](docs/AiModelInfoDTO.md)
 - [ApiTokenInfoDTO](docs/ApiTokenInfoDTO.md)
 - [AppMetaDTO](docs/AppMetaDTO.md)
 - [CharacterBackendDTO](docs/CharacterBackendDTO.md)
 - [CharacterBackendDetailsDTO](docs/CharacterBackendDetailsDTO.md)
 - [CharacterCreateDTO](docs/CharacterCreateDTO.md)
 - [CharacterDetailsDTO](docs/CharacterDetailsDTO.md)
 - [CharacterItemForNameDTO](docs/CharacterItemForNameDTO.md)
 - [CharacterQueryDTO](docs/CharacterQueryDTO.md)
 - [CharacterQueryWhere](docs/CharacterQueryWhere.md)
 - [CharacterSummaryDTO](docs/CharacterSummaryDTO.md)
 - [CharacterSummaryStatsDTO](docs/CharacterSummaryStatsDTO.md)
 - [CharacterUpdateDTO](docs/CharacterUpdateDTO.md)
 - [ChatContentDTO](docs/ChatContentDTO.md)
 - [ChatContextDTO](docs/ChatContextDTO.md)
 - [ChatCreateDTO](docs/ChatCreateDTO.md)
 - [ChatMessageDTO](docs/ChatMessageDTO.md)
 - [ChatMessageRecordDTO](docs/ChatMessageRecordDTO.md)
 - [ChatPromptContentDTO](docs/ChatPromptContentDTO.md)
 - [ChatSessionDTO](docs/ChatSessionDTO.md)
 - [ChatToolCallDTO](docs/ChatToolCallDTO.md)
 - [ChatUpdateDTO](docs/ChatUpdateDTO.md)
 - [ConnectorDetailsDTO](docs/ConnectorDetailsDTO.md)
 - [ConnectorTestDTO](docs/ConnectorTestDTO.md)
 - [ConnectorToolDTO](docs/ConnectorToolDTO.md)
 - [ConnectorWriteDTO](docs/ConnectorWriteDTO.md)
 - [HotTagDTO](docs/HotTagDTO.md)
 - [InteractiveStatsDTO](docs/InteractiveStatsDTO.md)
 - [LiveAdmissionDTO](docs/LiveAdmissionDTO.md)
 - [LiveAdmissionRequestDTO](docs/LiveAdmissionRequestDTO.md)
 - [LiveControlAckDTO](docs/LiveControlAckDTO.md)
 - [LiveControlRequestDTO](docs/LiveControlRequestDTO.md)
 - [LiveModelCapabilityDTO](docs/LiveModelCapabilityDTO.md)
 - [LlmResultDTO](docs/LlmResultDTO.md)
 - [MemoryUsageDTO](docs/MemoryUsageDTO.md)
 - [PluginCreateDTO](docs/PluginCreateDTO.md)
 - [PluginDetailsDTO](docs/PluginDetailsDTO.md)
 - [PluginQueryDTO](docs/PluginQueryDTO.md)
 - [PluginQueryWhere](docs/PluginQueryWhere.md)
 - [PluginSummaryDTO](docs/PluginSummaryDTO.md)
 - [PluginSummaryStatsDTO](docs/PluginSummaryStatsDTO.md)
 - [PluginUpdateDTO](docs/PluginUpdateDTO.md)
 - [PromptAiParamDTO](docs/PromptAiParamDTO.md)
 - [PromptCreateDTO](docs/PromptCreateDTO.md)
 - [PromptDetailsDTO](docs/PromptDetailsDTO.md)
 - [PromptItemForNameDTO](docs/PromptItemForNameDTO.md)
 - [PromptQueryDTO](docs/PromptQueryDTO.md)
 - [PromptQueryWhere](docs/PromptQueryWhere.md)
 - [PromptRefDTO](docs/PromptRefDTO.md)
 - [PromptSummaryDTO](docs/PromptSummaryDTO.md)
 - [PromptSummaryStatsDTO](docs/PromptSummaryStatsDTO.md)
 - [PromptTaskDTO](docs/PromptTaskDTO.md)
 - [PromptTaskDetailsDTO](docs/PromptTaskDetailsDTO.md)
 - [PromptTemplateDTO](docs/PromptTemplateDTO.md)
 - [PromptUpdateDTO](docs/PromptUpdateDTO.md)
 - [RagTaskDTO](docs/RagTaskDTO.md)
 - [RagTaskDetailsDTO](docs/RagTaskDetailsDTO.md)
 - [RunAdmissionDTO](docs/RunAdmissionDTO.md)
 - [RunCancelDTO](docs/RunCancelDTO.md)
 - [RunCreateDTO](docs/RunCreateDTO.md)
 - [RunSnapshotDTO](docs/RunSnapshotDTO.md)
 - [SkillConfirmDTO](docs/SkillConfirmDTO.md)
 - [SkillDetailsDTO](docs/SkillDetailsDTO.md)
 - [SkillDraftDTO](docs/SkillDraftDTO.md)
 - [SkillInstallDTO](docs/SkillInstallDTO.md)
 - [SkillSummaryDTO](docs/SkillSummaryDTO.md)
 - [SkillUpdateDTO](docs/SkillUpdateDTO.md)
 - [SseEmitter](docs/SseEmitter.md)
 - [TaskCreateDTO](docs/TaskCreateDTO.md)
 - [TaskDTO](docs/TaskDTO.md)
 - [TaskRetargetDTO](docs/TaskRetargetDTO.md)
 - [TgMessageDTO](docs/TgMessageDTO.md)
 - [TokenUsageDTO](docs/TokenUsageDTO.md)
 - [ToolApprovalDTO](docs/ToolApprovalDTO.md)
 - [ToolApprovalDecisionDTO](docs/ToolApprovalDecisionDTO.md)
 - [UserBasicInfoDTO](docs/UserBasicInfoDTO.md)
 - [UserDetailsDTO](docs/UserDetailsDTO.md)
 - [UserFullDetailsDTO](docs/UserFullDetailsDTO.md)
 - [VoiceOptionDTO](docs/VoiceOptionDTO.md)


<a id="documentation-for-authorization"></a>
## Documentation For Authorization


Authentication schemes defined for the API:
<a id="bearerAuth"></a>
### bearerAuth

- **Type**: Bearer authentication


## Author



