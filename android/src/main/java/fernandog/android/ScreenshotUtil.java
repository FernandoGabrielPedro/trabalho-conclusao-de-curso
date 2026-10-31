package fernandog.android;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.PixelCopy;
import android.view.SurfaceView;

import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.utils.FloatArray;
import com.badlogic.gdx.utils.IntArray;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.watabou.noosa.Game;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import fernandog.tcc.Conv2DLayer;
import fernandog.tcc.DenseLayer;
import fernandog.tcc.Layer;
import fernandog.tcc.PixelDungeonEvaluator;
import fernandog.tcc.PixelDungeonNEAT;
import fernandog.tcc.ScreenshotUtilInterface;
import fernandog.tcc.SimpleAutoencoder;

public class ScreenshotUtil implements ScreenshotUtilInterface {
    public AndroidApplication app;
    public Game game;
    public SurfaceView sfvw;
    public static String path = "/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/";
    public static boolean screenshotReady = false;

    Random rand = new Random();

    public static FloatArray floatArray;
//    public static IntArray positionArray;
//    public static FloatArray pureFloatArray;
    public static float[] pixelArray;
    public static byte[] byteArray;
//    public static float[] lastSavedArray;
    public static Bitmap screenshot; //= Bitmap.createBitmap(sfvw.getWidth(), sfvw.getHeight(), Bitmap.Config.RGB_565);
    public static Bitmap bitmap;

    public static int[] pixelsIntermediario = new int[PixelDungeonNEAT.imagesWidth * PixelDungeonNEAT.imagesHeight];
//    public static int[] pixelsFinal = new int[PixelDungeonNEAT.imagesWidthDownscaled * PixelDungeonNEAT.imagesHeightDownscaled];

//    public static int count = 0;

    public void setupBitmapScreenshot() {
        screenshot = Bitmap.createBitmap(sfvw.getWidth(), sfvw.getHeight(), Bitmap.Config.RGB_565);
    }
    public FloatArray generateInputsAENeat() {
        screenshotReady = false;
        PixelCopy.request(sfvw, screenshot,
                (int result) -> {
                    if (result != PixelCopy.SUCCESS) {
                        System.out.println("ERRO");
                        return;
                    }
                    screenshotReady = true;
                }, Handler.createAsync(Looper.getMainLooper()));
        while (!screenshotReady) {
//            System.out.println("Aguardando...");
            PixelDungeonEvaluator.delayInputProcessing(50);
        }
//        saveScreenshot(bitmap, "screenshotBase.png");

        // Resize to the size the autoencoder was trained on
//        if (screenshot.getConfig() == Bitmap.Config.HARDWARE) {
        screenshot = screenshot.copy(Bitmap.Config.RGB_565, true);
//        }
        bitmap = Bitmap.createScaledBitmap(screenshot, PixelDungeonNEAT.imagesWidth, PixelDungeonNEAT.imagesHeight, false);
//        screenshot.recycle();
        floatArray = new FloatArray(PixelDungeonNEAT.imagesWidth * PixelDungeonNEAT.imagesHeight * 3);
//        pureFloatArray = new FloatArray(PixelDungeonNEAT.imagesWidth * PixelDungeonNEAT.imagesHeight * 3);
        bitmap.getPixels(pixelsIntermediario, 0, PixelDungeonNEAT.imagesWidth, 0, 0, PixelDungeonNEAT.imagesWidth, PixelDungeonNEAT.imagesHeight);
        saveScreenshot(bitmap, "resized.png");
        for (int pixel : pixelsIntermediario) {
            float r = ((pixel >> 16) & 0xFF) / 255f;
            float g = ((pixel >> 8) & 0xFF) / 255f;
            float b = (pixel & 0xFF) / 255f;
            //rgb
//            floatArray.add(r);
//            floatArray.add(g);
//            floatArray.add(b);
            // grayscale
            floatArray.add(0.2989f * r + 0.5870f * g + 0.1140f * b);
//            floatArray.add((float) ((0.2989f * r + 0.5870f * g + 0.1140f * b) + (0.02f * rand.nextGaussian()))); //Noise
//            pureFloatArray.add(0.2989f * r + 0.5870f * g + 0.1140f * b);
        }

        pixelArray = floatArray.toArray();
        byteArray = floatsToBytes(pixelArray);
//        count--;
//        if(count < 0) {
//            byte[] imgSalva;
//            boolean isNovel = true;
//            for (int i = PixelDungeonEvaluator.replayBuffer.size() - 1; i > PixelDungeonEvaluator.replayBuffer.size() - 51 && i > -1; i--) {
//                imgSalva = PixelDungeonEvaluator.replayBuffer.buffer.get(i);
//                if(!isNovel(byteArray, imgSalva)) {
//                    isNovel = false;
//                    break;
//                }
//            }
            if(isNovel()) {
                PixelDungeonEvaluator.replayBuffer.add(byteArray);
                System.out.println(".......Imagem Novel Salva " + PixelDungeonEvaluator.replayBuffer.size() + ")");
            }

//            count = 4;
//        }

        //Just reconstruct image to check visually
//        pixelArray = PixelDungeonEvaluator.autoencoder.reconstruct(pixelArray);
        bitmap = rgbToBitmap(PixelDungeonEvaluator.autoencoder.reconstruct(byteArray), PixelDungeonNEAT.imagesWidth, PixelDungeonNEAT.imagesHeight);
        saveScreenshot(bitmap, "autoencoded.png");
        bitmap.recycle();

//        pixelArray = PixelDungeonEvaluator.autoencoder.reconstruct(pixelArray);

        floatArray.clear();
        floatArray.addAll(PixelDungeonEvaluator.autoencoder.encode(byteArray));

        return floatArray;
    }

