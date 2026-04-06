import java.util.*;

interface EvictionPolicy {
    void access(String key);
    String evict();
}

class LRUPolicy implements EvictionPolicy {
    LinkedHashSet<String> list = new LinkedHashSet<>();

    public void access(String key) {
        list.remove(key);
        list.add(key);
    }

    public String evict() {
        if (list.isEmpty()) return null;
        String oldest = list.iterator().next();
        list.remove(oldest);
        return oldest;
    }
}

class CacheNode {
    String id;
    int capacity;
    Map<String, String> map = new HashMap<>();
    EvictionPolicy policy;

    CacheNode(String id, int capacity, EvictionPolicy policy) {
        this.id = id;
        this.capacity = capacity;
        this.policy = policy;
    }

    String get(String key) {
        if (!map.containsKey(key)) return null;
        policy.access(key);
        return map.get(key);
    }

    void put(String key, String val) {
        if (!map.containsKey(key) && map.size() >= capacity) {
            String oldest = policy.evict();
            if (oldest != null) map.remove(oldest);
        }
        map.put(key, val);
        policy.access(key);
    }
}

interface DistStrategy {
    CacheNode getNode(List<CacheNode> nodes, String key);
}

class ModuloStrategy implements DistStrategy {
    public CacheNode getNode(List<CacheNode> nodes, String key) {
        return nodes.get(Math.abs(key.hashCode()) % nodes.size());
    }
}

class MockDB {
    Map<String, String> db = new HashMap<>();
    
    String get(String key) {
        System.out.println("DB Read: " + key);
        return db.get(key);
    }
    void put(String key, String val) {
        db.put(key, val);
    }
}

class Cache {
    List<CacheNode> nodes;
    DistStrategy strategy;
    MockDB db;

    Cache(List<CacheNode> nodes, DistStrategy strategy, MockDB db) {
        this.nodes = nodes;
        this.strategy = strategy;
        this.db = db;
    }

    String get(String key) {
        CacheNode node = strategy.getNode(nodes, key);
        String val = node.get(key);
        if (val == null) {
            val = db.get(key);
            if (val != null) node.put(key, val);
        } else {
            System.out.println("Cache Hit: [" + key + "] at " + node.id);
        }
        return val;
    }

    void put(String key, String val) {
        db.put(key, val);
        strategy.getNode(nodes, key).put(key, val);
    }
}

public class DistributedCacheDemo {
    public static void main(String[] args) {
        MockDB db = new MockDB();
        List<CacheNode> nodes = Arrays.asList(
            new CacheNode("Node1", 2, new LRUPolicy()),
            new CacheNode("Node2", 2, new LRUPolicy())
        );
        Cache cache = new Cache(nodes, new ModuloStrategy(), db);
        
        System.out.println("Putting: user1");
        cache.put("user1", "Alice");
        
        System.out.println("Getting: user1");
        cache.get("user1"); // DB Read
        
        System.out.println("Getting: user1 again");
        cache.get("user1"); // Cache Hit
    }
}
