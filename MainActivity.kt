package uz.pdf.studio

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.pdf.studio.domain.MainTab
import uz.pdf.studio.ui.components.CropRotateDialog
import uz.pdf.studio.ui.components.PdfReadyDialog
import uz.pdf.studio.ui.components.ProjectNameDialog
import uz.pdf.studio.ui.screens.CompressPdfScreen
import uz.pdf.studio.ui.screens.CreatePdfScreen
import uz.pdf.studio.ui.screens.ProjectsScreen
import uz.pdf.studio.ui.state.MainViewModel
import uz.pdf.studio.ui.theme.AppColors
import uz.pdf.studio.ui.theme.PDFStudioTheme
import java.io.File

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PDFStudioTheme {
                PDFStudioApp(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PDFStudioApp(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    fun createCameraUri(): Uri {
        val file = File(context.cacheDir, "cam_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            viewModel.onCameraCaptured(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val uri = createCameraUri()
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) viewModel.onImagesPicked(uris)
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            var displayName = "fayl.pdf"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) {
                    displayName = cursor.getString(idx) ?: displayName
                }
            }
            viewModel.pickExternalPdf(uri, displayName)
        }
    }

    LaunchedEffect(state.launchCameraSignal) {
        if (state.launchCameraSignal > 0) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                val uri = createCameraUri()
                pendingCameraUri = uri
                cameraLauncher.launch(uri)
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    LaunchedEffect(state.launchGallerySignal) {
        if (state.launchGallerySignal > 0) {
            galleryLauncher.launch("image/*")
        }
    }

    LaunchedEffect(state.toastMessage, state.deletedPhotoForUndo) {
        val msg = state.toastMessage ?: return@LaunchedEffect
        val hasUndo = state.deletedPhotoForUndo != null
        val res = snackbarHostState.showSnackbar(
            message = msg,
            actionLabel = if (hasUndo) "Bekor qilish" else null,
            duration = if (hasUndo) SnackbarDuration.Long else SnackbarDuration.Short
        )
        if (res == SnackbarResult.ActionPerformed && hasUndo) {
            viewModel.undoDeletePhoto()
        } else {
            viewModel.dismissUndo()
        }
        viewModel.clearToast()
    }

    if (state.showNameDialog) {
        ProjectNameDialog(
            onDismiss = { viewModel.dismissNameDialog() },
            onConfirm = { name -> viewModel.createProject(name) }
        )
    }

    state.cropTargetPhoto?.let { photo ->
        CropRotateDialog(
            photo = photo,
            onDismiss = { viewModel.dismissCropDialog() },
            onSave = { l, t, r, b, rot -> viewModel.applyCropAndRotate(l, t, r, b, rot) }
        )
    }

    state.pdfReadyProject?.let { proj ->
        PdfReadyDialog(
            project = proj,
            onDismiss = { viewModel.dismissPdfReadyDialog() },
            onDownload = {
                proj.originalPdfPath?.let { path ->
                    viewModel.savePdfToDownloads(path, "${proj.name}_asl.pdf")
                }
                viewModel.dismissPdfReadyDialog()
            },
            onCompress = { viewModel.sendProjectToCompress(proj) }
        )
    }

    Scaffold(
        containerColor = AppColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
                title = {
                    Column {
                        Text("PDF Studio", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("100+ rasm · Tezkor siqish", fontSize = 11.sp, color = AppColors.TextSecondary)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                NavigationBarItem(
                    selected = state.activeTab == MainTab.CREATE,
                    onClick = { viewModel.selectTab(MainTab.CREATE) },
                    icon = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null) },
                    label = { Text("PDF Yasash", fontSize = 11.sp) }
                )
                NavigationBarItem(
                    selected = state.activeTab == MainTab.COMPRESS,
                    onClick = { viewModel.selectTab(MainTab.COMPRESS) },
                    icon = { Icon(Icons.Rounded.Compress, contentDescription = null) },
                    label = { Text("Siqish", fontSize = 11.sp) }
                )
                NavigationBarItem(
                    selected = state.activeTab == MainTab.PROJECTS,
                    onClick = { viewModel.selectTab(MainTab.PROJECTS) },
                    icon = { Icon(Icons.Rounded.Folder, contentDescription = null) },
                    label = { Text("Loyihalar (${state.projects.size})", fontSize = 11.sp) }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (state.activeTab) {
                MainTab.CREATE -> CreatePdfScreen(
                    state = state,
                    onRequestCamera = { viewModel.requestCamera() },
                    onRequestGallery = { viewModel.requestGallery() },
                    onNewProject = { viewModel.openNewProjectDialog() },
                    onSetPageFormat = { viewModel.setPageFormat(it) },
                    onSetScanFilter = { viewModel.setScanFilter(it) },
                    onMovePhoto = { idx, delta -> viewModel.movePhoto(idx, delta) },
                    onDeletePhoto = { idx -> viewModel.deletePhotoWithUndo(idx) },
                    onCropPhoto = { photo -> viewModel.openCropDialog(photo) },
                    onClearAll = { viewModel.clearAllPhotos() },
                    onBuildPdf = { viewModel.buildPdf() }
                )
                MainTab.COMPRESS -> CompressPdfScreen(
                    state = state,
                    onPickPdf = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                    onClearTarget = { viewModel.clearCompressTarget() },
                    onSelectPreset = { viewModel.selectCompressPreset(it) },
                    onToggleGrayscale = { viewModel.setCompressGrayscale(it) },
                    onStartCompression = { viewModel.startCompression() },
                    onDownloadResult = { path, name -> viewModel.savePdfToDownloads(path, name) }
                )
                MainTab.PROJECTS -> ProjectsScreen(
                    state = state,
                    onNewProject = {
                        viewModel.selectTab(MainTab.CREATE)
                        viewModel.openNewProjectDialog()
                    },
                    onOpenProject = { viewModel.openProject(it) },
                    onCompressProject = { viewModel.sendProjectToCompress(it) },
                    onDownloadPdf = { path, name -> viewModel.savePdfToDownloads(path, name) },
                    onDeleteProject = { viewModel.deleteProject(it) }
                )
            }
        }
    }
}
