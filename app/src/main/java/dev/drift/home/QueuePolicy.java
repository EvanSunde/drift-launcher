package dev.drift.home;
import java.util.*;

final class QueuePolicy {
    static boolean due(long now, long last, int minutes) {
        return minutes > 0 && (now < last || now - last >= minutes * 60000L);
    }
    static String next(List<String> items, String current, Set<String> seen, boolean shuffle) {
        if (!shuffle || items.size() < 2)
            return items.get((items.indexOf(current)+1)%items.size());
        List<String> pool = new ArrayList<>(items);
        pool.remove(current);
        pool.removeAll(seen);
        if (pool.isEmpty()) {
            seen.clear();
            pool.addAll(items);
            pool.remove(current);
        }
        return pool.get(new Random().nextInt(pool.size()));
    }
}
