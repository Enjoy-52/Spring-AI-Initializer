# Spring AI 实战 · 系列目录

> 作者：CodeCaptain  
> 仓库：[Spring-AI-Initializer](https://github.com/Enjoy-52/Spring-AI-Initializer)  
> 博客：[CodeCaptain 的 CSDN](https://blog.csdn.net/mimica247706624)

本系列按样例代码加入时间整理，每篇都给出背景、开发工具和操作步骤，方便按顺序复现。发布到 CSDN 后，把真实文章链接补回本目录即可。

| 序号 | 加入时间 | 标题 | 样例内容 | 文稿 | CSDN 发布字段 |
| --- | --- | --- | --- | --- | --- |
| 01 | 2026-12-16 11:00 | 【一】Spring AI 实战入门：项目搭建与环境准备 | 工程脚手架、依赖、环境变量 | [文稿](CSDN-01-SpringAI-项目搭建与环境准备.md) | 标签：Spring AI,Spring Boot,Java,环境变量 |
| 02 | 2026-12-16 13:57 | 【二】Spring AI 接入 ChatGPT：对话接口与代理 | AIController、AIConfig | [文稿](CSDN-02-接入ChatGPT对话接口.md) | 标签：Spring AI,ChatGPT,OpenAI,代理 |
| 03 | 2026-12-16 ~ 12-18 | 【三】Spring AI 切换通义千问：兼容接口与 /v1 | 千问对话、DashScope 404 | [文稿](CSDN-03-切换通义千问兼容接口.md) | 标签：Spring AI,通义千问,DashScope,百炼 |
| 04 | 2026-12-18 11:43 | 【四】Spring AI 多模型接入：ChatGPT 与千问共用 | Registry、多 provider | [文稿](CSDN-04-多模型接入ChatGPT与千问.md) | 标签：Spring AI,多模型,ChatGPT,通义千问 |
| 05 | 2026-12-18 14:38 | 【五】Spring AI 流式输出与客服样例 | /stream、/customer-service | [文稿](CSDN-05-流式输出与客服样例.md) | 标签：Spring AI,流式输出,ChatClient,客服 |
| 06 | 2026-12-21 16:09 | 【六】Spring AI 直调 ChatModel：同步与流式 | /chat/model | [文稿](CSDN-06-直调ChatModel同步与流式.md) | 标签：Spring AI,ChatModel,流式,千问 |
| 07 | 2026-12-22 10:57 | 【七】百炼文生图：qwen-image-3.0 实战 | /bailian/text2img | [文稿](CSDN-07-百炼文生图.md) | 标签：Spring AI,百炼,文生图,qwen-image |
| 08 | 2026-12-22 15:23 | 【八】百炼文生音频：语音合成实战 | /bailian/text2audio | [文稿](CSDN-08-百炼文生音频.md) | 标签：Spring AI,百炼,语音合成,TTS |
| 09 | 2026-12-22 15:46 | 【九】百炼音频转文字：接入步骤与当前进度 | /bailian/audio2text 预留 | [文稿](CSDN-09-百炼音频转文字.md) | 标签：Spring AI,百炼,语音识别,ASR |

## 复现前准备

1. JDK 17、Maven Wrapper；
2. 环境变量自行配置：`DASHSCOPE_API_KEY`、`OPENAI_KEY`，访问 ChatGPT 时再配 `HTTP_PROXY_HOST`、`HTTP_PROXY_PORT`；
3. 默认端口 `9090`，默认 profile `multi`；
4. 配置完成后重启 IDEA / 终端。

第 09 篇对应的音频转文字接口目前仍是预留方法，文中步骤用于继续补全。

## 如何联系我

- 评论区留言；
- 邮箱：code_captain@163.com

**版权声明**：本文为原创内容，转载请注明出处。
