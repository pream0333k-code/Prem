package com.example.ui.apps

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.ErrorMonitor
import com.example.core.LogCategory
import com.example.data.VirtualFileItem
import com.example.viewmodel.GalleryPhotoItem
import com.example.viewmodel.ProEduViewModel
import com.example.viewmodel.UiState
import java.io.File

// --- REAL CAMERAX CAMERA APP ---
@Composable
fun CameraApp(viewModel: ProEduViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var useFrontCamera by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Ready to capture") }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
        if (!granted) statusText = "Camera permission denied."
    }

    if (!hasCameraPermission) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(14.dp))
            Text("Camera Permission Required", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text(
                "Grant camera access to use live viewfinder preview, lens switching, and photo capture into the Pro Edu Gallery.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { permLauncher.launch(Manifest.permission.CAMERA) },
                modifier = Modifier.testTag("camera_grant_permission")
            ) {
                Text("Grant Camera Permission")
            }
        }
    } else {
        val previewView = remember { PreviewView(context) }

        LaunchedEffect(useFrontCamera) {
            val providerFuture = ProcessCameraProvider.getInstance(context)
            providerFuture.addListener({
                try {
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val capture = ImageCapture.Builder().build()
                    val selector = if (useFrontCamera && provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                    imageCapture = capture
                    statusText = if (useFrontCamera) "Front Camera Active" else "Rear Camera Active"
                } catch (e: Exception) {
                    statusText = "Camera unavailable on this device: ${e.localizedMessage}"
                    ErrorMonitor.logWarning(LogCategory.APP, "CameraX", statusText)
                }
            }, ContextCompat.getMainExecutor(context))
        }

        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

            Surface(
                color = Color(0x88000000),
                shape = RoundedCornerShape(50),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp)
            ) {
                Text(statusText, color = Color.White, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0x99000000))
                    .padding(vertical = 18.dp, horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { useFrontCamera = !useFrontCamera },
                    modifier = Modifier.testTag("camera_switch_lens")
                ) {
                    Icon(Icons.Default.FlipCameraAndroid, contentDescription = "Switch Camera", tint = Color.White, modifier = Modifier.size(30.dp))
                }

                Surface(
                    onClick = {
                        val cap = imageCapture ?: return@Surface
                        val outFile = File(viewModel.getPhotosDirectory(), "IMG_${System.currentTimeMillis()}.jpg")
                        val options = ImageCapture.OutputFileOptions.Builder(outFile).build()
                        cap.takePicture(
                            options,
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                    viewModel.refreshLocalCapturedPhotos()
                                    viewModel.showFeedback("Captured ${outFile.name} -> Saved to Gallery")
                                }
                                override fun onError(exc: ImageCaptureException) {
                                    statusText = "Capture failed: ${exc.localizedMessage}"
                                    ErrorMonitor.logError(LogCategory.APP, "CameraX", statusText)
                                }
                            }
                        )
                    },
                    shape = CircleShape,
                    color = Color.White,
                    modifier = Modifier.size(68.dp).testTag("camera_shutter_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.CameraAlt, contentDescription = "Capture Photo", tint = Color.Black, modifier = Modifier.size(32.dp))
                    }
                }

                Spacer(Modifier.size(48.dp))
            }
        }
    }
}

// --- GALLERY APP (Zero-Permission Android Photo Picker + Pinch-to-Zoom) ---
@Composable
fun GalleryApp(viewModel: ProEduViewModel) {
    val photos by viewModel.galleryPhotos.collectAsStateWithLifecycle()
    var fullScreenPhoto by remember { mutableStateOf<GalleryPhotoItem?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addPickedPhotos(uris)
    }

    if (fullScreenPhoto != null) {
        val photo = fullScreenPhoto!!
        var scale by remember { mutableFloatStateOf(1f) }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 4f)
                    }
                }
        ) {
            AsyncImage(
                model = photo.uri,
                contentDescription = photo.label,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(scaleX = scale, scaleY = scale)
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Color(0x99000000))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${photo.label} (Pinch to zoom)", color = Color.White, style = MaterialTheme.typography.labelLarge)
                Row {
                    IconButton(onClick = {
                        viewModel.deleteGalleryPhoto(photo)
                        fullScreenPhoto = null
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete photo", tint = Color(0xFFF87171))
                    }
                    IconButton(onClick = { fullScreenPhoto = null }) {
                        Icon(Icons.Default.Close, contentDescription = "Close viewer", tint = Color.White)
                    }
                }
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Gallery (${photos.size})", style = MaterialTheme.typography.headlineMedium)
                Button(
                    onClick = {
                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.testTag("gallery_import_photos")
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Import Photos")
                }
            }

            if (photos.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        "Capture photos in Camera or tap Import Photos (Android Photo Picker).",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 104.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(photos, key = { it.id }) { item ->
                        AsyncImage(
                            model = item.uri,
                            contentDescription = item.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { fullScreenPhoto = item }
                        )
                    }
                }
            }
        }
    }
}

