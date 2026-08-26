package fernandog.tcc;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.journal.Journal;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.watabou.noosa.Game;

import java.util.ArrayList;
import java.util.Arrays;

import jneat.config.NEATConfig;
import jneat.core.Genome;
import jneat.evolution.Population;
import jneat.network.NeuralNetwork;

//Teste de ciclo NEAT
public class TCCMain {
    public static final Object testLock = new Object();
    public static boolean jogoEmProgresso = false;
    public static void NeatControl() {
        // 1. Configure NEAT
        NEATConfig config = NEATConfig.builder()
                .populationSize(1)
                .inputNodes(2)
                .outputNodes(4)
                .build();

        // 2. Create a fitness evaluator
        PixelDungeonEvaluator evaluator = new PixelDungeonEvaluator(config);

        // 3. Create a population
        Population population = new Population(config, evaluator);

        // 4. Evolve
        Genome bestGenome = null;
        int generations = 5;
        for (int i = 0; i < generations; i++) {
//            Thread populationEvolve = new Thread(() -> {
                    population.evolve();
//            });
            bestGenome = population.getBestGenome();
            System.out.printf("Generation: %d, Best Fitness: %.4f, Species: %d%n",
                    population.getGeneration(),
                    bestGenome.getFitness(),
                    population.getSpeciesCount());

            // Stop if a solution is found
            if (bestGenome.getFitness() > 3.9) {
                System.out.println("\nSolution found!");
                break;
            }
        }

        // 5. Test the best genome
        System.out.println("\n--- Testing Best Genome ---");
        NeuralNetwork bestNetwork = NeuralNetwork.create(bestGenome, config);
        testNetwork(bestNetwork, new double[]{0, 0}, 0); // Expected output for {0,0} is 0
        testNetwork(bestNetwork, new double[]{0, 1}, 1); // Expected output for {0,1} is 1
        testNetwork(bestNetwork, new double[]{1, 0}, 1); // Expected output for {1,0} is 1
        testNetwork(bestNetwork, new double[]{1, 1}, 0); // Expected output for {1,1} is 0
    }

    private static void testNetwork(NeuralNetwork net, double[] inputs, int expectedOutput) {
        double[] output = net.activate(inputs);
        int roundedOutput = (int) Math.round(output[0]);

        System.out.printf("Input: %s -> Raw Output: [%.4f], Rounded: %d (Expected: %d) -> %s%n",
                Arrays.toString(inputs),
                output[0],
                roundedOutput,
                expectedOutput,
                (roundedOutput == expectedOutput ? "CORRECT" : "WRONG"));
    }

    public static void createNewGame() {

        // TCC {
        // Inicia jogo dentro de uma partida
        Badges.loadGlobal();
        Journal.loadGlobal();

        ArrayList<GamesInProgress.Info> games = GamesInProgress.checkAll();
        for(int i = 0;i < games.size();i++)
            GamesInProgress.delete(i);

        GamesInProgress.selectedClass = HeroClass.WARRIOR;
        GamesInProgress.randomizedClass = false;
        Dungeon.hero = null;
        Dungeon.daily = Dungeon.dailyReplay = false;
        Dungeon.initSeed();
        ActionIndicator.clearAction();
        InterlevelScene.mode = InterlevelScene.Mode.DESCEND;

        Game.switchScene( InterlevelScene.class );
        // }
    }
}
