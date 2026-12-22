package mt.testspingai.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

/**
 * 多模型 ChatClient 注册表。
 */
public class ChatClientRegistry {

    private final Map<String, ChatClient> clients;
    private final String defaultProvider;

    public ChatClientRegistry(Map<String, ChatClient> clients, String defaultProvider) {
        this.clients = Collections.unmodifiableMap(clients);
        this.defaultProvider = defaultProvider;
    }

    public ChatClient getDefault() {
        ChatClient client = clients.get(defaultProvider);
        if (client == null && !clients.isEmpty()) {
            return clients.values().iterator().next();
        }
        if (client == null) {
            throw new IllegalStateException("没有可用的 ChatClient");
        }
        return client;
    }

    public ChatClient getRequired(String provider) {
        if (provider == null || provider.isBlank()) {
            return getDefault();
        }
        ChatClient client = clients.get(provider);
        if (client == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "未知或未启用的 provider: " + provider + "，可用: " + clients.keySet());
        }
        return client;
    }

    public Set<String> providers() {
        return clients.keySet();
    }
}
