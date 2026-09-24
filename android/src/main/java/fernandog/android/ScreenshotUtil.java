package fernandog.android;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.view.PixelCopy;
import android.view.SurfaceView;

import com.badlogic.gdx.backends.android.AndroidApplication;
import com.watabou.noosa.Game;

import java.io.File;
import java.io.FileOutputStream;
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

    public void gerarScreenshot() {
        Bitmap bitmap = Bitmap.createBitmap(sfvw.getWidth(), sfvw.getHeight(), Bitmap.Config.RGB_565);

//        Surface surface = sfvw.getHolder().getSurface();
        PixelCopy.request(sfvw, bitmap,
                (int result) -> {
                    if (result != PixelCopy.SUCCESS) {
                        System.out.println("ERRO");
                        return;
                    }
                    saveScreenshot(bitmap);
                }, Handler.createAsync(Looper.getMainLooper()));
    }
}

