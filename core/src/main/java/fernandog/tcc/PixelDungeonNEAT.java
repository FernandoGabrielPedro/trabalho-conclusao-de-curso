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

    public static int initialDownscaleFactor = 12 * 2; //10;

    public static int imagesWidth = 1080 / initialDownscaleFactor;
    public static int imagesHeight = 2400 / initialDownscaleFactor;

//    public static int downscaleFactor = 12;

//    public static int imagesWidthDownscaled = imagesWidth / downscaleFactor;
//    public static int imagesHeightDownscaled = imagesHeight / downscaleFactor;

    public static int replayBufferStorage = 1000;

    public static int aeNeatInputNodes = 32; //Encoded image
//    public static int aeNeatInputNodes = imagesWidth * imagesHeight; //Reconstructed image

//    public static int aeNeatInputNodes = imagesWidth * imagesHeight * 3;
//    public static int aeNeatInputNodes = imagesWidth*imagesHeight*3;
//    public static int aeNeatInputNodes = 1080*2400;

    public static int populationSize = 100;
    public static int generationSize = 500;

    public static byte[][] collectedDataFrames;

    public static boolean continuarTreinamentoInterrompido = false;
    public static String arquivoTreinamentoBackup = "/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/NeatGenomes/PixelDungeonNEAT_BCKP.json";
    public static String arquivoTreinamentoInterrompido = "/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/NeatGenomes/PixelDungeonNEAT_BCKP.json";
    public static String arquivoAutoEncoder = "/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/NeatGenomes/AutoEncoder.txt";
    public static String arquivoTreinamentoInterrompidoAutoEncoder = "/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/AutoEncoder_BCKP.txt";
    public static String arquivoScreenshotBuffer = "/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/ScreenshotBuffer.txt";
    public static String arquivoTreinamentoInterrompidoScreenshotBuffer = "/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/NeatGenomes/ScreenshotBuffer_BCKP.txt";

    public static void main() {
        PixelDungeonNEAT pdNeat = new PixelDungeonNEAT();
        PixelDungeonEvaluator.screenshotUtil.setupBitmapScreenshot();

//        if (continuarTreinamentoInterrompido) {
//            File autoencoderFile = new File(arquivoTreinamentoInterrompidoAutoEncoder);
//            File screenshotBufferFile = new File(arquivoTreinamentoInterrompidoScreenshotBuffer);
//            try {
////                PixelDungeonEvaluator.autoencoder = SimpleAutoencoder.load(autoencoderFile);
//                PixelDungeonEvaluator.replayBuffer = ScreenshotReplayBuffer.load(screenshotBufferFile);
//            } catch (Exception e) {
//                e.printStackTrace();
//            }
//        } else {
        buildAutoencoder();
//        }
        pdNeat.run(new String[]{}, pdNeat.generationSize, 20);
    }

    public static void buildAutoencoder() {
        PixelDungeonEvaluator.autoencoder = new AutoEncoderv3(imagesWidth * imagesHeight, 128, 32);   // input, hidden, latent
        PixelDungeonEvaluator.replayBuffer = new ScreenshotReplayBuffer(replayBufferStorage);
        pretrainAutoencoder();
    }

//    public static void buildAutoencoder() {
////        long s = 42L;
////        Conv2DLayer c1 = new Conv2DLayer(1, 90, 200, 8, 3, 2, 1, s);               // -> 8 x 45 x 100
////        Conv2DLayer c2 = new Conv2DLayer(8, c1.outH(), c1.outW(), 16, 3, 2, 1, s + 1);  // -> 16 x 23 x 50
////        Conv2DLayer c3 = new Conv2DLayer(16, c2.outH(), c2.outW(), 32, 3, 2, 1, s + 2); // -> 32 x 12 x 25
////
////        Layer[] enc = {
////                c1, c2, c3,
////                new DenseLayer(c3.outputSize(), 32, DenseLayer.Activation.LINEAR, s + 3)   // 9600 -> 32
////        };
////        Layer[] dec = {
////                new DenseLayer(32, 64, DenseLayer.Activation.RELU, s + 4),
////                new DenseLayer(64, 90 * 200, DenseLayer.Activation.LINEAR, s + 5)
////        };
//
////        PixelDungeonEvaluator.autoencoder = new SimpleAutoencoder(90 * 200, 32, enc, dec);
////            PixelDungeonEvaluator.autoencoder = new SimpleAutoencoder(84 * 84, 256, 32, 42L);
////            PixelDungeonEvaluator.autoencoder = new SimpleAutoencoder(imagesWidth * imagesHeight, 64, 32, 42L);
////            PixelDungeonEvaluator.autoencoder.setLogger(s -> Log.d("AE", s));
//        PixelDungeonEvaluator.autoencoder = new AutoEncoderv3(90 * 200, 64, 32);   // input, hidden, latent
////        ae.setLogger(s -> Log.d("AE", s));
//
//        PixelDungeonEvaluator.replayBuffer = new ScreenshotReplayBuffer(replayBufferStorage);
////            PixelDungeonEvaluator.agentBuffer = new ScreenshotReplayBuffer(50);
//    }

    public static void pretrainAutoencoder() {
        try {
            //resultados promissores: 100 iterações hiddenSize=64 latentSize=32 ~250 frames

//            PixelDungeonEvaluator.autoencoder = new AutoEncoderv3(PixelDungeonNEAT.imagesWidth*PixelDungeonNEAT.imagesHeight, 64, 32);
            collectedDataFrames = PixelDungeonEvaluator.screenshotUtil.loadFrames(1409);
//            for (byte[] frame : collectedDataFrames)
//                PixelDungeonEvaluator.replayBuffer.add(frame);
//			PixelDungeonEvaluator.autoencoder.train(new byte[][]{frames[0]}, 200);
            PixelDungeonEvaluator.autoencoder.train(collectedDataFrames, 100);
            PixelDungeonEvaluator.autoencoder.save(true);
            PixelDungeonEvaluator.screenshotUtil.publicSaveRgbToBitmap(PixelDungeonEvaluator.screenshotUtil.unpack(collectedDataFrames[0]), "/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/overfitTesteOriginal.png");
            float[] latent = PixelDungeonEvaluator.autoencoder.reconstruct(collectedDataFrames[0]);
            PixelDungeonEvaluator.screenshotUtil.publicSaveRgbToBitmap(latent, "/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/overfitTeste.png");
        } catch (Exception e) {
            e.printStackTrace();
//			throw e;
        }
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

    public static NEATConfig createConficPublic() {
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