// --- FILE MANAGER APP (Folders, Create Text File, SAF Import, Rename, Delete, Preview) ---
@Composable
fun FileManagerApp(viewModel: ProEduViewModel) {
    val context = LocalContext.current
    val filesUi by viewModel.filesState.collectAsStateWithLifecycle()
    val allFiles = (filesUi as? UiState.Success)?.data.orEmpty()

    var currentFolder by remember { mutableStateOf("/") }
    var search by remember { mutableStateOf("") }
    var previewFile by remember { mutableStateOf<VirtualFileItem?>(null) }
    var renamingFile by remember { mutableStateOf<VirtualFileItem?>(null) }
    var showNewFolder by remember { mutableStateOf(false) }
    var showNewFile by remember { mutableStateOf(false) }

    val safImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "imported_document.txt"
            val textContent = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText().take(20000) }
            }.getOrNull().orEmpty()
            viewModel.createVirtualFile(
                name = name,
                folderPath = currentFolder,
                isFolder = false,
                mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream",
                contentText = textContent.ifBlank { "Imported file reference: $uri" }
            )
        }
    }

    val visibleItems = remember(allFiles, currentFolder, search) {
        allFiles.filter { item ->
            if (search.isNotBlank()) item.name.contains(search, true)
            else item.folderPath == currentFolder
        }.sortedWith(compareByDescending<VirtualFileItem> { it.entryType == "FOLDER" }.thenBy { it.name.lowercase() })
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Files", style = MaterialTheme.typography.headlineMedium)
                Text("Path: $currentFolder", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            if (currentFolder != "/") {
                OutlinedButton(onClick = { currentFolder = "/" }) { Text("Root /") }
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Search files & folders...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { showNewFolder = true }, modifier = Modifier.testTag("files_new_folder")) {
                Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Folder")
            }
            OutlinedButton(onClick = { showNewFile = true }, modifier = Modifier.testTag("files_new_file")) {
                Icon(Icons.Default.NoteAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Text File")
            }
            OutlinedButton(onClick = { safImportLauncher.launch(arrayOf("*/*")) }, modifier = Modifier.testTag("files_upload_saf")) {
                Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Upload")
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (visibleItems.isEmpty()) {
                item { Text("Folder is empty. Create a folder, text file, or upload a document.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(visibleItems, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (item.entryType == "FOLDER") {
                                    currentFolder = if (currentFolder == "/") "/${item.name}" else "$currentFolder/${item.name}"
                                } else {
                                    previewFile = item
                                }
                            }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = if (item.entryType == "FOLDER") Icons.Default.Folder else Icons.Default.Description,
                                    contentDescription = null,
                                    tint = if (item.entryType == "FOLDER") Color(0xFFF59E0B) else MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(item.name, style = MaterialTheme.typography.titleMedium)
                                    Text("${item.entryType} • ${item.sizeBytes} B", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Row {
                                IconButton(onClick = { renamingFile = item }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Rename")
                                }
                                IconButton(onClick = { viewModel.deleteVirtualFile(item.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewFolder) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolder = false },
            title = { Text("Create Folder") },
            text = { OutlinedTextField(value = folderName, onValueChange = { folderName = it }, label = { Text("Folder Name") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    if (folderName.isNotBlank()) {
                        viewModel.createVirtualFile(folderName, currentFolder, true, "inode/directory", "")
                        showNewFolder = false
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewFolder = false }) { Text("Cancel") } }
        )
    }

    if (showNewFile) {
        var fileName by remember { mutableStateOf("document.txt") }
        var fileBody by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFile = false },
            title = { Text("Create Text File") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fileName, onValueChange = { fileName = it }, label = { Text("File Name") }, singleLine = true)
                    OutlinedTextField(value = fileBody, onValueChange = { fileBody = it }, label = { Text("Content") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (fileName.isNotBlank()) {
                        viewModel.createVirtualFile(fileName, currentFolder, false, "text/plain", fileBody)
                        showNewFile = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showNewFile = false }) { Text("Cancel") } }
        )
    }

    renamingFile?.let { f ->
        var newName by remember { mutableStateOf(f.name) }
        AlertDialog(
            onDismissRequest = { renamingFile = null },
            title = { Text("Rename Item") },
            text = { OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    if (newName.isNotBlank()) {
                        viewModel.renameVirtualFile(f.id, newName)
                        renamingFile = null
                    }
                }) { Text("Rename") }
            },
            dismissButton = { TextButton(onClick = { renamingFile = null }) { Text("Cancel") } }
        )
    }

    previewFile?.let { f ->
        AlertDialog(
            onDismissRequest = { previewFile = null },
            title = { Text(f.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Type: ${f.mimeType} • ${f.sizeBytes} bytes", style = MaterialTheme.typography.labelSmall)
                    Text(f.contentText.ifBlank { "(Empty file)" }, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = { TextButton(onClick = { previewFile = null }) { Text("Close") } }
        )
    }
}
