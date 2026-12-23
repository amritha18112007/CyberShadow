package utils;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class TextLoader {

    public static Map<String, String> loadAll() {
        Map<String, String> textMap = new HashMap<>();
        loadFile("mission_descriptions.txt", textMap);
        loadFile("item_descriptions.txt", textMap);
        return textMap;
    }

    static void loadFile(String filePath, Map<String, String> map) {
        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || !line.contains("=")) {
                    continue;
                }
                String[] parts = line.split("=", 2);
                String key = parts[0].trim();
                String value = parts[1].trim();
                map.put(key, value);
            }
        } catch (IOException e) {
            System.out.println("Error reading " + filePath + ": " + e.getMessage());
        }
    }
}