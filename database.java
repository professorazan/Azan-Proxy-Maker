import org.json.JSONObject;
import org.json.JSONArray;
import java.util.*;
import java.security.MessageDigest;
import java.util.concurrent.ConcurrentHashMap;

public class Database {
    private Map<Integer, User> users;
    private Map<String, String> sessions; // token -> userId
    private Map<String, ProxyRequest> proxyRequests;
    private Map<Integer, List<Proxy>> userProxies;
    private List<Provider> providers;
    private List<JSONObject> auditLogs;
    private int nextUserId = 1;
    private int nextRequestId = 1;
    
    public Database() {
        users = new ConcurrentHashMap<>();
        sessions = new ConcurrentHashMap<>();
        proxyRequests = new ConcurrentHashMap<>();
        userProxies = new ConcurrentHashMap<>();
        providers = new ArrayList<>();
        auditLogs = Collections.synchronizedList(new ArrayList<>());
    }
    
    public void initialize() {
        // Initialize with some demo data
        initializeProviders();
        initializeDemoUsers();
        
        addAuditLog("SYSTEM", "Database initialized", "INFO");
        System.out.println("📊 Database initialized with " + users.size() + " users and " + providers.size() + " providers");
    }
    
    private void initializeProviders() {
        providers.add(new Provider(1, "Provider A", "active", 15000, 99));
        providers.add(new Provider(2, "Provider B", "active", 12000, 95));
        providers.add(new Provider(3, "Provider C", "maintenance", 8000, 0));
    }
    
    private void initializeDemoUsers() {
        registerUser("user@example.com", "password123");
        registerUser("test@company.com", "test123");
    }
    
    // User management
    public User registerUser(String email, String password) {
        // Check if user already exists
        for (User user : users.values()) {
            if (user.getEmail().equalsIgnoreCase(email)) {
                return null;
            }
        }
        
        User user = new User(nextUserId++, email, hashPassword(password), 100); // Start with 100 credits
        users.put(user.getId(), user);
        
        addAuditLog("REGISTER", "New user registered: " + email, "INFO");
        return user;
    }
    
    public User authenticateUser(String email, String password) {
        for (User user : users.values()) {
            if (user.getEmail().equalsIgnoreCase(email) && 
                user.getPasswordHash().equals(hashPassword(password))) {
                addAuditLog("LOGIN", "User logged in: " + email, "INFO");
                return user;
            }
        }
        return null;
    }
    
    // Session management
    public String createUserSession(int userId) {
        String token = "user_token_" + UUID.randomUUID().toString();
        sessions.put(token, String.valueOf(userId));
        return token;
    }
    
    public String createAdminSession() {
        String token = "admin_token_" + UUID.randomUUID().toString();
        sessions.put(token, "admin");
        return token;
    }
    
    public boolean validateToken(String token) {
        return sessions.containsKey(token);
    }
    
    public boolean isAdminToken(String token) {
        return "admin".equals(sessions.get(token));
    }
    
    public User getUserByToken(String token) {
        String userIdStr = sessions.get(token);
        if (userIdStr != null && !userIdStr.equals("admin")) {
            int userId = Integer.parseInt(userIdStr);
            return users.get(userId);
        }
        return null;
    }
    
    public JSONObject getAdminUserData() {
        JSONObject admin = new JSONObject();
        admin.put("email", "admin@azanproxy.com");
        admin.put("isAdmin", true);
        admin.put("credits", 9999);
        return admin;
    }
    
    // Proxy request management
    public String createProxyRequest(int userId, String type, JSONArray countries, int minQuantity, String protocol) {
        String requestId = "req_" + nextRequestId++ + "_" + System.currentTimeMillis();
        
        ProxyRequest request = new ProxyRequest(requestId, userId, type, countries, minQuantity, protocol);
        proxyRequests.put(requestId, request);
        
        addAuditLog("PROXY_REQUEST", "User " + userId + " requested " + minQuantity + " " + type + " proxies", "INFO");
        return requestId;
    }
    
