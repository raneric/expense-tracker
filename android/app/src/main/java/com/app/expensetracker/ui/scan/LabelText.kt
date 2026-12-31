package com.app.expensetracker.ui.scan

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Point
import androidx.camera.core.ImageCapture
import androidx.camera.core.takePicture
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.roundToIntRect
import com.app.expensetracker.model.ShelfLabel
import com.app.expensetracker.model.TextLine
import com.app.expensetracker.model.readShelfLabel
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.math.hypot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Takes a photo and reads the label inside [frame], a part of the preview of size [view].
 * The photo stays in memory, and the text is read on the phone.
 */
internal suspend fun ImageCapture.readLabel(frame: Rect, view: IntSize): ShelfLabel {
    val photo = takePicture()
    val label = withContext(Dispatchers.Default) {
        photo.use { it.toBitmap().turned(it.imageInfo.rotationDegrees) }.cropped(frame, view)
    }
    return TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).use { reader ->
        readShelfLabel(reader.process(InputImage.fromBitmap(label, 0)).await().lines())
    }
}

/**
 * Where a part of the preview is on the photo. Both have the same shape at
 * first, but the preview is enlarged to fill the screen and loses its edges.
 */
internal fun frameOnPhoto(frame: Rect, view: IntSize, photo: IntSize): IntRect {
    val scale = maxOf(view.width.toFloat() / photo.width, view.height.toFloat() / photo.height)
    val hiddenLeft = (photo.width * scale - view.width) / 2
    val hiddenTop = (photo.height * scale - view.height) / 2
    val onPhoto = frame.translate(hiddenLeft, hiddenTop)
    return Rect(onPhoto.left / scale, onPhoto.top / scale, onPhoto.right / scale, onPhoto.bottom / scale)
        .intersect(Rect(0f, 0f, photo.width.toFloat(), photo.height.toFloat()))
        .roundToIntRect()
}

private fun Bitmap.cropped(frame: Rect, view: IntSize): Bitmap {
    val part = frameOnPhoto(frame, view, IntSize(width, height))
    return Bitmap.createBitmap(this, part.left, part.top, part.width, part.height)
}

private fun Bitmap.turned(degrees: Int): Bitmap =
    if (degrees == 0) this else Bitmap.createBitmap(this, 0, 0, width, height, Matrix().apply { postRotate(degrees.toFloat()) }, true)

private fun Text.lines(): List<TextLine> = textBlocks.flatMap { it.lines }.map { line ->
    // Along the letters: the box around a tilted line is taller than its text.
    val height = line.cornerPoints?.let { it[0].distanceTo(it[3]) } ?: line.boundingBox?.height()?.toFloat() ?: 0f
    TextLine(line.text, height)
}

private fun Point.distanceTo(other: Point) = hypot((x - other.x).toFloat(), (y - other.y).toFloat())
