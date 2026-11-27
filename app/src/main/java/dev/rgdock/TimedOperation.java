package dev.rgdock;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Runs blocking third-party operations without allowing them to monopolize RG Dock's action queue. */
final class TimedOperation {
    interface Job { void run() throws Exception; }

    static void run(String name, long timeout, TimeUnit unit, Job job, Runnable cancel) throws Exception {
        FutureTask<Void> task=new FutureTask<>(()->{job.run();return null;});
        Thread worker=new Thread(task,"rgdock-"+name.toLowerCase().replace(' ','-'));
        // A broken vendor socket must never keep the app process alive indefinitely.
        worker.setDaemon(true);worker.start();
        try { task.get(timeout,unit); }
        catch(TimeoutException e) {
            try { cancel.run(); } catch(Throwable ignored) {}
            task.cancel(true);
            throw new SocketTimeoutException(name+" timed out. It may have completed; return to RG Dock and try Connect once.");
        }
        catch(ExecutionException e) {
            Throwable cause=e.getCause();
            if(cause instanceof Exception)throw (Exception)cause;
            if(cause instanceof Error)throw (Error)cause;
            throw new IOException(name+" failed",cause);
        }
        catch(InterruptedException e) {
            try { cancel.run(); } catch(Throwable ignored) {}
            task.cancel(true);Thread.currentThread().interrupt();throw e;
        }
    }

    private TimedOperation() {}
}
