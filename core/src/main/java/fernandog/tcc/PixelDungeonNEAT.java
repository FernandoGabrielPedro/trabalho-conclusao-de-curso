package fernandog.tcc;

import java.util.Arrays;

import jneat.config.NEATConfig;
import jneat.core.Genome;
import jneat.evolution.FitnessEvaluator;
import jneat.examples.AbstractNeatExample;
import jneat.network.NeuralNetwork;

public class PixelDungeonNEAT extends AbstractNeatExample {
    public static void main() {
        PixelDungeonNEAT pdNeat = new PixelDungeonNEAT();
        pdNeat.run(new String[]{}, 100, 20);
    }

    public static final Thread neatThread = new Thread(PixelDungeonNEAT::main);

    @Override
    protected NEATConfig createNeatConfig() {
        return NEATConfig.builder()
                .inputNodes((7*7) + 8)
                .outputNodes(9)
                .populationSize(5) //Alterar para 100
                .startWithFullyConnectedTopology(true)
                .addConnectionRate(0.4)
                .addNodeRate(0.25)
                .weightShiftRate(0.5)
                //Implementar desabilitar conexão
                //Implementar threshold de especiação
                .build();
    }

    @Override
    protected FitnessEvaluator createFitnessEvaluator(NEATConfig config) {
        return new PixelDungeonEvaluator(config);
    }

    @Override
    protected String getGenomeFilePrefix() {
        return "PixelDungeonNEAT";
    }

    @Override
    protected void demonstrate(Genome bestGenome, NEATConfig config) {

    }

//    Passar pro demonstrate??
//    private static void testNetwork(NeuralNetwork net, double[] inputs, int expectedOutput) {
//        double[] output = net.activate(inputs);
//        int roundedOutput = (int) Math.round(output[0]);
//
//        System.out.printf("Input: %s -> Raw Output: [%.4f], Rounded: %d (Expected: %d) -> %s%n",
//                Arrays.toString(inputs),
//                output[0],
//                roundedOutput,
//                expectedOutput,
//                (roundedOutput == expectedOutput ? "CORRECT" : "WRONG"));
//    }
}
