package fernandog.android;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.view.PixelCopy;
import android.view.SurfaceView;

import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.utils.FloatArray;
import com.watabou.noosa.Game;

import java.io.File;
import java.io.FileOutputStream;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import fernandog.tcc.ScreenshotUtilInterface;

public class ScreenshotUtil implements ScreenshotUtilInterface {
    public AndroidApplication app;
    public Game game;
    public SurfaceView sfvw;
    public static String path = "/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/";

    public void saveScreenshot(Bitmap bt) {
        try {
            File imageFile = new File(path + "imagemteste.png");
            FileOutputStream outputStream = new FileOutputStream(imageFile);
            bt.compress(Bitmap.CompressFormat.PNG, 100, outputStream);
            outputStream.flush();
            outputStream.close();
        } catch(Exception e) {
            System.out.println("erro");
        }
    }

    public FloatArray gerarScreenshot() {
        Bitmap bitmap = Bitmap.createBitmap(sfvw.getWidth(), sfvw.getHeight(), Bitmap.Config.RGB_565);

        PixelCopy.request(sfvw, bitmap,
                (int result) -> {
                    if (result != PixelCopy.SUCCESS) {
                        System.out.println("ERRO");
                        return;
                    }
                    saveScreenshot(bitmap);
                }, Handler.createAsync(Looper.getMainLooper()));

        return bitmapToFloatArray(bitmap);
    }

    public static int[] convertBMPToPixelArray(Bitmap bitmap) {
        // Get the width and height of the image
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();

        // Create a two-dimensional array to store the pixel data
        int[][] pixelArray = new int[height][width];

        // Iterate through each pixel in the image
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                // Get the RGB value of the pixel
                int rgb = bitmap.getPixel(x, y);
                // Store the RGB value in the pixel array
                pixelArray[y][x] = rgb;
            }
        }

        int[] finalPixelArray = Stream.of(pixelArray)
                                        .flatMapToInt(IntStream::of)
                                        .toArray();

        return finalPixelArray;
    }

    public static FloatArray bitmapToFloatArray(Bitmap source) {
        int width = 216;
        int height = 480;
        int channels = 3;

        // Resize to the size the autoencoder was trained on
        Bitmap resized = Bitmap.createScaledBitmap(source, width, height, true);

        FloatArray result = new FloatArray(width * height * channels);

        int[] pixels = new int[width * height];
        resized.getPixels(pixels, 0, width, 0, 0, width, height);

        int i = 0;
        for (int pixel : pixels) {
            float r = ((pixel >> 16) & 0xFF) / 255f;
            float g = ((pixel >> 8) & 0xFF) / 255f;
            float b = (pixel & 0xFF) / 255f;

            result.set(i++, r);
            result.set(i++, g);
            result.set(i++, b);
        }

        if (resized != source) resized.recycle();
        return result;
    }
}

