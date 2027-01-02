# FreeChat：用 AI 为自己创造一些朋友

[English](https://github.com/freechat-fun/freechat/blob/main/README.md) | 中文版

## 介绍
欢迎！FreeChat 的宗旨是构建一个云原生、健壮并且可快速商用化的企业级 AI 虚拟角色平台。

它也能作为一个 prompt engineering 平台。

建议在本地运行 [Ollama](https://ollama.com/) + FreeChat 来测试你的模型。请参阅以下有关[本地运行](#%E8%BF%90%E8%A1%8C%E5%9C%A8%E6%9C%AC%E5%9C%B0)的说明

## 特性
- 主要使用 Java 并强调**安全性、健壮性、扩展性、可追踪、可维护**。
- 拥有**账号体系与权限管理**，支持 OAuth2 认证方式，引入了“组织”概念以及细粒度权限约束功能。
- 广泛采用分布式技术、缓存与**持久化 Chat Harness 引擎**，以支持**高并发**访问。
- 支持多模型服务商生态，涵盖 **OpenAI**、**Google AI（Gemini）**、**阿里云百炼 DashScope（通义千问）** 以及本地 **Ollama** 模型。
- 提供灵活的角色定制选项，支持直接干预 prompt，支持**为每个角色配置多个后端**。
- **提供全方位的 Open APIs（v3）**，拥有[超过 180 个接口](https://freechat.fun/w/docs)并提供 Java/Python/TypeScript SDK。借助这些接口，可轻松构建面向终端用户的系统。
- 支持**全双工实时语音与视频通话（Live）**，提供实时字幕、摄像头/屏幕共享与随时打断能力，原生接入 **OpenAI Realtime**、**Google Gemini Live** 与 **百炼 DashScope Realtime**。
- 支持**独立配置的生图模型**（百炼 Qwen-Image、OpenAI GPT-Image、Google Gemini Image），支持角色动态生成图片并回复图文混合消息。
- 支持**免训练的角色情绪系统**（基于 [FreeChat Homeostatic Emotion](https://github.com/freechat-fun/freechat-homeostatic-emotion) 设计），让角色兼具当下心情起伏、长期“情感底蕴”沉淀与鲜明“个性”节奏，兼顾模型缓存成本与健康边界，并支持在网页端和 Telegram 可选公开展示情绪面板。
- 支持**工具、技能（Skills）**和**连接器（MCP）**。
- 支持为角色设置 **RAG**（Retrieval Augmented Generation）。
- 支持角色的**长期记忆、预设记忆**。
- 支持角色唤起**主动聊天**。
- 支持**多租户配额限制**（文字聊天消息/Token 配额与实时通话试用时长）。
- 支持角色的**导入和导出**。
- 支持**角色与角色聊天**。
- 支持通过 **Telegram**（及自定义消息渠道）与角色聊天。
- 支持单独**调试与分享 prompt**。

如需接入其他消息服务，请阅读[渠道插件开发指南](docs/channel-plugins.zh-CN.md)。

## 快照
### PC 端页面
#### 主页
![Home Page Snapshot](https://freechat.fun/img/snapshot_w1.jpg)
#### 普通聊天视图
![Chat View Snapshot](https://freechat.fun/img/snapshot_w2.jpg)
#### 视频聊天视图
![Live View Snapshot](https://freechat.fun/img/snapshot_w3.jpg)

### 移动端页面
![Chat Snapshot 1](https://freechat.fun/img/snapshot_m1.jpg) ![Chat Snapshot 2](https://freechat.fun/img/snapshot_m2.jpg)<br />
![Chat Snapshot 3](https://freechat.fun/img/snapshot_m3.jpg) ![Chat Snapshot 4](https://freechat.fun/img/snapshot_m4.jpg)

## 角色设计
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

为一个角色设置了统一的人设和知识后，可以配置不同的后端。例如基于成本考虑为不同用户采用不同模型。

## 情感设计
```mermaid
flowchart LR
    U(用户发来消息) --> D(独立轻量决策模型<br/>感知温暖、摩擦或敷衍)
    D --> H(稳态情绪引擎<br/>当下心情 + 长期情感底蕴<br/>按角色个性策略演化)
    H --> I(口语化语气参考<br/>临时附在本轮消息末尾)
    I --> M(主对话模型)
    M --> G(健康边界检查与<br/>回复后自然平复)
    G -.->|创作者开启公开时| V(网页情绪面板 &<br/>Telegram /emotion)
```

FreeChat 的情绪系统基于 [FreeChat Homeostatic Emotion](https://github.com/freechat-fun/freechat-homeostatic-emotion) 的稳态情绪设计落地，无需重新训练或微调大模型，即可让虚拟角色拥有持续起伏的当下心情、日积月累的“情感底蕴”与千人千面的“个性”：

- **当下心情与长期“情感底蕴”双节奏**：真实相处不只看一时的喜怒。系统一边追踪 6 项会随对话起落、随时间自然平复的当下心情（愉悦、压力、亲密、活跃度、失联空窗感、自我价值感），一边沉淀 3 项不会随时间清零的长期**情感底蕴**——**亲密沉淀、防备与心结、心动引力**。同样失联两天，新认识的人觉得稀松平常，相识已久的老朋友却会真切感到失落；熟人吵架后，高亲密与高防备会同时存在，随便寒暄几句抹不平心结，需要真诚安抚才能一点点化开。
- **长在变化策略里的“个性”**：个性不只写在人设台词里，更体现在面对同一句话时情绪起伏的幅度、升温速度与释怀节奏。系统内置 **易怒易喜 / 外放型、慢热深情型、冷静克制型、敏感记仇型** 4 种鲜明性格基线：外放型熟得快、情绪来去也快；慢热型前期很难捂热，一旦交心却格外长情稳固；冷静型情绪平稳、进退有度；敏感型一句敷衍就容易留下心结，需要反复真诚修复才能真正放下。
- **轻量决策解耦与缓存友好**：把“读懂情绪”与“组织回复”拆开处理，由独立配置的轻量决策模型在可控超时内感知对话氛围（支持独立配置服务商、API Key 与端点，偶发超时或波动会平滑退回平稳状态，不阻塞正常聊天）。系统再把当前心境翻译成简短、口语化的语气参考（自动匹配角色语言，支持**中、英、日、泰米尔语**），临时附在本轮用户消息末尾而不改写前面固定的人设提示词，既能继续命中大模型上下文缓存以节省费用与耗时，也不会把内部提示写进聊天记录。
- **守住健康边界，情绪面板按需公开**：内置安全检查会自动拦截内部情绪提示泄露，同时避免情绪勒索或盲目讨好（Telegram 开启情绪时默认先审后发，网页端支持流式纠偏与按需强缓冲审核），让角色既温暖又有分寸。创作者可按角色决定是否对外开放情绪面板，开放后用户在网页端（含移动端抽屉）和 Telegram（`/emotion`）都能直观查看性格基线、实时情绪条与心情解读。

## 如何运行
### 在线网站
您可以访问 [freechat.fun](https://freechat.fun) 来体验 FreeChat，请分享您设计的 AI 角色！

### 运行在 Kubernetes 集群中
FreeChat 致力于云原生的设计理念。若您有 Kubernetes 集群，可按以下步骤将 FreeChat 部署至您的环境中：

1. 将 Kubernetes 配置文件放在 `configs/helm/` 目录下，命名为 `kube-private.conf`。
2. 将 Helm 配置文件放置在同目录下，命名为 `values-private.yaml`。确保参考默认的 `values.yaml` 并根据需求自定义变量。
3. 切换到 `scripts/` 目录。
4. 如有需要，执行 `install-in.sh` 在 Kubernetes 集群上部署 `ingress-nginx`。
5. 如有需要，运行 `install-cm.sh` 在 Kubernetes 集群上部署 `cert-manager`，它能自动为 `ingress.hosts` 中指定的域名颁发证书。
6. 执行 `install.sh` 脚本来安装 FreeChat 及其依赖项。
7. FreeChat 的目标是提供 Open API 服务。如果您喜欢 [freechat.fun](https://freechat.fun) 的交互体验，请运行 `install-web.sh` 来部署前端应用。
8. 执行 `restart.sh` 以重启服务。
9. 若您修改了任何 Helm 配置文件，请使用 `upgrade.sh` 进行相应的 Kubernetes 资源更新。
10. 要移除特定资源，请运行与您想要卸载的资源对应的 `uninstall*.sh` 脚本。

作为云原生应用，FreeChat 所依赖的服务均通过 helm repository 获取并部署到您的集群中。

如果您更倾向于使用具备 SLA(Service Level Agreement) 保障的云服务，只需在 `configs/helm/values-private.yaml` 中做相应设定：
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

这样一来，FreeChat 将不自动安装这些服务，而是直接利用配置信息进行连接。

如果您的 Kubernetes 集群没有独立的监控系统，您可以启用以下开关。 这会将 Prometheus 和 Grafana 服务安装在同一命名空间中，专门用于监控 FreeChat 应用程序下的服务状态：
```yaml
prometheus:
  enabled: true
grafana:
  enabled: true
```

### 运行在本地
您同样可以在本地运行 FreeChat。目前支持 MacOS 和 Linux（实际上，仅在 MacOS 上进行了测试）。您需要安装 Docker 工具集，并拥有能访问到 [Docker Hub](https://hub.docker.com/) 的网络。

准备就绪后，进入 `scripts/` 目录，运行 `local-run.sh`，该脚本将下载并运行所需的 docker 容器。启动成功后，即可通过浏览器访问 `http://localhost` 查看本地运行的 freechat.fun。内置的管理员账号与密码是“admin:freechat”。可以通过 `local-run.sh --help` 查看脚本所支持的选项。祝您顺利！

### 运行在 IDE
要在 IDE 中运行 FreeChat，你需要先启动所有依赖服务，但不必运行 FreeChat 应用本身的容器。你可以执行 `scripts/local-deps.sh` 脚本来本地启动 `MySQL`、`Redis`、`Milvus` 等服务。完成后，在你的 IDE 中打开并调试 `freechat-start/src/main/java/fun/freechat/Application.java`。请确保你设置了以下的 VM 启动参数：
```shell
-Dspring.config.location=classpath:/application.yml \
-DAPP_HOME=local-data/freechat \
-Dspring.profiles.active=local
```

### 使用 SDK
#### Java
- **依赖**
```xml
<dependency>
  <groupId>fun.freechat</groupId>
  <artifactId>freechat-sdk</artifactId>
  <version>${freechat-sdk.version}</version>
</dependency>
```

- **示例**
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
        defaultClient.setBasePath("https://freechat.fun");

        // Configure HTTP bearer authorization: bearerAuth
        HttpBearerAuth bearerAuth = (HttpBearerAuth) defaultClient.getAuthentication("bearerAuth");
        bearerAuth.setBearerToken("FREECHAT_TOKEN");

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
- **安装**
```shell
pip install freechat-sdk
```

- **示例**
```python
import freechat_sdk
from freechat_sdk.rest import ApiException
from pprint import pprint

# Defining the host is optional and defaults to https://freechat.fun
# See configuration.py for a list of all supported configuration parameters.
configuration = freechat_sdk.Configuration(
    host = "https://freechat.fun"
)

# Configure Bearer authorization: bearerAuth
configuration = freechat_sdk.Configuration(
    access_token = os.environ["FREECHAT_TOKEN"]
)

# Enter a context with an instance of the API client
with freechat_sdk.ApiClient(configuration) as api_client:
    # Create an instance of the API class
    api_instance = freechat_sdk.AccountApi(api_client)

    try:
        details = api_instance.get_user_details()
        pprint(details)
    except ApiException as e:
        print("Exception when calling AccountClient->get_user_details: %s\n" % e)
```

#### TypeScript
- **安装**
```shell
npm install freechat-sdk --save
```

- **示例**

参考 [FreeChatApiContext.tsx](https://github.com/freechat-fun/freechat/blob/main/freechat-web/src/contexts/FreeChatApiProvider.tsx)

## 系统依赖
| | Projects
| ---- | ----
| Application Framework | [Spring Boot](https://spring.io/projects/spring-boot/)
| LLM Framework | [LangChain4j](https://docs.langchain4j.dev/)
| Model Providers | [Ollama](https://ollama.com/), [OpenAI](https://platform.openai.com/), [Google AI](https://ai.google.dev/), [DashScope(Alibaba)](https://dashscope.aliyun.com/)
| Channels | [Telegram](https://github.com/rubenlagus/TelegramBots)
| Database Systems | [MySQL](https://www.mysql.com/), [Redis](https://redis.io/), [Milvus](https://milvus.io/)
| Monitoring & Alerting | [Kube State Metrics](https://kubernetes.io/docs/concepts/cluster-administration/kube-state-metrics/), [Prometheus](https://prometheus.io/), [Promtail](https://grafana.com/docs/loki/latest/send-data/promtail/), [Loki](https://grafana.com/oss/loki/), [Grafana](https://grafana.com/)
| OpenAPI Tools | [Springdoc-openapi](https://springdoc.org/), [OpenAPI Generator](https://github.com/OpenAPITools/openapi-generator), [OpenAPI Explorer](https://github.com/Authress-Engineering/openapi-explorer)

## 合作
### 应用接入
FreeChat 系统是完全 Open API 导向的。站点 [freechat.fun](https://freechat.fun) 使用其 TypeScript SDK 进行开发，几乎不依赖私有接口。你可以使用这些在线接口，开发自己的端侧应用或者站点，使其符合你喜欢的样子。目前，在线的 FreeChat 服务是完全免费的，也暂时没有收费计划。

### 模型接入
FreeChat 旨在探索具有拟人化特征的 AI 虚拟角色技术。如果你在这方面有所研究，并且希望 FreeChat 支持你的模型，请和我们取得联系。我们期待 AI 技术在未来能帮助人们塑造出自己的“灵魂伴侣”。
