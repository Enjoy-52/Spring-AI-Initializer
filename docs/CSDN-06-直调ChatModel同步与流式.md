# 【六】Spring AI 直调 ChatModel：同步与流式

## 背景

`ChatClient` 适合快速写业务接口。如果要自己组装 `Prompt`、指定 temperature，或者直接看 `ChatResponse`，就需要注入 `ChatModel`。

对应接口：

- `/ai/chat/model`
- `/ai/chat/model/stream`

当时先出现 `/ai/chat/model` 404，随后启动失败，日志分别是 `AIController` 和 `MultiModelAIController` 找不到 `ChatModel` Bean。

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

## 效果截图

同步调用 `ChatModel`：

![ChatModel 同步调用效果](images/06-chat-model.png)

流式调用 `ChatModel`：

![ChatModel 流式调用效果](images/06-chat-model-stream.png)

## 排错说明

| 现象 | 原因 | 处理 |
| --- | --- | --- |
| 404 `/ai/chat/model` | 接口未生效或旧进程 | 核对 mapping 后重启 |
| ChatModel Bean 找不到 | 关闭了自动配置，又没有手动注册 | 增加 `qwenChatModel` |
| 启动失败且指向 AIController | profile 与注入条件不一致 | multi 和 chatgpt 分开启动 |
| 流式无输出 | 取错了返回类型 | `stream(Prompt)` 先取 `ChatResponse` |

综上，ChatClient 和 ChatModel 两套调用样例都齐了。下一篇开始接百炼文生图。

有问题可以联系我：code_captain@163.com
