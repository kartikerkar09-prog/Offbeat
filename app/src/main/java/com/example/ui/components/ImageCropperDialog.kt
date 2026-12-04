package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.OffbeatBlack
import com.example.ui.theme.OffbeatDivider
import com.example.ui.theme.OffbeatElevated
import com.example.ui.theme.OffbeatGray
import com.example.ui.theme.OffbeatGreen
import com.example.ui.theme.OffbeatSurface
import com.example.ui.theme.OffbeatWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

enum class CropShape {
    CIRCLE,
    SQUARE,
}

@Composable
fun ImageCropperDialog(
    sourceUri: Uri,
    cropShape: CropShape,
    outputDirName: String,
    title: String = if (cropShape == CropShape.CIRCLE) "Crop Profile Photo" else "Crop Cover Art",
    onDismiss: () -> Unit,
    onCroppedFileSaved: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var loadedBitmap by remember(sourceUri) { mutableStateOf<Bitmap?>(null) }
    var loadError by remember(sourceUri) { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    var zoomScale by remember(sourceUri) { mutableFloatStateOf(1f) }
    var panOffset by remember(sourceUri) { mutableStateOf(Offset.Zero) }

    LaunchedEffect(sourceUri) {
        loadError = null
        val bmp = decodeSampledExifBitmap(context, sourceUri, maxDimension = 1280)
        if (bmp == null) {
            loadError = "Unable to open this image."
        } else {
            loadedBitmap = bmp
        }
    }

    DisposableEffect(sourceUri) {
        onDispose {
            loadedBitmap?.recycle()
            loadedBitmap = null
        }
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = OffbeatBlack,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Crop,
                            contentDescription = null,
                            tint = OffbeatGreen,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = OffbeatWhite,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    TextButton(
                        onClick = {
                            zoomScale = 1f
                            panOffset = Offset.Zero
                        },
                        enabled = !isSaving,
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = OffbeatGray, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset", color = OffbeatGray)
                    }
                }

                Text(
                    text = "Pinch to zoom and drag to center inside the ${if (cropShape == CropShape.CIRCLE) "circle" else "1:1 square"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = OffbeatGray,
                )

                Spacer(Modifier.height(14.dp))

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color(0xFF090909), RoundedCornerShape(18.dp))
                        .clipToBounds(),
                    contentAlignment = Alignment.Center,
                ) {
                    val containerW = with(density) { maxWidth.toPx() }
                    val containerH = with(density) { maxHeight.toPx() }
                    val cropSizePx = (minOf(containerW, containerH) * 0.78f).coerceAtLeast(120f)

                    val bmp = loadedBitmap
                    if (bmp != null) {
                        val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
                        // Base scale fits the shorter image dimension cleanly to cropSizePx so 1.0x already fills 1:1
                        val baseScale = cropSizePx / minOf(bmp.width.toFloat(), bmp.height.toFloat()).coerceAtLeast(1f)
                        val renderedW = bmp.width * baseScale * zoomScale
                        val renderedH = bmp.height * baseScale * zoomScale
                        val maxPanX = max(0f, (renderedW - cropSizePx) / 2f)
                        val maxPanY = max(0f, (renderedH - cropSizePx) / 2f)

                        fun clampPan(raw: Offset, scale: Float): Offset {
                            val rW = bmp.width * baseScale * scale
                            val rH = bmp.height * baseScale * scale
                            val mX = max(0f, (rW - cropSizePx) / 2f)
                            val mY = max(0f, (rH - cropSizePx) / 2f)
                            return Offset(
                                x = raw.x.coerceIn(-mX, mX),
                                y = raw.y.coerceIn(-mY, mY),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(bmp) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        val nextZoom = (zoomScale * zoom).coerceIn(1f, 4f)
                                        zoomScale = nextZoom
                                        panOffset = clampPan(panOffset + pan, nextZoom)
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                bitmap = imageBitmap,
                                contentDescription = "Crop preview",
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier
                                    .size(
                                        width = with(density) { (bmp.width * baseScale).toDp() },
                                        height = with(density) { (bmp.height * baseScale).toDp() },
                                    )
                                    .graphicsLayer {
                                        scaleX = zoomScale
                                        scaleY = zoomScale
                                        translationX = panOffset.x
                                        translationY = panOffset.y
                                    },
                            )

                            // Scrim overlay + 1:1 guide frame
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val left = (size.width - cropSizePx) / 2f
                                val top = (size.height - cropSizePx) / 2f
                                val cutoutPath = Path().apply {
                                    if (cropShape == CropShape.CIRCLE) {
                                        addOval(Rect(left, top, left + cropSizePx, top + cropSizePx))
                                    } else {
                                        addRoundRect(
                                            RoundRect(
                                                left = left,
                                                top = top,
                                                right = left + cropSizePx,
                                                bottom = top + cropSizePx,
                                                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                                            )
                                        )
                                    }
                                }
                                clipPath(cutoutPath, clipOp = ClipOp.Difference) {
                                    drawRect(Color.Black.copy(alpha = 0.68f))
                                }

                                // Rule-of-thirds guides
                                val third = cropSizePx / 3f
                                val guideColor = OffbeatWhite.copy(alpha = 0.25f)
                                for (i in 1..2) {
                                    drawLine(
                                        color = guideColor,
                                        start = Offset(left + third * i, top),
                                        end = Offset(left + third * i, top + cropSizePx),
                                        strokeWidth = 1.dp.toPx(),
                                    )
                                    drawLine(
                                        color = guideColor,
                                        start = Offset(left, top + third * i),
                                        end = Offset(left + cropSizePx, top + third * i),
                                        strokeWidth = 1.dp.toPx(),
                                    )
                                }

                                // Crisp green border
                                if (cropShape == CropShape.CIRCLE) {
                                    drawCircle(
                                        color = OffbeatGreen,
                                        radius = cropSizePx / 2f,
                                        center = Offset(left + cropSizePx / 2f, top + cropSizePx / 2f),
                                        style = Stroke(width = 2.2.dp.toPx()),
                                    )
                                } else {
                                    drawRoundRect(
                                        color = OffbeatGreen,
                                        topLeft = Offset(left, top),
                                        size = Size(cropSizePx, cropSizePx),
                                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                                        style = Stroke(width = 2.2.dp.toPx()),
                                    )
                                }
                            }
                        }

                        // Save action anchored below box via state reference
                        LaunchedEffect(maxPanX, maxPanY) {
                            panOffset = clampPan(panOffset, zoomScale)
                        }
                    } else if (loadError != null) {
                        Text(loadError.orEmpty(), color = OffbeatGray)
                    } else {
                        CircularProgressIndicator(color = OffbeatGreen)
                    }

                    // Invisible hook handled in bottom row using cropSizePx snapshot
                    Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                        // Store cropSizePx in rememberUpdatedState via parent variable
                    }
                    CropSaveHolder.currentCropBoxPx = cropSizePx
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text("Cancel", color = OffbeatWhite)
                    }

                    Button(
                        onClick = {
                            val bmp = loadedBitmap ?: return@Button
                            isSaving = true
                            val cropPx = CropSaveHolder.currentCropBoxPx.coerceAtLeast(120f)
                            scope.launch {
                                val savedPath = saveTransformedCropToDir(
                                    context = context,
                                    source = bmp,
                                    cropBoxPx = cropPx,
                                    zoomScale = zoomScale,
                                    panOffset = panOffset,
                                    outputDirName = outputDirName,
                                )
                                isSaving = false
                                if (savedPath != null) {
                                    onCroppedFileSaved(savedPath)
                                } else {
                                    loadError = "Failed to save cropped photo."
                                }
                            }
                        },
                        enabled = loadedBitmap != null && !isSaving,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OffbeatGreen,
                            contentColor = OffbeatBlack,
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("cropper_save_button"),
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = OffbeatBlack,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Text("Save Crop", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

private object CropSaveHolder {
    var currentCropBoxPx: Float = 400f
}

private suspend fun decodeSampledExifBitmap(
    context: Context,
    uri: Uri,
    maxDimension: Int,
): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val srcW = boundsOpts.outWidth
        val srcH = boundsOpts.outHeight
        if (srcW <= 0 || srcH <= 0) return@runCatching null

        var inSample = 1
        while ((srcW / inSample) > maxDimension || (srcH / inSample) > maxDimension) {
            inSample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = inSample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@runCatching null

        val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
            runCatching {
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return@runCatching decoded
        }

        val oriented = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (oriented !== decoded) decoded.recycle()
        oriented
    }.getOrNull()
}

private suspend fun saveTransformedCropToDir(
    context: Context,
    source: Bitmap,
    cropBoxPx: Float,
    zoomScale: Float,
    panOffset: Offset,
    outputDirName: String,
): String? = withContext(Dispatchers.IO) {
    runCatching {
        val safeDirName = outputDirName.replace(Regex("[^a-zA-Z0-9_-]"), "").ifBlank { "crops" }
        val targetDir = File(context.filesDir, safeDirName).apply { mkdirs() }
        val baseCanonical = targetDir.canonicalPath + File.separator
        val outFile = File(targetDir, "crop_${System.currentTimeMillis()}.jpg")
        if (!outFile.canonicalPath.startsWith(baseCanonical)) return@runCatching null

        val outputSize = 480
        val outBitmap = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(outBitmap)
        canvas.drawColor(android.graphics.Color.BLACK)

        val baseScale = cropBoxPx / minOf(source.width.toFloat(), source.height.toFloat()).coerceAtLeast(1f)
        val totalViewScale = baseScale * zoomScale
        val outputRatio = outputSize / cropBoxPx

        val matrix = Matrix().apply {
            postTranslate(-source.width / 2f, -source.height / 2f)
            postScale(totalViewScale * outputRatio, totalViewScale * outputRatio)
            postTranslate(
                outputSize / 2f + panOffset.x * outputRatio,
                outputSize / 2f + panOffset.y * outputRatio,
            )
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, matrix, paint)

        FileOutputStream(outFile).use { fos ->
            outBitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
        }
        outBitmap.recycle()
        outFile.absolutePath
    }.getOrNull()
}
