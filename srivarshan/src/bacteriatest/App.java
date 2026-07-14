package bacteriatest;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

public class App {
    private static final int PORT = 8080;

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("-test")) {
            try {
                runSelfTests();
                System.exit(0);
            } catch (Exception e) {
                System.err.println("TEST FAILURE: " + e.getMessage());
                e.printStackTrace();
                System.exit(1);
            }
        }

        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
            
            // Setup Routing
            server.createContext("/", new Handlers.StaticFileHandler());
            server.createContext("/api/auth/", new Handlers.AuthHandler());
            server.createContext("/api/kits/", new Handlers.KitHandler());
            server.createContext("/api/logs/", new Handlers.TestLogHandler());
            
            // Multi-threaded executor
            server.setExecutor(Executors.newCachedThreadPool());
            
            System.out.println("==================================================");
            System.out.println("   Bacteriological Contamination Tracking Server  ");
            System.out.println("==================================================");
            System.out.println("Running on: http://localhost:" + PORT);
            System.out.println("Default Admin Login: admin / admin123");
            System.out.println("Default Tester Login: tester / tester123");
            System.out.println("Press Ctrl+C to stop the server");
            System.out.println("==================================================");
            
            // Seed check
            Database.getInstance();
            
            server.start();
        } catch (Exception e) {
            System.err.println("Failed to start server: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static void runSelfTests() {
        System.out.println("Running Bacteriological Contamination Kit tests...");
        
        // 1. Test SHA-256 Hashing
        String pass = "myPassword123";
        String hashed = Database.hashPassword(pass);
        String hashedAgain = Database.hashPassword(pass);
        if (!hashed.equals(hashedAgain)) {
            throw new RuntimeException("SHA-256 Hashing is not deterministic!");
        }
        System.out.println("[PASS] SHA-256 Hashing verification");

        // 2. Test JSON Parser Flat Map
        String jsonStr = "{\"id\":\"user_123\",\"username\":\"tester\",\"age\":25}";
        Map<String, String> parsed = JsonParser.parse(jsonStr);
        if (!"user_123".equals(parsed.get("id")) || !"tester".equals(parsed.get("username")) || !"25".equals(parsed.get("age"))) {
            throw new RuntimeException("JSON Map parsing failed! Parsed: " + parsed);
        }
        System.out.println("[PASS] JSON Map parsing verification");

        // 3. Test JSON Parser Array
        String jsonArrayStr = "[{\"id\":\"1\",\"status\":\"OK\"},{\"id\":\"2\",\"status\":\"ERR\"}]";
        List<Map<String, String>> parsedArray = JsonParser.parseArray(jsonArrayStr);
        if (parsedArray.size() != 2 || !"1".equals(parsedArray.get(0).get("id")) || !"ERR".equals(parsedArray.get(1).get("status"))) {
            throw new RuntimeException("JSON Array parsing failed! Parsed: " + parsedArray);
        }
        System.out.println("[PASS] JSON Array parsing verification");

        // 4. Test Database Operations
        Database db = Database.getInstance();
        
        // Verify default seeded admin
        User admin = db.getUserByUsername("admin");
        if (admin == null || !"System Administrator".equals(admin.name) || !"ADMIN".equals(admin.role)) {
            throw new RuntimeException("Seeded admin user not found or incorrect!");
        }
        System.out.println("[PASS] Database seed verification");

        // Test writing user and reload
        String testUsername = "temp_tester_" + System.currentTimeMillis();
        User tempUser = new User("id_temp", testUsername, Database.hashPassword("pw123"), "Temp Tester", "FIELD_TESTER");
        db.addUser(tempUser);
        
        db.load(); // Force reload from disk
        User reloadedUser = db.getUserByUsername(testUsername);
        if (reloadedUser == null || !"Temp Tester".equals(reloadedUser.name)) {
            throw new RuntimeException("User database save/reload failed!");
        }
        System.out.println("[PASS] Database User CRUD & File Persistence verification");
        
        System.out.println("ALL TESTS PASSED SUCCESSFULLY!");
    }
}
