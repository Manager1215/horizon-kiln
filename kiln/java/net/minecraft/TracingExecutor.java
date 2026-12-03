package net.minecraft;

import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;

/** Kiln's stand-in for {@code TracingExecutor}: an executor that gives a name to the tasks it runs (the name is only for traces). */
public record TracingExecutor(ExecutorService service) implements Executor {
    public Executor forName(String name) {
        return service::execute;
    }

    @Override
    public void execute(Runnable task) {
        service.execute(task);
    }
}
