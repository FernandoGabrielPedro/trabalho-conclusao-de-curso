package fernandog.tcc;

import java.util.Arrays;
import java.util.Random;

public class Conv2DLayer implements Layer {
    private static final long serialVersionUID = 1L;

    private final int inC, inH, inW, outC, k, stride, pad, outH, outW;
    private final float[] w;   // [outC][inC][k][k] flattened
    private final float[] b;   // [outC]

    private transient float[] lastInput, lastZ, lastOut, gradInput;
    private transient float[] gradW, mW, vW, gradB, mB, vB;
    private transient int adamStep;

    public Conv2DLayer(int inC, int inH, int inW, int outC, int k, int stride, int pad, long seed) {
        this.inC = inC; this.inH = inH; this.inW = inW;
        this.outC = outC; this.k = k; this.stride = stride; this.pad = pad;
        this.outH = (inH + 2 * pad - k) / stride + 1;
        this.outW = (inW + 2 * pad - k) / stride + 1;
        this.w = new float[outC * inC * k * k];
        this.b = new float[outC];
        Random r = new Random(seed);
        float scale = (float) Math.sqrt(2.0 / (inC * k * k));
        for (int i = 0; i < w.length; i++) w[i] = (float) r.nextGaussian() * scale;
    }

    public int outH() { return outH; }
    public int outW() { return outW; }
    public int outputSize() { return outC * outH * outW; }

    @Override
    public float[] forward(float[] in) {
        ensureForward();
        lastInput = in;
        for (int f = 0; f < outC; f++) {
            for (int oy = 0; oy < outH; oy++) {
                for (int ox = 0; ox < outW; ox++) {
                    float sum = b[f];
                    for (int c = 0; c < inC; c++) {
                        for (int ky = 0; ky < k; ky++) {
                            int iy = oy * stride - pad + ky;
                            if (iy < 0 || iy >= inH) continue;
                            for (int kx = 0; kx < k; kx++) {
                                int ix = ox * stride - pad + kx;
                                if (ix < 0 || ix >= inW) continue;
                                sum += w[((f * inC + c) * k + ky) * k + kx] * in[(c * inH + iy) * inW + ix];
                            }
                        }
                    }
                    int o = (f * outH + oy) * outW + ox;
                    lastZ[o] = sum;
                    lastOut[o] = sum > 0f ? sum : 0f;
                }
            }
        }
        return lastOut;
    }

    @Override
    public float[] backward(float[] gradOut, boolean needInputGrad) {
        ensureTraining();
        if (needInputGrad) Arrays.fill(gradInput, 0f);
        for (int f = 0; f < outC; f++) {
            for (int oy = 0; oy < outH; oy++) {
                for (int ox = 0; ox < outW; ox++) {
                    int o = (f * outH + oy) * outW + ox;
                    if (lastZ[o] <= 0f) continue;          // ReLU derivative
                    float gz = gradOut[o];
                    if (gz == 0f) continue;
                    gradB[f] += gz;
                    for (int c = 0; c < inC; c++) {
                        for (int ky = 0; ky < k; ky++) {
                            int iy = oy * stride - pad + ky;
                            if (iy < 0 || iy >= inH) continue;
                            for (int kx = 0; kx < k; kx++) {
                                int ix = ox * stride - pad + kx;
                                if (ix < 0 || ix >= inW) continue;
                                int wi = ((f * inC + c) * k + ky) * k + kx;
                                int ii = (c * inH + iy) * inW + ix;
                                gradW[wi] += gz * lastInput[ii];
                                if (needInputGrad) gradInput[ii] += gz * w[wi];
                            }
                        }
                    }
                }
            }
        }
        return needInputGrad ? gradInput : null;
    }

    @Override
    public void applyAdam(float lr, int batchSize) {
        final float b1 = 0.9f, b2 = 0.999f, eps = 1e-8f;
        adamStep++;
        float c1 = 1f - (float) Math.pow(b1, adamStep);
        float c2 = 1f - (float) Math.pow(b2, adamStep);
        float inv = 1f / batchSize;
        for (int i = 0; i < w.length; i++) {
            float g = gradW[i] * inv;
            float m = mW[i] = b1 * mW[i] + (1f - b1) * g;
            float v = vW[i] = b2 * vW[i] + (1f - b2) * g * g;
            w[i] -= lr * (m / c1) / ((float) Math.sqrt(v / c2) + eps);
            gradW[i] = 0f;
        }
        for (int i = 0; i < b.length; i++) {
            float g = gradB[i] * inv;
            float m = mB[i] = b1 * mB[i] + (1f - b1) * g;
            float v = vB[i] = b2 * vB[i] + (1f - b2) * g * g;
            b[i] -= lr * (m / c1) / ((float) Math.sqrt(v / c2) + eps);
            gradB[i] = 0f;
        }
    }

    @Override
    public void releaseTrainingState() {
        gradW = mW = vW = gradB = mB = vB = null;
        adamStep = 0;
    }

    private void ensureForward() {
        if (lastZ == null) {
            lastZ = new float[outputSize()];
            lastOut = new float[outputSize()];
            gradInput = new float[inC * inH * inW];
        }
    }

    private void ensureTraining() {
        ensureForward();
        if (gradW == null) {
            gradW = new float[w.length]; mW = new float[w.length]; vW = new float[w.length];
            gradB = new float[b.length]; mB = new float[b.length]; vB = new float[b.length];
        }
    }
}