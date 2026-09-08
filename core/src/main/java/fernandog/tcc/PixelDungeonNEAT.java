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
import jneat.examples.AbstractNeatExample;
import jneat.network.NeuralNetwork;

public class PixelDungeonNEAT extends AbstractNeatExample {
    public int populationSize = 1;
    public int generationSize = 1;

    public static void main() {
        PixelDungeonNEAT pdNeat = new PixelDungeonNEAT();
        pdNeat.run(new String[]{}, pdNeat.generationSize, 20);
    }

    public static final Thread neatThread = new Thread(PixelDungeonNEAT::main);

    @Override
    protected NEATConfig createNeatConfig() {
        return NEATConfig.builder()
                .inputNodes((7*7) + 9)
                .outputNodes(12)
                .populationSize(populationSize) //TCC TODO Alterar para 100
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

    public static void testeArquivo() {
        String content = "texto uau";
//        Path path = Paths.get("/home/fernandog/TCC/PROJETO/GenomasTeste/teste.txt");
//        Path path = Paths.get("/GenomasTeste/teste.txt");
//        Path path = Paths.get("teste.txt");
//        Path path = Paths.get("/home/fernandog/TCC/PROJETO/TCC-shattered-pixel-dungeon/GenomasTeste/teste.txt");
//        Path path = Paths.get("/data/PixelDungeonNEAT/teste.txt");
//        Path path = Paths.get("/storage/0000-0000/PixelDungeonNEAT/teste.txt");
        Path path = Paths.get("/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/teste.txt");
//        Path path = Paths.get("GenomasTeste/teste.txt");
//        Path path1 = Paths.get("");

//        File teste = new File("teste.txt");
//        String testeteste = teste.getAbsolutePath();

        Path abspath = path.toAbsolutePath();
        String abspathstr = abspath.toString();

        try (
                BufferedWriter writer = Files.newBufferedWriter(path,
                        StandardCharsets.UTF_8, StandardOpenOption.CREATE);
        ) {
            writer.write(content);
            writer.flush();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
