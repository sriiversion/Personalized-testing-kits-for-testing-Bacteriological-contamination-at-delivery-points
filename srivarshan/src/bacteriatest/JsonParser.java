package bacteriatest;

import java.util.*;

public class JsonParser {
    
    // Parse flat JSON string into a Map<String, String>
    public static Map<String, String> parse(String json) {
        Map<String, String> map = new HashMap<>();
        if (json == null) return map;
        json = json.trim();
        if (json.startsWith("{") && json.endsWith("}")) {
            json = json.substring(1, json.length() - 1);
        }
        
        int i = 0;
        int len = json.length();
        while (i < len) {
            // Skip whitespace
            while (i < len && Character.isWhitespace(json.charAt(i))) i++;
            if (i >= len) break;
            
            // Expect string key
            if (json.charAt(i) != '"') break;
            i++; // skip quote
            int startKey = i;
            while (i < len && json.charAt(i) != '"') i++;
            String key = json.substring(startKey, i);
            i++; // skip quote
            
            // Expect colon
            while (i < len && Character.isWhitespace(json.charAt(i))) i++;
            if (i >= len || json.charAt(i) != ':') break;
            i++; // skip colon
            
            // Expect value
            while (i < len && Character.isWhitespace(json.charAt(i))) i++;
            if (i >= len) break;
            
            String val = "";
            if (json.charAt(i) == '"') {
                i++; // skip quote
                int startVal = i;
                while (i < len && json.charAt(i) != '"') {
                    if (json.charAt(i) == '\\' && i + 1 < len) {
                        i += 2;
                    } else {
                        i++;
                    }
                }
                val = json.substring(startVal, i);
                i++; // skip quote
            } else if (json.charAt(i) == '[') {
                int startVal = i;
                int depth = 1;
                i++;
                while (i < len && depth > 0) {
                    if (json.charAt(i) == '[') depth++;
                    else if (json.charAt(i) == ']') depth--;
                    i++;
                }
                val = json.substring(startVal, i);
            } else if (json.charAt(i) == '{') {
                int startVal = i;
                int depth = 1;
                i++;
                while (i < len && depth > 0) {
                    if (json.charAt(i) == '{') depth++;
                    else if (json.charAt(i) == '}') depth--;
                    i++;
                }
                val = json.substring(startVal, i);
            } else {
                int startVal = i;
                while (i < len && json.charAt(i) != ',' && json.charAt(i) != '}' && !Character.isWhitespace(json.charAt(i))) {
                    i++;
                }
                val = json.substring(startVal, i);
                if (val.equals("null")) val = "";
            }
            
            map.put(key, val);
            
            // Skip to comma or end
            while (i < len && Character.isWhitespace(json.charAt(i))) i++;
            if (i < len && json.charAt(i) == ',') {
                i++; // skip comma
            }
        }
        return map;
    }

    // Parses list of maps from a JSON string representing an array, e.g., [{"a":"b"},{"a":"c"}]
    public static List<Map<String, String>> parseArray(String json) {
        List<Map<String, String>> list = new ArrayList<>();
        if (json == null) return list;
        json = json.trim();
        if (json.startsWith("[") && json.endsWith("]")) {
            json = json.substring(1, json.length() - 1);
        }
        
        int i = 0;
        int len = json.length();
        while (i < len) {
            while (i < len && Character.isWhitespace(json.charAt(i))) i++;
            if (i >= len) break;
            
            if (json.charAt(i) == '{') {
                int startObj = i;
                int depth = 1;
                i++;
                while (i < len && depth > 0) {
                    if (json.charAt(i) == '{') depth++;
                    else if (json.charAt(i) == '}') depth--;
                    i++;
                }
                String objStr = json.substring(startObj, i);
                list.add(parse(objStr));
            } else {
                i++;
            }
            
            while (i < len && Character.isWhitespace(json.charAt(i))) i++;
            if (i < len && json.charAt(i) == ',') {
                i++; // skip comma
            }
        }
        return list;
    }

    // Helper to escape special characters for JSON values
    public static String escape(String s) {
        if (s == null) return "null";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            switch (ch) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (ch < ' ') {
                        String t = "000" + Integer.toHexString(ch);
                        sb.append("\\u" + t.substring(t.length() - 4));
                    } else {
                        sb.append(ch);
                    }
            }
        }
        return sb.toString();
    }
}
