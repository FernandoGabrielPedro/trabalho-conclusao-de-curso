package fernandog.tcc;

import org.encog.engine.network.activation.ActivationLinear;
import org.encog.engine.network.activation.ActivationReLU;
import org.encog.mathutil.randomize.XaiverRandomizer;
import org.encog.ml.data.MLDataPair;
import org.encog.ml.data.MLDataSet;
import org.encog.ml.data.MLData;
import org.encog.ml.data.basic.BasicMLDataPair;
import org.encog.neural.networks.BasicNetwork;
import org.encog.neural.networks.layers.BasicLayer;
import org.encog.neural.networks.training.propagation.resilient.ResilientPropagation;

import java.io.*;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.function.Consumer;

/**
 * Dense autoencoder built on Encog (pure Java, no native libraries, so it can live in :core).
 *
 *   input -> (x - meanImage) -> hidden(ReLU) -> latent(LINEAR) -> hidden(ReLU) -> output(LINEAR)
 *
 * Add to the module's build.gradle:   implementation 'org.encog:encog-core:3.4'
 *
 * Frames are stored as byte[] (0..255) and converted to doubles one record at a time,
 * so the training set never exists as a full double[][] copy in memory.
 * Not thread-safe: do not call encode()/reconstruct() while train() is running.
 */
public class AutoEncoderv3 {

    private final int inputSize, hiddenSize, latentSize;
    private final float[] mean;
    private boolean meanFitted = false;
    private BasicNetwork network;
    private Consumer<String> logger = s -> {};
    private final Random rand = new Random(42);
    private double rpropInitialStep = 0.001;   // Encog's default (0.1) is far too large for thousands of inputs
    private double rpropMaxStep = 0.05;        // Encog's default (50) is also far too large

    // Encoder weights copied out of Encog so encode() is a fast plain-float forward pass.
    private final float[][] w1, w2;
    private final float[] b1, b2, residual, hiddenBuf;

    public AutoEncoderv3(int inputSize, int hiddenSize, int latentSize) {
        this.inputSize = inputSize;
        this.hiddenSize = hiddenSize;
        this.latentSize = latentSize;
        this.mean = new float[inputSize];
        this.w1 = new float[hiddenSize][inputSize];
        this.b1 = new float[hiddenSize];
        this.w2 = new float[latentSize][hiddenSize];
        this.b2 = new float[latentSize];
        this.residual = new float[inputSize];
        this.hiddenBuf = new float[hiddenSize];

        network = new BasicNetwork();
        network.addLayer(new BasicLayer(null, true, inputSize));
        network.addLayer(new BasicLayer(new ActivationReLU(), true, hiddenSize));
        network.addLayer(new BasicLayer(new ActivationLinear(), true, latentSize));
        network.addLayer(new BasicLayer(new ActivationReLU(), true, hiddenSize));
        network.addLayer(new BasicLayer(new ActivationLinear(), false, inputSize));
        network.getStructure().finalizeStructure();
        new XaiverRandomizer().randomize(network);
        refreshEncoderCache();
    }

    public void setLogger(Consumer<String> l) { this.logger = l; }

    public int getLatentSize() { return latentSize; }

    /** RPROP step limits. Lower them if the first iterations show a huge validation error. */
    public void setRpropSteps(double initialStep, double maxStep) {
        this.rpropInitialStep = initialStep;
        this.rpropMaxStep = maxStep;
    }

    /** Mean image of the dataset. train() calls it automatically the first time. */
    public void fitMean(byte[][] frames) {
        Arrays.fill(mean, 0f);
        for (byte[] f : frames)
            for (int i = 0; i < inputSize; i++) mean[i] += (f[i] & 0xFF) / 255f / frames.length;
        meanFitted = true;
    }

