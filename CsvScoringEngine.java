package New;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

public class CsvScoringEngine extends ScoringEngine {

    private final String applicantsFile;
    private final String weightsFile;
    private final String quotaFile;
    private final ScoringPolicy policy;

    protected List<Applicant> applicants = new ArrayList<>();
    protected List<Applicant> meritList = new ArrayList<>();
    protected List<Applicant> waitList = new ArrayList<>();
    protected Map<String, Double> weights = new HashMap<>();
    protected Map<String, Integer> quotaPercent = new HashMap<>();
    protected int totalSeats = 0;

    public CsvScoringEngine(String applicantsFile, String weightsFile, String quotaFile) {
        this(applicantsFile, weightsFile, quotaFile, new GeneralPolicy());
    }

    public CsvScoringEngine(String applicantsFile, String weightsFile, String quotaFile, ScoringPolicy policy) {
        this.applicantsFile = applicantsFile;
        this.weightsFile = weightsFile;
        this.quotaFile = quotaFile;
        this.policy = policy;
    }

    @Override
    protected void loadApplicants() {
        try {
            List<String> lines = CsvUtil.readAllLines(applicantsFile);
            List<String[]> rows = CsvUtil.parseCsvLines(lines, true);
            applicants.clear(); 
            for (String[] cols : rows) {
                if (cols.length < 6) continue;
                String id = cols[0].trim();
                String name = cols[1].trim();
                String category = cols[2].trim().toUpperCase();
                double s1 = parseDoubleSafe(cols[3]);
                double s2 = parseDoubleSafe(cols[4]);
                double s3 = parseDoubleSafe(cols[5]);
                applicants.add(new Applicant(id, name, category, s1, s2, s3));
            }
            this.weights = ConfigReader.readWeights(weightsFile);
            Map<String, Integer> q = ConfigReader.readQuotaPercent(quotaFile);
            if (q.containsKey("totalSeats")) {
                this.totalSeats = q.get("totalSeats");
                q.remove("totalSeats");
            }
            this.quotaPercent = new HashMap<>();
            for (Map.Entry<String,Integer> e : q.entrySet()) {
                quotaPercent.put(e.getKey().toUpperCase(), e.getValue());
            }
            System.out.println("Loaded " + applicants.size() + " applicants.");
        } catch (IOException ex) {
            System.err.println("Error loading files: " + ex.getMessage());
            throw new RuntimeException(ex);
        }
    }

    private double parseDoubleSafe(String s) {
        try { return Double.parseDouble(s.trim()); } catch (Exception e) { return 0.0; }
    }

    @Override
    protected void normalizeScores() {
        if (applicants.isEmpty()) return;
        double min1 = Double.MAX_VALUE, min2 = Double.MAX_VALUE, min3 = Double.MAX_VALUE;
        double max1 = Double.MIN_VALUE, max2 = Double.MIN_VALUE, max3 = Double.MIN_VALUE;

        for (Applicant a : applicants) {
            double s1 = a.getScore1(); double s2 = a.getScore2(); double s3 = a.getScore3();
            if (s1 < min1) min1 = s1; if (s1 > max1) max1 = s1;
            if (s2 < min2) min2 = s2; if (s2 > max2) max2 = s2;
            if (s3 < min3) min3 = s3; if (s3 > max3) max3 = s3;
        }
        double d1 = max1 - min1, d2 = max2 - min2, d3 = max3 - min3;
        for (Applicant a : applicants) {
            if (d1 == 0) a.setnScore1(1.0); else a.setnScore1((a.getScore1() - min1) / d1);
            if (d2 == 0) a.setnScore2(1.0); else a.setnScore2((a.getScore2() - min2) / d2);
            if (d3 == 0) a.setnScore3(1.0); else a.setnScore3((a.getScore3() - min3) / d3);
        }
        System.out.println("Normalization complete.");
    }

    @Override
    protected void computeScores() {
        for (Applicant a : applicants) { policy.computeScore(a, weights); }
        System.out.println("Computed final scores for applicants.");
    }

