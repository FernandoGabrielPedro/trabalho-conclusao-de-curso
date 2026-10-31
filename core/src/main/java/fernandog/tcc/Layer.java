package fernandog.tcc;

import java.io.Serializable;

public interface Layer extends Serializable {
    float[] forward(float[] input);
    float[] backward(float[] gradOutput, boolean needInputGrad);
    void applyAdam(float lr, int batchSize);
    void releaseTrainingState();
}
