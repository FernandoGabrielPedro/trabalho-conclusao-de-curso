package fernandog.tcc;

import java.util.List;

import jneat.config.NEATConfig;
import jneat.core.Genome;
import jneat.evolution.FitnessEvaluator;
import jneat.network.NeuralNetwork;

public class PixelDungeonEvaluator implements FitnessEvaluator {
    private final double[][] inputs = {{0, 0}, {0, 1}, {1, 0}, {1, 1}};
    private final double[][] outputs = {{0}, {1}, {1}, {0}};

    private final NEATConfig config;

    public PixelDungeonEvaluator(NEATConfig config) {
        this.config = config;
    }

    @Override
    public void evaluatePopulation(List<Genome> population) {
        for (Genome genome : population) {
            NeuralNetwork net;
            try {
                // This is where the exception occurs
                net = NeuralNetwork.create(genome, config);
            } catch (IllegalStateException e) {
                System.err.println("--- FATAL: Cycle detected in genome ---");
                System.err.println(genome.getTopologyString());
                System.err.println("------------------------------------");
                // Re-throw the exception to halt execution
                throw e;
            }

            TCCMain.createNewGame();
            TCCMain.gameInProgress = true;
            //Aqui vai a lógica da criação de instância de jogo
            try {
                synchronized (TCCMain.gameInProgressLock) {
                    while (TCCMain.gameInProgress) {
                        TCCMain.gameInProgressLock.wait();
                        System.out.println("DESTRANCADO");
                    }
                }
            } catch(Exception e) { }

//            double error = 0.0;
//            for (int i = 0; i < inputs.length; i++) {
//                double[] networkOutput = net.activate(inputs[i]);
//                error += Math.pow(outputs[i][0] - networkOutput[0], 2);
//            }
            double fitness = 0.0;
            genome.setFitness(fitness);
        }
    }

}
