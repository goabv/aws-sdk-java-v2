package software.amazon.awssdk.demo.bedrock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import software.amazon.awssdk.enhanced.bedrock.ChatResponse;
import software.amazon.awssdk.enhanced.bedrock.ChatSession;
import software.amazon.awssdk.enhanced.bedrock.ContextWindowExceededException;
import software.amazon.awssdk.enhanced.bedrock.CostEstimate;
import software.amazon.awssdk.enhanced.bedrock.TokenBudgetExceededException;
import software.amazon.awssdk.enhanced.bedrock.TokenUsageSummary;
import software.amazon.awssdk.services.bedrockruntime.model.ContentBlock;
import software.amazon.awssdk.services.bedrockruntime.model.Message;

@Controller
public class ChatController {

    private final SessionManager sessionManager;

    public ChatController(SessionManager sessionManager) {
        this.sessionManager = sessionManager;
    }

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @PostMapping("/api/session")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> createSession(@RequestBody SessionConfig config) {
        String id = sessionManager.createSession(config);
        Map<String, Object> resp = new HashMap<>();
        resp.put("sessionId", id);
        resp.put("config", config);
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/api/chat")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> chat(@RequestBody Map<String, String> req) {
        String sessionId = req.get("sessionId");
        String message = req.get("message");

        ChatSession session = sessionManager.getSession(sessionId);
        if (session == null) {
            Map<String, Object> err = new HashMap<>();
            err.put("error", "Session not found: " + sessionId);
            return ResponseEntity.badRequest().body(err);
        }

        Map<String, Object> resp = new HashMap<>();
        try {
            ChatResponse chatResp = session.converse(message);
            TokenUsageSummary usage = session.tokenUsage();

            resp.put("response", chatResp.text());
            resp.put("stopReason", chatResp.stopReason().toString());
            resp.put("turnInputTokens", chatResp.turnTokenUsage().inputTokens());
            resp.put("turnOutputTokens", chatResp.turnTokenUsage().outputTokens());
            resp.put("totalInputTokens", usage.totalInputTokens());
            resp.put("totalOutputTokens", usage.totalOutputTokens());
            resp.put("totalTokens", usage.totalTokens());
            resp.put("turnCount", usage.turnCount());
            resp.put("messageCount", chatResp.conversationMessageCount());
            resp.put("contextWindowTokens", session.contextWindowTokenCount());
            resp.put("contextWindowMessages", session.conversationHistory().size());
            resp.put("summarizationCount", session.summarizationCount());
            resp.put("conversationHistory", serializeHistory(session.conversationHistory()));

            CostEstimate cost = session.costEstimate();
            resp.put("inputCost", String.format("%.6f", cost.inputCost()));
            resp.put("outputCost", String.format("%.6f", cost.outputCost()));
            resp.put("totalCost", String.format("%.6f", cost.totalCost()));
            resp.put("cacheReadSavings", String.format("%.6f", cost.cacheReadSavings()));
            resp.put("cacheReadTokens", cost.cacheReadTokens());
            resp.put("cacheWriteTokens", cost.cacheWriteTokens());

            resp.put("event", "message");
        } catch (ContextWindowExceededException e) {
            resp.put("error", e.getMessage());
            resp.put("event", "context_window_exceeded");
            resp.put("currentTokens", e.currentTokens());
            resp.put("maxTokens", e.maxTokens());
            resp.put("currentMessages", e.currentMessages());
            resp.put("maxMessages", e.maxMessages());
        } catch (TokenBudgetExceededException e) {
            resp.put("error", e.getMessage());
            resp.put("event", "token_budget_exceeded");
            resp.put("currentUsage", e.currentUsage());
            resp.put("budget", e.budget());
        }
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/api/reset")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> reset(@RequestBody Map<String, String> req) {
        String sessionId = req.get("sessionId");
        ChatSession session = sessionManager.getSession(sessionId);
        if (session != null) {
            session.reset();
        }
        Map<String, Object> resp = new HashMap<>();
        resp.put("status", "reset");
        return ResponseEntity.ok(resp);
    }

    private List<Map<String, String>> serializeHistory(List<Message> messages) {
        List<Map<String, String>> result = new ArrayList<>();
        for (Message msg : messages) {
            Map<String, String> entry = new HashMap<>();
            entry.put("role", msg.role().toString());
            StringBuilder text = new StringBuilder();
            if (msg.content() != null) {
                for (ContentBlock block : msg.content()) {
                    if (block.text() != null) {
                        text.append(block.text());
                    }
                }
            }
            entry.put("text", text.toString());
            result.add(entry);
        }
        return result;
    }
}
