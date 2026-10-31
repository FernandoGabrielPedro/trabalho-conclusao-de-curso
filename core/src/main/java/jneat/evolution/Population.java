package jneat.evolution;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import com.fasterxml.jackson.databind.node.ObjectNode;

import fernandog.tcc.NEATNodeGene;
import fernandog.tcc.PixelDungeonNEAT;
import jneat.config.NEATConfig;
import jneat.core.ConnectionGene;
import jneat.core.Genome;
import jneat.core.NodeGene;
import jneat.core.NodeType;
import lombok.Getter;
import lombok.ToString;

import java.io.BufferedOutputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.*;
import java.util.stream.Collectors;

//@ToString
@ToString
public class Population {
    @ToString.Exclude
    @JsonIgnore
    public NEATConfig config;
    @Getter
//    @JsonIgnore
    public InnovationTracker innovationTracker;
    @JsonIgnore
    public FitnessEvaluator evaluator;
    @Getter
    public List<Genome> genomes;
    @Getter
    public List<Species> species;
    @JsonIgnore
    public Genome allTimeBest;
    @Getter
    public int generation = 0;
    private final Random random = new Random();

    public static ObjectMapper mapper = new ObjectMapper();
    public static ObjectWriter writer = mapper.writerWithDefaultPrettyPrinter();

    public Population(NEATConfig config, FitnessEvaluator evaluator) {
        this.config = config;
        this.evaluator = evaluator;
        this.innovationTracker = new InnovationTracker(config.getInputNodes(), config.getOutputNodes());
        this.genomes = new ArrayList<>();
        this.species = new ArrayList<>();
        initializePopulation();
    }

    public Population() {
//        this.config = config;
//        this.evaluator = evaluator;
//        this.innovationTracker = new InnovationTracker(config.getInputNodes(), config.getOutputNodes());
        this.genomes = new ArrayList<>();
        this.species = new ArrayList<>();
    }

    private void initializePopulation() {
        for (int i = 0; i < config.getPopulationSize(); i++) {
            Genome genome = new Genome();
            // Create input and output nodes
            for (int j = 0; j < config.getInputNodes(); j++) {
                genome.addNodeGene(new NodeGene(j, NodeType.INPUT));
            }
            for (int j = 0; j < config.getOutputNodes(); j++) {
                genome.addNodeGene(new NodeGene(config.getInputNodes() + j, NodeType.OUTPUT));
            }

            if (config.isStartWithFullyConnectedTopology()) {
                // Connect every input node to every output node
                for (int in = 0; in < config.getInputNodes(); in++) {
                    for (int out = 0; out < config.getOutputNodes(); out++) {
                        int outNodeId = config.getInputNodes() + out;
                        int innovation = innovationTracker.getInnovationNumber(in, outNodeId);
                        // Start with small random weights
                        double weight = (random.nextDouble() * 2 - 1) * 0.5;
                        genome.addConnectionGene(new ConnectionGene(in, outNodeId, weight, true, innovation));
                    }
                }
            } else {
                // The traditional NEAT approach: start with one random connection
                int inNode = random.nextInt(config.getInputNodes());
                int outNode = config.getInputNodes() + random.nextInt(config.getOutputNodes());
                int innovation = innovationTracker.getInnovationNumber(inNode, outNode);
                genome.addConnectionGene(new ConnectionGene(inNode, outNode, random.nextDouble() * 2 - 1, true, innovation));
            }

            genomes.add(genome);
        }
    }

    public void evolve() {
        evaluator.evaluatePopulation(genomes);
        speciate();
        updateAndCullSpecies();
        reproduce();
        generation++;
        innovationTracker.resetForNextGeneration();
    }

    private void speciate() {
        for (Species s : species) {
            s.reset(random);
        }
        for (Genome g : genomes) {
            if(!g.speciesRepresentative) {
                g.resetSpecies();
            }
        }
        for (Genome g : genomes) {
            boolean foundSpecies = false;
            for (Species s : species) {
                if (Genome.getCompatibilityDistance(g, s.getRepresentative(), config) < config.getCompatibilityThreshold()) {
                    s.addMember(g);
                    foundSpecies = true;
                    break;
                }
            }
            if (!foundSpecies) {
                species.add(new Species(g));
            }
        }
        species.removeIf(s -> s.getMembers().isEmpty());
    }

