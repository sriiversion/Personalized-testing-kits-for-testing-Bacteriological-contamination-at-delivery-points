package bacteriatest;

import java.util.Map;

public class Models {
    // Wrapper class container for all domain structures
}

class User {
    public String id;
    public String username;
    public String hashedPassword;
    public String name;
    public String role; // "ADMIN", "FIELD_TESTER"

    public User() {}

    public User(String id, String username, String hashedPassword, String name, String role) {
        this.id = id;
        this.username = username;
        this.hashedPassword = hashedPassword;
        this.name = name;
        this.role = role;
    }

    public static User fromMap(Map<String, String> map) {
        User u = new User();
        u.id = map.getOrDefault("id", "");
        u.username = map.getOrDefault("username", "");
        u.hashedPassword = map.getOrDefault("hashedPassword", "");
        u.name = map.getOrDefault("name", "");
        u.role = map.getOrDefault("role", "");
        return u;
    }

    public String toJson() {
        return "{" +
            "\"id\":\"" + JsonParser.escape(id) + "\"," +
            "\"username\":\"" + JsonParser.escape(username) + "\"," +
            "\"hashedPassword\":\"" + JsonParser.escape(hashedPassword) + "\"," +
            "\"name\":\"" + JsonParser.escape(name) + "\"," +
            "\"role\":\"" + JsonParser.escape(role) + "\"" +
            "}";
    }
}

class Kit {
    public String serialNumber;
    public String kitType;
    public String pathogenTested;
    public String assignedPoint;
    public String createdDate;
    public String status; // "AVAILABLE", "DISPATCHED", "USED", "EXPIRED"

    public Kit() {}

    public Kit(String serialNumber, String kitType, String pathogenTested, String assignedPoint, String createdDate, String status) {
        this.serialNumber = serialNumber;
        this.kitType = kitType;
        this.pathogenTested = pathogenTested;
        this.assignedPoint = assignedPoint;
        this.createdDate = createdDate;
        this.status = status;
    }

    public static Kit fromMap(Map<String, String> map) {
        Kit k = new Kit();
        k.serialNumber = map.getOrDefault("serialNumber", "");
        k.kitType = map.getOrDefault("kitType", "");
        k.pathogenTested = map.getOrDefault("pathogenTested", "");
        k.assignedPoint = map.getOrDefault("assignedPoint", "");
        k.createdDate = map.getOrDefault("createdDate", "");
        k.status = map.getOrDefault("status", "");
        return k;
    }

    public String toJson() {
        return "{" +
            "\"serialNumber\":\"" + JsonParser.escape(serialNumber) + "\"," +
            "\"kitType\":\"" + JsonParser.escape(kitType) + "\"," +
            "\"pathogenTested\":\"" + JsonParser.escape(pathogenTested) + "\"," +
            "\"assignedPoint\":\"" + JsonParser.escape(assignedPoint) + "\"," +
            "\"createdDate\":\"" + JsonParser.escape(createdDate) + "\"," +
            "\"status\":\"" + JsonParser.escape(status) + "\"" +
            "}";
    }
}

class TestLog {
    public String logId;
    public String kitSerialNumber;
    public String deliveryPointName;
    public String deliveryPointType; // "Tap Water", "Well", "Water Tank", "Public Standpost", "Commercial Filter"
    public String testerName;
    public String testDate;
    public int incubationPeriod; // hours
    public boolean pathogenDetected;
    public String contaminationStatus; // "SAFE", "BORDERLINE", "CONTAMINATED"
    public String recommendations;
    public String visualRemarks;

    public TestLog() {}

    public TestLog(String logId, String kitSerialNumber, String deliveryPointName, String deliveryPointType, 
                   String testerName, String testDate, int incubationPeriod, boolean pathogenDetected, 
                   String contaminationStatus, String recommendations, String visualRemarks) {
        this.logId = logId;
        this.kitSerialNumber = kitSerialNumber;
        this.deliveryPointName = deliveryPointName;
        this.deliveryPointType = deliveryPointType;
        this.testerName = testerName;
        this.testDate = testDate;
        this.incubationPeriod = incubationPeriod;
        this.pathogenDetected = pathogenDetected;
        this.contaminationStatus = contaminationStatus;
        this.recommendations = recommendations;
        this.visualRemarks = visualRemarks;
    }

    public static TestLog fromMap(Map<String, String> map) {
        TestLog l = new TestLog();
        l.logId = map.getOrDefault("logId", "");
        l.kitSerialNumber = map.getOrDefault("kitSerialNumber", "");
        l.deliveryPointName = map.getOrDefault("deliveryPointName", "");
        l.deliveryPointType = map.getOrDefault("deliveryPointType", "");
        l.testerName = map.getOrDefault("testerName", "");
        l.testDate = map.getOrDefault("testDate", "");
        try {
            String ipStr = map.getOrDefault("incubationPeriod", "0");
            // Clean decimal point if parsed as float from JSON
            if (ipStr.contains(".")) {
                ipStr = ipStr.substring(0, ipStr.indexOf("."));
            }
            l.incubationPeriod = Integer.parseInt(ipStr);
        } catch (NumberFormatException e) {
            l.incubationPeriod = 0;
        }
        l.pathogenDetected = Boolean.parseBoolean(map.getOrDefault("pathogenDetected", "false"));
        l.contaminationStatus = map.getOrDefault("contaminationStatus", "");
        l.recommendations = map.getOrDefault("recommendations", "");
        l.visualRemarks = map.getOrDefault("visualRemarks", "");
        return l;
    }

    public String toJson() {
        return "{" +
            "\"logId\":\"" + JsonParser.escape(logId) + "\"," +
            "\"kitSerialNumber\":\"" + JsonParser.escape(kitSerialNumber) + "\"," +
            "\"deliveryPointName\":\"" + JsonParser.escape(deliveryPointName) + "\"," +
            "\"deliveryPointType\":\"" + JsonParser.escape(deliveryPointType) + "\"," +
            "\"testerName\":\"" + JsonParser.escape(testerName) + "\"," +
            "\"testDate\":\"" + JsonParser.escape(testDate) + "\"," +
            "\"incubationPeriod\":" + incubationPeriod + "," +
            "\"pathogenDetected\":" + pathogenDetected + "," +
            "\"contaminationStatus\":\"" + JsonParser.escape(contaminationStatus) + "\"," +
            "\"recommendations\":\"" + JsonParser.escape(recommendations) + "\"," +
            "\"visualRemarks\":\"" + JsonParser.escape(visualRemarks) + "\"" +
            "}";
    }
}
