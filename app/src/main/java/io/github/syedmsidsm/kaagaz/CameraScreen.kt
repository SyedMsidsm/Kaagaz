package io.github.syedmsidsm.kaagaz

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor

// The part of the preview inside the frame, which is all that gets read.
private const val FRAME_WIDTH = 0.8f
private const val FRAME_HEIGHT = 0.7f

// A preview darker than this, out of 255, gets the torch.
// shortcut: the camera brightens a dim page by itself, so this only catches fairly dark ones; the button covers the rest.
private const val DARK = 80

@Composable
fun CameraScreen(state: KaagazViewModel) {
    val context = LocalContext.current
    var allowed by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it }
    LaunchedEffect(Unit) { if (!allowed) ask.launch(Manifest.permission.CAMERA) }

    Page("Read a sum", onBack = { state.camera = false }) {
        if (allowed) {
            Viewfinder(state)
        } else {
            Note("Kaagaz needs the camera to read the notebook. The photo is not saved and never leaves the phone.", Ink, 15)
            BigButton("Allow the camera") { ask.launch(Manifest.permission.CAMERA) }
            Note("If nothing happens, allow Camera for Kaagaz in the phone's Settings.")
        }
    }
}

@Composable
private fun Viewfinder(state: KaagazViewModel) {
    val context = LocalContext.current
    val view = LocalView.current
    val owner = LocalLifecycleOwner.current
    val camera = remember { LifecycleCameraController(context) }
    DisposableEffect(owner) {
        camera.bindToLifecycle(owner)
        onDispose { camera.unbind() }
    }
    var busy by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    var torch by remember { mutableStateOf(false) }
    var torchChosen by remember { mutableStateOf(false) } // once tapped, the light stays as the user left it
    LaunchedEffect(torch) { camera.enableTorch(torch) }

    Note("Fit one sum in the frame and hold still: the photo takes itself. You can also tap the button.", Ink, 15)
    Box(Modifier.fillMaxWidth().height(420.dp), contentAlignment = Alignment.Center) {
        AndroidView(
            {
                PreviewView(it).apply {
                    // The default surface ignores Compose clipping and covers the text and button.
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    controller = camera
                }
            },
            Modifier.fillMaxSize().clipToBounds(),
        )
        Box(
            Modifier.fillMaxWidth(FRAME_WIDTH).fillMaxHeight(FRAME_HEIGHT)
                .border(3.dp, Blue, RoundedCornerShape(8.dp)),
        )
    }
    // By itself the camera only leaves this screen with all three numbers; the button accepts blanks.
    fun shoot(byItself: Boolean) {
        if (busy) return
        busy = true
        if (!byItself) problem = null
        fun finish(result: Reading?, why: String) = view.post {
            busy = false
            if (!state.camera) return@post // gone back while it was reading
            val complete = result?.run { top != null && bottom != null && answer != null } == true
            when {
                byItself -> if (complete) state.fromPhoto(result!!)
                result != null -> state.fromPhoto(result)
                else -> problem = why
            }
        }
        camera.takePicture(
            Dispatchers.Default.asExecutor(),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val photo = image.use { inFrame(it) }
                    val gray = IntArray(photo.width * photo.height)
                    photo.getPixels(gray, 0, photo.width, 0, 0, photo.width, photo.height)
                    for (i in gray.indices) {
                        val c = gray[i]
                        gray[i] = ((c shr 16 and 255) * 299 + (c shr 8 and 255) * 587 + (c and 255) * 114) / 1000
                    }
                    val page = cutPage(gray, photo.width, photo.height)
                    finish(page?.let(state.reader::read), "No sum found. Turn the light on if the page is dim, and fit all three rows inside the frame.")
                }

                override fun onError(exception: ImageCaptureException) {
                    finish(null, "The camera could not take the photo. Try again.")
                }
            },
        )
    }

    DisposableEffect(camera) {
        val still = Stillness()
        camera.setImageAnalysisAnalyzer(Dispatchers.Default.asExecutor()) { frame ->
            val blocks = frame.use { coarse(it) }
            val ready = still.see(blocks, SystemClock.elapsedRealtime())
            val dark = blocks.average() < DARK
            if (ready || dark) view.post {
                if (!state.camera) return@post
                if (dark && !torchChosen) torch = true
                if (ready) shoot(byItself = true)
            }
        }
        onDispose { camera.clearImageAnalysisAnalyzer() }
    }

    problem?.let { Note(it, Red) }
    QuietButton(if (torch) "🔦  Light off" else "🔦  Light on", Modifier.fillMaxWidth()) {
        torch = !torch
        torchChosen = true
    }
    BigButton(if (busy) "Reading…" else "Take the photo", enabled = !busy) { shoot(byItself = false) }
}

/** The middle of a camera frame as 24 x 24 block brightnesses: enough to tell movement from stillness. */
private fun coarse(frame: ImageProxy): IntArray {
    val luma = frame.planes[0]
    val w = frame.width * 7 / 10
    val h = frame.height * 7 / 10
    val left = (frame.width - w) / 2
    val top = (frame.height - h) / 2
    val sums = IntArray(24 * 24)
    val counts = IntArray(24 * 24)
    for (y in 0 until h step 4) for (x in 0 until w step 4) {
        val block = y * 24 / h * 24 + x * 24 / w
        sums[block] += luma.buffer.get((top + y) * luma.rowStride + (left + x) * luma.pixelStride).toInt() and 255
        counts[block]++
    }
    return IntArray(sums.size) { sums[it] / maxOf(1, counts[it]) }
}

/** The framed part of the photo, upright and at most 800 pixels wide. */
private fun inFrame(image: ImageProxy): Bitmap {
    val seen = image.cropRect // what the preview showed
    val turn = Matrix().apply { postRotate(image.imageInfo.rotationDegrees.toFloat()) }
    val upright = Bitmap.createBitmap(image.toBitmap(), seen.left, seen.top, seen.width(), seen.height(), turn, true)
    val w = (upright.width * FRAME_WIDTH).toInt()
    val h = (upright.height * FRAME_HEIGHT).toInt()
    val framed = Bitmap.createBitmap(upright, (upright.width - w) / 2, (upright.height - h) / 2, w, h)
    return if (w <= 800) framed else Bitmap.createScaledBitmap(framed, 800, h * 800 / w, true)
}
