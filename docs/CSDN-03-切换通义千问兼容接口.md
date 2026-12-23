# 【三】Spring AI 切换通义千问：兼容接口与 /v1

## 背景

ChatGPT 在国内网络下经常超时，换成通义千问是否可行？我这边试过，兼容接口可以跑。关键是地址要带 `/v1`，当时还遇到过 DashScope `404 Unknown`。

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

## 效果截图

默认 `multi` 启动后，访问 `/ai/chat?message=你是谁`，千问会直接回复：

![通义千问对话效果](images/03-qwen-chat.png)

## 排错说明

| 现象 | 原因 | 处理 |
| --- | --- | --- |
| 404 Unknown | 兼容地址缺少 `/v1` | 改成 `compatible-mode/v1` |
| 401 / Invalid API Key | 环境变量未进到当前进程 | 重启 IDEA 后再启动 |
| 模型不存在 | 模型名写错，或控制台未开通 | 先用 `qwen-plus` |
| 启动时报未注册任何可用模型 | `api-key`、`base-url`、`model` 有空值 | 检查 yaml 和环境变量 |

综上，千问对话已经可以替代 ChatGPT 完成本地测试。下一篇把 ChatGPT 和千问做成可切换的多模型接入。

有问题可以联系我：code_captain@163.com
