package New;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class CsvUtil {
    public static List<String> readAllLines(String filename) throws IOException {
        Path p = Path.of(filename);
        if (!Files.exists(p)) throw new FileNotFoundException("File not found: " + filename);
        return Files.readAllLines(p);
    }
    public static List<String[]> parseCsvLines(List<String> lines, boolean hasHeader) {
        List<String[]> rows = new ArrayList<>();
        int i = 0;
        for (String line : lines) {
            if (line == null) continue;
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;
            if (hasHeader && i == 0) { i++; continue; }
            String[] cols = trimmed.split(",", -1);
            rows.add(cols);
            i++;
        }
        return rows;
    }
    public static void writeLines(String filename, List<String> lines) throws IOException {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(filename))) {
            for (String l : lines) {
                bw.write(l);
                bw.newLine();
            }
        }
    }
}