    @Override
    protected void generateMeritList() {
        applicants.sort(Comparator.comparingDouble(Applicant::getFinalScore).reversed()
                .thenComparing(Comparator.comparingDouble(Applicant::getScore1).reversed())
                .thenComparing(Comparator.comparingDouble(Applicant::getScore2).reversed())
                .thenComparing(Applicant::getId));
        System.out.println("Generated merit order.");
    }

    @Override
    protected void applyQuotas() throws QuotaExceededException {
        meritList.clear(); waitList.clear();
        if (totalSeats <= 0) throw new QuotaExceededException("totalSeats must be > 0 in quota.cfg");
        
        Map<String, List<Applicant>> catLists = new HashMap<>();
        for(String c : List.of("GEN","OBC","SC","ST")) catLists.put(c, new ArrayList<>());
        for (Applicant a : applicants) {
            String c = a.getCategory();
            if (!catLists.containsKey(c)) c = "GEN";
            catLists.get(c).add(a);
        }

        Map<String, Integer> seatCounts = new HashMap<>();
        Map<String, Double> fractional = new HashMap<>();
        int seatsAllocated = 0;
        for (String cat : List.of("GEN","OBC","SC","ST")) {
            int pct = quotaPercent.getOrDefault(cat, 0);
            double calc = (pct / 100.0) * totalSeats;
            int seats = (int) Math.floor(calc);
            seatCounts.put(cat, seats);
            fractional.put(cat, calc - seats);
            seatsAllocated += seats;
        }
        int remaining = totalSeats - seatsAllocated;
        List<String> catsByFrac = fractional.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .map(Map.Entry::getKey).collect(Collectors.toList());
        int i = 0;
        
        // FIXED ROBUST LOOP
        while (remaining > 0) {
            String cat = catsByFrac.get(i % catsByFrac.size());
            seatCounts.put(cat, seatCounts.getOrDefault(cat, 0) + 1);
            remaining--;
            i++;
        }

        Set<Applicant> allocatedSet = new LinkedHashSet<>();
        for (String cat : List.of("GEN","OBC","SC","ST")) {
            int seats = seatCounts.getOrDefault(cat, 0);
            List<Applicant> list = catLists.getOrDefault(cat, new ArrayList<>());
            for (int idx = 0; idx < seats && idx < list.size(); idx++) {
                Applicant chosen = list.get(idx);
                chosen.setAllocatedCategory(cat);
                meritList.add(chosen);
                allocatedSet.add(chosen);
            }
        }
        if (meritList.size() < totalSeats) {
            for (Applicant a : applicants) {
                if (meritList.size() >= totalSeats) break;
                if (allocatedSet.contains(a)) continue;
                a.setAllocatedCategory("OPEN");
                meritList.add(a);
                allocatedSet.add(a);
            }
        }
        for (Applicant a : applicants) { if (!allocatedSet.contains(a)) waitList.add(a); }
        System.out.println("Quota allocation complete. Seats filled: " + meritList.size());
    }

    @Override
    protected void export() {
        List<String> out = new ArrayList<>();
        out.add("rank,id,name,category,final_score,allocated_category");
        int rank = 1;
        for (Applicant a : meritList) {
            out.add(String.format("%d,%s,%s,%s,%.4f,%s",
                    rank++, a.getId(), a.getName(), a.getCategory(), a.getFinalScore(),
                    a.getAllocatedCategory() == null ? "" : a.getAllocatedCategory()));
        }
        try { CsvUtil.writeLines("merit_list.csv", out); } catch (IOException e) { e.printStackTrace(); }
        
        List<String> wait = new ArrayList<>();
        wait.add("rank,id,name,category,final_score");
        int r2 = 1;
        for (Applicant a : waitList) {
            wait.add(String.format("%d,%s,%s,%s,%.4f",
                    r2++, a.getId(), a.getName(), a.getCategory(), a.getFinalScore()));
        }
        try { CsvUtil.writeLines("waitlist.csv", wait); } catch (IOException e) { e.printStackTrace(); }
    }
}
