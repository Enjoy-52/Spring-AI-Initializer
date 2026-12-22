package mt.testspingai.testspringai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "mt.testspingai")
public class TestSpringAiApplication {

    public static void main(String[] args) {
        // 多模型模式下：仅 openai provider 在 MultiModelAIConfig 内按需走代理；
        // 千问国内直连，不在这里设置全局 JVM 代理，避免影响 qwen。
        // 若启动参数为 --spring.profiles.active=chatgpt，可取消下面注释：
        // enableGlobalProxyForChatGptOnly();

        SpringApplication.run(TestSpringAiApplication.class, args);
    }

    @SuppressWarnings("unused")
    private static void enableGlobalProxyForChatGptOnly() {
        // HTTP_PROXY_HOST / HTTP_PROXY_PORT 从环境变量读取，请自行配置；未配置时使用默认值
        String proxyHost = System.getenv().getOrDefault("HTTP_PROXY_HOST", "127.0.0.1");
        String proxyPort = System.getenv().getOrDefault("HTTP_PROXY_PORT", "7877");
        System.setProperty("http.proxyHost", proxyHost);
        System.setProperty("http.proxyPort", proxyPort);
        System.setProperty("https.proxyHost", proxyHost);
        System.setProperty("https.proxyPort", proxyPort);
        System.clearProperty("socksProxyHost");
        System.clearProperty("socksProxyPort");
        System.out.println("已设置 HTTP/HTTPS 代理: " + proxyHost + ":" + proxyPort);
    }

}
