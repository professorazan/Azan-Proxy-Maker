import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONObject;
import org.json.JSONArray;

public class Server {
    private static final int PORT = 8080;
    private static Database database;
    
    public static void main(String[] args) throws IOException {
        database = new Database();
        database.initialize();
        
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        
        // API endpoints
        server.createContext("/api/login", new LoginHandler());
        server.createContext("/api/register", new RegisterHandler());
        server.createContext("/api/request-proxies", new ProxyRequestHandler());
        server.createContext("/api/request-status", new RequestStatusHandler());
        server.createContext("/api/my-proxies", new MyProxiesHandler());
        server.createContext("/api/billing/purchase", new BillingHandler());
        server.createContext("/api/admin/stats", new AdminStatsHandler());
        server.createContext("/api/admin/providers", new AdminProvidersHandler());
        server.createContext("/api/admin/users", new AdminUsersHandler());
        server.createContext("/api/admin/logs", new AdminLogsHandler());
        
        // Serve static files
        server.createContext("/", new StaticFileHandler());
        
        server.setExecutor(null);
        server.start();
        
        System.out.println("✅ Azan Proxy Maker Server running on http://localhost:" + PORT);
        System.out.println("📧 Admin Login: AzanKhan07 / MalikAzan7");
        System.out.println("👤 Regular users can register or use any credentials");
    }
    