    private void updateAndCullSpecies() {
        double totalAverageFitness = 0;
        for (Species s : species) {
            s.calculateAdjustedFitness();
            s.updateStagnation();
            totalAverageFitness += s.getAverageFitness();
        }

        // Cull stagnant species
        if(species.size() > 1) {
            species.removeIf(s -> s.getGenerationsWithoutImprovement() > config.getSpeciesStagnationLimit());
        }
    }

    private void reproduce() {
        double totalAdjustedFitnessSum = species.stream()
                .flatMap(s -> s.getMembers().stream())
                .mapToDouble(Genome::getAdjustedFitness)
                .sum();

        List<Genome> nextGeneration = new ArrayList<>();
        for (Species s : species) {
            double speciesAdjustedFitnessSum = s.getMembers().stream().mapToDouble(Genome::getAdjustedFitness).sum();
            int offspringCount = (int) Math.round((speciesAdjustedFitnessSum / totalAdjustedFitnessSum) * config.getPopulationSize());

            if(offspringCount > 0){
                nextGeneration.addAll(s.generateOffspring(offspringCount, config, innovationTracker, random));
            }
        }

        // Refill if rounding caused a shortfall
        while (nextGeneration.size() < config.getPopulationSize()) {
            if (!species.isEmpty()) {
                Species s = species.get(random.nextInt(species.size()));
                nextGeneration.addAll(s.generateOffspring(1, config, innovationTracker, random));
            } else {
                // Catastrophic extinction, re-initialize
                initializePopulation();
                return;
            }
        }

        genomes = nextGeneration.stream().limit(config.getPopulationSize()).collect(Collectors.toList());
    }

    @JsonIgnore
    public Genome getBestGenome() {
        return genomes.stream().max(Comparator.comparingDouble(Genome::getFitness)).orElse(null);
    }
//    @JsonIgnore
//    public int getGeneration() { return generation; }
    @JsonIgnore
    public int getSpeciesCount() { return species.size(); }

    //TCC - Salva população em JSON
    /**
     * Serializes the current Genome object into a pretty-printed JSON string.
     * @return A JSON string representation of the genome.
     */
    public String toJsonString() {
        try {

            for(Genome g : this.genomes) {
                for(Map.Entry<Integer, NodeGene> entry : g.getNodes().entrySet()) {
                    g.nodesNEAT.put(entry.getKey(), NEATNodeGene.recordToClass(entry.getValue()));
                }
            }

            ObjectMapper mapper = new ObjectMapper();
            // Use a "pretty printer" to make the JSON human-readable
            ObjectWriter writer = mapper.writerWithDefaultPrettyPrinter();
            String popJson = writer.writeValueAsString(this);

//            JsonNode jsonNode = mapper.readTree(popJson);
//            String updatedPopJson = writer.writeValueAsString(jsonNode);

            return popJson;
        } catch (JsonProcessingException e) {
            // In a real application, you might use a proper logger here
            e.printStackTrace();
            // Re-throw as a runtime exception to avoid forcing callers to handle it
            throw new RuntimeException("Error serializing Genome to JSON", e);
        }
    }

    public void toJsonFile() {
        try {

            for(Genome g : this.genomes) {
                for(Map.Entry<Integer, NodeGene> entry : g.getNodes().entrySet()) {
                    g.nodesNEAT.put(entry.getKey(), NEATNodeGene.recordToClass(entry.getValue()));
                }
            }

            // Use a "pretty printer" to make the JSON human-readable
//            String popJson = writer.writeValueAsString(this);

            try (OutputStream out = new BufferedOutputStream(new FileOutputStream(PixelDungeonNEAT.arquivoTreinamentoBackup))) {
                writer.writeValue(out, this);
            } catch (Exception e) {
                // In a real application, you might use a proper logger here
                e.printStackTrace();
                // Re-throw as a runtime exception to avoid forcing callers to handle it
                throw new RuntimeException("Error serializing Genome to JSON", e);
            }

//            JsonNode jsonNode = mapper.readTree(popJson);
//            String updatedPopJson = writer.writeValueAsString(jsonNode);

//            return popJson;
        } catch (Exception e) {
            // In a real application, you might use a proper logger here
            e.printStackTrace();
            // Re-throw as a runtime exception to avoid forcing callers to handle it
            throw new RuntimeException("Error serializing Genome to JSON", e);
        }
    }

    /**
     * Deserializes a Genome object from a JSON string.
     * @param json The JSON string to parse.
     * @return A new Genome instance.
     */
    public static Population fromJsonString(String json) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            return mapper.readValue(json, Population.class);
        } catch (JsonProcessingException e) {
            e.printStackTrace();
            throw new RuntimeException("Error deserializing Genome from JSON", e);
        }
    }
}