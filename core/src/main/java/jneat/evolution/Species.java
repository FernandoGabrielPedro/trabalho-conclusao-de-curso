package jneat.evolution;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jneat.config.NEATConfig;
import jneat.core.Genome;
import lombok.ToString;

import java.util.*;

@ToString
public class Species {
    public static int nextId = 0;
    public int id;
    @JsonIgnore
    public List<Genome> members = new ArrayList<>();
    @JsonIgnore
    public Genome representative;
    @JsonIgnore
    public double topFitness = 0.0;
    public int generationsWithoutImprovement = 0;

    public Species(Genome representative) {
        this.id = nextId++;
        this.representative = representative;
        addMember(representative);
    }

    //TCC
    public Species() {}

    public boolean addMember(Genome genome) {
        members.add(genome);
        //TCC
        genome.setSpecies(this);
        return true;
    }

    public List<Genome> generateOffspring(int offspringCount, NEATConfig config, InnovationTracker tracker, Random random) {
        List<Genome> offspring = new ArrayList<>();
        if (offspringCount == 0) return offspring;

        // Elitism: carry over the best genome of the species
        int eliteCount = (int) Math.ceil(members.size() * config.getSpeciesElitism());
        if (eliteCount > offspringCount) eliteCount = offspringCount;

        members.sort(Comparator.comparingDouble(Genome::getFitness).reversed()); // Best fitness first
        for (int i = 0; i < eliteCount; i++) {
            offspring.add(members.get(i)); // Note: this is a reference, not a copy. It will be part of the next gen.
        }

        for (int i = 0; i < offspringCount - eliteCount; i++) {
            Genome child;
            if (random.nextDouble() < config.getCrossoverRate() && members.size() > 1) {
                Genome parent1 = selectParent(random);
                Genome parent2 = selectParent(random);
                child = Genome.crossover(parent1, parent2, random);
            } else {
                child = selectParent(random).copy(); // Create a copy to mutate
            }
            child.mutate(config, tracker, random);
            offspring.add(child);
        }

        return offspring;
    }

    private Genome selectParent(Random random) {
        // Simple tournament selection could be used here, for now, just random selection
        return members.get(random.nextInt(members.size()));
    }

    public void calculateAdjustedFitness() {
        for (Genome g : members) {
            g.setAdjustedFitness(g.getFitness() / members.size());
        }
    }

    public void updateStagnation() {
        double currentTopFitness = members.stream().mapToDouble(Genome::getFitness).max().orElse(0);
        if (currentTopFitness > this.topFitness) {
            this.topFitness = currentTopFitness;
            this.generationsWithoutImprovement = 0;
        } else {
            this.generationsWithoutImprovement++;
        }
    }

    public void reset(Random random) {
        if (!members.isEmpty()) {
//            this.representative.speciesRepresentative = false;
            this.representative = members.get(random.nextInt(members.size()));
            this.representative.speciesRepresentative = true;
        }
        members.clear();
        topFitness = 0.0;
    }

    public List<Genome> getMembers() { return members; }
    public Genome getRepresentative() { return representative; }
    public int getGenerationsWithoutImprovement() { return generationsWithoutImprovement; }
    @JsonIgnore
    public double getAverageFitness() { return members.stream().mapToDouble(Genome::getFitness).average().orElse(0.0); }
}