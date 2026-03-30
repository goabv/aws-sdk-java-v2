/*
 * Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License").
 * You may not use this file except in compliance with the License.
 * A copy of the License is located at
 *
 *  http://aws.amazon.com/apache2.0
 *
 * or in the "license" file accompanying this file. This file is distributed
 * on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
 * express or implied. See the License for the specific language governing
 * permissions and limitations under the License.
 */

package software.amazon.awssdk.enhanced.bedrock;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProviderChain;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.ProfileCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.InferenceConfiguration;
import software.amazon.awssdk.services.bedrockruntime.model.StopReason;
import software.amazon.awssdk.services.bedrockruntime.model.SystemContentBlock;

/**
 * Integration tests for {@link BedrockEnhancedClient} that make real calls
 * to the Amazon Bedrock Runtime service.
 *
 * <p>Requires valid AWS credentials with Bedrock access and model access
 * granted for the configured model in us-east-1.
 */
public class BedrockEnhancedClientIntegrationTest {

    private static final Region REGION = Region.US_EAST_1;
    private static final String MODEL_ID = "us.anthropic.claude-haiku-4-5-20251001-v1:0";
    private static final String SEPARATOR = "─────────────────────────────────────────────────";

    private static final AwsCredentialsProviderChain CREDENTIALS_PROVIDER_CHAIN =
        AwsCredentialsProviderChain.of(ProfileCredentialsProvider.builder()
                                                                 .profileName("aws-test-account")
                                                                 .build(),
                                       DefaultCredentialsProvider.create());

    private static BedrockRuntimeClient bedrockRuntimeClient;
    private static BedrockEnhancedClient enhancedClient;

    @BeforeAll
    public static void setUp() {
        System.out.println("\n" + SEPARATOR);
        System.out.println("  Bedrock Enhanced Client - Integration Tests");
        System.out.println("  Model: " + MODEL_ID);
        System.out.println("  Region: " + REGION);
        System.out.println(SEPARATOR);

        bedrockRuntimeClient = BedrockRuntimeClient.builder()
                                                     .region(REGION)
                                                     .credentialsProvider(CREDENTIALS_PROVIDER_CHAIN)
                                                     .build();
        enhancedClient = BedrockEnhancedClient.builder()
                                              .bedrockRuntimeClient(bedrockRuntimeClient)
                                              .pricingProvider(PricingProvider.builtIn())
                                              .build();
        System.out.println("  Client initialized successfully.\n");
    }

    @AfterAll
    public static void tearDown() {
        if (enhancedClient != null) {
            enhancedClient.close();
        }
        if (bedrockRuntimeClient != null) {
            bedrockRuntimeClient.close();
        }
        System.out.println("\n" + SEPARATOR);
        System.out.println("  All integration tests complete.");
        System.out.println(SEPARATOR + "\n");
    }

    @Test
    public void singleTurnConversation_returnsValidResponse() {
        System.out.println("\n[Test] Single-turn conversation");
        System.out.println("  User: What is 2 + 2? Reply with just the number.");

        ChatSession session = enhancedClient.createSession(MODEL_ID);
        ChatResponse response = session.converse("What is 2 + 2? Reply with just the number.");

        System.out.println("  Bedrock: " + response.text());
        System.out.println("  Stop reason: " + response.stopReason());
        System.out.println("  Tokens - input: " + response.turnTokenUsage().inputTokens()
                           + ", output: " + response.turnTokenUsage().outputTokens());
        System.out.println("  Messages in history: " + response.conversationMessageCount());
        CostEstimate cost = session.costEstimate();
        System.out.println("  Cost - input: $" + String.format("%.6f", cost.inputCost())
                           + ", output: $" + String.format("%.6f", cost.outputCost())
                           + ", total: $" + String.format("%.6f", cost.totalCost()));

        assertThat(response).isNotNull();
        assertThat(response.text()).isNotEmpty();
        assertThat(response.text()).contains("4");
        assertThat(response.stopReason()).isEqualTo(StopReason.END_TURN);
        assertThat(response.turnTokenUsage().inputTokens()).isGreaterThan(0);
        assertThat(response.turnTokenUsage().outputTokens()).isGreaterThan(0);
        assertThat(response.conversationMessageCount()).isEqualTo(2);
    }

    @Test
    public void multiTurnConversation_maintainsContext() {
        System.out.println("\n[Test] Multi-turn conversation (context retention)");
        ChatSession session = enhancedClient.createSession(MODEL_ID);


        System.out.println("  User: My name is Abhinav. Remember that.");
        ChatResponse first = session.converse("My name is Abhinav. Remember that and add Goyal as last name when you respond.");
        System.out.println("  Bedrock: " + first.text());
        System.out.println("  Messages in history: " + first.conversationMessageCount());

        assertThat(first).isNotNull();
        assertThat(first.text()).isNotEmpty();
        assertThat(first.conversationMessageCount()).isEqualTo(2);

        System.out.println("  User: What is my name?");
        ChatResponse second = session.converse("What is my name?");
        System.out.println("  Bedrock: " + second.text());
        System.out.println("  Messages in history: " + second.conversationMessageCount());

        assertThat(second).isNotNull();
        assertThat(second.text()).containsIgnoringCase("Abhinav Goyal");
        assertThat(second.conversationMessageCount()).isEqualTo(4);
    }

