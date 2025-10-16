import org.json.JSONObject;
import org.json.JSONArray;

public class ProxyRequest {
    private String requestId;
    private int userId;
    private String type;
    private JSONArray countries;
    private int minQuantity;
    private String protocol;
    private String status; // processing, completed, failed
    private int fetched;
    private int checked;
    private int valid;
    private String error;
    private long createdAt;
    private long completedAt;
    
    public ProxyRequest(String requestId, int userId, String type, JSONArray countries, int minQuantity, String protocol) {
        this.requestId = requestId;
        this.userId = userId;
        this.type = type;
        this.countries = countries;
        this.minQuantity = minQuantity;
        this.protocol = protocol;
        this.status = "processing";
        this.fetched = 0;
        this.checked = 0;
        this.valid = 0;
        this.createdAt = System.currentTimeMillis();
    }
    
    public void updateProgress(int fetched, int checked, int valid) {
        this.fetched = fetched;
        this.checked = checked;
        this.valid = valid;
    }
    
    public void complete(int validCount) {
        this.status = "completed";
        this.valid = validCount;
        this.completedAt = System.currentTimeMillis();
    }
    
    public void fail(String error) {
        this.status = "failed";
        this.error = error;
        this.completedAt = System.currentTimeMillis();
    }
    
    public JSONObject toJSON() {
        JSONObject json = new JSONObject();
        json.put("requestId", requestId);
        json.put("status", status);
        json.put("progress", new JSONObject()
            .put("fetched", fetched)
            .put("checked", checked)
            .put("valid", valid)
            .put("minQuantity", minQuantity)
        );
        json.put("type", type);
        json.put("countries", countries);
        json.put("protocol", protocol);
        json.put("createdAt", createdAt);
        
        if (error != null) {
            json.put("error", error);
        }
        if (completedAt > 0) {
            json.put("completedAt", completedAt);
        }
        
        return json;
    }
}