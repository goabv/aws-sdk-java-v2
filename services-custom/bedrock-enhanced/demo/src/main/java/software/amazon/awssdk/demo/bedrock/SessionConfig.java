package software.amazon.awssdk.demo.bedrock;

public class SessionConfig {
    private String modelId = "anthropic.claude-3-haiku-20240307-v1:0";
    private int maxTokens = 4096;
    private int maxMessages = 100;
    private String trimStrategy = "SLIDING_WINDOW";
    private String overflowPolicy = "TRIM";
    private int chunkSize = 10;
    private int retainedChunks = 1;
    private int maxAgeMinutes = 0;
    private int tokenBudget = 0;
    private int inferenceMaxTokens = 4096;
    private float temperature = 0.7f;
    private String systemPrompt = "";

    public String getModelId() { return modelId; }
    public void setModelId(String v) { this.modelId = v; }
    public int getMaxTokens() { return maxTokens; }
    public void setMaxTokens(int v) { this.maxTokens = v; }
    public int getMaxMessages() { return maxMessages; }
    public void setMaxMessages(int v) { this.maxMessages = v; }
    public String getTrimStrategy() { return trimStrategy; }
    public void setTrimStrategy(String v) { this.trimStrategy = v; }
    public String getOverflowPolicy() { return overflowPolicy; }
    public void setOverflowPolicy(String v) { this.overflowPolicy = v; }
    public int getChunkSize() { return chunkSize; }
    public void setChunkSize(int v) { this.chunkSize = v; }
    public int getRetainedChunks() { return retainedChunks; }
    public void setRetainedChunks(int v) { this.retainedChunks = v; }
    public int getMaxAgeMinutes() { return maxAgeMinutes; }
    public void setMaxAgeMinutes(int v) { this.maxAgeMinutes = v; }
    public int getTokenBudget() { return tokenBudget; }
    public void setTokenBudget(int v) { this.tokenBudget = v; }
    public int getInferenceMaxTokens() { return inferenceMaxTokens; }
    public void setInferenceMaxTokens(int v) { this.inferenceMaxTokens = v; }
    public float getTemperature() { return temperature; }
    public void setTemperature(float v) { this.temperature = v; }
    public String getSystemPrompt() { return systemPrompt; }
    public void setSystemPrompt(String v) { this.systemPrompt = v; }
}
