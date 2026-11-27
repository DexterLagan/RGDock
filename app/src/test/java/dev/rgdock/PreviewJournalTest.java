package dev.rgdock;
import org.junit.Test;
import org.json.JSONObject;
import java.nio.file.Files;
import java.util.concurrent.atomic.*;
import static org.junit.Assert.*;
public class PreviewJournalTest {
    private PreviewJournal journal(AtomicLong clock,PreviewJournal.Restore restore)throws Exception{
        var j=new PreviewJournal(Files.createTempDirectory("rgdock-test").toFile(),clock::get,restore);
        j.write(new JSONObject().put("id","test").put("state","pending").put("before","1920x1200").put("target","3840x2160").put("deadline",5000));return j;
    }
    @Test public void missingConfirmationRestoresExactPreviousSize()throws Exception{
        AtomicLong now=new AtomicLong(0);AtomicReference<String> restored=new AtomicReference<>();var j=journal(now,restored::set);
        assertFalse(j.recoverIfExpired());now.set(5000);assertTrue(j.recoverIfExpired());assertEquals("1920x1200",restored.get());assertEquals("reverted",j.read().getString("state"));
    }
    @Test public void confirmedChangeIsNotRolledBack()throws Exception{
        AtomicLong now=new AtomicLong(4999);AtomicInteger count=new AtomicInteger();var j=journal(now,size->count.incrementAndGet());assertTrue(j.keep("test"));now.set(8000);assertTrue(j.recoverIfExpired());assertEquals(0,count.get());
    }
    @Test public void lateOrStaleConfirmationCannotWin()throws Exception{
        AtomicLong now=new AtomicLong(1000);var j=journal(now,size->{});assertFalse(j.keep("wrong-transaction"));now.set(5000);assertFalse(j.keep("test"));assertTrue(j.recoverIfExpired());assertFalse(j.keep("test"));
    }
    @Test public void failedRestoreRemainsPendingAndCanRetry()throws Exception{
        AtomicLong now=new AtomicLong(5001);AtomicInteger attempts=new AtomicInteger();var j=journal(now,size->{if(attempts.getAndIncrement()==0)throw new Exception("temporary OS error");});
        try{j.recoverIfExpired();fail();}catch(Exception expected){}assertEquals("pending",j.read().getString("state"));assertTrue(j.recoverIfExpired());assertEquals(2,attempts.get());
    }
    @Test public void explicitRevertIsIdempotent()throws Exception{
        AtomicLong now=new AtomicLong(0);AtomicInteger count=new AtomicInteger();var j=journal(now,size->count.incrementAndGet());j.revert();j.revert();assertEquals(1,count.get());
    }
    @Test public void secondProcessInstanceReadsCommittedJournal()throws Exception{
        AtomicLong now=new AtomicLong(2000);var j=journal(now,size->{});var independent=new PreviewJournal(j.dir,now::get,size->{throw new AssertionError("Committed setting must not revert");});assertTrue(j.keep("test"));now.set(9000);assertTrue(independent.recoverIfExpired());
    }
}
