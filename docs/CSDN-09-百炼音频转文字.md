# 【九】百炼音频转文字：本地音频解析实战

## 背景

文生音频跑通后，接着要把音频再转回文字。百炼短音频识别接口读不到本机磁盘路径，本地文件必须先变成公网 URL，或者 Base64 Data URI。当前样例走的是后一种。

对应样例：

- `MultiModelAIController` 实现 `/ai/bailian/audio2text`
- 测试音频放在 `src/main/resources/testingFile/testText2Audio.mp3`
- 不传 `audioUrl` 时，默认读取这份本地 mp3
- 本地文件会先转成 `data:audio/mpeg;base64,...`，再提交给百炼

## 工作流程

1. 在百炼控制台开通语音识别；
2. 把测试音频放到 `src/main/resources/testingFile/`；
3. 注入 `DashScopeAudioTranscriptionModel`；
4. 按输入类型分流：公网 URL / Data URI 直接提交，本地文件转 Base64；
5. 调用 `qwen-audio-3.1-asr-flash`，返回纯文本。

## 开发工具

| 工具 / 依赖 | 版本 | 备注 |
| --- | --- | --- |
| Spring AI Alibaba | 2.1.0.1 | 自动装配识别模型 |
| 识别模型 | qwen-audio-3.1-asr-flash | 适合 5 分钟以内短音频 |
| 测试音频 | mp3 / 22050 Hz | `testingFile/testText2Audio.mp3` |
| 环境变量 | DASHSCOPE_API_KEY | 与前面百炼能力共用 |
| 服务端口 | 9090 | 默认 profile 为 `multi` |

## 问题

接入本地音频时，需要注意：

1. 返回类型是文本，`produces` 应写成 `text/plain;charset=UTF-8`；
2. 不能把 `C:\xxx.mp3` 或 `testingFile/xxx.mp3` 直接传给百炼；
3. Qwen-Audio-ASR 需要使用 `DashScopeAudioTranscriptionPrompt`；
4. `format`、`sampleRate` 要和真实音频一致。当前本地样例是 mp3，采样率按 22050 提交。

## 前置工作

1. 百炼控制台开通语音识别；
2. 继续使用环境变量 `DASHSCOPE_API_KEY`，请自行配置，配完后重启 IDEA / 终端；
3. 按场景选模型：
   - 短音频、直接出结果：`qwen-audio-3.1-asr-flash`
   - 长录音、异步转写：`qwen-audio-3.1-asr-flash-filetrans`
   - 边说边识别：`qwen-audio-3.1-asr-flash-streaming`

## 操作步骤

### 步骤 1：准备本地测试音频

把上一篇文生音频生成的 mp3，放到：

```text
src/main/resources/testingFile/testText2Audio.mp3
```

放在 `resources` 下之后，运行时可以通过 classpath 读取。当前样例默认文件大小约 58KB。

### 步骤 2：补充识别配置

默认启动文件仍是 `application.yaml`。识别相关配置建议写成：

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

`application-multi-model.yaml` 里已经有 transcription 配置，但默认 profile 是 `multi`，这份文件不会自动加载。当前控制器里把模型名写死为 `qwen-audio-3.1-asr-flash`，便于先打通本地解析。

识别接口走百炼原生地址，不要改成对话侧的 `compatible-mode/v1`。

### 步骤 3：注入识别模型

```java
private final DashScopeAudioTranscriptionModel transcriptionModel;
```

构造方法追加该参数即可。需要的 import：

```java
import com.alibaba.cloud.ai.dashscope.audio.transcription.DashScopeAudioTranscriptionModel;
import com.alibaba.cloud.ai.dashscope.audio.transcription.DashScopeAudioTranscriptionOptions;
import com.alibaba.cloud.ai.dashscope.audio.transcription.DashScopeAudioTranscriptionPrompt;
import com.alibaba.cloud.ai.dashscope.audio.transcription.DashScopeAudioTranscriptionPrompt.TranscriptionUserMessage;
import org.springframework.ai.audio.transcription.AudioTranscriptionResponse;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.util.Base64;
import java.util.List;
```

### 步骤 4：实现本地音频解析

接口按输入分流：

