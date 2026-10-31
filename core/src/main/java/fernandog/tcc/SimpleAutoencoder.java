package fernandog.tcc;

import java.io.*;
import java.util.Locale;
import java.util.Random;
import java.util.function.Consumer;

/**
 * Dense autoencoder that works on the RESIDUAL from the mean image:
 *   input -> (x - mean) -> hidden(ReLU) -> latent(LINEAR) -> hidden(ReLU) -> output(LINEAR)
 * Pure Java, no Android imports, so it can live in :core.
 */
public class SimpleAutoencoder implements Serializable {
    private static final long serialVersionUID = 2L;

    private final Layer[] encoder;
    private final Layer[] decoder;
    private final int inputSize;
    private final int latentSize;
    private final float[] mean;
    private boolean meanFitted = false;

    private transient float[] residual, gradOut;
    private transient Consumer<String> logger;
    private transient Random rand;

    public SimpleAutoencoder(int inputSize, int hiddenSize, int latentSize, long seed) {
        this.inputSize = inputSize;
        this.latentSize = latentSize;
        this.mean = new float[inputSize];
        encoder = new DenseLayer[] {
                new DenseLayer(inputSize, hiddenSize, DenseLayer.Activation.RELU, seed),
                new DenseLayer(hiddenSize, latentSize, DenseLayer.Activation.LINEAR, seed + 1)
        };
        decoder = new DenseLayer[] {
                new DenseLayer(latentSize, hiddenSize, DenseLayer.Activation.RELU, seed + 2),
                new DenseLayer(hiddenSize, inputSize, DenseLayer.Activation.LINEAR, seed + 3)
        };
//        setLogger(s -> Logger.d("AE", s));
    }

    public SimpleAutoencoder(int inputSize, int latentSize, Layer[] encoder, Layer[] decoder) {
        this.inputSize = inputSize;
        this.latentSize = latentSize;
        this.mean = new float[inputSize];
        this.encoder = encoder;
        this.decoder = decoder;
    }

    /** e.g. ae.setLogger(s -> Log.d("AE", s)) from the android module. */
    public void setLogger(Consumer<String> logger) { this.logger = logger; }

    /** Computes the mean image. Called automatically on the first train(); call it
     *  yourself with a varied set of frames if the first batch is unrepresentative. */
    public void fitMean(byte[][] data) {
        java.util.Arrays.fill(mean, 0f);
        for (byte[] x : data)
            for (int i = 0; i < inputSize; i++) mean[i] += x[i] / data.length;
        meanFitted = true;
    }

    /** Frame -> latent vector (returns a copy, safe to keep). Not thread-safe. */
    public float[] encode(float[] pixels) {
        ensureScratch();
        toResidual(pixels);
        float[] x = residual;
        for (Layer l : encoder) x = l.forward(x);
        return x.clone();
    }

    public float[] encode(byte[] pixels) {
        ensureScratch();
        toResidual(pixels);
        float[] x = residual;
        for (Layer l : encoder) x = l.forward(x);
        return x.clone();
    }

    /** Frame -> reconstructed frame in [0,1], for visual checks. */
    public float[] reconstruct(float[] pixels) {
        ensureScratch();
        toResidual(pixels);
        float[] out = forwardFull(residual);
        float[] result = new float[inputSize];
        for (int i = 0; i < inputSize; i++)
            result[i] = Math.max(0f, Math.min(1f, out[i] + mean[i]));
        return result;
    }

    /** Frame -> reconstructed frame in [0,1], for visual checks. */
//    public float[] reconstruct(byte[] pixels) {
//        ensureScratch();
//        toResidual(pixels);
//        float[] out = forwardFull(residual);
//        float[] result = new float[inputSize];
//        for (int i = 0; i < inputSize; i++)
//            result[i] = Math.max(0f, Math.min(1f, out[i] + mean[i]));
//        return result;
//    }

