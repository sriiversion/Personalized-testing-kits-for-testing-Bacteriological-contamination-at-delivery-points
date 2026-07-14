package bacteriatest;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.*;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

public class Handlers {

    // Helper to send JSON responses
    public static void sendJsonResponse(HttpExchange exchange, int statusCode, String jsonResponse) throws IOException {
        byte[] bytes = jsonResponse.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    // Helper to read request body
    public static String readRequestBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody();
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[1024];
            int len;
            while ((len = is.read(buffer)) != -1) {
                bos.write(buffer, 0, len);
            }
            return bos.toString(StandardCharsets.UTF_8.name());
        }
    }

    // Handler for static assets (HTML, CSS, JS)
    public static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
                exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, OPTIONS");
                exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
                exchange.sendResponseHeaders(200, -1);
                return;
            }

            String path = exchange.getRequestURI().getPath();
            if (path.equals("/") || path.isEmpty()) {
                path = "/index.html";
            }

            // Clean up path to map files from public folder
            File publicDir = new File("public").getCanonicalFile();
            File requestedFile = new File(publicDir, path.substring(1)).getCanonicalFile();

            // Directory Traversal Security Check
            if (!requestedFile.getPath().startsWith(publicDir.getPath())) {
                String response = "403 Forbidden";
                exchange.sendResponseHeaders(403, response.length());
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(response.getBytes());
                }
                return;
            }

            if (!requestedFile.exists() || requestedFile.isDirectory()) {
                // If not found, serve 404
                String response = "404 Not Found";
                exchange.sendResponseHeaders(404, response.length());
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(response.getBytes());
                }
                return;
            }

            // Determine content type
            String contentType = "application/octet-stream";
            String name = requestedFile.getName().toLowerCase();
            if (name.endsWith(".html")) contentType = "text/html; charset=utf-8";
            else if (name.endsWith(".css")) contentType = "text/css; charset=utf-8";
            else if (name.endsWith(".js")) contentType = "application/javascript; charset=utf-8";
            else if (name.endsWith(".json")) contentType = "application/json; charset=utf-8";
            else if (name.endsWith(".png")) contentType = "image/png";
            else if (name.endsWith(".jpg") || name.endsWith(".jpeg")) contentType = "image/jpeg";
            else if (name.endsWith(".svg")) contentType = "image/svg+xml";

            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.sendResponseHeaders(200, requestedFile.length());

            try (FileInputStream fis = new FileInputStream(requestedFile);
                 OutputStream os = exchange.getResponseBody()) {
                byte[] buffer = new byte[4096];
                int count;
                while ((count = fis.read(buffer)) != -1) {
                    os.write(buffer, 0, count);
                }
            }
        }
    }

    // Handler for Auth API (/api/auth/*)
    public static class AuthHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();

            if ("OPTIONS".equalsIgnoreCase(method)) {
                sendJsonResponse(exchange, 200, "{}");
                return;
            }

            Database db = Database.getInstance();

            if ("POST".equalsIgnoreCase(method)) {
                String body = readRequestBody(exchange);
                Map<String, String> params = JsonParser.parse(body);

                if (path.endsWith("/login")) {
                    String username = params.get("username");
                    String password = params.get("password");

                    if (username == null || password == null || username.isEmpty() || password.isEmpty()) {
                        sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Username and password required\"}");
                        return;
                    }

                    User user = db.getUserByUsername(username);
                    if (user != null && user.hashedPassword.equals(Database.hashPassword(password))) {
                        sendJsonResponse(exchange, 200, "{\"success\":true,\"user\":" + user.toJson() + "}");
                    } else {
                        sendJsonResponse(exchange, 401, "{\"success\":false,\"message\":\"Invalid username or password\"}");
                    }
                } else if (path.endsWith("/register")) {
                    String username = params.get("username");
                    String password = params.get("password");
                    String name = params.get("name");
                    String role = params.get("role"); // "ADMIN" or "FIELD_TESTER"

                    if (username == null || password == null || name == null || role == null ||
                        username.isEmpty() || password.isEmpty() || name.isEmpty() || role.isEmpty()) {
                        sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"All fields are required\"}");
                        return;
                    }

                    if (db.getUserByUsername(username) != null) {
                        sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Username is already taken\"}");
                        return;
                    }

                    String id = "u_" + UUID.randomUUID().toString().substring(0, 8);
                    User newUser = new User(id, username, Database.hashPassword(password), name, role);
                    db.addUser(newUser);

                    sendJsonResponse(exchange, 200, "{\"success\":true,\"user\":" + newUser.toJson() + "}");
                } else {
                    sendJsonResponse(exchange, 404, "{\"success\":false,\"message\":\"Endpoint not found\"}");
                }
            } else {
                sendJsonResponse(exchange, 405, "{\"success\":false,\"message\":\"Method not allowed\"}");
            }
        }
    }

    // Handler for Kits API (/api/kits/*)
    public static class KitHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();

            if ("OPTIONS".equalsIgnoreCase(method)) {
                sendJsonResponse(exchange, 200, "{}");
                return;
            }

            Database db = Database.getInstance();

            if ("GET".equalsIgnoreCase(method)) {
                if (path.endsWith("/list")) {
                    List<Kit> kits = db.getKits();
                    StringBuilder sb = new StringBuilder("[");
                    for (int i = 0; i < kits.size(); i++) {
                        sb.append(kits.get(i).toJson());
                        if (i < kits.size() - 1) sb.append(",");
                    }
                    sb.append("]");
                    sendJsonResponse(exchange, 200, sb.toString());
                } else {
                    sendJsonResponse(exchange, 404, "{\"success\":false,\"message\":\"Endpoint not found\"}");
                }
            } else if ("POST".equalsIgnoreCase(method)) {
                String body = readRequestBody(exchange);
                Map<String, String> params = JsonParser.parse(body);

                if (path.endsWith("/create")) {
                    String kitType = params.get("kitType");
                    String pathogenTested = params.get("pathogenTested");

                    if (kitType == null || pathogenTested == null || kitType.isEmpty() || pathogenTested.isEmpty()) {
                        sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"kitType and pathogenTested are required\"}");
                        return;
                    }

                    String serialNumber = "KIT-" + (100000 + new Random().nextInt(900000));
                    String createdDate = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
                    Kit newKit = new Kit(serialNumber, kitType, pathogenTested, "", createdDate, "AVAILABLE");
                    db.addKit(newKit);

                    sendJsonResponse(exchange, 200, "{\"success\":true,\"kit\":" + newKit.toJson() + "}");
                } else if (path.endsWith("/assign")) {
                    String serialNumber = params.get("serialNumber");
                    String assignedPoint = params.get("assignedPoint");

                    if (serialNumber == null || assignedPoint == null || serialNumber.isEmpty() || assignedPoint.isEmpty()) {
                        sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"serialNumber and assignedPoint are required\"}");
                        return;
                    }

                    Kit kit = db.getKitBySerialNumber(serialNumber);
                    if (kit == null) {
                        sendJsonResponse(exchange, 404, "{\"success\":false,\"message\":\"Kit not found\"}");
                        return;
                    }

                    kit.assignedPoint = assignedPoint;
                    kit.status = "DISPATCHED";
                    db.updateKit(kit);

                    sendJsonResponse(exchange, 200, "{\"success\":true,\"kit\":" + kit.toJson() + "}");
                } else {
                    sendJsonResponse(exchange, 404, "{\"success\":false,\"message\":\"Endpoint not found\"}");
                }
            } else {
                sendJsonResponse(exchange, 405, "{\"success\":false,\"message\":\"Method not allowed\"}");
            }
        }
    }

    // Handler for Test Logs API (/api/logs/*)
    public static class TestLogHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();

            if ("OPTIONS".equalsIgnoreCase(method)) {
                sendJsonResponse(exchange, 200, "{}");
                return;
            }

            Database db = Database.getInstance();

            if ("GET".equalsIgnoreCase(method)) {
                if (path.endsWith("/list")) {
                    List<TestLog> logs = db.getLogs();
                    StringBuilder sb = new StringBuilder("[");
                    for (int i = 0; i < logs.size(); i++) {
                        sb.append(logs.get(i).toJson());
                        if (i < logs.size() - 1) sb.append(",");
                    }
                    sb.append("]");
                    sendJsonResponse(exchange, 200, sb.toString());
                } else {
                    sendJsonResponse(exchange, 404, "{\"success\":false,\"message\":\"Endpoint not found\"}");
                }
            } else if ("POST".equalsIgnoreCase(method)) {
                if (path.endsWith("/create")) {
                    String body = readRequestBody(exchange);
                    Map<String, String> params = JsonParser.parse(body);

                    String kitSerialNumber = params.get("kitSerialNumber");
                    String deliveryPointName = params.get("deliveryPointName");
                    String deliveryPointType = params.get("deliveryPointType");
                    String testerName = params.get("testerName");
                    String incubationPeriodStr = params.get("incubationPeriod");
                    String pathogenDetectedStr = params.get("pathogenDetected");
                    String contaminationStatus = params.get("contaminationStatus");
                    String recommendations = params.get("recommendations");
                    String visualRemarks = params.get("visualRemarks");

                    if (kitSerialNumber == null || deliveryPointName == null || deliveryPointType == null ||
                        testerName == null || incubationPeriodStr == null || pathogenDetectedStr == null ||
                        contaminationStatus == null || recommendations == null || visualRemarks == null ||
                        kitSerialNumber.isEmpty() || deliveryPointName.isEmpty()) {
                        sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Missing required log fields\"}");
                        return;
                    }

                    Kit kit = db.getKitBySerialNumber(kitSerialNumber);
                    if (kit != null) {
                        kit.status = "USED";
                        kit.assignedPoint = deliveryPointName;
                        db.updateKit(kit);
                    }

                    String logId = "LOG-" + (100000 + new Random().nextInt(900000));
                    String testDate = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
                    
                    int incubationPeriod;
                    try {
                        incubationPeriod = Integer.parseInt(incubationPeriodStr);
                    } catch (NumberFormatException e) {
                        incubationPeriod = 24; // default
                    }
                    
                    boolean pathogenDetected = Boolean.parseBoolean(pathogenDetectedStr);

                    TestLog log = new TestLog(logId, kitSerialNumber, deliveryPointName, deliveryPointType,
                            testerName, testDate, incubationPeriod, pathogenDetected,
                            contaminationStatus, recommendations, visualRemarks);
                    db.addLog(log);

                    sendJsonResponse(exchange, 200, "{\"success\":true,\"log\":" + log.toJson() + "}");
                } else {
                    sendJsonResponse(exchange, 404, "{\"success\":false,\"message\":\"Endpoint not found\"}");
                }
            } else {
                sendJsonResponse(exchange, 405, "{\"success\":false,\"message\":\"Method not allowed\"}");
            }
        }
    }
}
