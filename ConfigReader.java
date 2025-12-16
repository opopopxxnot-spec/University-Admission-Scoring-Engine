package New;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ConfigReader {
    public static Map<String, Double> readWeights(String filename) throws IOException {
        List<String> lines = CsvUtil.readAllLines(filename);
        Map<String, Double> map = new HashMap<>();
        for (String l : lines) {
            String t = l.trim();
            if (t.isEmpty() || t.startsWith("#")) continue;
            String[] kv = t.split("=", 2);
            if (kv.length != 2) continue;
            String k = kv[0].trim();
            double v = Double.parseDouble(kv[1].trim());
            map.put(k, v);
        }
        validateWeights(map);
        double sum = map.getOrDefault("w1", 0.0) + map.getOrDefault("w2", 0.0) + map.getOrDefault("w3", 0.0);
        if (Math.abs(sum - 1.0) > 1e-6) {
            map.put("w1", map.getOrDefault("w1", 0.0) / sum);
            map.put("w2", map.getOrDefault("w2", 0.0) / sum);
            map.put("w3", map.getOrDefault("w3", 0.0) / sum);
        }
        return map;
    }
    private static void validateWeights(Map<String, Double> m) {
        if (!m.containsKey("w1") || !m.containsKey("w2") || !m.containsKey("w3")) throw new InvalidWeightException("weights.cfg must contain w1,w2,w3");
        for (String k : new String[] {"w1","w2","w3"}) {
            double v = m.get(k);
            if (v < 0.0) throw new InvalidWeightException("Weight " + k + " is negative");
        }
    }
    public static Map<String, Integer> readQuotaPercent(String filename) throws IOException {
        List<String> lines = CsvUtil.readAllLines(filename);
        Map<String, Integer> map = new HashMap<>();
        for (String l : lines) {
            String t = l.trim();
            if (t.isEmpty() || t.startsWith("#")) continue;
            String[] kv = t.split("=", 2);
            if (kv.length != 2) continue;
            String k = kv[0].trim();
            String v = kv[1].trim();
            if ("totalSeats".equalsIgnoreCase(k)) {
                map.put("totalSeats", Integer.parseInt(v));
            } else {
                map.put(k.toUpperCase(), Integer.parseInt(v));
            }
        }
        return map;
    }
}