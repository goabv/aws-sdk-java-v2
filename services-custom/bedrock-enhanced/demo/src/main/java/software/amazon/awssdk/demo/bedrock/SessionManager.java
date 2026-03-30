package software.amazon.awssdk.demo.bedrock;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.enhanced.bedrock.BedrockEnhancedClient;
import software.amazon.awssdk.enhanced.bedrock.ChatSession;
import software.amazon.awssdk.enhanced.bedrock.ContextWindowConfig;
import software.amazon.awssdk.enhanced.bedrock.CreateSessionRequest;
import software.amazon.awssdk.services.bedrockruntime.model.InferenceConfiguration;
import software.amazon.awssdk.services.bedrockruntime.model.SystemContentBlock;

@Component
public class SessionManager {

    private final BedrockEnhancedClient client;
    private final Map<String, ChatSession> sessions = new ConcurrentHashMap<>();
    private final Map<String, SessionConfig> sessionConfigs = new ConcurrentHashMap<>();

    public SessionManager(BedrockEnhancedClient client) {
        this.client = client;
    }

    public String createSession(SessionConfig cfg) {
        String id = UUID.randomUUID().toString().substring(0, 8);

        ContextWindowConfig.Builder cwBuilder = ContextWindowConfig.builder()
                .maxTokens(cfg.getMaxTokens())
                .maxMessages(cfg.getMaxMessages());

        if ("SLIDING_WINDOW".equals(cfg.getTrimStrategy())) {
            cwBuilder.trimStrategy(ContextWindowConfig.TrimStrategy.SLIDING_WINDOW);
        } else if ("DROP_OLDEST_KEEP_LAST".equals(cfg.getTrimStrategy())) {
            cwBuilder.trimStrategy(ContextWindowConfig.TrimStrategy.DROP_OLDEST_KEEP_LAST);
        } else if ("SUMMARIZE".equals(cfg.getTrimStrategy())) {
            cwBuilder.trimStrategy(ContextWindowConfig.TrimStrategy.SUMMARIZE);
        } else if ("CHUNKED".equals(cfg.getTrimStrategy())) {
            cwBuilder.trimStrategy(ContextWindowConfig.TrimStrategy.CHUNKED);
            cwBuilder.chunkSize(cfg.getChunkSize());
            cwBuilder.retainedChunks(cfg.getRetainedChunks());
        }

        if ("REJECT".equals(cfg.getOverflowPolicy())) {
            cwBuilder.overflowPolicy(ContextWindowConfig.OverflowPolicy.REJECT);
        } else {
            cwBuilder.overflowPolicy(ContextWindowConfig.OverflowPolicy.TRIM);
        }

        if (cfg.getMaxAgeMinutes() > 0) {
            cwBuilder.maxAge(Duration.ofMinutes(cfg.getMaxAgeMinutes()));
        }

        CreateSessionRequest.Builder reqBuilder = CreateSessionRequest.builder()
                .modelId(cfg.getModelId())
                .contextWindowConfig(cwBuilder.build())
                .inferenceConfig(InferenceConfiguration.builder()
                        .maxTokens(cfg.getInferenceMaxTokens())
                        .temperature(cfg.getTemperature())
                        .build());

        if (cfg.getSystemPrompt() != null && !cfg.getSystemPrompt().isEmpty()) {
            reqBuilder.addSystemPrompt(SystemContentBlock.fromText(cfg.getSystemPrompt()));
        }

        if (cfg.getTokenBudget() > 0) {
            reqBuilder.tokenBudget(cfg.getTokenBudget());
        }

        ChatSession session = client.createSession(reqBuilder.build());
        sessions.put(id, session);
        sessionConfigs.put(id, cfg);
        return id;
    }

    public ChatSession getSession(String id) {
        return sessions.get(id);
    }

    public SessionConfig getConfig(String id) {
        return sessionConfigs.get(id);
    }

    public void removeSession(String id) {
        sessions.remove(id);
        sessionConfigs.remove(id);
    }
}