| 输入 | 处理方式 | format | sampleRate |
| --- | --- | --- | --- |
| `audioUrl` 为 `http://` / `https://` / `data:` | 原样提交 | 含 `.mp3` 或 `data:audio/mpeg` 时为 mp3，否则按 wav | mp3 用 22050，wav 用 16000 |
| 不传 `audioUrl`，或其他本地路径 | 读取 classpath 默认 mp3，转 Data URI | mp3 | 22050 |

当前实现如下：

```java
@GetMapping(path = "/bailian/audio2text", produces = "text/plain;charset=UTF-8")
public String audio2text(@RequestParam(value = "audioUrl", required = false) String audioUrl) throws IOException {
    String audioData;
    String format;
    int sampleRate;

    // 公网 URL / Data URI 可直接提交；本地文件必须转成 Base64 Data URI，百炼才能读到音频。
    if (audioUrl != null && (audioUrl.startsWith("http://") || audioUrl.startsWith("https://")
            || audioUrl.startsWith("data:"))) {
        audioData = audioUrl;
        format = (audioUrl.contains(".mp3") || audioUrl.startsWith("data:audio/mpeg")) ? "mp3" : "wav";
        sampleRate = format.equals("mp3") ? 22050 : 16000;
    } else {
        ClassPathResource localAudio = new ClassPathResource("testingFile/testText2Audio.mp3");
        audioData = "data:audio/mpeg;base64,"
                + Base64.getEncoder().encodeToString(localAudio.getContentAsByteArray());
        format = "mp3";
        sampleRate = 22050;
    }

    DashScopeAudioTranscriptionOptions options = DashScopeAudioTranscriptionOptions.builder()
            .model("qwen-audio-3.1-asr-flash")
            .format(format)
            .sampleRate(sampleRate)
            .build();

    var message = new TranscriptionUserMessage(List.of(
            new TranscriptionUserMessage.Content(
                    "input_audio",
                    new TranscriptionUserMessage.InputAudio(audioData, options.getFormat())
            )
    ));

    AudioTranscriptionResponse response = transcriptionModel.call(
            new DashScopeAudioTranscriptionPrompt(options, message)
    );
    return response.getResult().getOutput();
}
```

本地解析的关键就是这两步：

```java
ClassPathResource localAudio = new ClassPathResource("testingFile/testText2Audio.mp3");
String dataUri = "data:audio/mpeg;base64,"
        + Base64.getEncoder().encodeToString(localAudio.getContentAsByteArray());
```

`ClassPathResource` 读的是编译后的 classpath 资源。改完 mp3 后需要重新编译或重启，接口才能读到新文件。

### 步骤 5：验证本地解析

重启应用后，直接访问默认地址，就会解析本地音频：

```text
http://localhost:9090/ai/bailian/audio2text
```

也可以继续传公网音频地址：

```text
http://localhost:9090/ai/bailian/audio2text?audioUrl=https://example.com/demo.mp3
```

建议先访问上一篇 `/ai/bailian/text2audio` 生成一段音频，保存为 `testText2Audio.mp3`，再调用本接口回识别，确认“文生音频 → 本地解析 → 转文字”这条链路。

## 效果截图

2026-12-22 本机验证：不传 `audioUrl` 时，接口读取 `testingFile/testText2Audio.mp3`，识别结果与上一篇默认合成文本一致：

![百炼本地音频转文字效果](images/09-audio2text.png)

识别文本为：

```text
你好，欢迎使用阿里云百炼语音合成。
```

## 排错说明

| 现象 | 原因 | 处理 |
| --- | --- | --- |
| 找不到 TranscriptionModel Bean | starter 未生效，或 Key 未配置 | 检查依赖和 `DASHSCOPE_API_KEY` |
| 启动或调用时报找不到音频文件 | mp3 没放到 `src/main/resources/testingFile/` | 按步骤 1 放置后重启 |
| 本地文件识别失败 | 把磁盘路径直接传给了百炼 | 走默认本地解析，或改成 Data URI |
| 识别结果为空或报格式错误 | format / sampleRate 与音频不一致 | mp3 用 22050，wav 用 16000 |
| 改了 mp3 但结果没变 | 进程还在读旧的 classpath 资源 | 重新编译并重启应用 |
| 返回类型不对 | `produces` 仍写成音频类型 | 改成 `text/plain;charset=UTF-8` |

综上，本地音频转文字已经可以按本文步骤复现。建议先跑上一篇文生音频，再拿生成的 mp3 回识别，把这条链路走通。

有问题可以联系我：code_captain@163.com
