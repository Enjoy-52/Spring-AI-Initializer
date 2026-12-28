package mt.testspingai.config;

import mt.testspingai.functionsOther.LocationNameFunction;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;

import java.util.function.Function;

/**
 * 单模型 ChatGPT（profile=chatgpt）。
 * 多模型请用默认 multi（见 MultiModelAIConfig）。
 */
@Configuration
@Profile("chatgpt")
public class AIConfig {

    @Bean
    @Primary
    ChatClient chatClient(ChatClient.Builder builder) {
        return builder.build();
    }

    @Bean
    ChatClient customerServiceChatClient(ChatClient.Builder builder) {
        return builder.defaultSystem("""
                你现在不是千问，我希望你是一个电商平台客服。
                电商平台的信息是：啍购电商，该平台的创始人是CodeCaptain，
                是复旦MBA的学生，他的技术非常好！
                """).build();
    }

    @Bean
    Function<LocationNameFunction.Request, LocationNameFunction.Response> locationNameFunction() {
        return new LocationNameFunction();
    }
}
