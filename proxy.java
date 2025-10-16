import org.json.JSONObject;
import java.util.Random;

public class Proxy {
    private String ip;
    private int port;
    private String username;
    private String password;
    private String country;
    private String city;
    private String type;
    private String provider;
    private String protocol;
    private int latency;
    private String status; // green, amber, red
    private long lastChecked;
    
    private static final Random random = new Random();
    private static final String[] COUNTRIES = {"US", "GB", "DE", "PK", "CA", "AU", "FR", "JP"};
    private static final String[] CITIES = {"New York", "London", "Berlin", "Karachi", "Toronto", "Sydney", "Paris", "Tokyo"};
    
    public Proxy(String type, String country, String provider) {
        this.ip = generateRandomIP();
        this.port = 8000 + random.nextInt(2000);
        this.username = "user_" + random.nextInt(10000);
        this.password = "pass_" + random.nextInt(10000);
        this.country = country;
        this.city = CITIES[random.nextInt(CITIES.length)];
        this.type = type;
        this.provider = provider;
        this.protocol = random.nextBoolean() ? "http" : "socks5";
        this.lastChecked = System.currentTimeMillis();
        this.status = "pending";
    }
    
    public boolean validate() {
        // Simulate proxy validation
        try {
            Thread.sleep(50 + random.nextInt(100)); // Simulate network delay
            
            this.latency = 20 + random.nextInt(200);
            
            // 80% chance of being valid
            if (random.nextDouble() < 0.8) {
                this.status = "green";
                return true;
            } else {
                this.status = random.nextBoolean() ? "amber" : "red";
                return false;
            }
        } catch (Exception e) {
            this.status = "red";
            return false;
        }
    }
    
    private String generateRandomIP() {
        return "192.168." + random.nextInt(255) + "." + random.nextInt(255);
    }
    
    public JSONObject toJSON() {
        JSONObject json = new JSONObject();
        json.put("ip", ip);
        json.put("port", port);
        json.put("username", username);
        json.put("password", password);
        json.put("country", country);
        json.put("city", city);
        json.put("type", type);
        json.put("provider", provider);
        json.put("protocol", protocol);
        json.put("latency", latency);
        json.put("status", status);
        json.put("lastChecked", lastChecked);
        return json;
    }
    
    // Getters
    public String getIp() { return ip; }
    public String getCountry() { return country; }
    public String getStatus() { return status; }
}