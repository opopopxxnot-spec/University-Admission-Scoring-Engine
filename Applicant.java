package New;

public class Applicant {
    private String id;
    private String name;
    private String category;
    private double score1, score2, score3;
    private double nScore1, nScore2, nScore3;
    private double finalScore;
    private String allocatedCategory;

    public Applicant(String id, String name, String category, double score1, double score2, double score3) {
        this.id = id;
        this.name = name;
        this.category = category == null ? "GEN" : category.toUpperCase();
        this.score1 = score1;
        this.score2 = score2;
        this.score3 = score3;
    }
    public String getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public double getScore1() { return score1; }
    public double getScore2() { return score2; }
    public double getScore3() { return score3; }
    public double getnScore1() { return nScore1; }
    public double getnScore2() { return nScore2; }
    public double getnScore3() { return nScore3; }
    public void setnScore1(double nScore1) { this.nScore1 = nScore1; }
    public void setnScore2(double nScore2) { this.nScore2 = nScore2; }
    public void setnScore3(double nScore3) { this.nScore3 = nScore3; }
    public double getFinalScore() { return finalScore; }
    public void setFinalScore(double finalScore) { this.finalScore = finalScore; }
    public String getAllocatedCategory() { return allocatedCategory; }
    public void setAllocatedCategory(String allocatedCategory) { this.allocatedCategory = allocatedCategory; }
    
    @Override
    public String toString() {
        return String.format("%s,%s,%s,raw(%.2f,%.2f,%.2f),n(%.3f,%.3f,%.3f),final=%.4f",
                id, name, category, score1, score2, score3, nScore1, nScore2, nScore3, finalScore);
    }
}