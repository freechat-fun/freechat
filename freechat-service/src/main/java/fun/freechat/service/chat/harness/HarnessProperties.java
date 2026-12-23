package fun.freechat.service.chat.harness;

import java.time.Duration;

/** Single source of truth for FreeChat Harness runtime budgets, leases, and streaming behavior. */
public class HarnessProperties {
    private Foreground foreground = new Foreground();
    private Prompt prompt = new Prompt();
    private Task task = new Task();
    private Events events = new Events();
    private Live live = new Live();

    private Duration lease = Duration.ofSeconds(60);
    private Duration renewInterval = Duration.ofSeconds(15);
    private Duration scanInterval = Duration.ofSeconds(10);
    private int dispatchBatchSize = 32;
    private int workersPerNode = 2;

    public Foreground getForeground() {
        return foreground;
    }

    public void setForeground(Foreground foreground) {
        this.foreground = foreground;
    }

    public Prompt getPrompt() {
        return prompt;
    }

    public void setPrompt(Prompt prompt) {
        this.prompt = prompt;
    }

    public Task getTask() {
        return task;
    }

    public void setTask(Task task) {
        this.task = task;
    }

    public Events getEvents() {
        return events;
    }

    public void setEvents(Events events) {
        this.events = events;
    }

    public Live getLive() {
        return live;
    }

    public void setLive(Live live) {
        this.live = live;
    }

    public Duration getLease() {
        return lease;
    }

    public void setLease(Duration lease) {
        this.lease = lease;
    }

    public Duration getRenewInterval() {
        return renewInterval;
    }

    public void setRenewInterval(Duration renewInterval) {
        this.renewInterval = renewInterval;
    }

    public Duration getScanInterval() {
        return scanInterval;
    }

    public void setScanInterval(Duration scanInterval) {
        this.scanInterval = scanInterval;
    }

    public int getDispatchBatchSize() {
        return dispatchBatchSize;
    }

    public void setDispatchBatchSize(int dispatchBatchSize) {
        this.dispatchBatchSize = dispatchBatchSize;
    }

    public int getWorkersPerNode() {
        return workersPerNode;
    }

    public void setWorkersPerNode(int workersPerNode) {
        this.workersPerNode = workersPerNode;
    }

    public static class Foreground {
        /** Decoupled from {@code chat.memory.longTerm.maxToolRounds}. */
        private int maxToolRounds = 10;

        private int maxDispatches = 11;
        private int maxToolCalls = 64;
        private Duration deadline = Duration.ofMinutes(10);
        private boolean asyncModeration = true;

        public int getMaxToolRounds() {
            return maxToolRounds;
        }

        public void setMaxToolRounds(int maxToolRounds) {
            this.maxToolRounds = maxToolRounds;
        }

        public int getMaxDispatches() {
            return maxDispatches;
        }

        public void setMaxDispatches(int maxDispatches) {
            this.maxDispatches = maxDispatches;
        }

        public int getMaxToolCalls() {
            return maxToolCalls;
        }

        public void setMaxToolCalls(int maxToolCalls) {
            this.maxToolCalls = maxToolCalls;
        }

        public Duration getDeadline() {
            return deadline;
        }

        public void setDeadline(Duration deadline) {
            this.deadline = deadline;
        }

        public boolean isAsyncModeration() {
            return asyncModeration;
        }

        public void setAsyncModeration(boolean asyncModeration) {
            this.asyncModeration = asyncModeration;
        }
    }

    public static class Prompt {
        private fun.freechat.service.chat.prompt.PromptCacheMode cacheMode =
                fun.freechat.service.chat.prompt.PromptCacheMode.AUTO;

        public fun.freechat.service.chat.prompt.PromptCacheMode getCacheMode() {
            return cacheMode;
        }

        public void setCacheMode(fun.freechat.service.chat.prompt.PromptCacheMode cacheMode) {
            this.cacheMode = cacheMode;
        }
    }

