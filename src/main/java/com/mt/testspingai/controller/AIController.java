package mt.testspingai.controller;

import jakarta.annotation.Nullable;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * LLM API调用测试（profile=chatgpt）。
 */
@RestController
@RequestMapping("/ai")
@Profile("chatgpt")
public class AIController {
    @Autowired
    private ChatClient chatClient;

    @Autowired
    private ChatClient customerServiceChatClient;

    // public AIController(ChatClient chatClient, ChatClient customerServiceChatClient) {
    //     this.chatClient = chatClient;
    //     this.customerServiceChatClient = customerServiceChatClient;
    // }

    @GetMapping("/chat")
    public String chat(@RequestParam("message") String message) {
        return chatClient.prompt()
                .user(message)
                .call()
                .content();
    }

    @GetMapping(value = "/stream", produces = "text/html;charset=UTF-8")
    public Flux<String> stream(@RequestParam("message") String message) {
        return chatClient.prompt()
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
}