    /**
     * Mini-batch Adam training with a 10% held-out split and early stopping.
     * focusWeight: extra loss weight on pixels that differ from the mean image
     * (0 = plain MSE, ~10 = moving sprites count much more). Returns last val loss.
     */
    public float train(byte[][] data, int epochs, float lr, int batchSize, float focusWeight) {
        if (data.length < 4) { log("train: not enough frames (" + data.length + ")"); return Float.NaN; }
        ensureScratch();
        if (!meanFitted) fitMean(data);

        int n = data.length;
        int[] idx = new int[n];
        for (int i = 0; i < n; i++) idx[i] = i;
        shuffle(idx, 0, n);
        int valCount = Math.max(1, n / 10);   // idx[0..valCount) = validation
        int trainCount = n - valCount;

        float baseline = baselineMse(data, idx, 0, valCount);
        log(String.format(Locale.US, "train: %d train / %d val frames, baseline(mean image) mse=%.6f",
                trainCount, valCount, baseline));

        float bestVal = Float.MAX_VALUE, lastVal = Float.NaN;
        int stale = 0;

        for (int epoch = 1; epoch <= epochs; epoch++) {
            shuffle(idx, valCount, n);
            double total = 0;

            for (int start = valCount; start < n; start += batchSize) {
                int end = Math.min(start + batchSize, n);
                for (int k = start; k < end; k++) {
                    toResidual(data[idx[k]]);   // if you store byte[] frames, convert here instead
                    float[] out = forwardFull(residual);
                    for (int i = 0; i < inputSize; i++) {
                        float diff = out[i] - residual[i];
                        float w = 1f + focusWeight * Math.abs(residual[i]);
                        gradOut[i] = w * diff;
                        total += diff * diff;
                    }
                    backwardFull(gradOut);
                }
                int count = end - start;
                for (Layer l : encoder) l.applyAdam(lr, count);
                for (Layer l : decoder) l.applyAdam(lr, count);
            }

            float trainLoss = (float) (total / ((double) trainCount * inputSize));
            lastVal = evaluate(data, idx, 0, valCount);
            log(String.format(Locale.US, "epoch %d train=%.6f val=%.6f (%.0f%% of baseline)",
                    epoch, trainLoss, lastVal, 100f * lastVal / baseline));

            if (lastVal < bestVal * 0.99f) { bestVal = lastVal; stale = 0; }
            else if (++stale >= 8) { log("early stop: val loss stopped improving"); break; }

            //Printa uma imagem reutilizada só pra teste
            Random rand = new Random();
            byte[] randomImage = data[Math.abs(rand.nextInt() % data.length)];
            PixelDungeonEvaluator.screenshotUtil.publicSaveRgbToBitmap(unpack(randomImage), "/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/PretrainVerif/epoch" + epoch + "original.png");
            float[] reconstructed = reconstruct(randomImage);
            PixelDungeonEvaluator.screenshotUtil.publicSaveRgbToBitmap(reconstructed, "/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/PretrainVerif/epoch" + epoch + "reconstructed.png");
        }

//        for (Layer l : encoder) l.releaseTrainingState();
//        for (Layer l : decoder) l.releaseTrainingState();
        return lastVal;
    }

    // byte -> float [0,1], written into a reusable array
    public static float[] unpack(byte[] b) {
        float[] out = new float[b.length];
        for (int i = 0; i < b.length; i++) {
            out[i] = (b[i] & 0xFF) / 255f;   // & 0xFF matters: Java bytes are signed
        }
        return out;
    }

    // ---- internals ----

    private float[] forwardFull(float[] r) {
        float[] x = r;
        for (Layer l : encoder) x = l.forward(x);
        for (Layer l : decoder) x = l.forward(x);
        return x;
    }

    private void backwardFull(float[] g) {
        for (int i = decoder.length - 1; i >= 0; i--) g = decoder[i].backward(g, true);
        for (int i = encoder.length - 1; i >= 0; i--) g = encoder[i].backward(g, i != 0);
    }

