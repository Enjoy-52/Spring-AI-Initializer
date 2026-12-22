---
title: "【四】Spring AI 多模型接入：ChatGPT 与千问共用"
author: CodeCaptain
tags: Spring AI,多模型,ChatGPT,通义千问
summary: 按 2026-12-18 加入的多模型样例，说明 provider 注册表、profile 隔离、按提供方代理，以及默认配置应写在 application.yaml。
series: Spring AI 实战
series_index: https://github.com/Enjoy-52/Spring-AI-Initializer/tree/main/docs
published: 2026-12-18
updated: 2026-12-22
---

# 【四】Spring AI 多模型接入：ChatGPT 与千问共用

> **作者**：CodeCaptain  
> **系列**：[Spring AI 实战](https://github.com/Enjoy-52/Spring-AI-Initializer/tree/main/docs) · 第 4 篇  
> **阅读对象**：Java / Spring Boot 开发者  
> **摘要**：按 2026-12-18 加入的多模型样例，说明 provider 注册表、profile 隔离、按提供方代理，以及默认配置应写在 application.yaml。

---

## 背景

千问能跑通之后，需求变成：保留千问，同时还能切回 ChatGPT，最好再留一个 OpenAI 兼容中转。这几天正好把多模型样例补上（已实现），现把 **2026-12-18 11:43 ~ 14:42** 的接入步骤分享出来。

当天新增样例文件：

- `AiProviderProperties.java`：2026-12-18 11:43
- `ChatClientRegistry.java`：2026-12-18 11:44
- `application-multi-model.yaml`：2026-12-18 12:06
- `MultiModelAIConfig.java`：2026-12-18 12:07
- `MultiModelAIController.java`：2026-12-18 12:07
- `application-chatgpt.yaml`：2026-12-18 14:38，用于保留单模型 ChatGPT 测试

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

## 配置阅读说明

`application.yaml` 是默认启动文件。`application-chatgpt.yaml` 只在 `--spring.profiles.active=chatgpt` 时生效。`application-multi-model.yaml` 是保留配置，默认不加载。如果发现“默认配置不见了”，先看当前 active profile，再看是不是读到了另一份 yaml。

至此，ChatGPT 与千问已经可以在同一套接口里切换。下一篇补流式输出和客服样例。

有问题可以评论区留言，或邮件联系：code_captain@163.com

**关于作者**

CodeCaptain/刘晔瑛，能源物联网产品公司技术副总/自由游戏全栈开发者。

技术特点：极客+极致用户体验师，技术布道师。

邮箱：code_captain@163.com | cavan.liu@mt-soft.com

GitHub：https://github.com/Enjoy-52/Spring-AI-Initializer

**版权声明**

本文为原创内容，转载请注明出处：[文章链接]

---

## 如何联系我

- **评论区留言**（推荐，便于其他读者共同学习）；
- **CSDN 博客**：[CodeCaptain](https://blog.csdn.net/mimica247706624)；
- **系列文章导航**：[Spring AI 实战](https://github.com/Enjoy-52/Spring-AI-Initializer/tree/main/docs)

---

**更新记录**：
- 首次发布：2026-12-18
- 最后修改：2026-12-22
