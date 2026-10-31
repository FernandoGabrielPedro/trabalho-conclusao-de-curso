package fernandog.tcc;

import java.io.Serializable;
import java.util.Arrays;
import java.util.Random;

public class DenseLayer implements Layer {
    private static final long serialVersionUID = 2L;

    public enum Activation { RELU, SIGMOID, LINEAR }

    private final int inputSize;
    private final int outputSize;
    private final Activation activation;
    private final float[][] weights; // [out][in]
    private final float[] biases;

    // Scratch buffers (allocated once, never serialized)
    private transient float[] lastInput, lastZ, lastOutput, gradInput;

    // Adam state: only allocated while training, released afterwards
    private transient float[][] gradW, mW, vW;
    private transient float[] gradB, mB, vB;
    private transient int adamStep;

    public DenseLayer(int inputSize, int outputSize, Activation activation, long seed) {
        this.inputSize = inputSize;
        this.outputSize = outputSize;
        this.activation = activation;
        this.weights = new float[outputSize][inputSize];
        this.biases = new float[outputSize];

        Random rand = new Random(seed);
        float scale = (float) Math.sqrt(2.0 / inputSize);
        for (int o = 0; o < outputSize; o++)
            for (int i = 0; i < inputSize; i++)
                weights[o][i] = (float) rand.nextGaussian() * scale;
    }

    public float[] forward(float[] input) {
        ensureForwardBuffers();
        lastInput = input;
        for (int o = 0; o < outputSize; o++) {
            float[] wRow = weights[o];
            float sum = biases[o];
            for (int i = 0; i < inputSize; i++) sum += wRow[i] * input[i];
            lastZ[o] = sum;
            lastOutput[o] = activate(sum);
        }
        return lastOutput; // internal buffer: copy it if you need to keep it
    }

    /**
     * Accumulates gradients (does NOT change weights; call applyAdam after a batch).
     * Returns dLoss/dInput, or null if needInputGrad is false (saves time on the first layer).
     */
    public float[] backward(float[] gradOutput, boolean needInputGrad) {
        ensureTrainingState();
        if (needInputGrad) Arrays.fill(gradInput, 0f); // must be zeroed every call

        for (int o = 0; o < outputSize; o++) {
            float gz = gradOutput[o] * derivative(lastZ[o], lastOutput[o]);
            if (gz == 0f) continue;
            float[] wRow = weights[o];
            float[] gRow = gradW[o];
            if (needInputGrad) {
                for (int i = 0; i < inputSize; i++) {
                    gradInput[i] += wRow[i] * gz;
                    gRow[i] += gz * lastInput[i];
                }
            } else {
                for (int i = 0; i < inputSize; i++) gRow[i] += gz * lastInput[i];
            }
            gradB[o] += gz;
        }
        return needInputGrad ? gradInput : null;
    }

    /** One Adam update using the gradients accumulated over batchSize samples. */
    public void applyAdam(float lr, int batchSize) {
        final float b1 = 0.9f, b2 = 0.999f, eps = 1e-8f;
        adamStep++;
        float c1 = 1f - (float) Math.pow(b1, adamStep);
        float c2 = 1f - (float) Math.pow(b2, adamStep);
        float inv = 1f / batchSize;

        for (int o = 0; o < outputSize; o++) {
            float[] wRow = weights[o], gRow = gradW[o], mRow = mW[o], vRow = vW[o];
            for (int i = 0; i < inputSize; i++) {
                float g = gRow[i] * inv;
                float m = mRow[i] = b1 * mRow[i] + (1f - b1) * g;
                float v = vRow[i] = b2 * vRow[i] + (1f - b2) * g * g;
                wRow[i] -= lr * (m / c1) / ((float) Math.sqrt(v / c2) + eps);
                gRow[i] = 0f;
            }
            float gb = gradB[o] * inv;
            float mb = mB[o] = b1 * mB[o] + (1f - b1) * gb;
            float vb = vB[o] = b2 * vB[o] + (1f - b2) * gb * gb;
            biases[o] -= lr * (mb / c1) / ((float) Math.sqrt(vb / c2) + eps);
            gradB[o] = 0f;
        }
    }

    /** Frees gradient + Adam memory (about 3x the weights). Call after training. */
    public void releaseTrainingState() {
        gradW = mW = vW = null;
        gradB = mB = vB = null;
        adamStep = 0;
    }

    private void ensureForwardBuffers() {
        if (lastZ == null) {
            lastZ = new float[outputSize];
            lastOutput = new float[outputSize];
            gradInput = new float[inputSize];
        }
    }

    private void ensureTrainingState() {
        ensureForwardBuffers();
        if (gradW == null) {
            gradW = new float[outputSize][inputSize];
            mW = new float[outputSize][inputSize];
            vW = new float[outputSize][inputSize];
            gradB = new float[outputSize];
            mB = new float[outputSize];
            vB = new float[outputSize];
        }
    }

    private float activate(float z) {
        switch (activation) {
            case RELU: return z > 0f ? z : 0f;
            case SIGMOID: return 1f / (1f + (float) Math.exp(-z));
            default: return z;
        }
    }

    private float derivative(float z, float a) {
        switch (activation) {
            case RELU: return z > 0f ? 1f : 0f;
            case SIGMOID: return a * (1f - a);
            default: return 1f;
        }
    }
}