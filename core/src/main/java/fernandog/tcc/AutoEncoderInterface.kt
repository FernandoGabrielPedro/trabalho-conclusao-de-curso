package fernandog.tcc

interface AutoEncoderInterface {
    fun runInference(pixels: FloatArray, latentDim: Int): FloatArray
}