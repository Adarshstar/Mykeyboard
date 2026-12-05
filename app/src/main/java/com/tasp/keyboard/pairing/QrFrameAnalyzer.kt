package com.tasp.keyboard.pairing

import androidx.camera.core.ImageProxy
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer

class QrFrameAnalyzer(private val onDecoded: (String) -> Unit) : androidx.camera.core.ImageAnalysis.Analyzer {

    private val reader = MultiFormatReader()
    @Volatile private var resultDelivered = false

    override fun analyze(image: ImageProxy) {
        if (resultDelivered) {
            image.close()
            return
        }
        runCatching {
            val yPlane = image.planes[0].buffer
            val data = ByteArray(yPlane.remaining())
            yPlane.get(data)

            val source = PlanarYUVLuminanceSource(
                data, image.width, image.height, 0, 0, image.width, image.height, false
            )
            val bitmap = BinaryBitmap(HybridBinarizer(source))
            val result = reader.decode(bitmap)
            resultDelivered = true
            onDecoded(result.text)
        }.let { result ->

            if (result.isFailure && result.exceptionOrNull() !is NotFoundException) {
            }
        }
        image.close()
    }
}
