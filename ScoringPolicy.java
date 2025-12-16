package New;

import java.util.Map;
public interface ScoringPolicy {
    double computeScore(Applicant a, Map<String, Double> weights);
}