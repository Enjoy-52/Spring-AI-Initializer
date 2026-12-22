---
title: "【三】Spring AI 切换通义千问：兼容接口与 /v1"
author: CodeCaptain
tags: Spring AI,通义千问,DashScope,百炼
summary: 说明如何把对话切到百炼兼容接口。重点是 DASHSCOPE_API_KEY、compatible-mode/v1，以及 DashScope 404 Unknown 的处理。
series: Spring AI 实战
series_index: https://github.com/Enjoy-52/Spring-AI-Initializer/tree/main/docs
published: 2026-12-18
updated: 2026-12-22
---

# 【三】Spring AI 切换通义千问：兼容接口与 /v1

> **作者**：CodeCaptain  
> **系列**：[Spring AI 实战](https://github.com/Enjoy-52/Spring-AI-Initializer/tree/main/docs) · 第 3 篇  
> **阅读对象**：Java / Spring Boot 开发者  
> **摘要**：说明如何把对话切到百炼兼容接口。重点是 DASHSCOPE_API_KEY、compatible-mode/v1，以及 DashScope 404 Unknown 的处理。

---

## 背景

ChatGPT 在国内网络下经常超时，很多人会问：换成通义千问是否可行？答案是可行。这几天正好把对话从 OpenAI 切到百炼兼容接口，现把 2026-12-16 提出、2026-12-18 跑通的操作步骤整理出来。

本篇对应时间：

- **2026-12-16 15:02** 确认千问可替换 ChatGPT；
- **2026-12-18 10:52 ~ 11:08** 启动项目并处理 DashScope `404 Unknown`。

千问对话样例最终落在多模型配置里，默认 provider 为 `qwen`。

## 工作流程

整体思路：千问提供 OpenAI 兼容接口，因此仍可用 Spring AI 的 OpenAI Starter，只改 Key、地址和模型名。

1. 在百炼控制台创建 API Key；
2. 配置 `DASHSCOPE_API_KEY`；
3. 把 `base-url` 改成兼容模式地址，并且带上 `/v1`；
4. 模型先用 `qwen-plus`；
5. 启动后请求 `/ai/chat` 验证。

## 开发工具

| 工具 / 依赖 | 版本 | 备注 |
| --- | --- | --- |
| 阿里云百炼 | 当前控制台 | 开通模型服务 |
| DashScope 兼容接口 | OpenAI Compatible | 对话使用 |
| 模型 | qwen-plus | 可用 `QWEN_MODEL` 覆盖 |
| Spring AI | 2.1.0 | 继续使用 OpenAI Starter 调兼容接口 |

## 问题

切千问后，最容易踩的坑是地址少了 `/v1`。当时日志是：

```text
com.openai.errors.NotFoundException: 404: Unknown
```

原因：Spring AI 2.x 会按 OpenAI 协议拼接路径。兼容地址如果写成

```text
https://dashscope.aliyuncs.com/compatible-mode
```

最终请求路径就不对。应写成：

```text
https://dashscope.aliyuncs.com/compatible-mode/v1
```

## 前置工作

1. 登录 [阿里云百炼控制台](https://bailian.console.aliyun.com/)；
2. 开通通义千问相关模型；
3. 创建 API Key，写入环境变量 `DASHSCOPE_API_KEY`；
4. 重启 IDEA / 终端。

查看环境变量：

```powershell
[Environment]::GetEnvironmentVariable('DASHSCOPE_API_KEY', 'User')
[Environment]::GetEnvironmentVariable('DASHSCOPE_API_KEY', 'Machine')
```

## 操作步骤

### 步骤 1：准备兼容接口配置

对话侧配置如下，Key 和地址都从环境变量读取，请自行配置：

```yaml
qwen:
  enabled: true
  api-key: ${DASHSCOPE_API_KEY:}
  base-url: ${DASHSCOPE_BASE_URL:https://dashscope.aliyuncs.com/compatible-mode/v1}
  model: ${QWEN_MODEL:qwen-plus}
  proxy-enabled: false
```

千问国内直连，`proxy-enabled` 保持 `false`。

### 步骤 2：确认当前默认走多模型

工程默认：

```yaml
spring:
  profiles:
    active: multi
```

默认 provider 是 `qwen`。因此直接启动后，`/ai/chat` 就会打到千问。

```powershell
.\mvnw.cmd -DskipTests spring-boot:run
```

### 步骤 3：验证对话

```text
http://localhost:9090/ai/chat?message=你是谁
http://localhost:9090/ai/providers
```

`/ai/providers` 正常时应能看到已启用的提供方，例如 `qwen`、`openai`。

也可以显式指定：

```text
http://localhost:9090/ai/chat?message=你是谁&provider=qwen
```

## 排错说明

| 现象 | 原因 | 处理 |
| --- | --- | --- |
| 404 Unknown | 兼容地址缺少 `/v1` | 改成 `compatible-mode/v1` |
| 401 / Invalid API Key | 环境变量未进到当前进程 | 重启 IDEA 后再启动 |
| 模型不存在 | 模型名写错，或控制台未开通 | 先用 `qwen-plus` |
| 启动时报未注册任何可用模型 | `api-key`、`base-url`、`model` 有空值 | 检查 yaml 和环境变量 |

至此，千问对话已经可以替代 ChatGPT 完成本地测试。下一篇把 ChatGPT 和千问做成可切换的多模型接入。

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
