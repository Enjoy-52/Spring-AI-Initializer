# Spring AI 实战

分享体现价值，实践出真知。

这几天把 Spring AI 测试工程从脚手架一路做到对话、文生图和语音，代码都放在本仓库。下面按加入顺序整理，方便对照复现。

- 仓库：[Spring-AI-Initializer](https://github.com/Enjoy-52/Spring-AI-Initializer)
- 博客：[CodeCaptain 的 CSDN](https://blog.csdn.net/mimica247706624)

## 先准备这些

1. JDK 17，工程自带 Maven Wrapper；
2. 环境变量自行配置：`DASHSCOPE_API_KEY`、`OPENAI_KEY`；
3. 访问 ChatGPT 时再配 `HTTP_PROXY_HOST`、`HTTP_PROXY_PORT`；
4. 默认端口 `9090`，默认 profile 为 `multi`；
5. 配完环境变量后，重启 IDEA / 终端。

启动：

```powershell
.\mvnw.cmd -DskipTests spring-boot:run
```

## 文章目录

| 序号 | 标题 | 说明 |
| --- | --- | --- |
| 01 | [【一】Spring AI 实战入门：项目搭建与环境准备](CSDN-01-SpringAI-项目搭建与环境准备.md) | 工程脚手架、依赖、环境变量 |
| 02 | [【二】Spring AI 接入 ChatGPT：对话接口与代理](CSDN-02-接入ChatGPT对话接口.md) | AIController、AIConfig |
| 03 | [【三】Spring AI 切换通义千问：兼容接口与 /v1](CSDN-03-切换通义千问兼容接口.md) | 千问对话、DashScope 404 |
| 04 | [【四】Spring AI 多模型接入：ChatGPT 与千问共用](CSDN-04-多模型接入ChatGPT与千问.md) | Registry、多 provider |
| 05 | [【五】Spring AI 流式输出与客服样例](CSDN-05-流式输出与客服样例.md) | /stream、/customer-service |
| 06 | [【六】Spring AI 直调 ChatModel：同步与流式](CSDN-06-直调ChatModel同步与流式.md) | /chat/model |
| 07 | [【七】百炼文生图：qwen-image-3.0 实战](CSDN-07-百炼文生图.md) | /bailian/text2img |
| 08 | [【八】百炼文生音频：语音合成实战](CSDN-08-百炼文生音频.md) | /bailian/text2audio |
| 09 | [【九】百炼音频转文字：本地音频解析实战](CSDN-09-百炼音频转文字.md) | /bailian/audio2text |

验证截图放在 `docs/images/`，各篇正文里可以直接看。

有问题可以联系我：code_captain@163.com
