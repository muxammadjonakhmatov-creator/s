package uz.pdf.studio.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.pdf.studio.domain.PageFormat
import uz.pdf.studio.domain.PhotoItem
import uz.pdf.studio.domain.formatFileSize
import uz.pdf.studio.ui.components.ConfirmDeleteDialog
import uz.pdf.studio.ui.state.MainUiState
import uz.pdf.studio.ui.theme.AppColors

@Composable
fun CreatePdfScreen(
    state: MainUiState,
    onRequestCamera: () -> Unit,
    onRequestGallery: () -> Unit,
    onNewProject: () -> Unit,
    onSetPageFormat: (PageFormat) -> Unit,
    onSetScanFilter: (Boolean) -> Unit,
    onMovePhoto: (Int, Int) -> Unit,
    onDeletePhoto: (Int) -> Unit,
    onCropPhoto: (PhotoItem) -> Unit,
    onClearAll: () -> Unit,
    onBuildPdf: () -> Unit
) {
    var showClearConfirm by remember { mutableStateOf(false) }
    val activeProject = state.activeProject

    if (showClearConfirm && activeProject != null) {
        ConfirmDeleteDialog(
            title = "Barcha rasmlarni o‘chirish",
            message = "«${activeProject.name}» loyihasidagi barcha ${state.photos.size} ta rasm o‘chiriladi.",
            onDismiss = { showClearConfirm = false },
            onConfirm = {
                showClearConfirm = false
                onClearAll()
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (activeProject != null) {
                Surface(
                    color = AppColors.PrimarySoft,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(AppColors.Primary, RoundedCornerShape(4.dp))
                            )
                            Text("Loyiha:", fontSize = 12.sp, color = AppColors.TextSecondary)
                            Text(activeProject.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E3A8A))
                        }
                        OutlinedButton(
                            onClick = onNewProject,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Yangi", fontSize = 12.sp)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onRequestCamera,
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("Kamera", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Rasmga olish", fontSize = 11.sp, color = Color(0xFFDBEAFE))
                    }
                }

                OutlinedButton(
                    onClick = onRequestGallery,
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, AppColors.Border)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = AppColors.Primary)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("Xotiradan", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AppColors.TextPrimary)
                        Text("Yuklash", fontSize = 11.sp, color = AppColors.TextSecondary)
                    }
                }
            }

            Surface(
                color = Color.White,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, AppColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val totalBytes = state.photos.sumOf { it.sizeBytes }
                    Text(
                        "${state.photos.size} ta rasm · ~${formatFileSize(totalBytes)}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.TextPrimary
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        val currentFmt = activeProject?.pageFormat ?: PageFormat.ORIGINAL
                        Surface(
                            color = Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(modifier = Modifier.padding(2.dp)) {
                                PageFormat.entries.forEach { fmt ->
                                    val selected = fmt == currentFmt
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (selected) Color.White else Color.Transparent)
                                            .clickable { onSetPageFormat(fmt) }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            fmt.label,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selected) AppColors.TextPrimary else AppColors.TextSecondary
                                        )
                                    }
                                }
                            }
                        }

                        if (state.photos.isNotEmpty()) {
                            IconButton(
                                onClick = { showClearConfirm = true },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Tozalash", tint = AppColors.Rose, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            if (state.isImportingImages) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (state.photos.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .border(1.5.dp, AppColors.Border, RoundedCornerShape(24.dp))
                        .background(Color.White, RoundedCornerShape(24.dp))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(48.dp))
                        Text("Yangi loyiha boshlang", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            "«Kamera» yoki «Xotiradan» tugmasini bosing — avval fayl nomini kiritasiz, so‘ng barcha rasmlar shu loyihada saqlanadi.",
                            fontSize = 13.sp,
                            color = AppColors.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 86.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(state.photos, key = { _, item -> item.id }) { idx, photo ->
                        PhotoGridCard(
                            index = idx,
                            total = state.photos.size,
                            photo = photo,
                            scanFilter = activeProject?.scanFilter ?: false,
                            onCrop = { onCropPhoto(photo) },
                            onDelete = { onDeletePhoto(idx) },
                            onMoveLeft = { onMovePhoto(idx, -1) },
                            onMoveRight = { onMovePhoto(idx, 1) }
                        )
                    }
                }
            }
        }

        if (state.photos.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                color = Color.White,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Checkbox(
                            checked = activeProject?.scanFilter ?: false,
                            onCheckedChange = onSetScanFilter
                        )
                        Text("Oq-qora (Scan)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = onBuildPdf,
                        enabled = !state.isBuildingPdf,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        if (state.isBuildingPdf) {
                            Text("${state.buildProgress.first}/${state.buildProgress.second} yig‘ilmoqda...", fontSize = 13.sp)
                        } else {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("PDF yaratish", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoGridCard(
    index: Int,
    total: Int,
    photo: PhotoItem,
    scanFilter: Boolean,
    onCrop: () -> Unit,
    onDelete: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit
) {
    val bmp = remember(photo.thumbPath) { BitmapFactory.decodeFile(photo.thumbPath) }
    val grayFilter = remember(scanFilter) {
        if (scanFilter) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AppColors.Border)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.75f)
                    .background(Color(0xFFF1F5F9))
            ) {
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = photo.name,
                        contentScale = ContentScale.Crop,
                        colorFilter = grayFilter,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .padding(6.dp)
                        .align(Alignment.TopStart)
                        .background(Color(0xCC0F172A), RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text("${index + 1}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier
                        .padding(6.dp)
                        .align(Alignment.TopEnd),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        onClick = onCrop,
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xE6FFFFFF),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Crop, contentDescription = "Crop", modifier = Modifier.size(15.dp), tint = AppColors.TextPrimary)
                        }
                    }
                    Surface(
                        onClick = onDelete,
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xE6FFFFFF),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Delete", modifier = Modifier.size(15.dp), tint = AppColors.Rose)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    photo.name,
                    fontSize = 11.sp,
                    color = AppColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row {
                    IconButton(onClick = onMoveLeft, enabled = index > 0, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onMoveRight, enabled = index < total - 1, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
