package mt.testspingai.controller;

import com.alibaba.cloud.ai.dashscope.audio.transcription.DashScopeAudioTranscriptionModel;
import com.alibaba.cloud.ai.dashscope.audio.transcription.DashScopeAudioTranscriptionOptions;
import com.alibaba.cloud.ai.dashscope.audio.transcription.DashScopeAudioTranscriptionPrompt;
import com.alibaba.cloud.ai.dashscope.audio.transcription.DashScopeAudioTranscriptionPrompt.TranscriptionUserMessage;
import com.alibaba.cloud.ai.dashscope.audio.tts.DashScopeAudioSpeechModel;
import com.alibaba.cloud.ai.dashscope.audio.tts.DashScopeAudioSpeechOptions;
import com.alibaba.cloud.ai.dashscope.image.DashScopeImageOptions;
import jakarta.annotation.Nullable;
import mt.testspingai.config.ChatClientRegistry;
import org.springframework.ai.audio.transcription.AudioTranscriptionResponse;
import org.springframework.ai.audio.tts.TextToSpeechPrompt;
import org.springframework.ai.audio.tts.TextToSpeechResponse;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.springframework.ai.image.Image;
import org.springframework.ai.image.ImageGeneration;
import org.springframework.ai.image.ImageModel;
import org.springframework.ai.image.ImagePrompt;
import org.springframework.ai.image.ImageResponse;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.MimeType;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.util.Base64;
import java.util.List;
import java.net.URI;
import java.util.Set;

/**
 * 多模型接口（保留代码）。启用：--spring.profiles.active=multi
 */
@RestController
@RequestMapping("/ai")
@Profile("multi")
public class MultiModelAIController {

    private final ChatClientRegistry chatClientRegistry;
    private final ChatClient customerServiceChatClient;
    private final ChatModel chatModel;
    private final ImageModel imageModel;
    private final DashScopeAudioSpeechModel speechModel;
    private final DashScopeAudioTranscriptionModel transcriptionModel;

    public MultiModelAIController(ChatClientRegistry chatClientRegistry,
                                  @Qualifier("customerServiceChatClient") ChatClient customerServiceChatClient,
                                  @Qualifier("qwenChatModel") ChatModel chatModel,
                                  @Qualifier("dashScopeImageModel") ImageModel imageModel,
                                  DashScopeAudioSpeechModel speechModel,
                                  DashScopeAudioTranscriptionModel transcriptionModel) {
        this.chatClientRegistry = chatClientRegistry;
        this.customerServiceChatClient = customerServiceChatClient;
        this.chatModel = chatModel;
        this.imageModel = imageModel;
        this.speechModel = speechModel;
        this.transcriptionModel = transcriptionModel;
    }

    @GetMapping("/chat")
    public String chat(@RequestParam("message") String message,
                       @RequestParam(value = "provider", required = false) String provider) {
        return chatClientRegistry.getRequired(provider).prompt()
                .user(message)
                .call()
                .content();
    }

    @GetMapping(value = "/stream", produces = "text/html;charset=UTF-8")
    public Flux<String> stream(@RequestParam("message") String message,
                               @RequestParam(value = "provider", required = false) String provider) {
        return chatClientRegistry.getRequired(provider).prompt()
                .user(message)
                .stream()
                .content();
    }

    @GetMapping("/customer-service")
    public String customerService(@RequestParam("message") String message) {
        return customerServiceChatClient.prompt()
                .user(message)
                .call()
                .content();
    }

    @GetMapping("/providers")
    public Set<String> providers() {
        return chatClientRegistry.providers();
    }

    @GetMapping("/chat/model")
    @Nullable
    public String chatModel(@RequestParam("message") String message) {
        ChatResponse response = chatModel.call(
                new Prompt(
                        message,
                        OpenAiChatOptions.builder()
                                // 模型可以通过读取yaml，此处通过硬编码做测试
                                .model("qwen-plus")
                                .temperature(0.7)
                                .build()
                ));

        Generation result = response.getResult();
        assert result != null;

        return result.getOutput().getText();
    }

    @GetMapping(path = "/chat/model/stream", produces = "text/html;charset=UTF-8")
    @Nullable
    public Flux<String> chatModelStream(@RequestParam("message") String message) {
        return chatModel.stream(
                new Prompt(message,
                        OpenAiChatOptions.builder()
                                // 模型可以通过读取yaml，此处通过硬编码做测试
                                .model("qwen-plus")
                                .temperature(0.7)
                                .build()
                )
        ).mapNotNull(response -> {
            Generation result = response.getResult();

            if (result == null) {
                return null;
            }

            return result.getOutput().getText();
        }).filter(text -> !text.isEmpty());
    }

