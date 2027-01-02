package fun.freechat.service.chat;

import dev.langchain4j.service.TokenStream;
import fun.freechat.service.chat.memory.MemoryBounds.PreparationDeferredException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public abstract sealed class ChatTask<T> permits ChatTask.Sync, ChatTask.Stream {

    final CompletableFuture<T> future = new CompletableFuture<>();
    final CompletableFuture<Void> settlement = new CompletableFuture<>();

    public CompletableFuture<T> future() {
        return future;
    }

    public CompletableFuture<Void> settled() {
        // Observers must not be able to complete/cancel the queue's own settlement signal.
        return settlement.copy();
    }

    abstract void execute();

    public static final class Sync<T> extends ChatTask<T> {
        private final Supplier<T> work;

        public Sync(Supplier<T> work) {
            this.work = work;
        }

        @Override
        void execute() {
            try {
                future.complete(work.get());
            } catch (java.util.concurrent.CancellationException cancelled) {
                log.info("Chat task cancelled before execution: {}", cancelled.getMessage());
                future.completeExceptionally(cancelled);
            } catch (PreparationDeferredException deferred) {
                log.warn("Chat memory preparation deferred", deferred);
                future.completeExceptionally(deferred);
            } catch (Throwable t) {
                log.error("Chat task failed", t);
                future.completeExceptionally(t);
            }
        }
    }

    public static final class Stream extends ChatTask<TokenStream> implements ChatStreamHandle {
        private static final long STREAM_TIMEOUT_MS = 600_000L;

        private final Supplier<TokenStream> streamBuilder;
        private final Runnable onStarted;
        private final Runnable onCancellation;
        private final CountDownLatch cleanupRequested = new CountDownLatch(1);
        private final AtomicBoolean cancelled = new AtomicBoolean();
        private volatile ChatTaskQueue owner;

        public Stream(Supplier<TokenStream> streamBuilder) {
            this(streamBuilder, () -> {}, () -> {});
        }

        Stream(Supplier<TokenStream> streamBuilder, Runnable onStarted, Runnable onCancellation) {
            this.streamBuilder = streamBuilder;
            this.onStarted = onStarted;
            this.onCancellation = onCancellation;
        }

        @Override
        public CompletableFuture<TokenStream> ready() {
            return future.copy();
        }

        void queuedIn(ChatTaskQueue queue) {
            owner = queue;
        }

        @Override
        public void cancel() {
            ChatTaskQueue queue = owner;
            if (queue == null) {
                requestCancellation();
            } else {
                queue.cancel(this);
            }
        }

        boolean isCancelled() {
            return cancelled.get();
        }

        // Request only: never interrupt builder/abort IO or run active cleanup on the caller.
        void requestCancellation() {
            if (cancelled.compareAndSet(false, true)) onCancellation.run();
            cleanupRequested.countDown();
        }

        @Override
        void execute() {
            TokenStream raw = null;
            QueueAwareTokenStream wrapped = null;
            try {
                if (isCancelled()) {
                    future.completeExceptionally(new ChatQueueRejectedException());
                    return;
                }
                onStarted.run();
                raw = streamBuilder.get();
                if (raw == null) {
                    future.complete(null);
                    return;
                }
                // Ready callbacks can run before cleanup, so cancellation must already bar start().
                wrapped = new QueueAwareTokenStream(raw, cleanupRequested, cancelled::get);
                future.complete(wrapped);
                if (!cleanupRequested.await(STREAM_TIMEOUT_MS, TimeUnit.MILLISECONDS)) {
                    requestCancellation();
                }
            } catch (InterruptedException e) {
                log.warn("Chat stream interrupted", e);
                requestCancellation();
                Thread.currentThread().interrupt();
                future.completeExceptionally(new IllegalStateException("Chat stream interrupted"));
            } catch (java.util.concurrent.CancellationException cancelled) {
                log.info("Chat stream cancelled before execution: {}", cancelled.getMessage());
                requestCancellation();
                future.completeExceptionally(cancelled);
            } catch (PreparationDeferredException deferred) {
                log.warn("Chat memory preparation deferred", deferred);
                future.completeExceptionally(deferred);
            } catch (Throwable t) {
                log.error("Chat stream failed", t);
                future.completeExceptionally(new IllegalStateException("Chat stream failed"));
            } finally {
                boolean interrupted = Thread.interrupted();
                try {
                    if (wrapped != null) {
                        wrapped.close();
                    } else if (raw instanceof AutoCloseable closeable) {
                        closeable.close();
                    }
                } catch (Throwable t) {
                    log.error("Chat stream cancellation failed", t);
                    future.completeExceptionally(new IllegalStateException("Chat stream cancellation failed"));
                } finally {
                    if (wrapped != null) {
                        wrapped.awaitTermination();
                    }
                    if (interrupted) {
                        Thread.currentThread().interrupt();
                    }
                }
            }
        }
    }
}
