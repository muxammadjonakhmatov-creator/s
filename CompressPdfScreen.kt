package uz.pdf.studio.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.pdf.studio.domain.CompressionPreset
import uz.pdf.studio.domain.formatFileSize
import uz.pdf.studio.ui.state.MainUiState
import uz.pdf.studio.ui.theme.AppColors

@Composable
fun CompressPdfScreen(
    state: MainUiState,
    onPickPdf: () -> Unit,
    onClearTarget: () -> Unit,
    onSelectPreset: (CompressionPreset) -> Unit,
    onToggleGrayscale: (Boolean) -> Unit,
    onStartCompression: () -> Unit,
    onDownloadResult: (String, String) -> Unit
) {
    val target = state.compressTarget

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (target == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, Color(0xFFCBD5E1), RoundedCornerShape(24.dp))
                    .background(Color.White, RoundedCornerShape(24.dp))
                    .clickable { onPickPdf() }
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .background(AppColors.PrimarySoft, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = AppColors.Primary, modifier = Modifier.size(28.dp))
                    }
                    Text("PDF faylni tanlang", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Xotiradan katta PDF tanlang yoki 1-sahifada yaratilgan PDFni to‘g‘ridan-to‘g‘ri siqing.",
                        fontSize = 13.sp,
                        color = AppColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Button(onClick = onPickPdf, shape = RoundedCornerShape(12.dp)) {
                        Text("Fayl tanlash")
                    }
                }
            }
        } else {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, AppColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(AppColors.RoseSoft, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = AppColors.Rose)
                        }
                        Column {
                            Text(target.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${target.pageCount} sahifa · Asl hajm: ${formatFileSize(target.originalSizeBytes)}",
                                fontSize = 12.sp,
                                color = AppColors.TextSecondary
                            )
                        }
                    }
                    IconButton(onClick = onClearTarget, enabled = !state.isCompressing) {
                        Icon(Icons.Rounded.Close, contentDescription = "Olib tashlash")
                    }
                }
            }

            Text("Siqish darajasini tanlang", fontWeight = FontWeight.Bold, fontSize = 14.sp)

            val grayMult = if (state.compressGrayscale) 0.68f else 1f
            CompressionPreset.entries.forEach { preset ->
                val selected = preset == state.compressPreset
                val estBytes = (target.originalSizeBytes * preset.estimatedRatio * grayMult).toLong()
                Surface(
                    onClick = { if (!state.isCompressing) onSelectPreset(preset) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) AppColors.PrimarySoft else Color.White,
                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) AppColors.Primary else AppColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(preset.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Surface(
                                color = if (selected) Color(0xFFDBEAFE) else Color(0xFFF1F5F9),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text(
                                    "~${formatFileSize(estBytes)}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) AppColors.Primary else AppColors.TextPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(preset.subtitle, fontSize = 12.sp, color = AppColors.TextSecondary)
                        if (preset == CompressionPreset.BALANCED) {
                            Text("Tavsiya etiladi", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = AppColors.Primary)
                        }
                    }
                }
            }

            Surface(
                color = Color.White,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, AppColors.Border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !state.isCompressing) { onToggleGrayscale(!state.compressGrayscale) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Contrast, contentDescription = null, tint = AppColors.TextPrimary)
                        Column {
                            Text("Oq-qora (Scan) rejimi", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Matnli kitob va daftarlar hajmini yanada kichraytiradi", fontSize = 12.sp, color = AppColors.TextSecondary)
                        }
                    }
                    Checkbox(
                        checked = state.compressGrayscale,
                        onCheckedChange = { if (!state.isCompressing) onToggleGrayscale(it) }
                    )
                }
            }

            if (state.isCompressing) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, AppColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val (cur, total) = state.compressProgress
                        val pct = if (total > 0) (cur.toFloat() / total.toFloat()) else 0f
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("$cur / $total sahifa siqilmoqda...", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("${(pct * 100).toInt()}%", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AppColors.Primary)
                        }
                        LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth())
                    }
                }
            } else {
                Button(
                    onClick = onStartCompression,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PDF hajmini kichraytirish", fontWeight = FontWeight.SemiBold)
                }
            }

            val resultPath = state.compressedResultPath
            if (resultPath != null) {
                val orig = target.originalSizeBytes.coerceAtLeast(1L)
                val savedPct = ((1f - state.compressedResultBytes.toFloat() / orig.toFloat()) * 100).toInt().coerceAtLeast(0)
                Surface(
                    color = AppColors.EmeraldSoft,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFA7F3D0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("PDF muvaffaqiyatli siqildi!", fontWeight = FontWeight.Bold, color = Color(0xFF064E3B))
                        Text(
                            "${formatFileSize(orig)} → ${formatFileSize(state.compressedResultBytes)} ($savedPct% tejaldi)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF065F46)
                        )
                        Button(
                            onClick = {
                                val outName = target.name.removeSuffix(".pdf") + "_siqilgan.pdf"
                                onDownloadResult(resultPath, outName)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Emerald),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Downloads'ga saqlash")
                        }
                    }
                }
            }
        }
    }
}