    public void saveScreenshotFullPath(Bitmap bt, String fullpath) {
        try {
            File imageFile = new File(fullpath);
            FileOutputStream outputStream = new FileOutputStream(imageFile);
            bt.compress(Bitmap.CompressFormat.PNG, 100, outputStream);
            outputStream.flush();
            outputStream.close();
        } catch(Exception e) {
            System.out.println("erro");
        }
    }

    public void saveScreenshot(Bitmap bt, String name) {
        try {
            File imageFile = new File(path + name);
            FileOutputStream outputStream = new FileOutputStream(imageFile);
            bt.compress(Bitmap.CompressFormat.PNG, 100, outputStream);
            outputStream.flush();
            outputStream.close();
        } catch(Exception e) {
            System.out.println("erro");
        }
    }

    private static int to255(float v) {
        return Math.round(Math.max(0f, Math.min(1f, v)) * 255f);
    }

    public static boolean isNovel() {
        if (PixelDungeonEvaluator.positionVetor.stream().filter(i -> i == Dungeon.getHero().pos).count() > 15) return false;

        //Primeiro lugar se tem bichos
        if(Dungeon.getHero().visibleEnemies() > 0) return true;

        //Segundo lugar se se mexeu,
        if (PixelDungeonEvaluator.inactiveDuringTurn) {
            PixelDungeonEvaluator.inactiveDuringTurn = false;
            return false;
        }

        //e então verificar vetor de posicoes
        if (PixelDungeonEvaluator.positionVetor.contains(Dungeon.getHero().pos)) return false;

        return true;
    }

//    private static final float MIN_DIFF = 0.03f; // mean abs difference
//    public boolean isNovel(FloatArray floatArray, byte[] storedFrameByte) {
//        float[] newFrame;
//        float[] storedFrame;
//
//        unpack(newFrameByte, newFrame);
//
//        if (storedFrame != null) {
//            float diff = 0f;
//            for (int i = 0; i < newFrame.length; i++) diff += Math.abs(newFrame[i] - storedFrame[i]);
//            diff /= newFrame.length;
//            if (diff < MIN_DIFF) return false;   // standing still, skip
//        }
////        lastSavedArray = frame;
////        add(frame);   // your existing reservoir insert
//        return true;
//    }

//    public FloatArray gerarScreenshot() {
//        Bitmap bitmap = Bitmap.createBitmap(sfvw.getWidth(), sfvw.getHeight(), Bitmap.Config.RGB_565);
//
//        screenshotReady = false;
//
//        PixelCopy.request(sfvw, bitmap,
//                (int result) -> {
//                    if (result != PixelCopy.SUCCESS) {
//                        System.out.println("ERRO");
//                        return;
//                    }
//                    saveScreenshot(bitmap, "screenshotBase.png");
//                    screenshotReady = true;
//                }, Handler.createAsync(Looper.getMainLooper()));
//
//        while (!screenshotReady) {}
//
//        return bitmapToFloatArray(bitmap);
//    }
//
//    public static int[] convertBMPToPixelArray(Bitmap bitmap) {
//        // Get the width and height of the image
//        int width = bitmap.getWidth();
//        int height = bitmap.getHeight();
//
//        // Create a two-dimensional array to store the pixel data
//        int[][] pixelArray = new int[height][width];
//
//        // Iterate through each pixel in the image
//        for (int y = 0; y < height; y++) {
//            for (int x = 0; x < width; x++) {
//                // Get the RGB value of the pixel
//                int rgb = bitmap.getPixel(x, y);
//                // Store the RGB value in the pixel array
//                pixelArray[y][x] = rgb;
//            }
//        }
//
//        int[] finalPixelArray = Stream.of(pixelArray)
//                                        .flatMapToInt(IntStream::of)
//                                        .toArray();
//
//        return finalPixelArray;
//    }
//
//    public FloatArray bitmapToFloatArray(Bitmap source) {
////        int width = 108;
////        int height = 480;
//        int channels = 3;
//
//        // Resize to the size the autoencoder was trained on
//        if (source.getConfig() == Bitmap.Config.HARDWARE) {
//            source = source.copy(Bitmap.Config.RGB_565, false);
//        }
//        Bitmap resized = Bitmap.createScaledBitmap(source, PixelDungeonNEAT.imagesWidth, PixelDungeonNEAT.imagesHeight, false);
//        saveScreenshot(resized, "resized.png");
//
//        FloatArray result = new FloatArray(PixelDungeonNEAT.imagesWidth * PixelDungeonNEAT.imagesHeight * channels);
//
//        int[] pixels = new int[PixelDungeonNEAT.imagesWidth * PixelDungeonNEAT.imagesHeight];
//        resized.getPixels(pixels, 0, PixelDungeonNEAT.imagesWidth, 0, 0, PixelDungeonNEAT.imagesWidth, PixelDungeonNEAT.imagesHeight);
//
////        int i = 0;
//        for (int pixel : pixels) {
//            float r = ((pixel >> 16) & 0xFF) / 255f;
//            float g = ((pixel >> 8) & 0xFF) / 255f;
//            float b = (pixel & 0xFF) / 255f;
//
//            result.add(r);
//            result.add(g);
//            result.add(b);
////            result.set(i++, r);
////            result.set(i++, g);
////            result.set(i++, b);
//        }
//
//        if (resized != source) resized.recycle();
//        return result;
//    }
//

