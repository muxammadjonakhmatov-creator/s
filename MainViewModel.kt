package uz.pdf.studio.ui.state

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.pdf.studio.data.ProjectRepository
import uz.pdf.studio.domain.CompressTarget
import uz.pdf.studio.domain.CompressionPreset
import uz.pdf.studio.domain.MainTab
import uz.pdf.studio.domain.PageFormat
import uz.pdf.studio.domain.PdfEngine
import uz.pdf.studio.domain.PdfProject
import uz.pdf.studio.domain.PhotoItem
import uz.pdf.studio.domain.ProjectNameResolver
import uz.pdf.studio.domain.formatFileSize
import java.io.File
import java.util.UUID

enum class PendingInputAction { NONE, CAMERA, GALLERY }

data class MainUiState(
    val activeTab: MainTab = MainTab.CREATE,
    val projects: List<PdfProject> = emptyList(),
    val activeProjectId: String? = null,
    val photos: List<PhotoItem> = emptyList(),
    val showNameDialog: Boolean = false,
    val pendingAction: PendingInputAction = PendingInputAction.NONE,
    val launchCameraSignal: Int = 0,
    val launchGallerySignal: Int = 0,
    val isImportingImages: Boolean = false,
    val cropTargetPhoto: PhotoItem? = null,
    val isBuildingPdf: Boolean = false,
    val buildProgress: Pair<Int, Int> = 0 to 0,
    val pdfReadyProject: PdfProject? = null,
    val compressTarget: CompressTarget? = null,
    val compressPreset: CompressionPreset = CompressionPreset.BALANCED,
    val compressGrayscale: Boolean = false,
    val isCompressing: Boolean = false,
    val compressProgress: Pair<Int, Int> = 0 to 0,
    val compressedResultPath: String? = null,
    val compressedResultBytes: Long = 0L,
    val deletedPhotoForUndo: Pair<PhotoItem, Int>? = null,
    val toastMessage: String? = null
) {
    val activeProject: PdfProject?
        get() = projects.firstOrNull { it.id == activeProjectId }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = ProjectRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = repo.loadProjects()
            val firstId = loaded.firstOrNull()?.id
            val photos = if (firstId != null) repo.loadPhotos(firstId) else emptyList()
            _uiState.update {
                it.copy(projects = loaded, activeProjectId = firstId, photos = photos)
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun requestCamera() {
        if (_uiState.value.activeProject == null) {
            _uiState.update { it.copy(showNameDialog = true, pendingAction = PendingInputAction.CAMERA) }
        } else {
            _uiState.update { it.copy(launchCameraSignal = it.launchCameraSignal + 1) }
        }
    }

    fun requestGallery() {
        if (_uiState.value.activeProject == null) {
            _uiState.update { it.copy(showNameDialog = true, pendingAction = PendingInputAction.GALLERY) }
        } else {
            _uiState.update { it.copy(launchGallerySignal = it.launchGallerySignal + 1) }
        }
    }

    fun openNewProjectDialog() {
        _uiState.update { it.copy(showNameDialog = true, pendingAction = PendingInputAction.NONE) }
    }

    fun dismissNameDialog() {
        _uiState.update { it.copy(showNameDialog = false, pendingAction = PendingInputAction.NONE) }
    }

    fun createProject(rawName: String) {
        viewModelScope.launch {
            val existingNames = _uiState.value.projects.map { it.name }
            val resolved = ProjectNameResolver.resolveUniqueName(rawName, existingNames)
            val now = System.currentTimeMillis()
            val newProj = PdfProject(
                id = "proj_${UUID.randomUUID().toString().take(8)}",
                name = resolved.finalName,
                createdAt = now,
                updatedAt = now
            )
            val updatedList = listOf(newProj) + _uiState.value.projects
            repo.saveProjects(updatedList)

            val pending = _uiState.value.pendingAction
            val msg = if (resolved.wasRenamed) {
                "«${rawName.trim()}» mavjudligi sababli «${resolved.finalName}» yaratildi"
            } else {
                "«${resolved.finalName}» loyihasi ochildi"
            }

            _uiState.update {
                it.copy(
                    projects = updatedList,
                    activeProjectId = newProj.id,
                    photos = emptyList(),
                    showNameDialog = false,
                    pendingAction = PendingInputAction.NONE,
                    toastMessage = msg,
                    launchCameraSignal = if (pending == PendingInputAction.CAMERA) it.launchCameraSignal + 1 else it.launchCameraSignal,
                    launchGallerySignal = if (pending == PendingInputAction.GALLERY) it.launchGallerySignal + 1 else it.launchGallerySignal
                )
            }
        }
    }

    fun openProject(projectId: String) {
        viewModelScope.launch {
            val photos = repo.loadPhotos(projectId)
            _uiState.update {
                it.copy(activeProjectId = projectId, photos = photos, activeTab = MainTab.CREATE)
            }
        }
    }

    fun onImagesPicked(uris: List<Uri>) {
        val proj = _uiState.value.activeProject ?: return
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isImportingImages = true) }
            val currentPhotos = _uiState.value.photos.toMutableList()
            uris.forEachIndexed { idx, uri ->
                val item = repo.importImageUri(
                    projectId = proj.id,
                    uri = uri,
                    displayName = "rasm_${currentPhotos.size + 1}.jpg",
                    orderIndex = currentPhotos.size + idx
                )
                if (item != null) currentPhotos.add(item)
            }
            repo.savePhotos(proj.id, currentPhotos)
            updateProjectMeta(proj.copy(photoCount = currentPhotos.size, updatedAt = System.currentTimeMillis()))
            _uiState.update {
                it.copy(
                    photos = currentPhotos,
                    isImportingImages = false,
                    toastMessage = "${uris.size} ta rasm qo‘shildi"
                )
            }
        }
    }

    fun onCameraCaptured(uri: Uri) {
        val proj = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            val currentPhotos = _uiState.value.photos.toMutableList()
            val item = repo.importImageUri(
                projectId = proj.id,
                uri = uri,
                displayName = "kamera_${currentPhotos.size + 1}.jpg",
                orderIndex = currentPhotos.size
            )
            if (item != null) {
                currentPhotos.add(item)
                repo.savePhotos(proj.id, currentPhotos)
                updateProjectMeta(proj.copy(photoCount = currentPhotos.size, updatedAt = System.currentTimeMillis()))
                _uiState.update { it.copy(photos = currentPhotos) }
            }
        }
    }

    fun setPageFormat(format: PageFormat) {
        val proj = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            updateProjectMeta(proj.copy(pageFormat = format, updatedAt = System.currentTimeMillis()))
        }
    }

    fun setScanFilter(enabled: Boolean) {
        val proj = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            updateProjectMeta(proj.copy(scanFilter = enabled, updatedAt = System.currentTimeMillis()))
        }
    }

    fun movePhoto(index: Int, delta: Int) {
        val proj = _uiState.value.activeProject ?: return
        val list = _uiState.value.photos.toMutableList()
        val target = index + delta
        if (target !in list.indices) return
        val tmp = list[index]
        list[index] = list[target]
        list[target] = tmp
        viewModelScope.launch {
            repo.savePhotos(proj.id, list)
            _uiState.update { it.copy(photos = list) }
        }
    }

    fun deletePhotoWithUndo(index: Int) {
        val proj = _uiState.value.activeProject ?: return
        val list = _uiState.value.photos.toMutableList()
        if (index !in list.indices) return
        val removed = list.removeAt(index)
        viewModelScope.launch {
            repo.savePhotos(proj.id, list)
            updateProjectMeta(proj.copy(photoCount = list.size, updatedAt = System.currentTimeMillis()))
            _uiState.update {
                it.copy(
                    photos = list,
                    deletedPhotoForUndo = removed to index,
                    toastMessage = "«${removed.name}» o‘chirildi"
                )
            }
        }
    }

    fun undoDeletePhoto() {
        val undo = _uiState.value.deletedPhotoForUndo ?: return
        val proj = _uiState.value.activeProject ?: return
        val list = _uiState.value.photos.toMutableList()
        val insertAt = undo.second.coerceIn(0, list.size)
        list.add(insertAt, undo.first)
        viewModelScope.launch {
            repo.savePhotos(proj.id, list)
            updateProjectMeta(proj.copy(photoCount = list.size, updatedAt = System.currentTimeMillis()))
            _uiState.update { it.copy(photos = list, deletedPhotoForUndo = null) }
        }
    }

    fun dismissUndo() {
        _uiState.update { it.copy(deletedPhotoForUndo = null) }
    }

    fun clearAllPhotos() {
        val proj = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            repo.savePhotos(proj.id, emptyList())
            updateProjectMeta(proj.copy(photoCount = 0, updatedAt = System.currentTimeMillis()))
            _uiState.update { it.copy(photos = emptyList(), toastMessage = "Barcha rasmlar tozalandi") }
        }
    }

    fun openCropDialog(photo: PhotoItem) {
        _uiState.update { it.copy(cropTargetPhoto = photo) }
    }

    fun dismissCropDialog() {
        _uiState.update { it.copy(cropTargetPhoto = null) }
    }

    fun applyCropAndRotate(left: Float, top: Float, right: Float, bottom: Float, rotationDeg: Int) {
        val target = _uiState.value.cropTargetPhoto ?: return
        val proj = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            val updated = repo.cropAndRotatePhoto(target, left, top, right, bottom, rotationDeg)
            if (updated != null) {
                val newList = _uiState.value.photos.map { if (it.id == updated.id) updated else it }
                repo.savePhotos(proj.id, newList)
                _uiState.update {
                    it.copy(photos = newList, cropTargetPhoto = null, toastMessage = "Rasm saqlandi")
                }
            } else {
                _uiState.update { it.copy(cropTargetPhoto = null, toastMessage = "Qirqishda xatolik") }
            }
        }
    }

    fun buildPdf() {
        val proj = _uiState.value.activeProject ?: return
        val photos = _uiState.value.photos
        if (photos.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isBuildingPdf = true, buildProgress = 0 to photos.size) }
            val outFile = File(repo.getProjectDir(proj.id), "original.pdf")
            val res = PdfEngine.buildPdfFromPhotos(
                photos = photos,
                outputFile = outFile,
                pageFormat = proj.pageFormat,
                scanFilter = proj.scanFilter,
                onProgress = { cur, total ->
                    _uiState.update { it.copy(buildProgress = cur to total) }
                }
            )
            res.onSuccess { file ->
                val updatedProj = proj.copy(
                    originalPdfPath = file.absolutePath,
                    originalPdfSizeBytes = file.length(),
                    originalPdfPages = photos.size,
                    updatedAt = System.currentTimeMillis()
                )
                updateProjectMeta(updatedProj)
                _uiState.update { it.copy(isBuildingPdf = false, pdfReadyProject = updatedProj) }
            }.onFailure {
                _uiState.update { it.copy(isBuildingPdf = false, toastMessage = "PDF yaratishda xatolik") }
            }
        }
    }

    fun dismissPdfReadyDialog() {
        _uiState.update { it.copy(pdfReadyProject = null) }
    }

    fun sendProjectToCompress(proj: PdfProject) {
        val path = proj.originalPdfPath ?: return
        _uiState.update {
            it.copy(
                pdfReadyProject = null,
                activeTab = MainTab.COMPRESS,
                compressTarget = CompressTarget(
                    projectId = proj.id,
                    name = "${proj.name}.pdf",
                    pdfPath = path,
                    pageCount = proj.originalPdfPages,
                    originalSizeBytes = proj.originalPdfSizeBytes
                ),
                compressedResultPath = null,
                compressedResultBytes = 0L
            )
        }
    }

    fun pickExternalPdf(uri: Uri, name: String) {
        viewModelScope.launch {
            val cached = repo.copyPdfToCache(uri, name)
            if (cached == null) {
                _uiState.update { it.copy(toastMessage = "PDF faylni ochib bo‘lmadi") }
                return@launch
            }
            val pages = PdfEngine.getPdfPageCount(cached).coerceAtLeast(1)
            _uiState.update {
                it.copy(
                    compressTarget = CompressTarget(
                        projectId = null,
                        name = name,
                        pdfPath = cached.absolutePath,
                        pageCount = pages,
                        originalSizeBytes = cached.length()
                    ),
                    compressedResultPath = null,
                    compressedResultBytes = 0L
                )
            }
        }
    }

    fun clearCompressTarget() {
        _uiState.update {
            it.copy(compressTarget = null, compressedResultPath = null, compressedResultBytes = 0L)
        }
    }

    fun selectCompressPreset(preset: CompressionPreset) {
        _uiState.update { it.copy(compressPreset = preset) }
    }

    fun setCompressGrayscale(enabled: Boolean) {
        _uiState.update { it.copy(compressGrayscale = enabled) }
    }

    fun startCompression() {
        val target = _uiState.value.compressTarget ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(isCompressing = true, compressProgress = 0 to target.pageCount, compressedResultPath = null)
            }
            val outFile = if (target.projectId != null) {
                File(repo.getProjectDir(target.projectId), "compressed.pdf")
            } else {
                File(getApplication<Application>().cacheDir, "compressed_${System.currentTimeMillis()}.pdf")
            }

            val res = PdfEngine.compressPdf(
                inputFile = File(target.pdfPath),
                outputFile = outFile,
                preset = _uiState.value.compressPreset,
                grayscale = _uiState.value.compressGrayscale,
                onProgress = { cur, total ->
                    _uiState.update { it.copy(compressProgress = cur to total) }
                }
            )
            res.onSuccess { file ->
                if (target.projectId != null) {
                    val proj = _uiState.value.projects.firstOrNull { it.id == target.projectId }
                    if (proj != null) {
                        updateProjectMeta(
                            proj.copy(
                                compressedPdfPath = file.absolutePath,
                                compressedPdfSizeBytes = file.length(),
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                    }
                }
                _uiState.update {
                    it.copy(
                        isCompressing = false,
                        compressedResultPath = file.absolutePath,
                        compressedResultBytes = file.length()
                    )
                }
            }.onFailure {
                _uiState.update { it.copy(isCompressing = false, toastMessage = "Siqishda xatolik yuz berdi") }
            }
        }
    }

    fun savePdfToDownloads(path: String, fileName: String) {
        viewModelScope.launch {
            val ok = repo.exportPdfToDownloads(File(path), fileName)
            _uiState.update {
                it.copy(
                    toastMessage = if (ok) "Downloads/PDFStudio papkasiga saqlandi (${formatFileSize(File(path).length())})"
                    else "Saqlashda xatolik yuz berdi"
                )
            }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repo.deleteProjectFiles(projectId)
            val remaining = _uiState.value.projects.filterNot { it.id == projectId }
            repo.saveProjects(remaining)
            val nextId = if (_uiState.value.activeProjectId == projectId) remaining.firstOrNull()?.id else _uiState.value.activeProjectId
            val nextPhotos = if (nextId != null) repo.loadPhotos(nextId) else emptyList()
            _uiState.update {
                it.copy(projects = remaining, activeProjectId = nextId, photos = nextPhotos, toastMessage = "Loyiha o‘chirildi")
            }
        }
    }

    private suspend fun updateProjectMeta(updated: PdfProject) {
        val list = _uiState.value.projects.map { if (it.id == updated.id) updated else it }
            .sortedByDescending { it.updatedAt }
        repo.saveProjects(list)
        _uiState.update { it.copy(projects = list) }
    }
}
