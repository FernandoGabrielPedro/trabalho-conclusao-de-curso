package fernandog.tcc;

import com.badlogic.gdx.utils.FloatArray;

public interface ScreenshotUtilInterface {
//    public FloatArray gerarScreenshot();
//    public void rgbToBitmapSaveImage(float[] data, int width, int height, String imgName);
//    public FloatArray rgbToBitmapDownscaleImage(float[] data, int widthInicio, int heightInicio, int widthFim, int heightFim);
    public FloatArray generateInputsAENeat();
    public void setupBitmapScreenshot();
//    public void testeUmaScreenshot500Epochs();
    public void publicSaveRgbToBitmap(float[] data, String fullpath);
    public byte[][] loadFrames(int maxFrames);
    public byte[] pack(float[] f);
    public float[] unpack(byte[] b);
}
