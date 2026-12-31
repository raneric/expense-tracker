package com.app.expensetracker.ui.scan

import android.util.Log
import android.util.Size as PixelSize
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.app.expensetracker.R
import com.app.expensetracker.model.ShelfLabel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch

internal enum class ScanStep(val message: Int) {
    Aim(R.string.scan_aim),
    Reading(R.string.scan_reading),
    NoPrice(R.string.scan_no_price),
    NoCamera(R.string.scan_no_camera),
}

/** The camera over the whole screen, until a label with a price has been read. Needs the camera permission. */
@Composable
fun LabelScanner(onRead: (ShelfLabel) -> Unit, onClose: () -> Unit) = Dialog(
    onDismissRequest = onClose,
    properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val capture = remember { ImageCapture.Builder().setResolutionSelector(PHOTO_SIZE).build() }
    var preview by remember { mutableStateOf<SurfaceRequest?>(null) }
    var step by remember { mutableStateOf(ScanStep.Aim) }

    LaunchedEffect(lifecycleOwner) {
        try {
            val cameras = ProcessCameraProvider.awaitInstance(context)
            val previewCase = Preview.Builder().setResolutionSelector(PREVIEW_SIZE).build()
            previewCase.setSurfaceProvider { preview = it }
            try {
                cameras.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, previewCase, capture)
                awaitCancellation()
            } finally {
                cameras.unbind(previewCase, capture)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // CameraX has a different exception for each way a camera can be missing or busy.
            Log.w("LabelScanner", "No camera", e)
            step = ScanStep.NoCamera
        }
    }

    ScannerScreen(
        step = step,
        isReady = preview != null,
        onCapture = { frame, view ->
            step = ScanStep.Reading
            scope.launch {
                step = try {
                    val label = capture.readLabel(frame, view)
                    if (label.prices.isEmpty()) {
                        ScanStep.NoPrice
                    } else {
                        onRead(label)
                        ScanStep.Reading
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // A failed photo or a failed reading: either way, trying again is all there is to do.
                    Log.w("LabelScanner", "Can't read the label", e)
                    ScanStep.NoPrice
                }
            }
        },
        onClose = onClose,
    ) {
        preview?.let { CameraXViewfinder(it, Modifier.fillMaxSize()) }
    }
}

/** Everything but the camera itself. */
@Composable
internal fun ScannerScreen(
    step: ScanStep,
    isReady: Boolean,
    onCapture: (frame: Rect, view: IntSize) -> Unit,
    onClose: () -> Unit,
    camera: @Composable () -> Unit,
) {
    var view by remember { mutableStateOf(IntSize.Zero) }
    val frame = labelFrame(view)
    val canCapture = isReady && step != ScanStep.Reading && step != ScanStep.NoCamera

    Box(Modifier.fillMaxSize().background(Color.Black).onSizeChanged { view = it }) {
        camera()
        Canvas(Modifier.fillMaxSize()) {
            val corner = CornerRadius(16.dp.toPx())
            val aroundFrame = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(Offset.Zero, size))
                addRoundRect(RoundRect(frame, corner))
            }
            drawPath(aroundFrame, Color.Black.copy(alpha = 0.5f))
            drawRoundRect(Color.White, frame.topLeft, frame.size, corner, style = Stroke(3.dp.toPx()))
        }
        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
            IconButton(onClick = onClose) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.editor_close), tint = Color.White)
            }
            Text(
                text = stringResource(step.message),
                color = Color.White,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 64.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
            Box(Modifier.align(Alignment.BottomCenter).size(80.dp), contentAlignment = Alignment.Center) {
                if (step == ScanStep.Reading) {
                    CircularProgressIndicator(color = Color.White)
                } else {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .clickable(
                                enabled = canCapture,
                                onClickLabel = stringResource(R.string.grocery_scan),
                                role = Role.Button,
                            ) { onCapture(frame, view) }
                            .border(4.dp, Color.White, CircleShape)
                            .padding(10.dp)
                            .background(Color.White.copy(alpha = if (canCapture) 1f else 0.3f), CircleShape),
                    )
                }
            }
        }
    }
}

/** As wide as the screen allows, in the shape of most shelf labels, a little above the middle. */
internal fun labelFrame(view: IntSize): Rect {
    val width = minOf(view.width * 0.9f, view.height * 0.6f)
    val height = width / 1.5f
    return Rect(Offset((view.width - width) / 2, (view.height - height) * 0.42f), Size(width, height))
}

// The same shape for both, so that the frame is at the same place on the photo.
private val PREVIEW_SIZE = ResolutionSelector.Builder()
    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
    .build()

/** Enough for the small print of a label. A full-size photo would only take longer. */
private val PHOTO_SIZE = ResolutionSelector.Builder()
    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
    .setResolutionStrategy(
        ResolutionStrategy(PixelSize(2560, 1920), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER),
    )
    .build()