    public void updateRequestProgress(String requestId, int fetched, int checked, int valid) {
        ProxyRequest request = proxyRequests.get(requestId);
        if (request != null) {
            request.updateProgress(fetched, checked, valid);
        }
    }
    
    public void completeProxyRequest(String requestId, int validCount) {
        ProxyRequest request = proxyRequests.get(requestId);
        if (request != null) {
            request.complete(validCount);
            addAuditLog("PROXY_REQUEST_COMPLETE", "Request " + requestId + " completed with " + validCount + " proxies", "SUCCESS");
        }
    }
    
    public void failProxyRequest(String requestId, String error) {
        ProxyRequest request = proxyRequests.get(requestId);
        if (request != null) {
            request.fail(error);
            addAuditLog("PROXY_REQUEST_FAILED", "Request " + requestId + " failed: " + error, "ERROR");
        }
    }
    
    public JSONObject getRequestProgress(String requestId) {
        ProxyRequest request = proxyRequests.get(requestId);
        if (request != null) {
            return request.toJSON();
        }
        return new JSONObject().put("error", "Request not found");
    }
    
    // Proxy management
    public void saveUserProxies(int userId, List<Proxy> proxies) {
        userProxies.putIfAbsent(userId, new ArrayList<>());
        userProxies.get(userId).addAll(proxies);
    }
    
    public List<Proxy> getUserProxies(int userId) {
        return userProxies.getOrDefault(userId, new ArrayList<>());
    }
    
    // Credit management
    public void deductCredits(int userId, int amount) {
        User user = users.get(userId);
        if (user != null) {
            user.deductCredits(amount);
            addAuditLog("CREDITS_DEDUCTED", "User " + user.getEmail() + " deducted " + amount + " credits", "INFO");
        }
    }
    
    public void addCredits(int userId, int amount) {
        User user = users.get(userId);
        if (user != null) {
            user.addCredits(amount);
            addAuditLog("CREDITS_ADDED", "User " + user.getEmail() + " added " + amount + " credits", "INFO");
        }
    }
    
    // Provider management
    public List<Provider> getActiveProviders() {
        List<Provider> active = new ArrayList<>();
        for (Provider provider : providers) {
            if ("active".equals(provider.getStatus())) {
                active.add(provider);
            }
        }
        return active;
    }
    
    public List<Provider> getAllProviders() {
        return new ArrayList<>(providers);
    }
    
    // User management for admin
    public List<User> getAllUsers() {
        return new ArrayList<>(users.values());
    }
    
    // Admin stats
    public JSONObject getAdminStats() {
        JSONObject stats = new JSONObject();
        stats.put("totalUsers", users.size());
        
        int totalProxies = 0;
        for (List<Proxy> proxyList : userProxies.values()) {
            totalProxies += proxyList.size();
        }
        stats.put("totalProxies", totalProxies);
        
        // Calculate provider health
        double health = providers.stream()
            .filter(p -> "active".equals(p.getStatus()))
            .mapToInt(Provider::getHealth)
            .average()
            .orElse(0.0);
        stats.put("providerHealth", Math.round(health));
        
        stats.put("systemStatus", "online");
        stats.put("activeRequests", proxyRequests.size());
        
        return stats;
    }
    
    // Audit logs
    public void addAuditLog(String action, String details, String level) {
        JSONObject log = new JSONObject();
        log.put("timestamp", System.currentTimeMillis());
        log.put("action", action);
        log.put("details", details);
        log.put("level", level);
        auditLogs.add(log);
        
        // Keep only last 1000 logs
        if (auditLogs.size() > 1000) {
            auditLogs.remove(0);
        }
    }
    
    public JSONArray getAuditLogs() {
        JSONArray logsArray = new JSONArray();
        for (JSONObject log : auditLogs) {
            logsArray.put(log);
        }
        return logsArray;
    }
    
    // Utility methods
    private String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return password; // Fallback for demo
        }
    }
}