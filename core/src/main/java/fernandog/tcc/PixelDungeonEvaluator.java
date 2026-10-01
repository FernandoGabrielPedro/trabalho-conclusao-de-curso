package fernandog.tcc;

import com.badlogic.gdx.utils.FloatArray;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.journal.Journal;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.input.KeyEvent;
import com.watabou.noosa.Game;

import java.io.ByteArrayOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import jneat.config.NEATConfig;
import jneat.core.Genome;
import jneat.evolution.FitnessEvaluator;
import jneat.network.NeuralNetwork;

public class PixelDungeonEvaluator implements FitnessEvaluator {
    private final NEATConfig config;

    public PixelDungeonEvaluator(NEATConfig config) {
        this.config = config;
    }

    public final static Object gameInProgressLock = new Object();
    public final static Object inputProcessingSync = new Object();
    public static boolean gameInProgress = false;
    public static double fitness = 0.0;

    public static WndOptions window;
    public static boolean openedWindow = false;
    public static int currentGen = 0;

    public static int lastHeroPos;
    public static int turnsSpentSamePos = 0;
    public static int turnsSpentSamePosToDie = 200;

    public static ScreenshotUtilInterface screenshotUtil;
    public static AutoEncoderInterface autoEncoder;


    public static final ArrayList<Integer> pisosAlcancadosList = new ArrayList<Integer>();
    public static final ArrayList<Integer> inimigosDerrotadosList = new ArrayList<Integer>();
    public static int inimigosDerrotados = 0;

    @Override
    public void evaluatePopulation(List<Genome> population) {
        inimigosDerrotadosList.clear();
        pisosAlcancadosList.clear();
        int agtNumber = 0;
//        SPDSettings.customSeed(generateRandomSeed());
        for (Genome genome : population) {
            fitness = 0;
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

            //
            createNewGame();
            while (Dungeon.level == null || Dungeon.hero == null) {
                delayInputProcessing(1000);
            }

            QuickSlotButton.set(0, Dungeon.hero.belongings.getItem(Food.class));
            //Potion of healing slottada ao pegar (Item.doPickUp)
            QuickSlotButton.set(2, Dungeon.hero.belongings.getItem(Waterskin.class));

            gameInProgress = true;
            turnsSpentSamePos = 0;

            inimigosDerrotados = 0;
//            while (testeAndroid)
//            delayInputProcessing(2000);
//            screenshotUtil.gerarScreenshot();
            while (gameInProgress) {
                delayInputProcessing(100);
//                Bitmap teste;

//                Dungeon.
//                testeAndroid.gerarScreenshotScreenshotty();

                if(Dungeon.hero.pos == lastHeroPos)
                    turnsSpentSamePos++;
                else
                    turnsSpentSamePos = 0;

                while (openedWindow) {
                    delayInputProcessing(500);
                    window.doSelect(0);
                    delayInputProcessing(500);
                    openedWindow = false;
                }

                while (Dungeon.level == null) {
                    delayInputProcessing(1000);
                }

                if (gameInProgress) {
                    double[] networkOutput = net.activate(PixelDungeonNEAT.isAENeat ? generateInputsAENeat() : generateInputs());
                    executeOutput(networkOutput);
                }

                if(turnsSpentSamePos >= turnsSpentSamePosToDie) {
                    Dungeon.hero.damage(999999, Dungeon.hero);
                } else lastHeroPos = Dungeon.hero.pos;
            }
            inimigosDerrotadosList.add(inimigosDerrotados);
            pisosAlcancadosList.add(Dungeon.depth);
            System.out.println("Gen: " + currentGen + "\nAgt: " + agtNumber + "\nFit: " + fitness);
            genome.setFitness(fitness);
            agtNumber++;
        }
        escreverRelatorio(population);
    }

