package uz.pdf.studio.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import uz.pdf.studio.domain.PdfProject
import uz.pdf.studio.domain.PhotoItem
import uz.pdf.studio.domain.formatFileSize
import uz.pdf.studio.ui.theme.AppColors

@Composable
fun ProjectNameDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Fayl nomini kiriting", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Barcha rasmlar va PDF fayllar shu loyiha ichida saqlanadi. Takroriy nom avtomatik raqamlanadi (masalan: Fizika1).",
                    fontSize = 13.sp,
                    color = AppColors.TextSecondary
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (showError) showError = false
                    },
                    placeholder = { Text("Masalan: Fizika konspekt") },
                    singleLine = true,
                    isError = showError,
                    supportingText = if (showError) {
                        { Text("Iltimos, fayl nomini kiriting") }
                    } else null,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) showError = true
                    else onConfirm(name)
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Davom etish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Bekor qilish") }
        }
    )
}

@Composable
fun PdfReadyDialog(
    project: PdfProject,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    onCompress: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(AppColors.EmeraldSoft, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = AppColors.Emerald)
            }
        },
        title = { Text("Asl PDF tayyor!", fontWeight = FontWeight.Bold) },
        text = {
            Text(
                "«${project.name}» loyihasi uchun ${project.originalPdfPages} sahifalik PDF saqlandi (${formatFileSize(project.originalPdfSizeBytes)}).",
                fontSize = 14.sp,
                color = AppColors.TextSecondary
            )
        },
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onCompress,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Compress, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("2-sahifada siqish")
                }
                OutlinedButton(
                    onClick = onDownload,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Downloads'ga saqlash")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Yopish")
            }
        }
    )
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        icon = {
            Icon(Icons.Rounded.Warning, contentDescription = null, tint = AppColors.Rose)
        },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message, fontSize = 14.sp, color = AppColors.TextSecondary) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Rose),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Ha, o‘chirish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Bekor qilish") }
        }
    )
}

@Composable
fun CropRotateDialog(
    photo: PhotoItem,
    onDismiss: () -> Unit,
    onSave: (Float, Float, Float, Float, Int) -> Unit
) {
    val bitmap = remember(photo.filePath) { BitmapFactory.decodeFile(photo.filePath) }
    var rotation by remember { mutableIntStateOf(0) }
    var left by remember { mutableFloatStateOf(0.05f) }
    var top by remember { mutableFloatStateOf(0.05f) }
    var right by remember { mutableFloatStateOf(0.95f) }
    var bottom by remember { mutableFloatStateOf(0.95f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF0F172A)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Bekor qilish", color = Color.White)
                    }
                    Text("Qirqish va aylantirish", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Button(
                        onClick = { onSave(left, top, right, bottom, rotation) },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Saqlash")
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (bitmap != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        val dx = dragAmount.x / size.width.coerceAtLeast(1)
                                        val dy = dragAmount.y / size.height.coerceAtLeast(1)
                                        val w = right - left
                                        val h = bottom - top
                                        val newLeft = (left + dx).coerceIn(0f, 1f - w)
                                        val newTop = (top + dy).coerceIn(0f, 1f - h)
                                        left = newLeft
                                        right = newLeft + w
                                        top = newTop
                                        bottom = newTop + h
                                    }
                                }
                        ) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { rotationZ = rotation.toFloat() }
                            )
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val rx = left * size.width
                                val ry = top * size.height
                                val rw = (right - left) * size.width
                                val rh = (bottom - top) * size.height

                                drawRect(
                                    color = Color(0x88000000),
                                    topLeft = Offset.Zero,
                                    size = Size(size.width, ry)
                                )
                                drawRect(
                                    color = Color(0x88000000),
                                    topLeft = Offset(0f, ry + rh),
                                    size = Size(size.width, size.height - (ry + rh))
                                )
                                drawRect(
                                    color = AppColors.Primary,
                                    topLeft = Offset(rx, ry),
                                    size = Size(rw, rh),
                                    style = Stroke(width = 6f)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1E293B))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    FilledTonalButton(onClick = { left = 0f; top = 0f; right = 1f; bottom = 1f }) {
                        Text("To‘liq", fontSize = 12.sp)
                    }
                    FilledTonalButton(onClick = { left = 0.08f; top = 0.08f; right = 0.92f; bottom = 0.92f }) {
                        Text("10% kesish", fontSize = 12.sp)
                    }
                    Button(onClick = { rotation = (rotation + 90) % 360 }) {
                        Icon(Icons.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("90°", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