    public void publicSaveRgbToBitmap(float[] data, String fullpath) {
//        float[] dataFloat = unpack(data);
        Bitmap bmp = rgbToBitmap(data, PixelDungeonNEAT.imagesWidth, PixelDungeonNEAT.imagesHeight);
        saveScreenshotFullPath(bmp, fullpath);
        bmp.recycle();
    }

    public Bitmap rgbToBitmap(float[] data, int width, int height) {
        int[] pixels = new int[width * height];
        for (int i = 0; i < pixels.length; i++) {
//            int r = to255(data[i * 3]);
//            int g = to255(data[i * 3 + 1]);
//            int b = to255(data[i * 3 + 2]);
//            pixels[i] = 0xFF000000 | (r << 16) | (g << 8) | b;
            pixels[i] = to255(data[i]);
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.RGB_565);
    }

    public static byte[] bitmapToGrayBytes(Bitmap src, int w, int h) {
        if (src.getConfig() == Bitmap.Config.HARDWARE) {
            src = src.copy(Bitmap.Config.RGB_565, false);
        }
        Bitmap scaled = Bitmap.createScaledBitmap(src, w, h, true);
        int[] px = new int[w * h];
        scaled.getPixels(px, 0, w, 0, 0, w, h);
        if (scaled != src) scaled.recycle();

        byte[] out = new byte[w * h];
        for (int i = 0; i < px.length; i++) {
            int p = px[i];
            int r = (p >> 16) & 0xFF, g = (p >> 8) & 0xFF, b = p & 0xFF;
            out[i] = (byte) Math.round(0.2989f * r + 0.5870f * g + 0.1140f * b);
        }
        return out;
    }

    public static byte[] floatsToBytes(float[] f) {
        byte[] b = new byte[f.length];
        for (int i = 0; i < f.length; i++) {
            float v = Math.max(0f, Math.min(1f, f[i])); // clamp so out-of-range values don't wrap around
            b[i] = (byte) Math.round(v * 255f);
        }
        return b;
    }

    // float [0,1] -> byte (0..255)
    public byte[] pack(float[] f) {
        byte[] b = new byte[f.length];
        for (int i = 0; i < f.length; i++) {
            b[i] = (byte) Math.round(Math.max(0f, Math.min(1f, f[i])) * 255f);
        }
        return b;
    }