    public static void delayInputProcessing(int ms) {
        synchronized (inputProcessingSync) {
            try {
                inputProcessingSync.wait(ms);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    public double[] generateInputs() {
        List<Double> inputsList = new ArrayList<Double>();

        //POS aumenta linearmente para X e dá a volta quando Y
        int heroPosX = Dungeon.hero.pos % Dungeon.level.width();
        int heroPosY = (Dungeon.hero.pos - heroPosX) / Dungeon.level.width();

        //Adiciona quadrados Adjascentes
        for(int y = heroPosY-3; y <= heroPosY+3; y++) {
            for(int x = heroPosX - 3; x <= heroPosX+3; x++) {
                inputsList.add(serializeTileToDouble(generateTileObject(x, y)));
            }
        }
        //Adiciona outros status
        inputsList.add((double) Dungeon.hero.HT); //Vida Total
        inputsList.add((double) Dungeon.hero.HP); //Vida Atual
        inputsList.add((double) Dungeon.hero.STR()); //Força
        inputsList.add((double) Dungeon.hero.belongings.attackingWeapon().damageRoll(Dungeon.hero)); //Val. ataque da arma
        inputsList.add((double) Dungeon.hero.belongings.armor().DRMax()); //Val. defesa da armadura
        inputsList.add((double) ((Dungeon.hero.belongings.getItem(Food.class) != null) ? Dungeon.hero.belongings.getItem(Food.class).quantity() : 0)); //Quantidade de alimento
        inputsList.add((double) ((Dungeon.hero.belongings.getItem(PotionOfHealing.class) != null) ? Dungeon.hero.belongings.getItem(PotionOfHealing.class).quantity() : 0)); //Quantidade de poções de cura
        inputsList.add((double) ((Dungeon.hero.belongings.getItem(Waterskin.class) != null) ? Dungeon.hero.belongings.getItem(Waterskin.class).getVolume() : 0)); //Quantidade de dewdrops
        inputsList.add((double) ((Arrays.stream(Actor.getAll()).anyMatch(o -> o.getClass() == Hunger.class)) ?
                ((((Hunger) Arrays.stream(Actor.getAll()).filter(o -> o.getClass() == Hunger.class).findFirst().get()).isStarving()) ? 1 : 0)
                : 0)); //Boolean de fome

        double[] inputs = new double[inputsList.size()];
        for(int i = 0; i < inputsList.size(); i++)
            inputs[i] = inputsList.get(i);
        return inputs;
    }

    public double[] generateInputsAENeat() {
        FloatArray pixelInputs = screenshotUtil.gerarScreenshot();
        float[] pixelArray = pixelInputs.toArray();

        double[] inputs = convertFloatsToDoubles(pixelArray);

        return inputs;
    }

    public void executeOutput(double[] outputs) {
        //Outputs mostram o valor de todos os nós,
        //Encontra a posição do nó com maior valor e executa uma ação

        int outputsResult = 0;
        for (int i = 1; i < outputs.length; i++)
            if (outputs[i] > outputs[outputsResult])
                outputsResult = i;

//        System.out.println(Arrays.toString(outputs));
//        System.out.println("Node que saiu: " + outputsResult);

        switch(outputsResult) {
            case 0: executeKeyInput(45); break; //Q -> Noroeste
            case 1: executeKeyInput(51); break; //W -> Norte
            case 2: executeKeyInput(33); break; //E -> Nordeste
            case 3: executeKeyInput(29); break; //A -> Oeste
            case 4: executeKeyInput(47); break; //S -> Esperar / Pegar item
            case 5: executeKeyInput(32); break; //D -> Leste
            case 6: executeKeyInput(54); break; //Z -> Sudoeste
            case 7: executeKeyInput(52); break; //X -> Sul
            case 8: executeKeyInput(31); break; //C -> Sudeste

            case 9: //1 -> Comer Alimento
                if (Dungeon.hero.belongings.getItem(Food.class) != null)
                    executeKeyInput(8);
                else
                    executeKeyInput(47); //S -> Esperar / Pegar item
                break;
            case 10: //2 -> Usar poção de vida
                if (Dungeon.hero.belongings.getItem(PotionOfHealing.class) != null)
                    executeKeyInput(9);
                else
                    executeKeyInput(47); //S -> Esperar / Pegar item
                break;
            case 11: //3 -> Usar waterskin
                if (Dungeon.hero.belongings.getItem(Waterskin.class).getVolume() > 0)
                    executeKeyInput(10);
                else
                    executeKeyInput(47); //S -> Esperar / Pegar item
                break;
        }
    }

    public void executeKeyInput(int keycode) {
        KeyEvent.addKeyEvent( new KeyEvent(keycode, true ) );
        KeyEvent.addKeyEvent( new KeyEvent(keycode, false ) );
    }

    public String generateRandomSeed() {
        int leftLimit = 48; // numeral '0'
        int rightLimit = 122; // letter 'z'
        int targetStringLength = 20;
        Random random = new Random();

        String generatedString = random.ints(leftLimit, rightLimit + 1)
                .filter(i -> (i <= 57 || i >= 65) && (i <= 90 || i >= 97))
                .limit(targetStringLength)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();

        System.out.println(generatedString);
        return generatedString;
    }

    public PixelDungeonTile generateTileObject(int posX, int posY) {
        PixelDungeonTile tile = new PixelDungeonTile();

        tile.posX = posX;
        tile.posY = posY;
        tile.linearPos = Dungeon.level.height() * tile.posY + tile.posX;

        if (posX < 0 || posY < 0 || posX >= Dungeon.level.width() || posY >= Dungeon.level.height() || tile.linearPos >= Dungeon.level.length())
            return tile;

        if (!Dungeon.level.heroFOV[tile.linearPos]) {
            tile.heroFOV = 0;
            return tile;
        }
        tile.heroFOV = 1;
        tile.mapped = Dungeon.level.mapped[tile.linearPos] ? 1 : 0;
        tile.pit = Dungeon.level.pit[tile.linearPos] ? 1 : 0;
        tile.passable = Dungeon.level.passable[tile.linearPos] ? 1 : 0;
        tile.solid = Dungeon.level.solid[tile.linearPos] ? 1 : 0;
        tile.water = Dungeon.level.water[tile.linearPos] ? 1 : 0;

        tile.trap = 0;
        if(Dungeon.level.traps.valueList().stream().anyMatch(trap -> trap.pos == tile.linearPos))
            tile.trap = 1;

        if(Dungeon.level.mobs.stream().anyMatch(mob -> mob.pos == tile.linearPos))
            tile.mob = generateSerializableMob(Dungeon.level.mobs.stream().filter(mob -> mob.pos == tile.linearPos).findFirst().get());

        return tile;
    }

    public SerializableMob generateSerializableMob(Mob mob) {
        SerializableMob newMob = new SerializableMob();

        newMob.HT = mob.HT;
        newMob.HP = mob.HP;
        newMob.Alignment = mob.alignment.ordinal();
        newMob.paralysed = mob.paralysed;
        newMob.rooted = mob.rooted;
        newMob.flying = mob.flying;
        newMob.invisible = mob.invisible;

        return newMob;
    }

    public double serializeTileToDouble(PixelDungeonTile tile) {
        double tileDouble = 0;
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            ObjectOutputStream oos = new ObjectOutputStream(bos);
            oos.writeObject(tile);
            byte[] bytes = bos.toByteArray();
            bos.close();
            oos.close();
            tileDouble = ByteBuffer.wrap(bytes).getDouble();
        } catch (IOException e) {
            e.printStackTrace();
        }

        return tileDouble;
    }

    public static void createNewGame() {
        // Inicia jogo dentro de uma partida

        try {
            synchronized (Thread.currentThread()) {
                Thread.currentThread().wait(2000);
            }
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }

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
    }

    //Ficará aqui pra aprender com os erros do passado
    public static void testePosicaoTamanhoEtc() {
        int heroPosX = Dungeon.hero.pos % Dungeon.level.width();
        int heroPosY = (Dungeon.hero.pos - heroPosX) / Dungeon.level.width();
        int linearPos = Dungeon.level.height() * heroPosY + heroPosX;
    }

    public static void SelecionarOpcaoTela(WndOptions janela) {
        janela.doSelect(0);
    }

    public static double[] convertFloatsToDoubles(float[] input)
    {
        double[] output = new double[input.length];
        for (int i = 0; i < input.length; i++)
        {
            output[i] = input[i];
        }
        return output;
    }

    public static final String docRelatorio = "/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/relatorio.txt";

    private static void escreverRelatorio(List<Genome> population) {
        String relatorioGeracao = "";

        population.sort(new Comparator<Genome>() {
            @Override
            public int compare(Genome o1, Genome o2) {
                return Double.compare(o2.getFitness(), o1.getFitness());
            }
        });
        inimigosDerrotadosList.sort(new Comparator<Integer>() {
            @Override
            public int compare(Integer o1, Integer o2) {
                return Integer.compare(o2, o1);
            }
        });

        double fitAverage = 0;
        for (Genome genome : population) {
            fitAverage += genome.getFitness();
        }
        fitAverage = fitAverage / population.size();

        double variance = 0;
        for (Genome genome : population) {
            variance += Math.pow(genome.getFitness() - fitAverage, 2);
        }
        variance = variance / population.size();

        relatorioGeracao += "-----\n";
        relatorioGeracao += "Geração: " + currentGen + "\n";
        relatorioGeracao += "Maior Fitness: " + population.stream().findFirst().get().getFitness() + "\n";
        relatorioGeracao += "Média Fitness: " + fitAverage + "\n";
        relatorioGeracao += "Variância Fitness: " + variance + "\n";
        relatorioGeracao += "Maior quantidade de inimigos derrotados: " + inimigosDerrotadosList.stream().findFirst().get() + "\n";
        relatorioGeracao += "Maior piso alcançado: " + pisosAlcancadosList.stream().findFirst().get() + "\n";

        try {
            FileWriter writer = new FileWriter(docRelatorio, true);
            writer.write(relatorioGeracao);
            writer.close();
            System.out.println("String appended successfully.");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