    public static class Task {
        private int maxSteps = 24;
        private int maxDispatches = 32;
        private int maxToolCalls = 128;
        private Duration deadline = Duration.ofMinutes(15);
        private int maxAttemptsPerStep = 3;
        private boolean useStreamingKeepAlive = true;
        private Duration retryInitialDelay = Duration.ofSeconds(1);
        private Duration retryMaxDelay = Duration.ofSeconds(30);

        public int getMaxSteps() {
            return maxSteps;
        }

        public void setMaxSteps(int maxSteps) {
            this.maxSteps = maxSteps;
        }

        public int getMaxDispatches() {
            return maxDispatches;
        }

        public void setMaxDispatches(int maxDispatches) {
            this.maxDispatches = maxDispatches;
        }

        public int getMaxToolCalls() {
            return maxToolCalls;
        }

        public void setMaxToolCalls(int maxToolCalls) {
            this.maxToolCalls = maxToolCalls;
        }

        public Duration getDeadline() {
            return deadline;
        }

        public void setDeadline(Duration deadline) {
            this.deadline = deadline;
        }

        public int getMaxAttemptsPerStep() {
            return maxAttemptsPerStep;
        }

        public void setMaxAttemptsPerStep(int maxAttemptsPerStep) {
            this.maxAttemptsPerStep = maxAttemptsPerStep;
        }

        public boolean isUseStreamingKeepAlive() {
            return useStreamingKeepAlive;
        }

        public void setUseStreamingKeepAlive(boolean useStreamingKeepAlive) {
            this.useStreamingKeepAlive = useStreamingKeepAlive;
        }

        public Duration getRetryInitialDelay() {
            return retryInitialDelay;
        }

        public void setRetryInitialDelay(Duration retryInitialDelay) {
            this.retryInitialDelay = retryInitialDelay;
        }

        public Duration getRetryMaxDelay() {
            return retryMaxDelay;
        }

        public void setRetryMaxDelay(Duration retryMaxDelay) {
            this.retryMaxDelay = retryMaxDelay;
        }
    }

    public static class Events {
        private Duration deltaCoalesceInterval = Duration.ofMillis(80);
        private int deltaCoalesceBytes = 2048;
        private Duration redisStreamTtl = Duration.ofMinutes(10);
        private int redisStreamMaxLen = 512;
        private Duration retention = Duration.ofDays(7);
        private Duration artifactGracePeriod = Duration.ofHours(24);

        public Duration getDeltaCoalesceInterval() {
            return deltaCoalesceInterval;
        }

        public void setDeltaCoalesceInterval(Duration deltaCoalesceInterval) {
            this.deltaCoalesceInterval = deltaCoalesceInterval;
        }

        public int getDeltaCoalesceBytes() {
            return deltaCoalesceBytes;
        }

        public void setDeltaCoalesceBytes(int deltaCoalesceBytes) {
            this.deltaCoalesceBytes = deltaCoalesceBytes;
        }

        public Duration getRedisStreamTtl() {
            return redisStreamTtl;
        }

        public void setRedisStreamTtl(Duration redisStreamTtl) {
            this.redisStreamTtl = redisStreamTtl;
        }

        public int getRedisStreamMaxLen() {
            return redisStreamMaxLen;
        }

        public void setRedisStreamMaxLen(int redisStreamMaxLen) {
            this.redisStreamMaxLen = redisStreamMaxLen;
        }

        public Duration getRetention() {
            return retention;
        }

        public void setRetention(Duration retention) {
            this.retention = retention;
        }

        public Duration getArtifactGracePeriod() {
            return artifactGracePeriod;
        }

        public void setArtifactGracePeriod(Duration artifactGracePeriod) {
            this.artifactGracePeriod = artifactGracePeriod;
        }
    }

    public static class Live {
        private Duration transcriptFlushInterval = Duration.ofSeconds(5);

        public Duration getTranscriptFlushInterval() {
            return transcriptFlushInterval;
        }

        public void setTranscriptFlushInterval(Duration transcriptFlushInterval) {
            this.transcriptFlushInterval = transcriptFlushInterval;
        }
    }
}
