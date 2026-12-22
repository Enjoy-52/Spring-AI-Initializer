package mt.testspingai.config;

import com.openai.client.OpenAIClient;
import com.openai.client.OpenAIClientAsync;
import io.micrometer.observation.ObservationRegistry;
import mt.testspingai.config.AiProviderProperties.Provider;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.setup.OpenAiSetup;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.util.StringUtils;

import java.net.InetSocketAddress;
import java.net.Proxy;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 多模型配置（保留代码）。启用：--spring.profiles.active=multi
 */
@Configuration
@Profile("multi")
@EnableConfigurationProperties(AiProviderProperties.class)
public class MultiModelAIConfig {

    private static final String CUSTOMER_SERVICE_SYSTEM = """
            你现在不是千问，我希望你是一个电商平台客服。
            电商平台的信息是：啍购电商，该平台的创始人是刘晔瑛，
            曾经是福建师范大学的优秀毕业生，也是复旦MBA的学生，他的技术非常好！
            """;

    @Bean
    ObservationRegistry observationRegistry() {
        return ObservationRegistry.NOOP;
    }

    @Bean
    ChatClientRegistry chatClientRegistry(AiProviderProperties properties,
                                          ToolCallingManager toolCallingManager,
                                          ObservationRegistry observationRegistry) {
        Map<String, ChatClient> clients = new LinkedHashMap<>();
        properties.getProviders().forEach((name, provider) -> {
            if (!provider.isEnabled() || !StringUtils.hasText(provider.getApiKey())
                    || !StringUtils.hasText(provider.getBaseUrl())
                    || !StringUtils.hasText(provider.getModel())) {
                return;
            }
            ChatModel model = buildChatModel(provider, toolCallingManager, observationRegistry);
            clients.put(name, ChatClient.builder(model).build());
        });
        if (clients.isEmpty()) {
            throw new IllegalStateException(
                    "未注册任何可用模型。请至少配置一个 provider 的 api-key / base-url / model");
        }
        return new ChatClientRegistry(clients, properties.getDefaultProvider());
    }

    @Bean
    ChatClient customerServiceChatClient(ChatClientRegistry registry,
                                         AiProviderProperties properties,
                                         ToolCallingManager toolCallingManager,
                                         ObservationRegistry observationRegistry) {
        Provider provider = properties.getProviders().get(properties.getDefaultProvider());
        if (provider == null || !provider.isEnabled() || !StringUtils.hasText(provider.getApiKey())) {
            String name = registry.providers().iterator().next();
            provider = properties.getProviders().get(name);
        }
        ChatModel model = buildChatModel(provider, toolCallingManager, observationRegistry);
        return ChatClient.builder(model)
                .defaultSystem(CUSTOMER_SERVICE_SYSTEM)
                .build();
    }

    @Bean("qwenChatModel")
    ChatModel qwenChatModel(AiProviderProperties properties,
                            ToolCallingManager toolCallingManager,
                            ObservationRegistry observationRegistry) {
        Provider qwen = properties.getProviders().get("qwen");
        if (qwen == null || !qwen.isEnabled()) {
            throw new IllegalStateException("未配置 qwen provider");
        }
        return buildChatModel(qwen, toolCallingManager, observationRegistry);
    }

    private ChatModel buildChatModel(Provider provider,
                                     ToolCallingManager toolCallingManager,
                                     ObservationRegistry observationRegistry) {
        Proxy proxy = null;
        if (provider.isProxyEnabled()) {
            proxy = new Proxy(Proxy.Type.HTTP,
                    new InetSocketAddress(provider.getProxyHost(), provider.getProxyPort()));
        }

        Duration timeout = Duration.ofSeconds(60);
        int maxRetries = 2;

        OpenAIClient syncClient = OpenAiSetup.setupSyncClient(
                provider.getBaseUrl(), provider.getApiKey(), null, null, null, null,
                false, false, provider.getModel(), timeout, maxRetries, proxy, null,
                observationRegistry, null, List.of());

        OpenAIClientAsync asyncClient = OpenAiSetup.setupAsyncClient(
                provider.getBaseUrl(), provider.getApiKey(), null, null, null, null,
                false, false, provider.getModel(), timeout, maxRetries, proxy, null,
                observationRegistry, null, List.of());

        return OpenAiChatModel.builder()
                .openAiClient(syncClient)
                .openAiClientAsync(asyncClient)
                .options(OpenAiChatOptions.builder().model(provider.getModel()).build())
                .toolCallingManager(toolCallingManager)
                .observationRegistry(observationRegistry)
                .build();
    }
}
