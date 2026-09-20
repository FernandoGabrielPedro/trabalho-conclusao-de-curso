package jneat.evolution;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jneat.core.ConnectionGene;
import jneat.core.Genome;
import jneat.core.NodeGene;
import lombok.ToString;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@ToString
public class InnovationTracker {
    //TCC - publico tentando fazer as coisa
    public int nextNodeId;
    public int nextInnovationNumber;
    public Map<String, Integer> connectionInnovations;

    public InnovationTracker(int inputNodes, int outputNodes) {
        this.nextNodeId = inputNodes + outputNodes;
        this.nextInnovationNumber = 0;
        this.connectionInnovations = new HashMap<>();
    }

    //TCC
    public InnovationTracker() {}

    public synchronized int getInnovationNumber(int in, int out) {
        String key = in + "->" + out;
        if (connectionInnovations.containsKey(key)) {
            return connectionInnovations.get(key);
        }
        int innovation = nextInnovationNumber++;
        connectionInnovations.put(key, innovation);
        return innovation;
    }

    @JsonIgnore
    public synchronized int getNodeId() {
        return nextNodeId++;
    }

    public void resetForNextGeneration() {
        // Clear per-generation cache to ensure same structural mutations in one gen get same innovation
        connectionInnovations.clear();
    }

    /**
     * Scans a population of genomes (typically after loading from a file)
     * and updates the tracker's internal counters to avoid reusing existing
     * node IDs and innovation numbers.
     *
     * @param population The list of genomes to scan.
     */
    public synchronized void primeFromPopulation(List<Genome> population) {
        System.out.println("Priming InnovationTracker from existing population...");
        int maxNodeId = -1;
        int maxInnovation = -1;

        for (Genome genome : population) {
            for (NodeGene node : genome.getNodes().values()) {
                if (node.id() > maxNodeId) {
                    maxNodeId = node.id();
                }
            }
            for (ConnectionGene conn : genome.getConnections().values()) {
                if (conn.getInnovationNumber() > maxInnovation) {
                    maxInnovation = conn.getInnovationNumber();
                }
            }
        }

        // Set the next available ID to be one greater than the highest found
        if (maxNodeId > this.nextNodeId) {
            this.nextNodeId = maxNodeId + 1;
        }
        if (maxInnovation > this.nextInnovationNumber) {
            this.nextInnovationNumber = maxInnovation + 1;
        }
        System.out.printf("Tracker primed. Next Node ID: %d, Next Innovation: %d%n", this.nextNodeId, this.nextInnovationNumber);
    }
}