    // byte -> float [0,1], written into a reusable array
    public float[] unpack(byte[] b) {
        float[] out = new float[b.length];
        for (int i = 0; i < b.length; i++) {
            out[i] = (b[i] & 0xFF) / 255f;   // & 0xFF matters: Java bytes are signed
        }
        return out;
    }
//
//
//    public FloatArray rgbToBitmapDownscaleImage(float[] data, int widthInicio, int heightInicio, int widthFim, int heightFim) {
//        int[] pixels = new int[widthInicio * heightInicio];
//        for (int i = 0; i < pixels.length; i++) {
//            int r = to255(data[i * 3]);
//            int g = to255(data[i * 3 + 1]);
//            int b = to255(data[i * 3 + 2]);
//            pixels[i] = 0xFF000000 | (r << 16) | (g << 8) | b;
//        }
//        Bitmap img = Bitmap.createBitmap(pixels, widthInicio, heightInicio, Bitmap.Config.RGB_565);
//
//        Bitmap resized = Bitmap.createScaledBitmap(img, widthFim, heightFim, false);
//        saveScreenshot(resized, "finalResized.png");
//
////        return bitmapToFloatArray(resized);
//
//        FloatArray result = new FloatArray(widthFim * heightFim * 3);
//
//        int[] pixels2 = new int[widthFim * heightFim];
//        resized.getPixels(pixels2, 0, widthFim, 0, 0, widthFim, heightFim);
//
////        int i = 0;
//        for (int pixel : pixels2) {
//            float r = ((pixel >> 16) & 0xFF) / 255f;
//            float g = ((pixel >> 8) & 0xFF) / 255f;
//            float b = (pixel & 0xFF) / 255f;
//
//            result.add(r);
//            result.add(g);
//            result.add(b);
////            result.set(i++, r);
////            result.set(i++, g);
////            result.set(i++, b);
//        }
//
//        return result;
//    }

//    public void testeUmaScreenshot500Epochs() {
//        screenshot = Bitmap.createBitmap(sfvw.getWidth(), sfvw.getHeight(), Bitmap.Config.RGB_565);
//        screenshotReady = false;
//        PixelCopy.request(sfvw, screenshot,
//                (int result) -> {
//                    if (result != PixelCopy.SUCCESS) {
//                        System.out.println("ERRO");
//                        return;
//                    }
//                    screenshotReady = true;
//                }, Handler.createAsync(Looper.getMainLooper()));
//        while (!screenshotReady) {
////            System.out.println("Aguardando...");
//            PixelDungeonEvaluator.delayInputProcessing(50);
//        }
////        saveScreenshot(bitmap, "screenshotBase.png");
//
//        // Resize to the size the autoencoder was trained on
////        if (screenshot.getConfig() == Bitmap.Config.HARDWARE) {
//        screenshot = screenshot.copy(Bitmap.Config.RGB_565, true);
////        }
//        bitmap = Bitmap.createScaledBitmap(screenshot, PixelDungeonNEAT.imagesWidth, PixelDungeonNEAT.imagesHeight, false);
////        screenshot.recycle();
//        floatArray = new FloatArray(PixelDungeonNEAT.imagesWidth * PixelDungeonNEAT.imagesHeight * 3);
//        bitmap.getPixels(pixelsIntermediario, 0, PixelDungeonNEAT.imagesWidth, 0, 0, PixelDungeonNEAT.imagesWidth, PixelDungeonNEAT.imagesHeight);
//        for (int pixel : pixelsIntermediario) {
//            float r = ((pixel >> 16) & 0xFF) / 255f;
//            float g = ((pixel >> 8) & 0xFF) / 255f;
//            float b = (pixel & 0xFF) / 255f;
//            //rgb
////            floatArray.add(r);
////            floatArray.add(g);
////            floatArray.add(b);
//            // grayscale
//            floatArray.add(0.2989f * r + 0.5870f * g + 0.1140f * b);
//        }
//        saveScreenshot(bitmap, "beforeTraining.png");
//
//        float[] pixelArray = floatArray.toArray();
//        byte[] byteArray = pack(pixelArray);
//
////        PixelDungeonEvaluator.agentBuffer.add(pixelArray);
////        PixelDungeonEvaluator.autoencoder = new SimpleAutoencoder(PixelDungeonNEAT.imagesWidth * PixelDungeonNEAT.imagesHeight, 256, 32, 42L);
//        long s = 42L;
//        Conv2DLayer c1 = new Conv2DLayer(1, 90, 200, 8, 3, 2, 1, s);               // -> 8 x 45 x 100
//        Conv2DLayer c2 = new Conv2DLayer(8, c1.outH(), c1.outW(), 16, 3, 2, 1, s + 1);  // -> 16 x 23 x 50
//        Conv2DLayer c3 = new Conv2DLayer(16, c2.outH(), c2.outW(), 32, 3, 2, 1, s + 2); // -> 32 x 12 x 25
//
//        Layer[] enc = {
//                c1, c2, c3,
//                new DenseLayer(c3.outputSize(), 32, DenseLayer.Activation.LINEAR, s + 3)   // 9600 -> 32
//        };
//        Layer[] dec = {
//                new DenseLayer(32, 64, DenseLayer.Activation.RELU, s + 4),
//                new DenseLayer(64, 90 * 200, DenseLayer.Activation.LINEAR, s + 5)
//        };
//
////        PixelDungeonEvaluator.autoencoder = new SimpleAutoencoder(90 * 200, 32, enc, dec);
//
////        PixelDungeonEvaluator.autoencoder.train(new byte[][]{pack(pixelArray)}, 500, 0.001f);
////        PixelDungeonEvaluator.autoencoder.train(new byte[][]{byteArray,byteArray}, 500, 0.0001f, 2, 10f);
//        PixelDungeonEvaluator.autoencoder.overfitOne(byteArray, 500);
//
////        float mn = Float.MAX_VALUE, mx = -Float.MAX_VALUE;
////        for (float v : pixelArray) { mn = Math.min(mn, v); mx = Math.max(mx, v); }
////        Log.d("AE", "input min=" + mn + " max=" + mx);
////
////        for (int step = 0; step <= 500; step++) {
////            float loss = PixelDungeonEvaluator.autoencoder.trainStep(pixelArray, 0.001f);   // try 0.001, then 0.0001
////            if (step % 25 == 0) Log.d("AE", "step " + step + " loss=" + loss);
////        }
//
//        pixelArray = PixelDungeonEvaluator.autoencoder.reconstruct(byteArray);
//        bitmap = rgbToBitmap(pixelArray, PixelDungeonNEAT.imagesWidth, PixelDungeonNEAT.imagesHeight);
//        saveScreenshot(bitmap, "afterTraining.png");
//
//        Log.d("AE", "Treinamento finalizated");
//    }

