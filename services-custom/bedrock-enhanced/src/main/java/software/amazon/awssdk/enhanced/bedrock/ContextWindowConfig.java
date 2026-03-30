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

import java.time.Duration;
import software.amazon.awssdk.annotations.SdkPublicApi;
import software.amazon.awssdk.utils.ToString;
import software.amazon.awssdk.utils.Validate;

/**
 * Configuration for conversation context window management.
 *
 * <p>Two overflow policies control what happens when the context window cap is reached:
 * <ul>
 *     <li>{@link OverflowPolicy#TRIM} (default) — automatically reduces the context
 *         using the configured {@link TrimStrategy}.</li>
 *     <li>{@link OverflowPolicy#REJECT} — throws {@link ContextWindowExceededException},
 *         giving the caller full control.</li>
 * </ul>
 *
 * <p>Four trim strategies are available (only used when overflow policy is TRIM):
 * <ul>
 *     <li>{@link TrimStrategy#SLIDING_WINDOW} — drops oldest user/assistant pairs</li>
 *     <li>{@link TrimStrategy#DROP_OLDEST_KEEP_LAST} — keeps only the latest message</li>
 *     <li>{@link TrimStrategy#SUMMARIZE} — when the cap is reached, summarizes all older
 *         messages into a single context message via the model, then continues</li>
 *     <li>{@link TrimStrategy#CHUNKED} — groups messages into fixed-size chunks and
 *         retains the most recent N chunks (configurable via {@code retainedChunks})</li>
 * </ul>
 *
 * <p>A time-based {@code maxAge} can be set to expire messages older than a duration,
 * independent of token/message limits. Expired messages are removed before each turn.
 */
@SdkPublicApi
public final class ContextWindowConfig {

    private static final int DEFAULT_MAX_TOKENS = 4096;
    private static final int DEFAULT_MAX_MESSAGES = 100;
    private static final int DEFAULT_CHUNK_SIZE = 10;
    private static final int DEFAULT_RETAINED_CHUNKS = 1;
    private static final TrimStrategy DEFAULT_TRIM_STRATEGY = TrimStrategy.SLIDING_WINDOW;
    private static final OverflowPolicy DEFAULT_OVERFLOW_POLICY = OverflowPolicy.TRIM;

    private final int maxTokens;
    private final int maxMessages;
    private final TrimStrategy trimStrategy;
    private final OverflowPolicy overflowPolicy;
    private final int chunkSize;
    private final int retainedChunks;
    private final Duration maxAge;

    private ContextWindowConfig(Builder builder) {
        this.maxTokens = Validate.isPositive(builder.maxTokens, "maxTokens");
        this.maxMessages = Validate.isPositive(builder.maxMessages, "maxMessages");
        this.trimStrategy = Validate.paramNotNull(builder.trimStrategy, "trimStrategy");
        this.overflowPolicy = Validate.paramNotNull(builder.overflowPolicy, "overflowPolicy");
        this.chunkSize = Validate.isPositive(builder.chunkSize, "chunkSize");
        this.retainedChunks = Validate.isPositive(builder.retainedChunks, "retainedChunks");
        this.maxAge = builder.maxAge;
    }

    /**
     * Maximum estimated tokens allowed in the context window before trimming or rejection.
     */
    public int maxTokens() {
        return maxTokens;
    }

    /**
     * Maximum number of messages to retain in the conversation history.
     */
    public int maxMessages() {
        return maxMessages;
    }

    /**
     * The strategy used to reduce context when the cap is reached (only applies
     * when overflow policy is {@link OverflowPolicy#TRIM}).
     */
    public TrimStrategy trimStrategy() {
        return trimStrategy;
    }

    /**
     * The policy applied when the context window cap is reached.
     */
    public OverflowPolicy overflowPolicy() {
        return overflowPolicy;
    }

    /**
     * Number of messages per chunk when using {@link TrimStrategy#CHUNKED}.
     * Defaults to 10.
     */
    public int chunkSize() {
        return chunkSize;
    }

    /**
     * Number of most recent chunks to retain when using {@link TrimStrategy#CHUNKED}.
     * Defaults to 1. For example, with chunkSize=10 and retainedChunks=3, the most
     * recent 30 messages are kept.
     */
    public int retainedChunks() {
        return retainedChunks;
    }