    /**
     * Full-batch RPROP training (multi-threaded by Encog) with a 10% held-out set, early stopping,
     * and restore of the best weights. One iteration = one pass over all training frames.
     * Returns the best held-out per-pixel MSE.
     */
    public float train(byte[][] frames, int maxIterations) {
//        if (frames.length < 10) { logger.accept("train: need at least 10 frames"); return Float.NaN; }
//        if (!meanFitted) fitMean(frames);

        int n = frames.length;
        int[] idx = new int[n];
        for (int i = 0; i < n; i++) idx[i] = i;
        for (int i = n - 1; i > 0; i--) { int j = rand.nextInt(i + 1); int t = idx[i]; idx[i] = idx[j]; idx[j] = t; }

        int valCount = Math.max(1, n / 10);
        FrameSet val = new FrameSet(frames, idx, 0, valCount, mean, inputSize);
        FrameSet trainSet = new FrameSet(frames, idx, valCount, n, mean, inputSize);
//        FrameSet trainSet = new FrameSet(frames, idx, 0, valCount, mean, inputSize);

        double baseline = meanImageMse(val);
        System.out.println(String.format(Locale.US, "train %d / val %d frames, baseline (mean image) mse=%.6f",
                n - valCount, valCount, baseline));

        double[] weights = network.getFlat().getWeights();
        double[] bestWeights = weights.clone();
        double best = Double.MAX_VALUE;
        int stale = 0;

        ResilientPropagation rprop = new ResilientPropagation(network, trainSet, rpropInitialStep, rpropMaxStep);
        for (int it = 1; it <= maxIterations; it++) {
            rprop.iteration();
            double valErr = network.calculateError(val);
            System.out.println(String.format(Locale.US, "iter %d train=%.6f val=%.6f (%.0f%% of baseline)",
                    it, rprop.getError(), valErr, 100.0 * valErr / baseline));
            PixelDungeonEvaluator.escreverRelatorioAutoencoder(it, rprop.getError(), valErr, 100.0 * valErr / baseline);
            if (valErr < best * 0.995) {
                best = valErr;
                System.arraycopy(weights, 0, bestWeights, 0, weights.length);
                stale = 0;
            }
//            else if (++stale >= patience) {
//                logger.accept("early stop");
//                break;
//            }
        }
        rprop.finishTraining();
        System.arraycopy(bestWeights, 0, weights, 0, weights.length);   // roll back to the best iteration
        refreshEncoderCache();
        return (float) best;
    }

    /** Frame -> latent vector (the NEAT input). Plain float math, no Encog overhead. */
    public float[] encode(byte[] frame) {
        for (int i = 0; i < inputSize; i++) residual[i] = (frame[i] & 0xFF) / 255f - mean[i];
        for (int h = 0; h < hiddenSize; h++) {
            float[] w = w1[h];
            float s = b1[h];
            for (int i = 0; i < inputSize; i++) s += w[i] * residual[i];
            hiddenBuf[h] = s > 0f ? s : 0f;
        }
        float[] out = new float[latentSize];
        for (int l = 0; l < latentSize; l++) {
            float[] w = w2[l];
            float s = b2[l];
            for (int h = 0; h < hiddenSize; h++) s += w[h] * hiddenBuf[h];
            out[l] = s;
        }
        return out;
    }

    /** Frame -> reconstruction in [0,1], for visual checks. */
    public float[] reconstruct(byte[] frame) {
        double[] in = new double[inputSize];
        double[] out = new double[inputSize];
        for (int i = 0; i < inputSize; i++) in[i] = (frame[i] & 0xFF) / 255.0 - mean[i];
        network.compute(in, out);
        float[] r = new float[inputSize];
        for (int i = 0; i < inputSize; i++) r[i] = (float) Math.max(0.0, Math.min(1.0, out[i] + mean[i]));
        return r;
    }

    /** Box-filter downscale by 2 (e.g. 200x90 -> 100x45) to shrink the network and its memory use. */
    public static byte[] downsample2x(byte[] src, int w, int h) {
        int ow = w / 2, oh = h / 2;
        byte[] out = new byte[ow * oh];
        for (int y = 0; y < oh; y++) {
            for (int x = 0; x < ow; x++) {
                int a = src[(2 * y) * w + 2 * x] & 0xFF, b = src[(2 * y) * w + 2 * x + 1] & 0xFF;
                int c = src[(2 * y + 1) * w + 2 * x] & 0xFF, d = src[(2 * y + 1) * w + 2 * x + 1] & 0xFF;
                out[y * ow + x] = (byte) ((a + b + c + d + 2) / 4);
            }
        }
        return out;
    }

