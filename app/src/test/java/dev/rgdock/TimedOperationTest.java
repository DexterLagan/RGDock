package dev.rgdock;

import org.junit.Test;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import static org.junit.Assert.*;

public class TimedOperationTest {
    @Test public void completedOperationReturnsNormally() throws Exception {
        AtomicBoolean ran=new AtomicBoolean();
        TimedOperation.run("Test",1,TimeUnit.SECONDS,()->ran.set(true),()->{});
        assertTrue(ran.get());
    }

    @Test public void timeoutCancelsAndReturnsControl() throws Exception {
        CountDownLatch forever=new CountDownLatch(1);AtomicBoolean cancelled=new AtomicBoolean();
        long started=System.nanoTime();
        try {
            TimedOperation.run("Pairing",60,TimeUnit.MILLISECONDS,forever::await,()->cancelled.set(true));
            fail("Expected timeout");
        } catch(SocketTimeoutException expected) {
            assertTrue(expected.getMessage().contains("try Connect once"));
        }
        assertTrue(cancelled.get());
        assertTrue(TimeUnit.NANOSECONDS.toMillis(System.nanoTime()-started)<2000);
    }

    @Test public void workerFailureIsPropagated() throws Exception {
        IOException failure=new IOException("broken pairing socket");
        try {
            TimedOperation.run("Test",1,TimeUnit.SECONDS,()->{throw failure;},()->{});
            fail("Expected worker failure");
        } catch(IOException actual) { assertSame(failure,actual); }
    }
}
