package dev.drift.home;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class QueueTest {
    @Test public void sequentialWrap(){
        List<String> entries=Arrays.asList("a","b","c");
        assertEquals("a",QueuePolicy.next(entries,"c",new HashSet<>(),false));
        assertEquals("a",QueuePolicy.next(entries,"gone",new HashSet<>(),false));
    }
    @Test public void shuffleCompletesCycle(){
        List<String> entries=Arrays.asList("a","b","c","d");
        Set<String> seen=new HashSet<>();
        String current="a";
        seen.add(current);
        for(int i=0;i<3;i++){
            String next=QueuePolicy.next(entries,current,seen,true);
            assertTrue(seen.add(next)); current=next;
        }
        assertNotEquals(current,QueuePolicy.next(entries,current,seen,true));
    }
    @Test public void singlePhoto(){
        assertEquals("x",QueuePolicy.next(Collections.singletonList("x"),"x",new HashSet<>(),true));
    }
    @Test public void timer(){
        assertFalse(QueuePolicy.due(9999999,1,0));
        assertFalse(QueuePolicy.due(60000,1,1));
        assertTrue(QueuePolicy.due(60001,1,1));
        assertTrue(QueuePolicy.due(1,9999999,1));
    }
}
