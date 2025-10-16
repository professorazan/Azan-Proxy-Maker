import org.json.JSONObject;

public class User {
    private int id;
    private String email;
    private String passwordHash;
    private int credits;
    private long createdAt;
    
    public User(int id, String email, String passwordHash, int credits) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.credits = credits;
        this.createdAt = System.currentTimeMillis();
    }
    
    // Getters
    public int getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public int getCredits() { return credits; }
    public long getCreatedAt() { return createdAt; }
    
    // Credit management
    public void deductCredits(int amount) {
        this.credits = Math.max(0, this.credits - amount);
    }
    
    public void addCredits(int amount) {
        this.credits += amount;
    }
    
    // JSON serialization
    public JSONObject toJSON() {
        JSONObject json = new JSONObject();
        json.put("id", id);
        json.put("email", email);
        json.put("credits", credits);
        json.put("createdAt", createdAt);
        json.put("isAdmin", false);
        return json;
    }
}