        public byte[][] loadFrames(int maxFrames) {
        File dir = new File("/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/files/pngs/");

        File[] files = dir.listFiles((d, name) -> name.toLowerCase().endsWith(".jpg"));
        if (files == null || files.length == 0) {
            throw new IllegalStateException("No PNGs found in " + dir);
        }
        List<File> fileList = new ArrayList<File>();
        for(File f : files)
            fileList.add(f);

//        Arrays.sort(files);
        Collections.shuffle(fileList);

        int count = Math.min(fileList.size(), maxFrames);
        byte[][] frames = new byte[count][];

        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inPreferredConfig = Bitmap.Config.RGB_565;   // software bitmap, avoids the HARDWARE problem

        int loaded = 0;
        for (int i = 0; i < count; i++) {
            // evenly spaced pick if there are more files than maxFrames
            File f = fileList.get((int) ((long) i * files.length / count));
            Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
//            Bitmap bmp = BitmapFactory.decodeStream(ctx.getAssets().open("pngs/" + name), null, opts);
            if (bmp == null) {
                Log.w("AE", "could not decode " + f.getName());
                continue;
            }

            if (loaded == 0) {
                float ratio = (float) bmp.getWidth() / bmp.getHeight();
//                Log.d("AE", "PNG size " + bmp.getWidth() + "x" + bmp.getHeight()
//                        + " ratio=" + ratio + " (target " + (float) W / H + ")");
//                if (Math.abs(ratio - (float) W / H) > 0.05f) {
//                    Log.w("AE", "aspect ratio differs from target: frames will be stretched");
//                }
            }

            frames[loaded++] = bitmapToGrayBytes(bmp, PixelDungeonNEAT.imagesWidth, PixelDungeonNEAT.imagesHeight);   // the same function used on live frames
            bmp.recycle();
        }
        return loaded == count ? frames : Arrays.copyOf(frames, loaded);
    }
}

