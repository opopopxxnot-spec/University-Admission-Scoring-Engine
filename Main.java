package New;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

public class Main {

    private static final String APPLICANTS = "applicants.csv";
    private static final String WEIGHTS = "weights.cfg";
    private static final String QUOTA = "quota.cfg";

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        CsvScoringEngine engine = new CsvScoringEngine(APPLICANTS, WEIGHTS, QUOTA);
        boolean loaded = false;

        while (true) {
            System.out.println("\n===== UNIVERSITY ADMISSIONS SYSTEM (ADMIN CONSOLE) =====");
            System.out.println("1. SYSTEM SETUP (Define Weights & Total Seats) - Run Once");
            System.out.println("2. REGISTER APPLICANTS (Add new students to database)");
            System.out.println("3. REFRESH/LOAD DATA (Load latest changes)");
            System.out.println("4. COMPUTE & ALLOCATE SEATS");
            System.out.println("5. VIEW OFFICIAL RESULTS (Merit List Table)");
            System.out.println("6. EXIT");
            System.out.print("Select Operation: ");
            
            String choice = sc.nextLine().trim();
            switch (choice) {
                case "1":
                    configureSystem(sc);
                    break;
                case "2":
                    registerApplicants(sc);
                    // Auto-load after adding
                    try { engine.loadApplicants(); loaded = true; } catch (Exception e) {}
                    break;
                case "3":
                    try {
                        engine.loadApplicants();
                        loaded = true;
                        System.out.println("✅ System data refreshed successfully.");
                    } catch (Exception e) {
                        System.err.println("Failed to load: " + e.getMessage());
                    }
                    break;
                case "4":
                    try {
                        if (!loaded) engine.loadApplicants(); // Auto-load if forgotten
                        engine.normalizeScores();
                        engine.computeScores();
                        engine.generateMeritList();
                        engine.applyQuotas();
                        System.out.println("\n✅ Allocation Process Complete. Go to Option 5 to see results.");
                        loaded = true;
                    } catch (QuotaExceededException e) {
                        System.err.println("❌ Quota Error: " + e.getMessage());
                    } catch (Exception e) {
                        System.err.println("❌ Error: " + e.getMessage());
                    }
                    break;
                case "5":
                    viewResults(engine);
                    break;
                case "6":
                    System.out.println("Exiting System.");
                    sc.close();
                    return;
                default:
                    System.out.println("Invalid choice.");
            }
        }
    }

    // --- OPTION 1: SETUP (RUN ONCE) ---
    private static void configureSystem(Scanner sc) {
        try {
            System.out.println("\n--- ⚙️ SYSTEM CONFIGURATION ⚙️ ---");
            
            // Weights
            System.out.println("Set Exam Weights (Must sum to 1.0):");
            System.out.print("  Weight for Exam 1 (e.g., 0.4): ");
            double w1 = Double.parseDouble(sc.nextLine());
            System.out.print("  Weight for Exam 2 (e.g., 0.3): ");
            double w2 = Double.parseDouble(sc.nextLine());
            System.out.print("  Weight for Exam 3 (e.g., 0.3): ");
            double w3 = Double.parseDouble(sc.nextLine());
            CsvUtil.writeLines(WEIGHTS, Arrays.asList("w1=" + w1, "w2=" + w2, "w3=" + w3));

            // Quotas
            System.out.println("\nSet Quota Rules:");
            System.out.print("  Total Available Seats: ");
            int seats = Integer.parseInt(sc.nextLine());
            System.out.print("  GEN % (e.g., 50): ");
            int gen = Integer.parseInt(sc.nextLine());
            System.out.print("  OBC % (e.g., 27): ");
            int obc = Integer.parseInt(sc.nextLine());
            System.out.print("  SC % (e.g., 15): ");
            int sc_p = Integer.parseInt(sc.nextLine());
            System.out.print("  ST % (e.g., 8): ");
            int st = Integer.parseInt(sc.nextLine());
            
            CsvUtil.writeLines(QUOTA, Arrays.asList("totalSeats=" + seats, "GEN=" + gen, "OBC=" + obc, "SC=" + sc_p, "ST=" + st));
            System.out.println("✅ Configuration Saved.");

        } catch (Exception e) {
            System.err.println("Invalid input. Configuration failed.");
        }
    }

    // --- OPTION 2: APPEND APPLICANTS (RUN ANY TIME) ---
    private static void registerApplicants(Scanner sc) {
        System.out.println("\n--- 📝 STUDENT REGISTRATION 📝 ---");
        System.out.print("How many NEW students to add? ");
        int count = 0;
        try {
            count = Integer.parseInt(sc.nextLine());
        } catch (Exception e) {
            System.out.println("Invalid number."); return;
        }

        File file = new File(APPLICANTS);
        boolean fileExists = file.exists();

        // Use FileWriter with 'true' to APPEND data to the end of the file
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file, true))) {
            
            // If file didn't exist, write the header first
            if (!fileExists) {
                bw.write("id,name,category,score1,score2,score3");
                bw.newLine();
            }

            for (int i = 1; i <= count; i++) {
                System.out.println("Enter details for Student " + i + ":");
                System.out.print("  ID: "); String id = sc.nextLine();
                System.out.print("  Name: "); String name = sc.nextLine();
                System.out.print("  Category (GEN/OBC/SC/ST): "); String cat = sc.nextLine();
                
                try {
                    System.out.print("  Score 1: "); double s1 = Double.parseDouble(sc.nextLine());
                    System.out.print("  Score 2: "); double s2 = Double.parseDouble(sc.nextLine());
                    System.out.print("  Score 3: "); double s3 = Double.parseDouble(sc.nextLine());
                    
                    String record = String.format("%s,%s,%s,%.2f,%.2f,%.2f", id, name, cat, s1, s2, s3);
                    bw.write(record);
                    bw.newLine();
                } catch (Exception e) {
                    System.out.println("⚠️ Invalid score entered. Skipping this student.");
                }
            }
            System.out.println("✅ Students added to database successfully.");

        } catch (IOException e) {
            System.err.println("Error saving students: " + e.getMessage());
        }
    }

    // --- OPTION 5: VIEW RESULTS ---
    private static void viewResults(CsvScoringEngine engine) {
        try {
            engine.export(); 
            
            System.out.println("\n=================================================================================");
            System.out.println("                            🎓 MERIT LIST (OFFICIAL) 🎓                           ");
            System.out.println("=================================================================================");
            System.out.printf("%-6s %-12s %-20s %-10s %-10s %-15s%n", "RANK", "ID", "NAME", "CATEGORY", "SCORE", "ALLOTTED");
            System.out.println("---------------------------------------------------------------------------------");

            List<String> lines = Files.readAllLines(Path.of("merit_list.csv"));
            for (int i = 1; i < lines.size(); i++) {
                String[] cols = lines.get(i).split(",");
                if (cols.length >= 6) {
                    System.out.printf("%-6s %-12s %-20s %-10s %-10s %-15s%n", 
                        cols[0], cols[1], cols[2], cols[3], cols[4], cols[5]);
                }
            }
            System.out.println("=================================================================================\n");
            
            if (new File("waitlist.csv").exists()) {
                List<String> wLines = Files.readAllLines(Path.of("waitlist.csv"));
                if (wLines.size() > 1) {
                    System.out.println("--- WAITLIST ---");
                    for(int k=1; k<wLines.size(); k++) System.out.println(wLines.get(k));
                }
            }
        } catch (Exception e) {
            System.err.println("Export failed or no results yet: " + e.getMessage());
        }
    }
}