package New;
public abstract class ScoringEngine {
    public final void process() throws QuotaExceededException {
        loadApplicants();
        normalizeScores();
        computeScores();
        generateMeritList();
        applyQuotas();
        export();
    }
    protected abstract void loadApplicants();
    protected abstract void normalizeScores();
    protected abstract void computeScores();
    protected abstract void generateMeritList();
    protected abstract void applyQuotas() throws QuotaExceededException;
    protected abstract void export();
}