    // Utility methods
    private static String readRequestBody(HttpExchange exchange) throws IOException {
        InputStream is = exchange.getRequestBody();
        BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) {
            sb.append(line);
        }
        br.close();
        return sb.toString();
    }
    
    private static void sendResponse(HttpExchange exchange, String response, int statusCode) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");
        
        if ("OPTIONS".equals(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }
        
        byte[] responseBytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, responseBytes.length);
        OutputStream os = exchange.getResponseBody();
        os.write(responseBytes);
        os.close();
    }
    
    private static String getTokenFromHeader(HttpExchange exchange) {
        List<String> authHeaders = exchange.getRequestHeaders().get("Authorization");
        if (authHeaders != null && !authHeaders.isEmpty()) {
            String authHeader = authHeaders.get(0);
            if (authHeader.startsWith("Bearer ")) {
                return authHeader.substring(7);
            }
        }
        return null;
    }
    
    // Login Handler
    static class LoginHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, "", 200);
                return;
            }
            
            if (!"POST".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
                return;
            }
            
            try {
                String requestBody = readRequestBody(exchange);
                JSONObject json = new JSONObject(requestBody);
                String email = json.getString("email");
                String password = json.getString("password");
                
                // Check for admin credentials
                if ("AzanKhan07".equals(email) && "MalikAzan7".equals(password)) {
                    String token = database.createAdminSession();
                    JSONObject response = new JSONObject();
                    response.put("token", token);
                    response.put("user", database.getAdminUserData());
                    sendResponse(exchange, response.toString(), 200);
                    return;
                }
                
                // Regular user login
                User user = database.authenticateUser(email, password);
                if (user != null) {
                    String token = database.createUserSession(user.getId());
                    JSONObject response = new JSONObject();
                    response.put("token", token);
                    response.put("user", user.toJSON());
                    sendResponse(exchange, response.toString(), 200);
                } else {
                    sendResponse(exchange, "{\"error\":\"Invalid credentials\"}", 401);
                }
            } catch (Exception e) {
                sendResponse(exchange, "{\"error\":\"Login failed: " + e.getMessage() + "\"}", 400);
            }
        }
    }
    
    // Register Handler
    static class RegisterHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, "", 200);
                return;
            }
            
            if (!"POST".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
                return;
            }
            
            try {
                String requestBody = readRequestBody(exchange);
                JSONObject json = new JSONObject(requestBody);
                String email = json.getString("email");
                String password = json.getString("password");
                
                User user = database.registerUser(email, password);
                if (user != null) {
                    String token = database.createUserSession(user.getId());
                    JSONObject response = new JSONObject();
                    response.put("token", token);
                    response.put("user", user.toJSON());
                    sendResponse(exchange, response.toString(), 201);
                } else {
                    sendResponse(exchange, "{\"error\":\"User already exists\"}", 409);
                }
            } catch (Exception e) {
                sendResponse(exchange, "{\"error\":\"Registration failed: " + e.getMessage() + "\"}", 400);
            }
        }
    }
    
    // Proxy Request Handler
    static class ProxyRequestHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, "", 200);
                return;
            }
            
            if (!"POST".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
                return;
            }
            
            String token = getTokenFromHeader(exchange);
            if (token == null || !database.validateToken(token)) {
                sendResponse(exchange, "{\"error\":\"Unauthorized\"}", 401);
                return;
            }
            
            try {
                String requestBody = readRequestBody(exchange);
                JSONObject json = new JSONObject(requestBody);
                
                String type = json.getString("type");
                JSONArray countries = json.getJSONArray("countries");
                int minQuantity = json.getInt("minQuantity");
                String protocol = json.optString("protocol", "http");
                
                // Check user credits
                User user = database.getUserByToken(token);
                if (user.getCredits() < minQuantity) {
                    sendResponse(exchange, "{\"error\":\"Insufficient credits\"}", 402);
                    return;
                }
                
                // Create proxy request
                String requestId = database.createProxyRequest(user.getId(), type, countries, minQuantity, protocol);
                
                JSONObject response = new JSONObject();
                response.put("requestId", requestId);
                response.put("status", "processing");
                response.put("message", "Proxy request queued successfully");
                
                // Start processing in background
                new Thread(() -> {
                    processProxyRequest(requestId, user.getId(), type, countries, minQuantity, protocol);
                }).start();
                
                sendResponse(exchange, response.toString(), 202);
            } catch (Exception e) {
                sendResponse(exchange, "{\"error\":\"Request failed: " + e.getMessage() + "\"}", 400);
            }
        }
        
        private void processProxyRequest(String requestId, int userId, String type, JSONArray countries, int minQuantity, String protocol) {
            try {
                // Simulate fetching from providers
                List<Proxy> fetchedProxies = new ArrayList<>();
                int totalNeeded = minQuantity;
                
                // Fetch from multiple providers
                for (Provider provider : database.getActiveProviders()) {
                    if (fetchedProxies.size() >= totalNeeded * 2) break; // Fetch extra for validation
                    
                    List<Proxy> providerProxies = provider.fetchProxies(type, countries, totalNeeded * 2);
                    fetchedProxies.addAll(providerProxies);
                    
                    database.updateRequestProgress(requestId, fetchedProxies.size(), 0, 0);
                    Thread.sleep(1000); // Simulate API delay
                }
                
                // Validate proxies
                List<Proxy> validProxies = new ArrayList<>();
                for (int i = 0; i < fetchedProxies.size(); i++) {
                    Proxy proxy = fetchedProxies.get(i);
                    boolean isValid = proxy.validate();
                    
                    if (isValid) {
                        validProxies.add(proxy);
                    }
                    
                    database.updateRequestProgress(requestId, fetchedProxies.size(), i + 1, validProxies.size());
                    
                    if (validProxies.size() >= minQuantity) {
                        break; // We have enough valid proxies
                    }
                    
                    Thread.sleep(100); // Simulate validation delay
                }
                
                // Save valid proxies to user
                if (!validProxies.isEmpty()) {
                    database.saveUserProxies(userId, validProxies);
                    database.deductCredits(userId, minQuantity);
                }
                
                // Mark request as completed
                database.completeProxyRequest(requestId, validProxies.size());
                
            } catch (Exception e) {
                database.failProxyRequest(requestId, e.getMessage());
            }
        }
    }
    
    // Request Status Handler
    static class RequestStatusHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
                return;
            }
            
            String token = getTokenFromHeader(exchange);
            if (token == null || !database.validateToken(token)) {
                sendResponse(exchange, "{\"error\":\"Unauthorized\"}", 401);
                return;
            }
            
            try {
                String query = exchange.getRequestURI().getQuery();
                String requestId = getParamFromQuery(query, "requestId");
                
                if (requestId == null) {
                    sendResponse(exchange, "{\"error\":\"Missing requestId\"}", 400);
                    return;
                }
                
                JSONObject progress = database.getRequestProgress(requestId);
                sendResponse(exchange, progress.toString(), 200);
            } catch (Exception e) {
                sendResponse(exchange, "{\"error\":\"Failed to get status: " + e.getMessage() + "\"}", 400);
            }
        }
        
        private String getParamFromQuery(String query, String paramName) {
            if (query == null) return null;
            String[] pairs = query.split("&");
            for (String pair : pairs) {
                String[] keyValue = pair.split("=");
                if (keyValue.length == 2 && keyValue[0].equals(paramName)) {
                    return keyValue[1];
                }
            }
            return null;
        }
    }
    
    // My Proxies Handler
    static class MyProxiesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
                return;
            }
            
            String token = getTokenFromHeader(exchange);
            if (token == null || !database.validateToken(token)) {
                sendResponse(exchange, "{\"error\":\"Unauthorized\"}", 401);
                return;
            }
            
            try {
                User user = database.getUserByToken(token);
                List<Proxy> proxies = database.getUserProxies(user.getId());
                
                JSONArray proxiesArray = new JSONArray();
                for (Proxy proxy : proxies) {
                    proxiesArray.put(proxy.toJSON());
                }
                
                JSONObject response = new JSONObject();
                response.put("proxies", proxiesArray);
                response.put("count", proxies.size());
                
                sendResponse(exchange, response.toString(), 200);
            } catch (Exception e) {
                sendResponse(exchange, "{\"error\":\"Failed to get proxies: " + e.getMessage() + "\"}", 400);
            }
        }
    }
    
    // Billing Handler
    static class BillingHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, "", 200);
                return;
            }
            
            if (!"POST".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
                return;
            }
            
            String token = getTokenFromHeader(exchange);
            if (token == null || !database.validateToken(token)) {
                sendResponse(exchange, "{\"error\":\"Unauthorized\"}", 401);
                return;
            }
            
            try {
                String requestBody = readRequestBody(exchange);
                JSONObject json = new JSONObject(requestBody);
                int credits = json.getInt("credits");
                
                User user = database.getUserByToken(token);
                database.addCredits(user.getId(), credits);
                
                JSONObject response = new JSONObject();
                response.put("success", true);
                response.put("newBalance", user.getCredits() + credits);
                response.put("message", "Credits purchased successfully");
                
                sendResponse(exchange, response.toString(), 200);
            } catch (Exception e) {
                sendResponse(exchange, "{\"error\":\"Purchase failed: " + e.getMessage() + "\"}", 400);
            }
        }
    }
    
    // Admin Stats Handler
    static class AdminStatsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
                return;
            }
            
            String token = getTokenFromHeader(exchange);
            if (token == null || !database.isAdminToken(token)) {
                sendResponse(exchange, "{\"error\":\"Unauthorized\"}", 401);
                return;
            }
            
            try {
                JSONObject stats = database.getAdminStats();
                sendResponse(exchange, stats.toString(), 200);
            } catch (Exception e) {
                sendResponse(exchange, "{\"error\":\"Failed to get stats: " + e.getMessage() + "\"}", 400);
            }
        }
    }
    
    // Admin Providers Handler
    static class AdminProvidersHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
                return;
            }
            
            String token = getTokenFromHeader(exchange);
            if (token == null || !database.isAdminToken(token)) {
                sendResponse(exchange, "{\"error\":\"Unauthorized\"}", 401);
                return;
            }
            
            try {
                List<Provider> providers = database.getAllProviders();
                JSONArray providersArray = new JSONArray();
                for (Provider provider : providers) {
                    providersArray.put(provider.toJSON());
                }
                
                JSONObject response = new JSONObject();
                response.put("providers", providersArray);
                
                sendResponse(exchange, response.toString(), 200);
            } catch (Exception e) {
                sendResponse(exchange, "{\"error\":\"Failed to get providers: " + e.getMessage() + "\"}", 400);
            }
        }
    }
    
    // Admin Users Handler
    static class AdminUsersHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
                return;
            }
            
            String token = getTokenFromHeader(exchange);
            if (token == null || !database.isAdminToken(token)) {
                sendResponse(exchange, "{\"error\":\"Unauthorized\"}", 401);
                return;
            }
            
            try {
                List<User> users = database.getAllUsers();
                JSONArray usersArray = new JSONArray();
                for (User user : users) {
                    usersArray.put(user.toJSON());
                