    private float evaluate(byte[][] data, int[] idx, int from, int to) {
        double total = 0;
        for (int k = from; k < to; k++) {
            toResidual(data[idx[k]]);
            float[] out = forwardFull(residual);
            for (int i = 0; i < inputSize; i++) {
                float d = out[i] - residual[i];
                total += d * d;
            }
        }
        return (float) (total / ((double) (to - from) * inputSize));
    }

    private float baselineMse(byte[][] data, int[] idx, int from, int to) {
        double total = 0;
        for (int k = from; k < to; k++) {
            toResidual(data[idx[k]]);
            for (int i = 0; i < inputSize; i++) total += residual[i] * residual[i];
        }
        return (float) (total / ((double) (to - from) * inputSize));
    }

    private void toResidual(float[] x) {
        for (int i = 0; i < inputSize; i++) residual[i] = x[i] - mean[i];
    }

    private void toResidual(byte[] x) {
        for (int i = 0; i < inputSize; i++) {
            residual[i] = (x[i] & 0xFF) / 255f - mean[i];
        }
    }

    private void ensureScratch() {
        if (residual == null) { residual = new float[inputSize]; gradOut = new float[inputSize]; }
    }

    private void shuffle(int[] a, int from, int to) {
        if (rand == null) rand = new Random();
        for (int i = to - 1; i > from; i--) {
            int j = from + rand.nextInt(i - from + 1);
            int t = a[i]; a[i] = a[j]; a[j] = t;
        }
    }

    private void log(String s) {
        if (logger != null) logger.accept(s); else System.out.println(s);
    }

    public int getLatentSize() { return latentSize; }

    public void save(File file) throws IOException {
        try (ObjectOutputStream out = new ObjectOutputStream(new BufferedOutputStream(new FileOutputStream(file)))) {
            out.writeObject(this);
        }
    }

    public static SimpleAutoencoder load(File file) throws IOException, ClassNotFoundException {
        try (ObjectInputStream in = new ObjectInputStream(new BufferedInputStream(new FileInputStream(file)))) {
            return (SimpleAutoencoder) in.readObject();
        }
    }

    /** Trains on ONE frame for a fixed number of steps (no validation, no early stop). */
    public void overfitTest(byte[] frame, int steps, float lr, float focusWeight) {
        ensureScratch();
        toResidual(frame);
        double base = 0;
        for (int i = 0; i < inputSize; i++) base += residual[i] * residual[i];
        log(String.format(Locale.US, "overfit: baseline (predict mean image) mse=%.6f", base / inputSize));

        for (int step = 0; step <= steps; step++) {
            toResidual(frame);
            float[] out = forwardFull(residual);
            double total = 0;
            for (int i = 0; i < inputSize; i++) {
                float diff = out[i] - residual[i];
                gradOut[i] = (1f + focusWeight * Math.abs(residual[i])) * diff;
                total += diff * diff;
            }
            if (step % 25 == 0) {
                log(String.format(Locale.US, "overfit step %d mse=%.6f", step, total / inputSize));
            }
            backwardFull(gradOut);
            for (Layer l : encoder) l.applyAdam(lr, 1);
            for (Layer l : decoder) l.applyAdam(lr, 1);
        }

        for (Layer l : encoder) l.releaseTrainingState();
        for (Layer l : decoder) l.releaseTrainingState();
    }

    /** Same as reconstruct(float[]) but for byte[] frames. */
    public float[] reconstruct(byte[] pixels) {
        ensureScratch();
        toResidual(pixels);
        float[] out = forwardFull(residual);
        float[] result = new float[inputSize];
        for (int i = 0; i < inputSize; i++) {
            result[i] = Math.max(0f, Math.min(1f, out[i] + mean[i]));
        }
        return result;
    }
}