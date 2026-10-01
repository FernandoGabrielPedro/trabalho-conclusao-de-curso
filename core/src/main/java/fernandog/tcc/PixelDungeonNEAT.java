package fernandog.tcc;

import com.badlogic.gdx.assets.AssetManager;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.Scanner;

import javax.naming.Context;

import jneat.config.NEATConfig;
import jneat.core.Genome;
import jneat.evolution.FitnessEvaluator;
import jneat.evolution.InnovationTracker;
import jneat.evolution.Population;
import jneat.examples.AbstractNeatExample;
import jneat.network.NeuralNetwork;

public class PixelDungeonNEAT extends AbstractNeatExample {
    public static boolean isAENeat = false;
    public static int neatInputNodes = (7*7) + 9;
    public static int aeNeatInputNodes = 216*480*3;
//    public static int aeNeatInputNodes = 1080*2400;

    public static int populationSize = 50;
    public static int generationSize = 10;

    public static boolean continuarTreinamentoInterrompido = false;
    public static String arquivoTreinamentoInterrompido = "/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/NeatGenomes/PixelDungeonNEAT_BCKP.json";

    public static void main() {
        PixelDungeonNEAT pdNeat = new PixelDungeonNEAT();
        pdNeat.run(new String[]{}, pdNeat.generationSize, 20);
    }

    public static final Thread neatThread = new Thread(PixelDungeonNEAT::main);

    @Override
    protected NEATConfig createNeatConfig() {
        return NEATConfig.builder()
//                .inputNodes((7*7) + 9) //NEAT
//                .inputNodes(1080*2400) //AE-NEAT: Imagens de 1080 * 2400
                .inputNodes(isAENeat ? aeNeatInputNodes : neatInputNodes)
                .outputNodes(12)
                .populationSize(populationSize)
                .startWithFullyConnectedTopology(true)
                .addConnectionRate(0.4)
                .addNodeRate(0.25)
                .weightShiftRate(0.5)
                .toggleEnableRate(0.02)
                //Implementar threshold de especiação
                .build();
    }

    @Override
    protected FitnessEvaluator createFitnessEvaluator(NEATConfig config) {
        return new PixelDungeonEvaluator(config);
    }

    @Override
    protected String getGenomeFilePrefix() {
//        return "PixelDungeonNEAT";
        return "/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/NeatGenomes/PixelDungeonNEAT";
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
