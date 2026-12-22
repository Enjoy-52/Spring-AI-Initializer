---
title: "【六】Spring AI 直调 ChatModel：同步与流式"
author: CodeCaptain
tags: Spring AI,ChatModel,流式,千问
summary: 记录 2026-12-21 加入的 ChatModel 样例，说明 qwenChatModel 注册、/ai/chat/model 同步调用和 stream(Prompt) 的正确取文本方式。
series: Spring AI 实战
series_index: https://github.com/Enjoy-52/Spring-AI-Initializer/tree/main/docs
published: 2026-12-21
updated: 2026-12-22
---

# 【六】Spring AI 直调 ChatModel：同步与流式

> **作者**：CodeCaptain  
> **系列**：[Spring AI 实战](https://github.com/Enjoy-52/Spring-AI-Initializer/tree/main/docs) · 第 6 篇  
> **阅读对象**：Java / Spring Boot 开发者  
> **摘要**：记录 2026-12-21 加入的 ChatModel 样例，说明 qwenChatModel 注册、/ai/chat/model 同步调用和 stream(Prompt) 的正确取文本方式。

---

## 背景

`ChatClient` 适合快速写业务接口。如果要自己组装 `Prompt`、指定 temperature，或者直接观察 `ChatResponse`，就需要注入 `ChatModel`。这几天正好补了这组样例，现把 **2026-12-21 16:09 ~ 16:25** 的操作步骤整理出来。

对应接口：

- `/ai/chat/model`
- `/ai/chat/model/stream`

当天先出现 `/ai/chat/model` 404，随后启动失败，日志分别是 `AIController` 和 `MultiModelAIController` 找不到 `ChatModel` Bean。

## 工作流程

1. 多模型模式下关闭默认单 ChatModel 后，手动注册名为 `qwenChatModel` 的 Bean；
2. 控制器用 `@Qualifier("qwenChatModel")` 注入；
3. 同步接口调用 `chatModel.call(Prompt)`；
4. 流式接口调用 `chatModel.stream(Prompt)`，再映射出文本。

## 开发工具

| 工具 / 依赖 | 版本 | 备注 |
| --- | --- | --- |
| ChatModel | Spring AI 2.1.0 | 底层对话模型 |
| OpenAiChatOptions | 兼容协议 | 千问走兼容接口时可继续用 |
| 模型 | qwen-plus | 样例里写死，便于对照 |

## 问题

1. `/ai/chat/model` 404：接口还没加到当前生效的 Controller，或应用未重启；
2. `ChatModel` Bean 找不到：`spring.ai.model.chat=none` 之后，自动配置不再提供默认 ChatModel；
3. `chatgpt` 与 `multi` 的注入方式不同，切 profile 时要一起改；
4. 流式接口如果把 `Prompt` 直接 `String.valueOf`，或者把 `Flux` 当成一次 `ChatResponse`，代码无法按预期工作。

## 操作步骤

### 步骤 1：注册 qwenChatModel

因为默认关闭了自动 ChatModel，需要在 `MultiModelAIConfig` 中手动提供：

```java
@Bean("qwenChatModel")
ChatModel qwenChatModel(AiProviderProperties properties,
                        ToolCallingManager toolCallingManager,
                        ObservationRegistry observationRegistry) {
    Provider qwen = properties.getProviders().get("qwen");
    if (qwen == null || !qwen.isEnabled()) {
        throw new IllegalStateException("未配置 qwen provider");
    }
    return buildChatModel(qwen, toolCallingManager, observationRegistry);
}
```

### 步骤 2：在多模型控制器中注入

```java
public MultiModelAIController(...,
                              @Qualifier("qwenChatModel") ChatModel chatModel,
                              ...) {
    this.chatModel = chatModel;
}
```

`MultiModelAIController` 只在 `multi` 下生效。如果临时去掉 `@Profile("multi")`，又去启动 `chatgpt`，就会和 `AIController` 的注入条件缠在一起，启动阶段直接失败。

### 步骤 3：编写同步调用

```java
@GetMapping("/chat/model")
public String chatModel(@RequestParam("message") String message) {
    ChatResponse response = chatModel.call(
            new Prompt(
                    message,
                    OpenAiChatOptions.builder()
                            .model("qwen-plus")
                            .temperature(0.7)
                            .build()
            ));
    Generation result = response.getResult();
    if (result == null || result.getOutput() == null) {
        return "";
    }
    return result.getOutput().getText();
}
```

样例里目前用了 `assert result != null`。自己改的时候，建议换成显式判空，避免把断言当成正式的空值处理。

### 步骤 4：编写流式调用

`ChatModel.stream(String)` 返回 `Flux<String>`。`ChatModel.stream(Prompt)` 返回的是 `Flux<ChatResponse>`，需要自己取出文本：

```java
@GetMapping(path = "/chat/model/stream", produces = "text/html;charset=UTF-8")
public Flux<String> chatModelStream(@RequestParam("message") String message) {
    return chatModel.stream(
            new Prompt(message,
                    OpenAiChatOptions.builder()
                            .model("qwen-plus")
                            .temperature(0.7)
                            .build())
    ).mapNotNull(response -> {
        Generation result = response.getResult();
        if (result == null || result.getOutput() == null) {
            return null;
        }
        return result.getOutput().getText();
    }).filter(text -> !text.isEmpty());
}
```

### 步骤 5：验证

保持默认 `multi` 启动后访问：

```text
http://localhost:9090/ai/chat/model?message=你知道复旦MBA吗？
http://localhost:9090/ai/chat/model/stream?message=你知道复旦MBA吗？
```

## 排错说明

| 现象 | 原因 | 处理 |
| --- | --- | --- |
| 404 `/ai/chat/model` | 接口未生效或旧进程 | 核对 mapping 后重启 |
| ChatModel Bean 找不到 | 关闭了自动配置，又没有手动注册 | 增加 `qwenChatModel` |
| 启动失败且指向 AIController | profile 与注入条件不一致 | multi 和 chatgpt 分开启动 |
| 流式无输出 | 取错了返回类型 | `stream(Prompt)` 先取 `ChatResponse` |

至此，ChatClient 和 ChatModel 两套调用样例都齐了。下一篇开始接百炼文生图。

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
- 首次发布：2026-12-21
- 最后修改：2026-12-22
