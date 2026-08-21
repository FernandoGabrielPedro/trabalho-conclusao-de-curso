package jneat.evolution;

import jneat.core.Genome;
import java.util.List;

@FunctionalInterface
public interface FitnessEvaluator {
    void evaluatePopulation(List<Genome> population);
}
