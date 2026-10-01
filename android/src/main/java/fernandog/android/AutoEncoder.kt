package fernandog.android

import android.content.Context
import fernandog.tcc.AutoEncoderInterface
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

class AutoEncoder : AutoEncoderInterface {

    // Loads a .tflite file from assets/ and returns a ready-to-use Interpreter
    fun loadModel(context: Context, modelFileName: String) {
        val fileDescriptor = context.assets.openFd(modelFileName)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val modelBuffer: MappedByteBuffer = inputStream.channel.map(
            FileChannel.MapMode.READ_ONLY,
            fileDescriptor.startOffset,
            fileDescriptor.declaredLength
        )

        InterpreterHolder.interpreter = Interpreter(modelBuffer);
//        return Interpreter(modelBuffer)
    }

    // Runs the encoder on one preprocessed frame, returns the latent vector
//    fun runInference(interpreter: Interpreter, pixels: FloatArray, latentDim: Int): FloatArray {
    override fun runInference(pixels: FloatArray, latentDim: Int): FloatArray {
        val inputBuffer = ByteBuffer.allocateDirect(pixels.size * 4).apply {
            order(ByteOrder.nativeOrder())
            pixels.forEach { putFloat(it) }
            rewind()
        }

        val output = Array(1) { FloatArray(latentDim) }
        InterpreterHolder.interpreter.run(inputBuffer, output)

        return output[0]
    }
}