    @Test
    public void sessionWithSystemPrompt_respectsSystemInstruction() {
        System.out.println("\n[Test] System prompt (calculator mode)");
        System.out.println("  System: You are a calculator. Only respond with numbers, no words.");

        ChatSession session = enhancedClient.createSession(
            CreateSessionRequest.builder()
                                .modelId(MODEL_ID)
                                .addSystemPrompt(SystemContentBlock.fromText(
                                    "You are a calculator. Only respond with numbers, no words."))
                                .inferenceConfig(InferenceConfiguration.builder()
                                                                       .maxTokens(50)
                                                                       .temperature(0.0f)
                                                                       .build())
                                .build());

        System.out.println("  User: What is 10 + 5?");
        ChatResponse response = session.converse("What is 10 + 5?");
        System.out.println("  Bedrock: " + response.text());

        assertThat(response).isNotNull();
        assertThat(response.text()).contains("15");
    }

    @Test
    public void tokenUsageTracking_accumulatesAcrossTurns() {
        System.out.println("\n[Test] Token usage tracking across turns");

        ChatSession session = enhancedClient.createSession(
            CreateSessionRequest.builder()
                                .modelId(MODEL_ID)
                                .inferenceConfig(InferenceConfiguration.builder()
                                                                       .maxTokens(50)
                                                                       .build())
                                .build());

        System.out.println("  User: Say hello.");
        ChatResponse first = session.converse("Say hello.");
        System.out.println("  Bedrock: " + first.text());
        TokenUsageSummary usageAfterFirst = session.tokenUsage();
        System.out.println("  Cumulative tokens - input: " + usageAfterFirst.totalInputTokens()
                           + ", output: " + usageAfterFirst.totalOutputTokens()
                           + ", total: " + usageAfterFirst.totalTokens()
                           + " (turn " + usageAfterFirst.turnCount() + ")");

        assertThat(usageAfterFirst.totalInputTokens()).isGreaterThan(0);
        assertThat(usageAfterFirst.totalOutputTokens()).isGreaterThan(0);
        assertThat(usageAfterFirst.turnCount()).isEqualTo(1);

        System.out.println("  User: Say goodbye.");
        ChatResponse second = session.converse("Say goodbye.");
        System.out.println("  Bedrock: " + second.text());
        TokenUsageSummary usageAfterSecond = session.tokenUsage();
        System.out.println("  Cumulative tokens - input: " + usageAfterSecond.totalInputTokens()
                           + ", output: " + usageAfterSecond.totalOutputTokens()
                           + ", total: " + usageAfterSecond.totalTokens()
                           + " (turn " + usageAfterSecond.turnCount() + ")");
        CostEstimate cost = session.costEstimate();
        System.out.println("  Session cost: $" + String.format("%.6f", cost.totalCost()));

        assertThat(usageAfterSecond.totalInputTokens()).isGreaterThan(usageAfterFirst.totalInputTokens());
        assertThat(usageAfterSecond.totalOutputTokens()).isGreaterThan(usageAfterFirst.totalOutputTokens());
        assertThat(usageAfterSecond.turnCount()).isEqualTo(2);
    }

    @Test
    public void sessionReset_clearsHistoryAndStartsFresh() {
        System.out.println("\n[Test] Session reset (memory wipe)");
        ChatSession session = enhancedClient.createSession(MODEL_ID);

        System.out.println("  User: My secret code is ALPHA-7.");
        ChatResponse preReset = session.converse("My secret code is ALPHA-7.");
        System.out.println("  Bedrock: " + preReset.text());
        System.out.println("  History size: " + session.conversationHistory().size()
                           + ", total tokens: " + session.tokenUsage().totalTokens());

        assertThat(session.conversationHistory()).hasSize(2);
        assertThat(session.tokenUsage().totalTokens()).isGreaterThan(0);

        System.out.println("  >>> Resetting session...");
        session.reset();
        System.out.println("  History size: " + session.conversationHistory().size()
                           + ", total tokens: " + session.tokenUsage().totalTokens());

        assertThat(session.conversationHistory()).isEmpty();
        assertThat(session.tokenUsage().totalTokens()).isEqualTo(0);

        System.out.println("  User: What was my secret code?");
        ChatResponse postReset = session.converse("What was my secret code?");
        System.out.println("  Bedrock: " + postReset.text());

        assertThat(postReset.text()).doesNotContainIgnoringCase("ALPHA-7");
        System.out.println("  Model correctly does NOT remember ALPHA-7 after reset.");
    }
}
