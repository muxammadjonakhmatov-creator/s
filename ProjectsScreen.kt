package uz.pdf.studio.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.pdf.studio.domain.PdfProject
import uz.pdf.studio.domain.formatFileSize
import uz.pdf.studio.ui.components.ConfirmDeleteDialog
import uz.pdf.studio.ui.state.MainUiState
import uz.pdf.studio.ui.theme.AppColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProjectsScreen(
    state: MainUiState,
    onNewProject: () -> Unit,
    onOpenProject: (String) -> Unit,
    onCompressProject: (PdfProject) -> Unit,
    onDownloadPdf: (String, String) -> Unit,
    onDeleteProject: (String) -> Unit
) {
    var projectToDelete by remember { mutableStateOf<PdfProject?>(null) }

    projectToDelete?.let { proj ->
        ConfirmDeleteDialog(
            title = "Loyihani o‘chirish",
            message = "«${proj.name}» loyihasi va uning ichidagi barcha rasmlar hamda PDF fayllar o‘chiriladi.",
            onDismiss = { projectToDelete = null },
            onConfirm = {
                projectToDelete = null
                onDeleteProject(proj.id)
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Saqlangan loyihalar", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Rasmlar, Asl PDF va Siqilgan PDF shu yerda saqlanadi", fontSize = 12.sp, color = AppColors.TextSecondary)
            }
            Button(
                onClick = onNewProject,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Yangi", fontSize = 12.sp)
            }
        }

        if (state.projects.isEmpty()) {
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
                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(44.dp))
                    Text("Hozircha loyihalar yo‘q", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text("«Rasmlardan PDF» bo‘limida yangi loyiha yarating.", fontSize = 12.sp, color = AppColors.TextSecondary)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.projects, key = { it.id }) { proj ->
                    ProjectCard(
                        project = proj,
                        onOpen = { onOpenProject(proj.id) },
                        onCompress = { onCompressProject(proj) },
                        onDownloadOrig = {
                            proj.originalPdfPath?.let { onDownloadPdf(it, "${proj.name}_asl.pdf") }
                        },
                        onDownloadComp = {
                            proj.compressedPdfPath?.let { onDownloadPdf(it, "${proj.name}_siqilgan.pdf") }
                        },
                        onDelete = { projectToDelete = proj }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProjectCard(
    project: PdfProject,
    onOpen: () -> Unit,
    onCompress: () -> Unit,
    onDownloadOrig: () -> Unit,
    onDownloadComp: () -> Unit,
    onDelete: () -> Unit
) {
    val dateStr = remember(project.updatedAt) {
        SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(project.updatedAt))
    }

    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, AppColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(project.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("$dateStr · ${project.photoCount} ta rasm", fontSize = 12.sp, color = AppColors.TextSecondary)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = "O‘chirish", tint = AppColors.Rose, modifier = Modifier.size(18.dp))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (project.originalPdfPath != null) {
                    Surface(color = AppColors.PrimarySoft, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            "Asl: ${formatFileSize(project.originalPdfSizeBytes)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppColors.Primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (project.compressedPdfPath != null) {
                    Surface(color = AppColors.EmeraldSoft, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            "Siqilgan: ${formatFileSize(project.compressedPdfSizeBytes)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppColors.Emerald,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onOpen,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text("Rasmlar", fontSize = 12.sp)
                }
                if (project.originalPdfPath != null) {
                    FilledTonalButton(
                        onClick = onCompress,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text("Siqish", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onDownloadOrig,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = "Asl PDF", modifier = Modifier.size(16.dp))
                    }
                }
                if (project.compressedPdfPath != null) {
                    Button(
                        onClick = onDownloadComp,
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Emerald),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = "Siqilgan PDF", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
