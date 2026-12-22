package mt.testspingai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 多模型提供方配置（OpenAI 兼容协议）。
 */
@ConfigurationProperties(prefix = "test-spring-ai")
public class AiProviderProperties {

    /**
     * 默认提供方名称，对应 providers 的 key。
     */
    private String defaultProvider = "qwen";

    private Map<String, Provider> providers = new LinkedHashMap<>();

    public String getDefaultProvider() {
        return defaultProvider;
    }

    public void setDefaultProvider(String defaultProvider) {
        this.defaultProvider = defaultProvider;
    }

    public Map<String, Provider> getProviders() {
        return providers;
    }

    public void setProviders(Map<String, Provider> providers) {
        this.providers = providers;
    }

    public static class Provider {
        private boolean enabled = true;
        private String apiKey;
        private String baseUrl;
        private String model;
        private boolean proxyEnabled;
        private String proxyHost = "127.0.0.1";
        private int proxyPort = 7890;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }

        public boolean isProxyEnabled() {
            return proxyEnabled;
        }

        public void setProxyEnabled(boolean proxyEnabled) {
            this.proxyEnabled = proxyEnabled;
        }

        public String getProxyHost() {
            return proxyHost;
        }

        public void setProxyHost(String proxyHost) {
            this.proxyHost = proxyHost;
        }

        public int getProxyPort() {
            return proxyPort;
        }

        public void setProxyPort(int proxyPort) {
            this.proxyPort = proxyPort;
        }
    }
}
