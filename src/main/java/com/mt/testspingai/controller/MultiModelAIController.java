package mt.testspingai.controller;

import com.alibaba.cloud.ai.dashscope.audio.tts.DashScopeAudioSpeechModel;
import com.alibaba.cloud.ai.dashscope.audio.tts.DashScopeAudioSpeechOptions;
import com.alibaba.cloud.ai.dashscope.image.DashScopeImageOptions;
import jakarta.annotation.Nullable;
import mt.testspingai.config.ChatClientRegistry;
import org.springframework.ai.audio.tts.TextToSpeechPrompt;
import org.springframework.ai.audio.tts.TextToSpeechResponse;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.image.Image;
import org.springframework.ai.image.ImageGeneration;
import org.springframework.ai.image.ImageModel;
import org.springframework.ai.image.ImagePrompt;
import org.springframework.ai.image.ImageResponse;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;
import reactor.core.publisher.Flux;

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

    public MultiModelAIController(ChatClientRegistry chatClientRegistry,
                                  @Qualifier("customerServiceChatClient") ChatClient customerServiceChatClient,
                                  @Qualifier("qwenChatModel") ChatModel chatModel,
                                  @Qualifier("dashScopeImageModel") ImageModel imageModel,
                                  DashScopeAudioSpeechModel speechModel) {
        this.chatClientRegistry = chatClientRegistry;
        this.customerServiceChatClient = customerServiceChatClient;
        this.chatModel = chatModel;
        this.imageModel = imageModel;
        this.speechModel = speechModel;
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
                .model("qwen-audio-3.1-tts-flash")
                .voice("longanhuan_v3.1")
                .format("mp3")
                .sampleRate(22050)
                .build();

        TextToSpeechResponse response = speechModel.call(new TextToSpeechPrompt(message, dashScopeAudioSpeechOptions));

        return response.getResult().getOutput();
    }
}
