---
title: "【八】百炼文生音频：语音合成实战"
author: CodeCaptain
tags: Spring AI,百炼,语音合成,TTS
summary: 整理 2026-12-22 下午加入的 TTS 样例，覆盖模型音色配套、同步 call 调用，以及 /ai/bailian/text2audio 的验证步骤。
series: Spring AI 实战
series_index: https://github.com/Enjoy-52/Spring-AI-Initializer/tree/main/docs
published: 2026-12-22
updated: 2026-12-22
---

# 【八】百炼文生音频：语音合成实战

> **作者**：CodeCaptain  
> **系列**：[Spring AI 实战](https://github.com/Enjoy-52/Spring-AI-Initializer/tree/main/docs) · 第 8 篇  
> **阅读对象**：Java / Spring Boot 开发者  
> **摘要**：整理 2026-12-22 下午加入的 TTS 样例，覆盖模型音色配套、同步 call 调用，以及 /ai/bailian/text2audio 的验证步骤。

---

## 背景

文生图完成之后，下一段样例是把文字转成语音。这几天正好把百炼 TTS 接到项目里，现把 **2026-12-22 15:23 ~ 15:41** 的操作步骤整理出来。

对应样例：

- `MultiModelAIController` 新增 `/ai/bailian/text2audio`
- `application-multi-model.yaml` 增加 speech 配置
- 提交记录：`35b3927`

当前默认启动文件仍是 `application.yaml`。控制器里已经写死了模型和音色，所以接口可以调用；如果希望默认配置也带上 TTS 参数，建议把同样配置补进 `application.yaml`。

## 工作流程

1. 确认 DashScope Starter 已引入，它会自动装配 `DashScopeAudioSpeechModel`；
2. 在百炼控制台开通语音合成，并选好模型和配套音色；
3. 控制器注入 `speechModel`，同步调用 `call()`；
4. 接口以 `audio/mpeg` 返回 mp3 字节；
5. 浏览器用默认提示词试听。

## 开发工具

| 工具 / 依赖 | 版本 | 备注 |
| --- | --- | --- |
| Spring AI Alibaba | 2.1.0.1 | 与文生图共用 starter |
| 语音模型 | qwen-audio-3.1-tts-flash | 支持同步 call |
| 音色 | longanhuan_v3.1 | 必须和模型配套 |
| 音频格式 | mp3 / 22050 Hz | 接口 produces 为 audio/mpeg |

## 问题

1. 音色和模型不匹配，合成失败；
2. 把语音接口继续配到对话兼容地址；
3. 配置只写在未激活的 profile 文件里；
4. CosyVoice 部分模型不支持同步 `call()`，需要改走 `stream()`。

## 前置工作

1. 打开 [阿里云百炼控制台](https://bailian.console.aliyun.com/)；
2. 确认已开通语音合成，并给当前 API Key 对应业务空间开通目标模型；
3. 继续使用环境变量 `DASHSCOPE_API_KEY`；
4. 重启 IDEA / 终端。

推荐组合：

- `qwen-audio-3.1-tts-flash` + `longanhuan_v3.1`

备选组合：

- `cosyvoice-v3-flash` + `longanyang`

## 操作步骤

### 步骤 1：确认依赖

`pom.xml` 中已有：

```xml
<dependency>
    <groupId>com.alibaba.cloud.ai</groupId>
    <artifactId>spring-ai-alibaba-starter-dashscope</artifactId>
</dependency>
```

一般不用再加额外依赖。

### 步骤 2：补充语音配置

建议默认配置写成：

```yaml
spring:
  ai:
    model:
      chat: none
      image: dashscope
    dashscope:
      api-key: ${DASHSCOPE_API_KEY:}
      image:
        enabled: true
        model: qwen-image-3.0
      audio:
        speech:
          model: qwen-audio-3.1-tts-flash
          voice: longanhuan_v3.1
          format: mp3
          sample-rate: 22050
          volume: 50
          rate: 1.0
          pitch: 1.0
```

TTS 走百炼原生接口 `https://dashscope.aliyuncs.com`。对话侧的 `compatible-mode/v1` 不用于语音合成。

### 步骤 3：编写同步合成接口

```java
@GetMapping(path = "/bailian/text2audio", produces = "audio/mpeg")
public byte[] text2audio(@RequestParam(value = "message",
        defaultValue = "你好，欢迎使用阿里云百炼语音合成。") String message) {
    DashScopeAudioSpeechOptions options = DashScopeAudioSpeechOptions.builder()
            .model("qwen-audio-3.1-tts-flash")
            .voice("longanhuan_v3.1")
            .format("mp3")
            .sampleRate(22050)
            .build();

    TextToSpeechResponse response = speechModel.call(new TextToSpeechPrompt(message, options));
    return response.getResult().getOutput();
}
```

需要的 import：

```java
import com.alibaba.cloud.ai.dashscope.audio.tts.DashScopeAudioSpeechModel;
import com.alibaba.cloud.ai.dashscope.audio.tts.DashScopeAudioSpeechOptions;
import org.springframework.ai.audio.tts.TextToSpeechPrompt;
import org.springframework.ai.audio.tts.TextToSpeechResponse;
```

### 步骤 4：按模型选择调用方式

| 模型 | call() | stream() | 说明 |
| --- | --- | --- | --- |
| qwen-audio-3.1-tts-flash / plus | 支持 | 支持 | 当前样例使用 |
| cosyvoice-v3-flash / v3-plus | 不支持 | 支持 | 需要把分段字节拼起来 |

如果改用只支持流式的模型，就不要调用 `call()`。

### 步骤 5：验证

保持默认 `multi` 启动后访问：

```text
http://localhost:9090/ai/bailian/text2audio
http://localhost:9090/ai/bailian/text2audio?message=你好，欢迎使用百炼语音合成
```

浏览器会下载或直接播放 mp3。也可以先保存成文件再听。

## 排错说明

| 现象 | 原因 | 处理 |
| --- | --- | --- |
| 找不到 SpeechModel Bean | starter 未生效，或 Key 未配置 | 检查依赖和 `DASHSCOPE_API_KEY` |
| 音色报错 | voice 与 model 不配套 | 回到控制台核对模型说明 |
| 配置改了却没变化 | 改到了未激活的 yaml | 同步到 `application.yaml` 并重启 |
| 返回空音频 | `getResult()` 或 `getOutput()` 为空 | 先看服务端日志和百炼返回 |

至此，文生音频样例已经可以按文本直接出声。下一篇说明音频转文字的当前进度和后续步骤。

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
- 首次发布：2026-12-22
- 最后修改：2026-12-22
