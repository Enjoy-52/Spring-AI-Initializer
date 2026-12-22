---
title: "【九】百炼音频转文字：接入步骤与当前进度"
author: CodeCaptain
tags: Spring AI,百炼,语音识别,ASR
summary: 记录 2026-12-22 预留的音频转文字样例。接口尚未完成，本文给出识别模型、配置和补全步骤，便于继续实现。
series: Spring AI 实战
series_index: https://github.com/Enjoy-52/Spring-AI-Initializer/tree/main/docs
published: 2026-12-22
updated: 2026-12-22
---

# 【九】百炼音频转文字：接入步骤与当前进度

> **作者**：CodeCaptain  
> **系列**：[Spring AI 实战](https://github.com/Enjoy-52/Spring-AI-Initializer/tree/main/docs) · 第 9 篇  
> **阅读对象**：Java / Spring Boot 开发者  
> **摘要**：记录 2026-12-22 预留的音频转文字样例。接口尚未完成，本文给出识别模型、配置和补全步骤，便于继续实现。

---

## 背景

文生音频跑通后，对称的需求就是把音频再转回文字。**2026-12-22 15:46** 开始补这段样例。当前仓库里已经预留了模型注入和配置草稿，接口方法还是空的，所以本篇先把接入步骤写清楚，方便按同样风格继续完成。有误之处敬请指正。

当前进度：

- `application-multi-model.yaml` 已增加 transcription 配置草稿；
- `MultiModelAIController` 已注入 `DashScopeAudioTranscriptionModel`；
- `/ai/bailian/audio2text` 方法体仍为空，也还不能作为完成样例发布。

本地已有测试文件 `../src/main/resources/testingFile`，完成接口后可直接拿来回测。

## 工作流程

1. 在百炼控制台开通语音识别；
2. 配置识别模型、格式和采样率；
3. 注入 `DashScopeAudioTranscriptionModel`；
4. 短音频走同步识别，输入公网 URL 或 Base64 Data URI；
5. 返回纯文本。

## 开发工具

| 工具 / 依赖 | 版本 | 备注 |
| --- | --- | --- |
| Spring AI Alibaba | 2.1.0.1 | 自动装配识别模型 |
| 识别模型 | qwen-audio-3.1-asr-flash | 适合 5 分钟以内短音频 |
| 测试音频 | mp3 | 与 text2audio 生成结果衔接 |
| 环境变量 | DASHSCOPE_API_KEY | 与前面百炼能力共用 |

## 问题

1. 当前方法返回 `String`，但 `produces` 写成了 `audio/mpeg`，应改成文本类型；
2. 空方法体无法编译通过；
3. 本地文件不能直接传磁盘路径；
4. Qwen-Audio-ASR 需要使用 `DashScopeAudioTranscriptionPrompt`。

## 前置工作

1. 百炼控制台开通语音识别；
2. 继续使用 `DASHSCOPE_API_KEY`；
3. 按场景选模型：
   - 短音频、直接出结果：`qwen-audio-3.1-asr-flash`
   - 长录音、异步转写：`qwen-audio-3.1-asr-flash-filetrans`
   - 边说边识别：`qwen-audio-3.1-asr-flash-streaming`

## 操作步骤

### 步骤 1：补充识别配置

默认启动仍以 `application.yaml` 为准，建议补上：

```yaml
spring:
  ai:
    dashscope:
      api-key: ${DASHSCOPE_API_KEY:}
      audio:
        speech:
          model: qwen-audio-3.1-tts-flash
          voice: longanhuan_v3.1
          format: mp3
          sample-rate: 22050
        transcription:
          model: qwen-audio-3.1-asr-flash
          format: mp3
          sample-rate: 22050
```

识别接口同样走百炼原生地址，`format` 必须和真实音频一致。

### 步骤 2：注入识别模型

```java
private final DashScopeAudioTranscriptionModel transcriptionModel;
```

构造方法追加该参数即可。当前工作区代码已经做到这一步。

### 步骤 3：先用公网 URL 打通

下面是建议实现，供补全空方法时对照：

```java
@GetMapping(path = "/bailian/audio2text", produces = "text/plain;charset=UTF-8")
public String audio2text(
        @RequestParam(value = "audioUrl",
                defaultValue = "https://example.com/demo.wav")
        String audioUrl) {

    DashScopeAudioTranscriptionOptions options = DashScopeAudioTranscriptionOptions.builder()
            .model("qwen-audio-3.1-asr-flash")
            .format(audioUrl.endsWith(".mp3") ? "mp3" : "wav")
            .sampleRate(16000)
            .build();

    var message = new TranscriptionUserMessage(List.of(
            new TranscriptionUserMessage.Content(
                    "input_audio",
                    new TranscriptionUserMessage.InputAudio(audioUrl, options.getFormat())
            )
    ));

    AudioTranscriptionResponse response = transcriptionModel.call(
            new DashScopeAudioTranscriptionPrompt(options, message)
    );
    return response.getResult().getOutput();
}
```

### 步骤 4：再测本地 mp3

短音频模型接受公网 URL，或 Base64 Data URI。本地文件可先转成：

```java
Path audioPath = Path.of("testingFile/testText2Audio.mp3");
String dataUri = "data:audio/mpeg;base64,"
        + Base64.getEncoder().encodeToString(Files.readAllBytes(audioPath));
```

然后把 `InputAudio` 的第一个参数换成 `dataUri`，`format` 设为 `mp3`。

### 步骤 5：验证

接口补全并重启后访问：

```text
http://localhost:9090/ai/bailian/audio2text
```

成功时应返回识别文本。可以先用上一篇 `/ai/bailian/text2audio` 生成一段音频，再拿来回识别，确认整条链路。

## 当前说明

本篇记录的是样例加入时间和预定操作步骤。接口补全、默认 yaml 同步完成后，再把验证结果补进正文。代码目前还未全部开放为可运行完成态，待后续提交后再更新仓库。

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
