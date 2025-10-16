import org.json.JSONObject;
import org.json.JSONArray;
import java.util.*;

public class Provider {
    private int id;
    private String name;
    private String status;
    private int proxyCount;
    private int health;
    private Random random;
    
    public Provider(int id, String name, String status, int proxyCount, int health) {
        this.id = id;
        this.name = name;
        this.status = status;
        this.proxyCount = proxyCount;
        this.health = health;
        this.random = new Random();
    }
    
    public List<Proxy> fetchProxies(String type, JSONArray countries, int count) {
        List<Proxy> proxies = new ArrayList<>();
        
        if (!"active".equals(status)) {
            return proxies;
        }
        
        for (int i = 0; i < count; i++) {
            String country = getRandomCountry(countries);
            proxies.add(new Proxy(type, country, name));
        }
        
        return proxies;
    }
    
    private String getRandomCountry(JSONArray countries) {
        if (countries.length() > 0) {
            int index = random.nextInt(countries.length());
            return countries.getString(index);
        }
        return "US"; // Default country
    }
    
    public JSONObject toJSON() {
        JSONObject json = new JSONObject();
        json.put("id", id);
        json.put("name", name);
        json.put("status", status);
        json.put("proxyCount", proxyCount);
        json.put("health", health);
        return json;
    }
    
    // Getters
    public int getId() { return id; }
    public String getName() { return name; }
    public String getStatus() { return status; }
    public int getProxyCount() { return proxyCount; }
    public int getHealth() { return health; }
}