    /** Compact binary save (weights stored as floats). Encog's own XML persistence is far too big for this. */
    public void save(boolean pretreino) throws IOException {
        File file;
        if (pretreino)
            file = new File("/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/files/autoencoder/autoencoderV3pretreino.bin");
        else
            file = new File("/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/files/autoencoder/autoencoderV3.bin");
        double[] w = network.getFlat().getWeights();
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(file)))) {
            out.writeInt(inputSize); out.writeInt(hiddenSize); out.writeInt(latentSize);
            for (float v : mean) out.writeFloat(v);
            out.writeInt(w.length);
            for (double v : w) out.writeFloat((float) v);
        }
    }

    public void load() throws IOException {
//        File file = new File("/data/data/com.shatteredpixel.shatteredpixeldungeon.indev/files/autoencoder/autoencoderV3.bin");
        File file = new File(PixelDungeonEvaluator.autoencoderResultadoAENEAT);
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(file)))) {
            if (in.readInt() != inputSize || in.readInt() != hiddenSize || in.readInt() != latentSize)
                throw new IOException("saved model has a different architecture");
            for (int i = 0; i < inputSize; i++) mean[i] = in.readFloat();
            double[] w = network.getFlat().getWeights();
            if (in.readInt() != w.length) throw new IOException("weight count mismatch");
            for (int i = 0; i < w.length; i++) w[i] = in.readFloat();
        }
        meanFitted = true;
        refreshEncoderCache();
    }

    // ---- internals ----

    private void refreshEncoderCache() {
        for (int h = 0; h < hiddenSize; h++) {
            for (int i = 0; i < inputSize; i++) w1[h][i] = (float) network.getWeight(0, i, h);
            b1[h] = (float) network.getWeight(0, inputSize, h);          // the bias neuron is the last neuron of a layer
        }
        for (int l = 0; l < latentSize; l++) {
            for (int h = 0; h < hiddenSize; h++) w2[l][h] = (float) network.getWeight(1, h, l);
            b2[l] = (float) network.getWeight(1, hiddenSize, l);
        }
    }

    private double meanImageMse(FrameSet set) {
        double total = 0;
        int count = (int) set.getRecordCount();
        for (int r = 0; r < count; r++) {
            byte[] f = set.frameAt(r);
            for (int i = 0; i < inputSize; i++) {
                double d = (f[i] & 0xFF) / 255.0 - mean[i];
                total += d * d;
            }
        }
        return total / ((double) count * inputSize);
    }

    /** Lazy dataset: builds each (input, ideal) pair from a byte[] frame on demand. */
    private static final class FrameSet implements MLDataSet {
        private final byte[][] frames;
        private final int[] idx;
        private final int from, to, size;
        private final float[] mean;

        FrameSet(byte[][] frames, int[] idx, int from, int to, float[] mean, int size) {
            this.frames = frames; this.idx = idx; this.from = from; this.to = to;
            this.mean = mean; this.size = size;
        }

        byte[] frameAt(int record) { return frames[idx[from + record]]; }

        @Override public int getIdealSize() { return size; }
        @Override public int getInputSize() { return size; }
        @Override public boolean isSupervised() { return true; }
        @Override public long getRecordCount() { return to - from; }
        @Override public int size() { return to - from; }

        @Override public void getRecord(long index, MLDataPair pair) {
            byte[] f = frameAt((int) index);
            double[] in = pair.getInputArray();
            double[] ideal = pair.getIdealArray();
            for (int i = 0; i < size; i++) {
                double v = (f[i] & 0xFF) / 255.0 - mean[i];
                in[i] = v;
                ideal[i] = v;          // autoencoder: the target is the input itself
            }
        }

        @Override public MLDataSet openAdditional() { return new FrameSet(frames, idx, from, to, mean, size); }
        @Override public MLDataPair get(int index) {
            MLDataPair p = BasicMLDataPair.createPair(size, size);
            getRecord(index, p);
            return p;
        }
        @Override public Iterator<MLDataPair> iterator() {
            return new Iterator<MLDataPair>() {
                int i = 0;
                @Override public boolean hasNext() { return i < size(); }
                @Override public MLDataPair next() {
                    if (!hasNext()) throw new NoSuchElementException();
                    return get(i++);
                }
            };
        }
        @Override public void add(MLData data1) { throw new UnsupportedOperationException(); }
        @Override public void add(MLData in, MLData ideal) { throw new UnsupportedOperationException(); }
        @Override public void add(MLDataPair pair) { throw new UnsupportedOperationException(); }
        @Override public void close() { }
    }
}