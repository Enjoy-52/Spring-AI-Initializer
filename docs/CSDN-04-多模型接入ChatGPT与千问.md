# 【四】Spring AI 多模型接入：ChatGPT 与千问共用

## 背景

千问能跑通之后，需求就变成：保留千问，同时还能切回 ChatGPT，最好再留一个 OpenAI 兼容中转。下面把多模型接入时的配置和踩坑记下来。

新增样例文件：

- `AiProviderProperties.java`
- `ChatClientRegistry.java`
- `application-multi-model.yaml`
- `MultiModelAIConfig.java`
- `MultiModelAIController.java`
- `application-chatgpt.yaml`，用于保留单模型 ChatGPT 测试

## 工作流程

整体思路：每个提供方单独创建 `ChatModel` 和 `ChatClient`，再放进注册表。接口通过 `provider` 参数选择模型。

1. 用配置类读取 `test-spring-ai.providers`；
2. 按 openai / qwen / aicore 分别创建客户端；
3. ChatGPT 单独走 HTTP 代理，千问直连；
4. 用 `@Profile("multi")` 与 chatgpt 测试代码隔离；
5. 默认配置写回 `application.yaml`，避免 profile 文件把默认项冲掉。

## 开发工具

| 工具 / 依赖 | 版本 | 备注 |
| --- | --- | --- |
| Spring Boot Profile | multi / chatgpt | 默认 multi |
| OpenAI Java SDK | Spring AI 2.1.0 传递引入 | 多客户端手动创建 |
| 代理 | Clash Plus 等 | 仅 openai 启用 |
| 中转 aicore | OpenAI 兼容 | 默认关闭 |

## 问题

多模型接入时，实际遇到过：

1. profile 写成 `multi-model`，但代码注解是 `@Profile("multi")`，接口全部 404；
2. 缺少 `ObservationRegistry`，应用起不来；
3. 全局代理打开后，千问也被带去走代理；
4. `application.yaml` 里的默认配置被 profile 文件覆盖后“看不见了”。

## 操作步骤

### 步骤 1：统一 profile 名称

代码使用：

```java
@Profile("multi")
```

因此默认激活项必须是：

```yaml
spring:
  profiles:
    active: multi
```

`application-multi-model.yaml` 目前不会自动加载。只有把 `spring.profiles.active` 改成 `multi-model` 时，这份文件才会生效。日常开发以 `application.yaml` 为准。

### 步骤 2：编写提供方配置

```yaml
test-spring-ai:
  default-provider: qwen
  providers:
    openai:
      enabled: true
      api-key: ${OPENAI_KEY:}
      base-url: https://api.openai.com/v1
      model: ${OPENAI_MODEL:gpt-4o-mini}
      proxy-enabled: true
      proxy-host: ${HTTP_PROXY_HOST:127.0.0.1}
      proxy-port: ${HTTP_PROXY_PORT:7877}
    qwen:
      enabled: true
      api-key: ${DASHSCOPE_API_KEY:}
      base-url: ${DASHSCOPE_BASE_URL:https://dashscope.aliyuncs.com/compatible-mode/v1}
      model: ${QWEN_MODEL:qwen-plus}
      proxy-enabled: false
    aicore:
      enabled: false
      api-key: ${OPEN_AI_KEY:}
      base-url: ${OPEN_AI_URL:}
      model: ${AICORE_MODEL:gpt-4o-mini}
      proxy-enabled: false
```

多模型同时存在时，默认关闭 Spring AI 自动创建的单一 ChatModel：

```yaml
spring:
  ai:
    model:
      chat: none
```

### 步骤 3：为每个提供方创建 ChatClient

`MultiModelAIConfig` 会跳过未启用、或缺少 key / url / model 的提供方。openai 在 `proxy-enabled=true` 时，只给这一路客户端设置代理。

同时补一个观测注册表：

```java
@Bean
ObservationRegistry observationRegistry() {
    return ObservationRegistry.NOOP;
}
```

### 步骤 4：接口按 provider 选择模型

```java
@GetMapping("/chat")
public String chat(@RequestParam("message") String message,
                   @RequestParam(value = "provider", required = false) String provider) {
    return chatClientRegistry.getRequired(provider).prompt()
            .user(message)
            .call()
            .content();
}
```

不传 `provider` 时，走 `default-provider`，也就是千问。

### 步骤 5：验证多模型

```text
http://localhost:9090/ai/providers
http://localhost:9090/ai/chat?message=你是谁
http://localhost:9090/ai/chat?message=你是谁&provider=qwen
http://localhost:9090/ai/chat?message=你是谁&provider=openai
```

调用 `openai` 前，先确认：

1. `OPENAI_KEY` 有效且有额度；
2. 本机代理已启动；
3. `HTTP_PROXY_PORT` 与代理软件端口一致。

## 效果截图

`/ai/providers` 返回当前已启用的提供方：

![多模型 providers 列表](images/04-providers.png)

不传 `provider` 时默认走千问：

![默认 provider 走千问](images/03-qwen-chat.png)

当前本机调用 `provider=openai` 返回 500，说明 ChatGPT 这一路还要继续核对代理和额度：

![调用 openai 返回 500](images/02-openai-500.png)

## 配置阅读说明

`application.yaml` 是默认启动文件。`application-chatgpt.yaml` 只在 `--spring.profiles.active=chatgpt` 时生效。`application-multi-model.yaml` 是保留配置，默认不加载。如果发现“默认配置不见了”，先看当前 active profile，再看是不是读到了另一份 yaml。

综上，ChatGPT 与千问已经可以在同一套接口里切换。当前本机 `provider=openai` 仍返回 500，代理和额度还要继续核对。下一篇补流式输出和客服样例。

有问题可以联系我：code_captain@163.com
