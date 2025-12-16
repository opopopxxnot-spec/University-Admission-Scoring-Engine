package New;

import java.util.Map;
public class GeneralPolicy implements ScoringPolicy {
    @Override
    public double computeScore(Applicant a, Map<String, Double> weights) {
        double w1 = getWeight(weights, "w1");
        double w2 = getWeight(weights, "w2");
        double w3 = getWeight(weights, "w3");
        double score = w1 * a.getnScore1() + w2 * a.getnScore2() + w3 * a.getnScore3();
        a.setFinalScore(score);
        return score;
    }
    private double getWeight(Map<String, Double> weights, String key) {
        Double v = weights.get(key);
        if (v == null) throw new InvalidWeightException("Missing weight: " + key);
        return v;
    }
}
