package bacteriatest;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

public class Database {
    private static final String FILE_PATH = "data/database.json";
    
    private final List<User> users = new ArrayList<>();
    private final List<Kit> kits = new ArrayList<>();
    private final List<TestLog> logs = new ArrayList<>();
    
    private static Database instance;

    private Database() {
        load();
        if (users.isEmpty()) {
            // Seed a default admin user
            users.add(new User("u_admin", "admin", hashPassword("admin123"), "System Administrator", "ADMIN"));
            // Seed a default tester user
            users.add(new User("u_tester", "tester", hashPassword("tester123"), "John Tester", "FIELD_TESTER"));
            save();
        }
    }

    public static synchronized Database getInstance() {
        if (instance == null) {
            instance = new Database();
        }
        return instance;
    }

    public static String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception ex) {
            throw new RuntimeException("Error hashing password", ex);
        }
    }

    // Load data from file
    public synchronized void load() {
        users.clear();
        kits.clear();
        logs.clear();
        
        File file = new File(FILE_PATH);
        if (!file.exists()) {
            return;
        }

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            String content = sb.toString().trim();
            if (content.isEmpty()) return;

            Map<String, String> dbMap = JsonParser.parse(content);
            
            // Parse users
            if (dbMap.containsKey("users")) {
                List<Map<String, String>> usersList = JsonParser.parseArray(dbMap.get("users"));
                for (Map<String, String> m : usersList) {
                    users.add(User.fromMap(m));
                }
            }
            
            // Parse kits
            if (dbMap.containsKey("kits")) {
                List<Map<String, String>> kitsList = JsonParser.parseArray(dbMap.get("kits"));
                for (Map<String, String> m : kitsList) {
                    kits.add(Kit.fromMap(m));
                }
            }
            
            // Parse logs
            if (dbMap.containsKey("logs")) {
                List<Map<String, String>> logsList = JsonParser.parseArray(dbMap.get("logs"));
                for (Map<String, String> m : logsList) {
                    logs.add(TestLog.fromMap(m));
                }
            }
        } catch (Exception e) {
            System.err.println("Error loading database: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Save data to file
    public synchronized void save() {
        try {
            File file = new File(FILE_PATH);
            File dir = file.getParentFile();
            if (dir != null && !dir.exists()) {
                dir.mkdirs();
            }

            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            
            // Serialize users
            sb.append("  \"users\": [\n");
            for (int i = 0; i < users.size(); i++) {
                sb.append("    ").append(users.get(i).toJson());
                if (i < users.size() - 1) sb.append(",");
                sb.append("\n");
            }
            sb.append("  ],\n");
            
            // Serialize kits
            sb.append("  \"kits\": [\n");
            for (int i = 0; i < kits.size(); i++) {
                sb.append("    ").append(kits.get(i).toJson());
                if (i < kits.size() - 1) sb.append(",");
                sb.append("\n");
            }
            sb.append("  ],\n");
            
            // Serialize logs
            sb.append("  \"logs\": [\n");
            for (int i = 0; i < logs.size(); i++) {
                sb.append("    ").append(logs.get(i).toJson());
                if (i < logs.size() - 1) sb.append(",");
                sb.append("\n");
            }
            sb.append("  ]\n");
            
            sb.append("}");

            try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
                writer.write(sb.toString());
            }
        } catch (Exception e) {
            System.err.println("Error saving database: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Users CRUD
    public synchronized List<User> getUsers() {
        return new ArrayList<>(users);
    }

    public synchronized User getUserByUsername(String username) {
        for (User u : users) {
            if (u.username.equalsIgnoreCase(username)) {
                return u;
            }
        }
        return null;
    }

    public synchronized void addUser(User user) {
        users.add(user);
        save();
    }

    // Kits CRUD
    public synchronized List<Kit> getKits() {
        return new ArrayList<>(kits);
    }

    public synchronized Kit getKitBySerialNumber(String serialNumber) {
        for (Kit k : kits) {
            if (k.serialNumber.equalsIgnoreCase(serialNumber)) {
                return k;
            }
        }
        return null;
    }

    public synchronized void addKit(Kit kit) {
        kits.add(kit);
        save();
    }

    public synchronized void updateKit(Kit updatedKit) {
        for (int i = 0; i < kits.size(); i++) {
            if (kits.get(i).serialNumber.equalsIgnoreCase(updatedKit.serialNumber)) {
                kits.set(i, updatedKit);
                save();
                return;
            }
        }
    }

    // Logs CRUD
    public synchronized List<TestLog> getLogs() {
        return new ArrayList<>(logs);
    }

    public synchronized void addLog(TestLog log) {
        logs.add(log);
        save();
    }
}
