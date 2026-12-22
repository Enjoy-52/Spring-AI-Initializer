---
title: "【五】Spring AI 流式输出与客服样例"
author: CodeCaptain
tags: Spring AI,流式输出,ChatClient,客服
summary: 整理 /ai/stream 与 /ai/customer-service 的加入过程和验证步骤，并说明 multi 与 chatgpt 两套入口如何切换。
series: Spring AI 实战
series_index: https://github.com/Enjoy-52/Spring-AI-Initializer/tree/main/docs
published: 2026-12-18
updated: 2026-12-22
---

# 【五】Spring AI 流式输出与客服样例

> **作者**：CodeCaptain  
> **系列**：[Spring AI 实战](https://github.com/Enjoy-52/Spring-AI-Initializer/tree/main/docs) · 第 5 篇  
> **阅读对象**：Java / Spring Boot 开发者  
> **摘要**：整理 /ai/stream 与 /ai/customer-service 的加入过程和验证步骤，并说明 multi 与 chatgpt 两套入口如何切换。

---

## 背景

多模型对话打通后，还需要两类常用样例：流式输出，以及带系统提示词的客服角色。这几天正好把这两段样例补齐，现把 **2026-12-18 14:38 ~ 14:49** 的操作步骤整理出来。

对应样例：

- `application-chatgpt.yaml`：保留 ChatGPT 单模型测试；
- `/ai/stream`：流式返回；
- `/ai/customer-service`：电商客服角色。

当时请求 `http://localhost:9090/ai/stream?message=这个创始人你知道吗？` 出现过 404。原因通常是当前 profile 下的控制器没有挂上这个接口，或者应用还在跑旧代码。

## 工作流程

1. 确认当前激活的是 `multi` 还是 `chatgpt`；
2. 在对应 Controller 中提供 `/stream` 和 `/customer-service`；
3. 客服客户端使用 `defaultSystem` 固定角色；
4. 重启应用后再测。

## 开发工具

| 工具 / 依赖 | 版本 | 备注 |
| --- | --- | --- |
| ChatClient | Spring AI 2.1.0 | `stream().content()` 返回 `Flux<String>` |
| WebFlux 响应 | Reactor | 接口可直接返回 Flux |
| 默认端口 | 9090 | 与前文一致 |

## 操作步骤

### 步骤 1：确认当前样例入口

| Profile | 控制器 | 适用场景 |
| --- | --- | --- |
| `multi` | `MultiModelAIController` | 默认，千问 + 可切换 openai |
| `chatgpt` | `AIController` | 只测 ChatGPT |

两套控制器都映射了 `/ai/chat`、`/ai/stream`、`/ai/customer-service`。同一时间只会有一套生效。

### 步骤 2：编写流式接口

多模型版本：

```java
@GetMapping(value = "/stream", produces = "text/html;charset=UTF-8")
public Flux<String> stream(@RequestParam("message") String message,
                           @RequestParam(value = "provider", required = false) String provider) {
    return chatClientRegistry.getRequired(provider).prompt()
            .user(message)
            .stream()
            .content();
}
```

`ChatClient.stream().content()` 返回的是文本片段。浏览器里会陆续看到输出。

### 步骤 3：编写客服接口

客服样例不走普通默认角色，而是使用单独的 `customerServiceChatClient`。系统提示词大意是：你现在是电商平台客服，平台名称、创始人信息按项目里的设定返回。

```java
@GetMapping("/customer-service")
public String customerService(@RequestParam("message") String message) {
    return customerServiceChatClient.prompt()
            .user(message)
            .call()
            .content();
}
```

### 步骤 4：验证

默认 multi 模式：

```text
http://localhost:9090/ai/stream?message=这个创始人你知道吗？
http://localhost:9090/ai/customer-service?message=这个创始人你知道吗？
http://localhost:9090/ai/stream?message=介绍一下你自己&provider=qwen
```

如果改回 ChatGPT 单模型：

```powershell
.\mvnw.cmd -DskipTests spring-boot:run "-Dspring-boot.run.arguments=--spring.profiles.active=chatgpt"
```

然后再访问同样路径。chatgpt 模式下没有 `provider` 参数。

## 排错说明

| 现象 | 原因 | 处理 |
| --- | --- | --- |
| `/ai/stream` 404 | profile 不对，或 Controller 未生效 | 看启动日志里的 `The following 1 profile is active` |
| 改了代码仍 404 | 旧进程还在 | 停掉 9090 后重新启动 |
| 客服回答不像设定角色 | 打到了普通 `chatClient` | 确认注入的是 `customerServiceChatClient` |

至此，流式输出和客服样例可以一起验证。下一篇改为直接注入 `ChatModel`，演示更底层的调用方式。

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
