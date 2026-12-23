# 【二】Spring AI 接入 ChatGPT：对话接口与代理

## 背景

工程能启动之后，下一步就是把大模型真正调起来。ChatGPT 这边我按 `ChatClient` 写了 `/ai/chat`，过程里碰到过 404、超时和代理端口问题，一并记在下面。

新增文件：

- `AIController.java`
- `AIConfig.java`

当前代码用 `@Profile("chatgpt")` 保留，测试 ChatGPT 时再切换。默认启动仍是 `multi`。

## 工作流程

整体思路：用 Spring AI 的 `ChatClient` 封装一次对话，再通过 HTTP GET 把结果返回。

1. 配置 `OPENAI_KEY` 和 OpenAI 地址；
2. 注册 `ChatClient`；
3. 编写 `/ai/chat`、`/ai/stream`、`/ai/customer-service`；
4. 本机访问 OpenAI 时按需走代理；
5. 用浏览器或 curl 验证。

## 开发工具

| 工具 / 依赖 | 版本 | 备注 |
| --- | --- | --- |
| Spring Boot | 4.2.0 | Web 接口 |
| Spring AI OpenAI Starter | 2.1.0 | ChatClient 自动配置 |
| 模型 | gpt-4o-mini | 可用 `OPENAI_MODEL` 覆盖 |
| 代理 | 本机 Clash / 同类工具 | 端口以实际监听为准，常见 `7877` 或 `7890` |

## 问题

接入 ChatGPT 时，实际碰到过这些问题：

1. `GET /ai/chat` 返回 404；
2. 调用时报 `Connection timed out`；
3. 启动时代理端口未监听，出现 Connection refused；
4. 账号没有 API 额度，返回 429。

## 前置工作

1. 准备可用的 OpenAI API Key，并确认账户有调用额度；
2. 本机网络能访问 `api.openai.com`，否则先开代理；
3. 环境变量配置完成后，重启 IDEA / 终端。

## 操作步骤

### 步骤 1：切换到 chatgpt 配置

单模型测试文件是 `application-chatgpt.yaml`。启动参数必须写成 `chatgpt`，并且不要和 `multi` 同时激活：

```powershell
.\mvnw.cmd -DskipTests spring-boot:run "-Dspring-boot.run.arguments=--spring.profiles.active=chatgpt"
```

对应配置要点：

```yaml
spring:
  ai:
    openai:
      api-key: ${OPENAI_KEY}
      base-url: https://api.openai.com/v1
      chat:
        model: ${OPENAI_MODEL:gpt-4o-mini}
```

### 步骤 2：注册 ChatClient

`AIConfig.java` 里用自动配置的 `ChatClient.Builder` 创建两个客户端：一个普通对话，一个带客服系统提示词。

```java
@Configuration
@Profile("chatgpt")
public class AIConfig {

    @Bean
    @Primary
    ChatClient chatClient(ChatClient.Builder builder) {
        return builder.build();
    }

    @Bean
    ChatClient customerServiceChatClient(ChatClient.Builder builder) {
        return builder.defaultSystem("""
                你现在不是千问，我希望你是一个电商平台客服。
                电商平台的信息是：啍购电商，该平台的创始人是刘晔瑛。
                """).build();
    }
}
```

### 步骤 3：编写对话接口

`AIController.java` 需要同时具备 `@RestController`、`@RequestMapping("/ai")` 和 `@Profile("chatgpt")`。

```java
@GetMapping("/chat")
public String chat(@RequestParam("message") String message) {
    return chatClient.prompt()
            .user(message)
            .call()
            .content();
}

@GetMapping(value = "/stream", produces = "text/html;charset=UTF-8")
public Flux<String> stream(@RequestParam("message") String message) {
    return chatClient.prompt()
            .user(message)
            .stream()
            .content();
}
```

### 步骤 4：按需打开本机代理

如果只测 ChatGPT，可以在启动类里设置 JVM 代理。`HTTP_PROXY_HOST`、`HTTP_PROXY_PORT` 请自行配置到环境变量：

```java
String proxyHost = System.getenv().getOrDefault("HTTP_PROXY_HOST", "127.0.0.1");
String proxyPort = System.getenv().getOrDefault("HTTP_PROXY_PORT", "7877");
System.setProperty("http.proxyHost", proxyHost);
System.setProperty("http.proxyPort", proxyPort);
System.setProperty("https.proxyHost", proxyHost);
System.setProperty("https.proxyPort", proxyPort);
```

注意两点：

1. 代理软件要先启动，并且端口确实在监听；
2. 多模型模式下，千问国内直连，全局 JVM 代理会影响 qwen，所以默认 multi 启动时这段代码是注释掉的。

### 步骤 5：验证

浏览器访问：

```text
http://localhost:9090/ai/chat?message=你是谁
http://localhost:9090/ai/stream?message=用一句话介绍你自己
http://localhost:9090/ai/customer-service?message=创始人是谁
```

## 效果截图

ChatGPT 单模型验证前，需要先切到 `chatgpt`，并保证代理和 API 额度可用。当前本机默认跑的是 `multi`，直接指定 `provider=openai` 时返回了 500，适合对照排错：

![当前环境调用 openai 返回 500](images/02-openai-500.png)

同一套路径在默认千问下可以正常返回，成功效果见第三篇截图。

## 排错说明

| 现象 | 原因 | 处理 |
| --- | --- | --- |
| `/ai/chat` 404 | 缺少 `@RestController`、包扫描不对、profile 不匹配 | 核对注解和 `spring.profiles.active` |
| Connection timed out | 本机访问不到 OpenAI | 检查代理、TUN、端口 |
| Connection refused | 代码里的代理端口没有进程在听 | 对照代理软件设置页 |
| 429 | Key 有效，但没有 API 额度 | 到 OpenAI 控制台检查 billing |

综上，ChatGPT 单模型对话样例就完成了。下一篇改走国内可直连的通义千问。

有问题可以联系我：code_captain@163.com