    /**
     * Optional maximum age for messages. Messages older than this duration are
     * removed before each conversation turn, regardless of token or message limits.
     * Returns {@code null} if no time-based expiry is configured.
     */
    public Duration maxAge() {
        return maxAge;
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public String toString() {
        return ToString.builder("ContextWindowConfig")
                       .add("maxTokens", maxTokens)
                       .add("maxMessages", maxMessages)
                       .add("trimStrategy", trimStrategy)
                       .add("overflowPolicy", overflowPolicy)
                       .add("chunkSize", chunkSize)
                       .add("retainedChunks", retainedChunks)
                       .add("maxAge", maxAge)
                       .build();
    }

    /**
     * Strategy for reducing conversation history when the context window cap is reached.
     */
    public enum TrimStrategy {
        /**
         * Removes the oldest user/assistant message pairs first, keeping the most
         * recent messages. This is the default strategy.
         */
        SLIDING_WINDOW,

        /**
         * Drops all messages except the latest message when the cap is reached.
         */
        DROP_OLDEST_KEEP_LAST,

        /**
         * When the context window cap is reached, summarizes all older messages into
         * a single assistant message using the model. The summary replaces the older
         * messages, preserving semantic context while freeing token space. Only
         * triggered when {@code maxTokens} or {@code maxMessages} is hit.
         */
        SUMMARIZE,

        /**
         * Groups messages into fixed-size chunks of {@code chunkSize} messages each.
         * When the cap is reached, only the most recent {@code retainedChunks} chunks
         * are kept. For example, with chunkSize=10 and retainedChunks=2, the last 20
         * messages are retained and everything older is dropped.
         */
        CHUNKED
    }

    /**
     * Policy for handling context window overflow.
     */
    public enum OverflowPolicy {
        /**
         * Automatically reduce context using the configured {@link TrimStrategy}.
         * This is the default.
         */
        TRIM,

        /**
         * Reject the conversation turn by throwing {@link ContextWindowExceededException}.
         * No messages are removed. The caller decides how to handle the overflow.
         */
        REJECT
    }

    public static final class Builder {
        private int maxTokens = DEFAULT_MAX_TOKENS;
        private int maxMessages = DEFAULT_MAX_MESSAGES;
        private TrimStrategy trimStrategy = DEFAULT_TRIM_STRATEGY;
        private OverflowPolicy overflowPolicy = DEFAULT_OVERFLOW_POLICY;
        private int chunkSize = DEFAULT_CHUNK_SIZE;
        private int retainedChunks = DEFAULT_RETAINED_CHUNKS;
        private Duration maxAge;

        private Builder() {
        }

        public Builder maxTokens(int maxTokens) {
            this.maxTokens = maxTokens;
            return this;
        }

        public Builder maxMessages(int maxMessages) {
            this.maxMessages = maxMessages;
            return this;
        }

        public Builder trimStrategy(TrimStrategy trimStrategy) {
            this.trimStrategy = trimStrategy;
            return this;
        }

        public Builder overflowPolicy(OverflowPolicy overflowPolicy) {
            this.overflowPolicy = overflowPolicy;
            return this;
        }

        /**
         * Sets the number of messages per chunk for {@link TrimStrategy#CHUNKED}.
         * Defaults to 10.
         */
        public Builder chunkSize(int chunkSize) {
            this.chunkSize = chunkSize;
            return this;
        }

        /**
         * Sets the number of most recent chunks to retain for {@link TrimStrategy#CHUNKED}.
         * Defaults to 1.
         */
        public Builder retainedChunks(int retainedChunks) {
            this.retainedChunks = retainedChunks;
            return this;
        }

        /**
         * Sets the maximum age for messages. Messages older than this duration are
         * removed before each conversation turn. Set to {@code null} to disable
         * time-based expiry (the default).
         */
        public Builder maxAge(Duration maxAge) {
            this.maxAge = maxAge;
            return this;
        }

        public ContextWindowConfig build() {
            return new ContextWindowConfig(this);
        }
    }
}