    /**
     * 调用百炼图片模型绘制。
     * qwen-image-3.0 默认同步返回图片 URL；只有显式 responseFormat=b64_json 才会带 base64。
     */
    @GetMapping(path = "/bailian/text2img")
    public String text2img(@RequestParam(value = "message", defaultValue = "给我画个猫咪") String message) {
        ImageResponse response = imageModel.call(
                new ImagePrompt(message,
                        DashScopeImageOptions.builder()
                                // 模型可以通过读取yaml，此处通过硬编码做测试
                                .model("qwen-image-3.0")
                                .n(1)
                                .size("1024*1024")
                                .build())
        );

        ImageGeneration result = response.getResult();
        if (result == null || result.getOutput() == null) {
            return "<html><body><p>图片生成失败，模型未返回结果。</p><pre>"
                    + HtmlUtils.htmlEscape(String.valueOf(response.getMetadata()))
                    + "</pre></body></html>";
        }

        Image output = result.getOutput();
        if (output.getUrl() != null && !output.getUrl().isBlank()) {
            String url = HtmlUtils.htmlEscape(output.getUrl());
            return "<html><body><p>生成成功</p><p><a href=\"" + url + "\">" + url
                    + "</a></p><img src=\"" + url
                    + "\" alt=\"generated\" style=\"max-width:100%;\"/></body></html>";
        }
        if (output.getB64Json() != null && !output.getB64Json().isBlank()) {
            return "<html><body><p>生成成功</p><img src=\"data:image/png;base64,"
                    + output.getB64Json()
                    + "\" alt=\"generated\" style=\"max-width:100%;\"/></body></html>";
        }
        return "<html><body><p>图片生成结果为空，未拿到 URL 或 Base64。</p></body></html>";
    }

    /**
     * 使用阿里云百炼语音合成
     * @param message
     * @return
     */
    @GetMapping(path = "/bailian/text2audio", produces = "audio/mpeg")
    public byte[] text2audio(@RequestParam(value = "message", defaultValue = "你好，欢迎使用阿里云百炼语音合成。") String message) {
        DashScopeAudioSpeechOptions dashScopeAudioSpeechOptions = DashScopeAudioSpeechOptions.builder()
                // 模型可以通过读取yaml，此处通过硬编码做测试
                .model("qwen-audio-3.1-tts-flash")
                .voice("longanhuan_v3.1")
                .format("mp3")
                .sampleRate(22050)
                .build();

        TextToSpeechResponse response = speechModel.call(new TextToSpeechPrompt(message, dashScopeAudioSpeechOptions));

        return response.getResult().getOutput();
    }

    /**
     * 使用阿里云百炼语音转文本
     * @return
     */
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

        DashScopeAudioTranscriptionOptions dashScopeAudioTranscriptionOptions = DashScopeAudioTranscriptionOptions.builder()
                // 模型可以通过读取yaml，此处通过硬编码做测试
                .model("qwen-audio-3.1-asr-flash")
                .format(format)
                .sampleRate(sampleRate)
                .build();

        var message = new TranscriptionUserMessage(List.of(
                new TranscriptionUserMessage.Content(
                        "input_audio",
                        new TranscriptionUserMessage.InputAudio(audioData, dashScopeAudioTranscriptionOptions.getFormat())
                )
        ));

        AudioTranscriptionResponse response = transcriptionModel.call(
                new DashScopeAudioTranscriptionPrompt(dashScopeAudioTranscriptionOptions, message)
        );

        return response.getResult().getOutput();
    }

    /**
     * 多模态
     * @param message
     * @param imageUrl
     * @return
     * @throws IOException
     */
    @GetMapping(path = "/bailian/moderation", produces = "text/plain;charset=UTF-8")
    public String moderation(@RequestParam(value = "message", defaultValue = "你在这幅图中看到了什么？") String message,
                                   @RequestParam(value = "imageUrl", required = false) String imageUrl) throws IOException {
        Media media = buildVisionMedia(imageUrl);

        return chatClientRegistry.getRequired("qwen").prompt()
                .user(u ->  u.text(message).media(media))
                .options(OpenAiChatOptions.builder()
                        .model("qwen3-vl-plus")
                        .temperature(0.2))
                .call()
                .content();
    }

    private Media buildVisionMedia(String imageUrl) throws IOException {
        if (imageUrl != null && (imageUrl.startsWith("https://") || imageUrl.startsWith("http://"))) {
            MimeType mimeType = imageUrl.toLowerCase().contains(".png") ? Media.Format.IMAGE_PNG : Media.Format.IMAGE_JPEG;

            return Media.builder()
                    .mimeType(mimeType)
                    .data(URI.create(imageUrl))
                    .build();
        }

        if (imageUrl != null && imageUrl.startsWith("data:image/")) {
            String mime = imageUrl.substring("data:".length(), imageUrl.indexOf(';'));

            return Media.builder()
                    .mimeType(MimeTypeUtils.parseMimeType(mime))
                    .data(imageUrl)
                    .build();
        }

        ClassPathResource localImage = new ClassPathResource("testingFile/07-text2img-cat.png");

        return Media.builder()
                .mimeType(Media.Format.IMAGE_PNG)
                .data(localImage.getContentAsByteArray())
                .build();
    }
}
