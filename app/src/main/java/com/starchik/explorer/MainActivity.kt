package com.starchik.explorer

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.storage.StorageManager
import android.provider.Settings
import android.webkit.MimeTypeMap
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.compose.foundation.text.selection.SelectionContainer
import com.starchik.explorer.ui.theme.DeepSea
import com.starchik.explorer.ui.theme.ExplorerTheme
import com.starchik.explorer.ui.theme.Gold
import com.starchik.explorer.ui.theme.Ink
import com.starchik.explorer.ui.theme.Linen
import com.starchik.explorer.ui.theme.Mint
import com.starchik.explorer.ui.theme.Terracotta
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.DateFormat
import java.util.EnumMap
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val PREFS_NAME = "explorer_prefs"
private const val PREF_LAST_PATH = "last_path"
private const val PREF_NTFY_USER_ID = "ntfy_user_id"
private const val PREF_NTFY_CONTACTS = "ntfy_contacts"
private const val PREF_FAVORITES = "favorites"
private const val PREF_RECENT_FOLDERS = "recent_folders"
private const val PREF_ACTION_HISTORY = "action_history"
private const val PREF_SORT_MODE = "sort_mode"
private const val PREF_VIEW_MODE = "view_mode"
private const val GLOBAL_SEARCH_LIMIT = 500
private const val SMART_COLLECTION_LIMIT = 800
private const val RECENT_FILES_LIMIT = 200
private const val TMPFILES_MAX_BYTES = 100L * 1024L * 1024L
private const val TRANSFER_LINK_TTL_MILLIS = 60L * 60L * 1000L
private const val ACTION_HISTORY_LIMIT = 30
private const val RECENT_FOLDER_LIMIT = 12
private const val PREVIEW_TEXT_LIMIT = 120_000

private enum class RemoteNetworkMode {
    Wifi,
    Other
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { ExplorerTheme { ExplorerApp() } }
    }
}

private data class ExplorerItem(
    val file: File,
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    val modified: Long
)

private data class DirectorySnapshot(
    val path: String,
    val title: String,
    val items: List<ExplorerItem>,
    val folders: Int,
    val files: Int,
    val bytes: Long
)

private sealed interface DirectoryState {
    data object PermissionRequired : DirectoryState
    data object Loading : DirectoryState
    data class Ready(val snapshot: DirectorySnapshot) : DirectoryState
    data class Error(val message: String) : DirectoryState
}

private enum class SearchMode {
    CurrentFolder,
    Everywhere
}

private enum class SortMode(val title: String) {
    Name("Name"),
    Date("Date"),
    Size("Size"),
    Type("Type")
}

private enum class ViewMode(val title: String) {
    Comfortable("Comfortable"),
    Compact("Compact")
}

private sealed interface SearchState {
    data object Idle : SearchState
    data object Loading : SearchState
    data class Ready(val items: List<ExplorerItem>) : SearchState
    data class Error(val message: String) : SearchState
}

private sealed interface RecentFilesState {
    data object Idle : RecentFilesState
    data object Loading : RecentFilesState
    data class Ready(val items: List<ExplorerItem>) : RecentFilesState
    data class Error(val message: String) : RecentFilesState
}

private enum class RootHomeMode {
    Recent,
    RootFolder
}

private data class FavoriteEntry(
    val path: String,
    val label: String
)

private data class ActionHistoryEntry(
    val title: String,
    val detail: String,
    val timestamp: Long
)

private data class PendingCopyState(
    val sourcePaths: List<String>,
    val sourceLabel: String
)

private enum class TransferTaskState {
    Running,
    Completed,
    Failed
}

private data class TransferTask(
    val id: String,
    val title: String,
    val detail: String,
    val progress: Float?,
    val state: TransferTaskState
)

private sealed interface PreviewState {
    data object Loading : PreviewState
    data class Text(val content: String) : PreviewState
    data class Image(val bitmap: Bitmap) : PreviewState
    data class Info(val message: String) : PreviewState
    data class Error(val message: String) : PreviewState
}

private enum class SmartCollection(val title: String) {
    Videos("Видео"),
    Images("Изображения"),
    Music("Музыка"),
    Apk("APK"),
    Archives("Архивы"),
    Documents("Документы"),
    Trash("Корзина")
}

private sealed interface ShortcutAction {
    data class OpenCollection(val collection: SmartCollection) : ShortcutAction
    data class OpenFolder(val relativePath: String) : ShortcutAction
}

@Composable
private fun ExplorerApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var refreshTick by rememberSaveable { mutableIntStateOf(0) }
    val storageRoots = remember(context, refreshTick) { discoverStorageRoots(context) }
    val storageRootPaths = remember(storageRoots) { storageRoots.map { it.path }.toSet() }
    val rootPath = remember(storageRoots) {
        storageRoots.firstOrNull { it.isPrimary }?.path ?: externalStorageRoot().absolutePath
    }
    val ntfyUserId = remember(prefs) { getOrCreateNtfyUserId(prefs) }
    val ntfyContacts = remember(prefs) { mutableStateListOf<NtfyContact>().apply { addAll(loadNtfyContacts(prefs)) } }
    val favorites = remember(prefs) { mutableStateListOf<FavoriteEntry>().apply { addAll(loadFavorites(prefs)) } }
    val recentFolders = remember(prefs) { mutableStateListOf<FavoriteEntry>().apply { addAll(loadRecentFolders(prefs)) } }
    val actionHistory = remember(prefs) { mutableStateListOf<ActionHistoryEntry>().apply { addAll(loadActionHistory(prefs)) } }
    val remoteControl = remember(storageRoots) {
        RemoteControlController(storageRoots.map { File(it.path) })
    }
    var currentPath by rememberSaveable {
        mutableStateOf(prefs.getString(PREF_LAST_PATH, rootPath) ?: rootPath)
    }
    var activeCollection by rememberSaveable { mutableStateOf<SmartCollection?>(null) }
    var rootHomeMode by rememberSaveable { mutableStateOf(RootHomeMode.Recent) }
    var query by rememberSaveable { mutableStateOf("") }
    var sortMode by rememberSaveable { mutableStateOf(loadSortMode(prefs)) }
    var viewMode by rememberSaveable { mutableStateOf(loadViewMode(prefs)) }
    var remoteControlRunning by remember { mutableStateOf(remoteControl.isRunning) }
    var remoteControlUrl by remember { mutableStateOf(remoteControl.url) }
    var remoteNetworkMode by remember { mutableStateOf(currentRemoteNetworkMode(context)) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    DisposableEffect(remoteControl) {
        onDispose {
            remoteControl.stop()
        }
    }

    DisposableEffect(context) {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (connectivityManager == null) {
            remoteNetworkMode = RemoteNetworkMode.Other
            onDispose { }
        } else {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    remoteNetworkMode = currentRemoteNetworkMode(context)
                }

                override fun onLost(network: Network) {
                    remoteNetworkMode = currentRemoteNetworkMode(context)
                }

                override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                    remoteNetworkMode = currentRemoteNetworkMode(context)
                }
            }
            val registered = runCatching {
                connectivityManager.registerDefaultNetworkCallback(callback)
            }.isSuccess
            onDispose {
                if (registered) {
                    runCatching {
                        connectivityManager.unregisterNetworkCallback(callback)
                    }
                }
            }
        }
    }

    val allFilesAccessLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            refreshTick++
        }
    val legacyPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            refreshTick++
        }

    val hasAccess = remember(refreshTick) { hasStorageAccess(context) }

    fun persistFavorites(updated: List<FavoriteEntry>) {
        favorites.clear()
        favorites.addAll(updated)
        saveFavorites(prefs, updated)
    }

    fun persistRecentFolders(updated: List<FavoriteEntry>) {
        recentFolders.clear()
        recentFolders.addAll(updated)
        saveRecentFolders(prefs, updated)
    }

    fun pushRecentFolder(path: String) {
        val label = File(path).name.ifBlank { path }
        val updated = recentFolders
            .filterNot { it.path == path }
            .toMutableList()
            .apply { add(0, FavoriteEntry(path = path, label = label)) }
            .take(RECENT_FOLDER_LIMIT)
        persistRecentFolders(updated)
    }

    fun pushAction(title: String, detail: String) {
        val updated = actionHistory
            .toMutableList()
            .apply { add(0, ActionHistoryEntry(title = title, detail = detail, timestamp = System.currentTimeMillis())) }
            .take(ACTION_HISTORY_LIMIT)
        actionHistory.clear()
        actionHistory.addAll(updated)
        saveActionHistory(prefs, updated)
    }

    LaunchedEffect(sortMode) {
        prefs.edit().putString(PREF_SORT_MODE, sortMode.name).apply()
    }

    LaunchedEffect(viewMode) {
        prefs.edit().putString(PREF_VIEW_MODE, viewMode.name).apply()
    }

    BackHandler(enabled = hasAccess && (activeCollection != null || currentPath !in storageRootPaths)) {
        if (activeCollection != null) {
            activeCollection = null
        } else {
            currentPath = File(currentPath).parentFile?.absolutePath ?: rootPath
            prefs.edit().putString(PREF_LAST_PATH, currentPath).apply()
        }
    }

    val state by produceState<DirectoryState>(
        initialValue = if (hasAccess) DirectoryState.Loading else DirectoryState.PermissionRequired,
        hasAccess,
        currentPath,
        refreshTick,
        activeCollection
    ) {
        if (!hasAccess) {
            value = DirectoryState.PermissionRequired
            return@produceState
        }

        value = DirectoryState.Loading
        value = withContext(Dispatchers.IO) {
            runCatching {
                activeCollection?.let {
                    loadSmartCollection(storageRoots.map { File(it.path) }, it, rootPath)
                } ?: loadDirectory(File(currentPath), rootPath)
            }.fold(
                onSuccess = { DirectoryState.Ready(it) },
                onFailure = { DirectoryState.Error(it.message ?: "Cannot read this folder.") }
            )
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
                .padding(padding)
        ) {
            ExplorerScreen(
                state = state,
                query = query,
                hasAccess = hasAccess,
                activeCollection = activeCollection,
                rootHomeMode = rootHomeMode,
                rootPath = rootPath,
                storageRoots = storageRoots,
                sortMode = sortMode,
                viewMode = viewMode,
                favorites = favorites,
                recentFolders = recentFolders,
                actionHistory = actionHistory,
                onQueryChange = { query = it },
                onRootHomeModeChange = { rootHomeMode = it },
                onSortModeChange = { sortMode = it },
                onViewModeChange = { viewMode = it },
                onMessage = { message ->
                    scope.launch { snackbar.showSnackbar(message) }
                },
                onGrantAccess = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        allFilesAccessLauncher.launch(buildAllFilesAccessIntent(context))
                    } else {
                        legacyPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.READ_EXTERNAL_STORAGE,
                                Manifest.permission.WRITE_EXTERNAL_STORAGE
                            )
                        )
                    }
                },
                onRefresh = { refreshTick++ },
                remoteControlRunning = remoteControlRunning,
                remoteControlUrl = remoteControlUrl,
                remoteNetworkMode = remoteNetworkMode,
                onStartRemoteControl = {
                    val result = remoteControl.start()
                    remoteControlRunning = remoteControl.isRunning
                    remoteControlUrl = remoteControl.url
                    scope.launch { snackbar.showSnackbar(result.message) }
                },
                onStopRemoteControl = {
                    remoteControl.stop()
                    remoteControlRunning = false
                    remoteControlUrl = null
                    scope.launch { snackbar.showSnackbar("Remote control stopped.") }
                },
                onOpenHotspotSettings = {
                    runCatching {
                        context.startActivity(buildHotspotSettingsIntent(context))
                    }.onFailure {
                        scope.launch { snackbar.showSnackbar("Cannot open hotspot settings.") }
                    }
                },
                ntfyUserId = ntfyUserId,
                ntfyContacts = ntfyContacts,
                onAddNtfyContact = { contact ->
                    val sanitizedId = sanitizeNtfyUserId(contact.userId)
                    if (sanitizedId.isBlank()) return@ExplorerScreen
                    val updated = ntfyContacts
                        .filterNot { it.userId == sanitizedId }
                        .plus(contact.copy(userId = sanitizedId, name = contact.name.trim()))
                        .sortedBy { it.name.lowercase(Locale.getDefault()) }
                    ntfyContacts.clear()
                    ntfyContacts.addAll(updated)
                    saveNtfyContacts(prefs, updated)
                },
                onDeleteNtfyContact = { contact ->
                    val updated = ntfyContacts.filterNot { it.userId == contact.userId }
                    ntfyContacts.clear()
                    ntfyContacts.addAll(updated)
                    saveNtfyContacts(prefs, updated)
                },
                onAddFavorite = { path ->
                    val entry = FavoriteEntry(path = path, label = File(path).name.ifBlank { path })
                    val updated = favorites.filterNot { it.path == path }
                        .plus(entry)
                        .sortedBy { it.label.lowercase(Locale.getDefault()) }
                    persistFavorites(updated)
                    pushAction("Favorite added", entry.label)
                },
                onRemoveFavorite = { path ->
                    persistFavorites(favorites.filterNot { it.path == path })
                    pushAction("Favorite removed", File(path).name.ifBlank { path })
                },
                onOpenCollection = {
                    activeCollection = it
                    query = ""
                    pushAction("Opened collection", it.title)
                },
                onOpenFolder = { item ->
                    activeCollection = null
                    currentPath = item.file.absolutePath
                    prefs.edit().putString(PREF_LAST_PATH, currentPath).apply()
                    query = ""
                    pushRecentFolder(currentPath)
                    pushAction("Opened folder", item.name)
                },
                onOpenFile = { item ->
                    openFile(context, item.file)?.let { message ->
                        scope.launch { snackbar.showSnackbar(message) }
                    } ?: run {
                        pushAction("Opened file", item.name)
                    }
                },
                onPreviewLogged = { item ->
                    pushAction("Previewed", item.name)
                },
                onActionLogged = { title, detail ->
                    pushAction(title, detail)
                },
                onJumpTo = { path ->
                    activeCollection = null
                    currentPath = path
                    prefs.edit().putString(PREF_LAST_PATH, currentPath).apply()
                    query = ""
                    pushRecentFolder(currentPath)
                    pushAction("Jumped to", File(path).name.ifBlank { path })
                }
            )
        }
    }
}

@Composable
private fun ExplorerScreen(
    state: DirectoryState,
    query: String,
    hasAccess: Boolean,
    activeCollection: SmartCollection?,
    rootHomeMode: RootHomeMode,
    rootPath: String,
    storageRoots: List<StorageRootEntry>,
    sortMode: SortMode,
    viewMode: ViewMode,
    favorites: List<FavoriteEntry>,
    recentFolders: List<FavoriteEntry>,
    actionHistory: List<ActionHistoryEntry>,
    onQueryChange: (String) -> Unit,
    onRootHomeModeChange: (RootHomeMode) -> Unit,
    onSortModeChange: (SortMode) -> Unit,
    onViewModeChange: (ViewMode) -> Unit,
    onMessage: (String) -> Unit,
    onGrantAccess: () -> Unit,
    onRefresh: () -> Unit,
    remoteControlRunning: Boolean,
    remoteControlUrl: String?,
    remoteNetworkMode: RemoteNetworkMode,
    onStartRemoteControl: () -> Unit,
    onStopRemoteControl: () -> Unit,
    onOpenHotspotSettings: () -> Unit,
    ntfyUserId: String,
    ntfyContacts: List<NtfyContact>,
    onAddNtfyContact: (NtfyContact) -> Unit,
    onDeleteNtfyContact: (NtfyContact) -> Unit,
    onAddFavorite: (String) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onOpenCollection: (SmartCollection) -> Unit,
    onOpenFolder: (ExplorerItem) -> Unit,
    onOpenFile: (ExplorerItem) -> Unit,
    onPreviewLogged: (ExplorerItem) -> Unit,
    onActionLogged: (String, String) -> Unit,
    onJumpTo: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val rootFiles = remember(storageRoots) { storageRoots.map { File(it.path) } }
    val snapshot = (state as? DirectoryState.Ready)?.snapshot
    val currentFolderPath = snapshot?.path ?: rootPath
    val breadcrumbs = remember(currentFolderPath, rootPath, activeCollection) {
        if (activeCollection != null) {
            buildCollectionBreadcrumbs(rootPath = rootPath, collection = activeCollection)
        } else {
            buildBreadcrumbs(rootPath = rootPath, currentPath = currentFolderPath)
        }
    }
    var isTopDrawerOpen by rememberSaveable { mutableStateOf(false) }
    var searchMode by rememberSaveable { mutableStateOf(SearchMode.CurrentFolder) }
    val selectedPaths = remember { mutableStateListOf<String>() }
    var renameTarget by remember { mutableStateOf<ExplorerItem?>(null) }
    var renameValue by remember { mutableStateOf("") }
    var moveTargets by remember { mutableStateOf<List<ExplorerItem>>(emptyList()) }
    var deleteTargets by remember { mutableStateOf<List<ExplorerItem>>(emptyList()) }
    var infoTarget by remember { mutableStateOf<ExplorerItem?>(null) }
    var linkTargets by remember { mutableStateOf<List<ExplorerItem>>(emptyList()) }
    var linkUploadState by remember { mutableStateOf<LinkUploadState?>(null) }
    var pendingCopyState by remember { mutableStateOf<PendingCopyState?>(null) }
    var previewTarget by remember { mutableStateOf<ExplorerItem?>(null) }
    var showReceiveLinkDialog by rememberSaveable { mutableStateOf(false) }
    var showDisplayOptionsDialog by rememberSaveable { mutableStateOf(false) }
    var receiveLinkUrl by rememberSaveable { mutableStateOf("") }
    var ntfyRecipientId by rememberSaveable { mutableStateOf("") }
    var ntfyInboxState by remember { mutableStateOf<NtfyInboxState>(NtfyInboxState.Idle) }
    var newContactName by rememberSaveable { mutableStateOf("") }
    var newContactUserId by rememberSaveable { mutableStateOf("") }
    var showAddContactDialog by rememberSaveable { mutableStateOf(false) }
    val transferTasks = remember { mutableStateListOf<TransferTask>() }
    val density = LocalDensity.current
    val openThresholdPx = remember(density) { with(density) { 48.dp.toPx() } }
    val closeThresholdPx = remember(density) { with(density) { 36.dp.toPx() } }
    val trimmedQuery = query.trim()
    val isRootHome = activeCollection == null && snapshot?.path == rootPath
    val searchState by produceState<SearchState>(
        initialValue = SearchState.Idle,
        key1 = state,
        key2 = trimmedQuery,
        key3 = searchMode
    ) {
        if (trimmedQuery.isBlank() || state !is DirectoryState.Ready) {
            value = SearchState.Idle
            return@produceState
        }

        if (searchMode == SearchMode.CurrentFolder) {
            value = SearchState.Ready(
                state.snapshot.items.filter {
                    it.name.contains(trimmedQuery, ignoreCase = true)
                }
            )
            return@produceState
        }

        value = SearchState.Loading
        value = withContext(Dispatchers.IO) {
            runCatching {
                searchEverywhere(
                    roots = rootFiles,
                    query = trimmedQuery
                )
            }.fold(
                onSuccess = { SearchState.Ready(it) },
                onFailure = { SearchState.Error(it.message ?: "Search failed.") }
            )
        }
    }
    val recentFilesState by produceState<RecentFilesState>(
        initialValue = RecentFilesState.Idle,
        key1 = state,
        key2 = activeCollection
    ) {
        if (!isRootHome) {
            value = RecentFilesState.Idle
            return@produceState
        }

        value = RecentFilesState.Loading
        value = withContext(Dispatchers.IO) {
            runCatching {
                loadRecentFiles(rootFiles)
            }.fold(
                onSuccess = { RecentFilesState.Ready(it) },
                onFailure = { RecentFilesState.Error(it.message ?: "Cannot load recent files.") }
            )
        }
    }
    val recentReady = recentFilesState as? RecentFilesState.Ready
    val searchReady = searchState as? SearchState.Ready
    val unsortedVisibleItems = remember(state, trimmedQuery, rootHomeMode, recentReady, searchReady, isRootHome) {
        when {
            state !is DirectoryState.Ready -> emptyList()
            trimmedQuery.isBlank() && isRootHome && rootHomeMode == RootHomeMode.Recent && recentReady != null ->
                recentReady.items
            trimmedQuery.isBlank() -> state.snapshot.items
            searchReady != null -> searchReady.items
            else -> emptyList()
        }
    }
    val visibleItems = remember(unsortedVisibleItems, sortMode) {
        sortExplorerItems(unsortedVisibleItems, sortMode)
    }
    val selectedItems = remember(visibleItems, selectedPaths.toList()) {
        visibleItems.filter { it.file.absolutePath in selectedPaths }
    }
    val selectionMode = selectedItems.isNotEmpty()
    val moveMode = moveTargets.isNotEmpty()
    val favoritePaths = remember(favorites) { favorites.map { it.path }.toSet() }
    val canPaste = pendingCopyState?.sourcePaths?.isNotEmpty() == true
    val canShareSelection = selectedItems.isNotEmpty() && selectedItems.none { it.isDirectory }
    val canCreateLink = selectedItems.isNotEmpty()
    val canInspectSelection = selectedItems.size == 1
    val moveValidationMessage = remember(moveTargets, currentFolderPath) {
        validateMove(moveTargets.map { it.file }, currentFolderPath)
    }

    fun clearSelection() {
        selectedPaths.clear()
    }

    fun toggleSelection(item: ExplorerItem) {
        val path = item.file.absolutePath
        if (path in selectedPaths) {
            selectedPaths.remove(path)
        } else {
            selectedPaths.add(path)
        }
    }

    fun requestRename(item: ExplorerItem) {
        renameTarget = item
        renameValue = item.name
    }

    fun requestMove(items: List<ExplorerItem>) {
        moveTargets = items
        clearSelection()
        isTopDrawerOpen = false
    }

    fun requestDelete(items: List<ExplorerItem>) {
        deleteTargets = items
    }

    fun upsertTransferTask(task: TransferTask) {
        val index = transferTasks.indexOfFirst { it.id == task.id }
        if (index >= 0) {
            transferTasks[index] = task
        } else {
            transferTasks.add(0, task)
        }
    }

    fun markTransferFinished(id: String, title: String, detail: String, success: Boolean) {
        upsertTransferTask(
            TransferTask(
                id = id,
                title = title,
                detail = detail,
                progress = 1f,
                state = if (success) TransferTaskState.Completed else TransferTaskState.Failed
            )
        )
    }

    fun shareSelected(items: List<ExplorerItem>) {
        shareFiles(context, items.map { it.file })?.let(onMessage)
    }

    fun copySelected(items: List<ExplorerItem>) {
        if (items.isEmpty()) {
            onMessage("Nothing selected.")
            return
        }
        pendingCopyState = PendingCopyState(
            sourcePaths = items.map { it.file.absolutePath },
            sourceLabel = if (items.size == 1) items.first().name else "${items.size} items"
        )
        clearSelection()
        onMessage("Copied to clipboard.")
        onActionLogged("Copied", pendingCopyState?.sourceLabel.orEmpty())
    }

    fun pasteCopiedItems() {
        val pending = pendingCopyState ?: return
        val sourceFiles = pending.sourcePaths.map(::File).filter { it.exists() }
        if (sourceFiles.isEmpty()) {
            pendingCopyState = null
            onMessage("Clipboard is empty.")
            return
        }
        val taskId = "copy-${System.currentTimeMillis()}"
        upsertTransferTask(
            TransferTask(taskId, "Copying", pending.sourceLabel, 0f, TransferTaskState.Running)
        )
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                copyFilesToDirectory(sourceFiles, File(currentFolderPath)) { done, total ->
                    upsertTransferTask(
                        TransferTask(
                            id = taskId,
                            title = "Copying",
                            detail = pending.sourceLabel,
                            progress = if (total <= 0) null else done.toFloat() / total.toFloat(),
                            state = TransferTaskState.Running
                        )
                    )
                }
            }
            result?.let {
                markTransferFinished(taskId, "Copy failed", it, success = false)
                onMessage(it)
            } ?: run {
                markTransferFinished(taskId, "Copy complete", pending.sourceLabel, success = true)
                onMessage("Copied.")
                onRefresh()
                onActionLogged("Pasted", pending.sourceLabel)
            }
        }
    }

    fun requestLink(items: List<ExplorerItem>) {
        if (items.isEmpty()) {
            onMessage("Nothing selected.")
            return
        }
        linkTargets = items
        linkUploadState = LinkUploadState.Uploading
        clearSelection()
        val taskId = "upload-${System.currentTimeMillis()}"
        upsertTransferTask(
            TransferTask(
                id = taskId,
                title = "Uploading link",
                detail = if (items.size == 1) items.first().name else "${items.size} items",
                progress = null,
                state = TransferTaskState.Running
            )
        )
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                createTransferLink(
                    context = context,
                    files = items.map { it.file }
                )
            }
            linkUploadState = result.fold(
                onSuccess = {
                    markTransferFinished(taskId, "Link ready", it, success = true)
                    LinkUploadState.Ready(it)
                },
                onFailure = {
                    markTransferFinished(taskId, "Upload failed", it.message ?: "Cannot create transfer link.", success = false)
                    LinkUploadState.Error(it.message ?: "Cannot create transfer link.")
                }
            )
        }
    }

    fun createArchive(items: List<ExplorerItem>) {
        if (items.isEmpty()) {
            onMessage("Nothing selected.")
            return
        }
        val archiveName = buildArchiveName(items)
        val taskId = "archive-${System.currentTimeMillis()}"
        clearSelection()
        upsertTransferTask(
            TransferTask(taskId, "Creating archive", archiveName, 0f, TransferTaskState.Running)
        )
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                createZipArchive(File(currentFolderPath), archiveName, items.map { it.file }) { done, total ->
                    upsertTransferTask(
                        TransferTask(
                            id = taskId,
                            title = "Creating archive",
                            detail = archiveName,
                            progress = if (total <= 0) null else done.toFloat() / total.toFloat(),
                            state = TransferTaskState.Running
                        )
                    )
                }
            }
            result.fold(
                onSuccess = { file ->
                    markTransferFinished(taskId, "Archive ready", file.name, success = true)
                    onMessage("Archive created.")
                    onRefresh()
                    onActionLogged("Archived", file.name)
                },
                onFailure = {
                    markTransferFinished(taskId, "Archive failed", it.message ?: "Archive failed.", success = false)
                    onMessage(it.message ?: "Archive failed.")
                }
            )
        }
    }

    fun extractArchive(item: ExplorerItem) {
        val taskId = "extract-${System.currentTimeMillis()}"
        upsertTransferTask(
            TransferTask(taskId, "Extracting", item.name, 0f, TransferTaskState.Running)
        )
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                extractArchiveToFolder(item.file, File(currentFolderPath)) { done, total ->
                    upsertTransferTask(
                        TransferTask(
                            id = taskId,
                            title = "Extracting",
                            detail = item.name,
                            progress = if (total <= 0) null else done.toFloat() / total.toFloat(),
                            state = TransferTaskState.Running
                        )
                    )
                }
            }
            result?.let {
                markTransferFinished(taskId, "Extract failed", it, success = false)
                onMessage(it)
            } ?: run {
                markTransferFinished(taskId, "Extracted", item.name, success = true)
                onMessage("Archive extracted.")
                onRefresh()
                onActionLogged("Extracted", item.name)
            }
        }
    }

    fun receiveLinkIntoCurrentFolder() {
        val rawUrl = receiveLinkUrl.trim()
        if (rawUrl.isBlank()) {
            onMessage("Enter a link.")
            return
        }
        val taskId = "download-${System.currentTimeMillis()}"
        upsertTransferTask(
            TransferTask(taskId, "Downloading", rawUrl.take(42), 0f, TransferTaskState.Running)
        )
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                downloadFileFromLink(rawUrl, File(currentFolderPath)) { done, total ->
                    upsertTransferTask(
                        TransferTask(
                            id = taskId,
                            title = "Downloading",
                            detail = rawUrl.take(42),
                            progress = if (total <= 0L) null else done.toFloat() / total.toFloat(),
                            state = TransferTaskState.Running
                        )
                    )
                }
            }
            result.fold(
                onSuccess = { file ->
                    markTransferFinished(taskId, "Downloaded", file.name, success = true)
                    receiveLinkUrl = ""
                    showReceiveLinkDialog = false
                    onMessage("Downloaded to current folder.")
                    onRefresh()
                    onActionLogged("Downloaded", file.name)
                },
                onFailure = {
                    markTransferFinished(taskId, "Download failed", it.message ?: "Download failed.", success = false)
                    onMessage(it.message ?: "Download failed.")
                }
            )
        }
    }

    fun refreshNtfyInbox() {
        scope.launch {
            ntfyInboxState = NtfyInboxState.Loading
            val result = withContext(Dispatchers.IO) {
                loadNtfyInbox(ntfyUserId)
            }
            ntfyInboxState = result.fold(
                onSuccess = { NtfyInboxState.Ready(it) },
                onFailure = { NtfyInboxState.Error(it.message ?: "Cannot load ntfy inbox.") }
            )
        }
    }

    fun sendLinkViaNtfy(url: String) {
        val recipientId = ntfyRecipientId.trim()
        if (recipientId.isBlank()) {
            onMessage("Enter recipient ID.")
            return
        }
        val label = linkTargets.singleOrNull()?.name ?: "${linkTargets.size} items"
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                publishNtfyLink(
                    senderId = ntfyUserId,
                    recipientId = recipientId,
                    title = "Explorer link",
                    message = label,
                    url = url
                )
            }
            result.fold(
                onSuccess = {
                    onMessage("Link sent via ntfy.")
                    ntfyRecipientId = ""
                },
                onFailure = {
                    onMessage(it.message ?: "Cannot send via ntfy.")
                }
            )
        }
    }

    LaunchedEffect(currentFolderPath, activeCollection, trimmedQuery, rootHomeMode) {
        clearSelection()
    }
    LaunchedEffect(ntfyUserId) {
        refreshNtfyInbox()
    }

    BackHandler(enabled = isTopDrawerOpen) {
        isTopDrawerOpen = false
    }
    BackHandler(enabled = moveMode) {
        moveTargets = emptyList()
    }
    BackHandler(enabled = selectedPaths.isNotEmpty()) {
        clearSelection()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp)
        ) {
            if (!isTopDrawerOpen) {
                TopPullZone(
                    isDrawerOpen = isTopDrawerOpen,
                    openThresholdPx = openThresholdPx,
                    onOpenDrawer = { isTopDrawerOpen = true }
                )
            }

            if (query.isNotBlank()) {
                ActiveSearchBar(
                    query = query,
                    searchMode = searchMode,
                    onClear = { onQueryChange("") },
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            BreadcrumbBar(
                crumbs = breadcrumbs,
                rootHomeMode = if (isRootHome) rootHomeMode else null,
                onRootHomeModeChange = onRootHomeModeChange,
                onOptionsClick = { showDisplayOptionsDialog = true },
                pullOpenThresholdPx = openThresholdPx,
                onPullDown = { isTopDrawerOpen = true },
                onCrumbClick = onJumpTo,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Crossfade(targetState = state, modifier = Modifier.fillMaxSize(), label = "state") { current ->
                when (current) {
                    DirectoryState.PermissionRequired -> PermissionState(onGrantAccess = onGrantAccess)
                    DirectoryState.Loading -> LoadingState()
                    is DirectoryState.Error -> EmptyState(
                        title = "Folder unavailable",
                        text = current.message,
                        action = "Try again",
                        onClick = onRefresh
                    )
                    is DirectoryState.Ready -> {
                        when {
                            trimmedQuery.isBlank() -> {
                                when {
                                    isRootHome && rootHomeMode == RootHomeMode.Recent && recentFilesState is RecentFilesState.Loading -> {
                                        SearchLoadingState(
                                            query = "recent files",
                                            searchMode = SearchMode.Everywhere
                                        )
                                    }

                                    isRootHome && rootHomeMode == RootHomeMode.Recent && recentFilesState is RecentFilesState.Error -> {
                                        EmptyState(
                                            title = "Recent files unavailable",
                                            text = (recentFilesState as RecentFilesState.Error).message,
                                            action = "Refresh",
                                            onClick = onRefresh
                                        )
                                    }

                                    isRootHome && rootHomeMode == RootHomeMode.Recent && recentFilesState is RecentFilesState.Ready -> {
                                        val items = visibleItems
                                        if (items.isEmpty()) {
                                            EmptyState(
                                                title = "No recent files",
                                                text = "Nothing readable was found in shared storage.",
                                                action = "Refresh",
                                                onClick = onRefresh
                                            )
                                        } else {
                                            ExplorerItemsList(
                                                items = items,
                                                headerContent = {
                                                    RecentFilesHeader(count = items.size)
                                                },
                                                selectedPaths = selectedPaths,
                                                selectionMode = selectionMode,
                                                viewMode = viewMode,
                                                favoritePaths = favoritePaths,
                                                onItemClick = { item ->
                                                    if (selectionMode) {
                                                        toggleSelection(item)
                                                    } else if (moveMode) {
                                                        if (item.isDirectory) {
                                                            onOpenFolder(item)
                                                        } else {
                                                            onMessage("Open a folder and tap Move here.")
                                                        }
                                                    } else if (item.isDirectory) {
                                                        onOpenFolder(item)
                                                    } else {
                                                        onOpenFile(item)
                                                    }
                                                },
                                                onItemLongClick = { item ->
                                                    if (!moveMode) {
                                                        toggleSelection(item)
                                                    }
                                                },
                                                onOpenFolder = onOpenFolder,
                                                onOpenFile = onOpenFile
                                            )
                                        }
                                    }

                                    current.snapshot.items.isEmpty() -> {
                                        EmptyState(
                                            title = if (activeCollection == null) "Folder is empty" else "Collection is empty",
                                            text = if (activeCollection == null) current.snapshot.path else activeCollection.title,
                                            action = "Refresh",
                                            onClick = onRefresh
                                        )
                                    }

                                    else -> {
                                            ExplorerItemsList(
                                                items = visibleItems,
                                                selectedPaths = selectedPaths,
                                                selectionMode = selectionMode,
                                                viewMode = viewMode,
                                                favoritePaths = favoritePaths,
                                                onItemClick = { item ->
                                                    if (selectionMode) {
                                                        toggleSelection(item)
                                                    } else if (moveMode) {
                                                        if (item.isDirectory) {
                                                            onOpenFolder(item)
                                                        } else {
                                                            onMessage("Open a folder and tap Move here.")
                                                        }
                                                    } else if (item.isDirectory) {
                                                        onOpenFolder(item)
                                                    } else {
                                                        onOpenFile(item)
                                                    }
                                                },
                                            onItemLongClick = { item ->
                                                if (!moveMode) {
                                                    toggleSelection(item)
                                                }
                                            },
                                            onOpenFolder = onOpenFolder,
                                            onOpenFile = onOpenFile
                                        )
                                    }
                                }
                            }

                            searchState is SearchState.Loading -> {
                                SearchLoadingState(
                                    query = trimmedQuery,
                                    searchMode = searchMode
                                )
                            }

                            searchState is SearchState.Error -> {
                                EmptyState(
                                    title = "Search failed",
                                    text = (searchState as SearchState.Error).message,
                                    action = "Refresh",
                                    onClick = onRefresh
                                )
                            }

                            searchState is SearchState.Ready -> {
                                val items = visibleItems
                                if (items.isEmpty()) {
                                    EmptyState(
                                        title = "No matches",
                                        text = if (searchMode == SearchMode.Everywhere) {
                                            "Nothing found in all storage for \"$trimmedQuery\""
                                        } else {
                                            "No items for \"$trimmedQuery\" in this folder"
                                        },
                                        action = "Refresh",
                                        onClick = onRefresh
                                    )
                                } else {
                                    ExplorerItemsList(
                                        items = items,
                                        selectedPaths = selectedPaths,
                                        selectionMode = selectionMode,
                                        viewMode = viewMode,
                                        favoritePaths = favoritePaths,
                                        onItemClick = { item ->
                                            if (selectionMode) {
                                                toggleSelection(item)
                                            } else if (moveMode) {
                                                if (item.isDirectory) {
                                                    onOpenFolder(item)
                                                } else {
                                                    onMessage("Open a folder and tap Move here.")
                                                }
                                            } else if (item.isDirectory) {
                                                onOpenFolder(item)
                                            } else {
                                                onOpenFile(item)
                                            }
                                        },
                                        onItemLongClick = { item ->
                                            if (!moveMode) {
                                                toggleSelection(item)
                                            }
                                        },
                                        onOpenFolder = onOpenFolder,
                                        onOpenFile = onOpenFile
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isTopDrawerOpen,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { -it })
        ) {
            TopDrawerOverlay(
                folderName = snapshot?.title ?: "Shared storage root",
                folderPath = snapshot?.path ?: rootPath,
                hasAccess = hasAccess,
                folders = snapshot?.folders ?: 0,
                files = snapshot?.files ?: 0,
                size = snapshot?.let { formatBytes(it.bytes) } ?: "Root access",
                query = query,
                searchMode = searchMode,
                rootPath = rootPath,
                storageRoots = storageRoots,
                closeThresholdPx = closeThresholdPx,
                onDismiss = { isTopDrawerOpen = false },
                onQueryChange = onQueryChange,
                onSearchModeChange = { searchMode = it },
                onGrantAccess = onGrantAccess,
                onRefresh = onRefresh,
                remoteControlRunning = remoteControlRunning,
                remoteControlUrl = remoteControlUrl,
                remoteNetworkMode = remoteNetworkMode,
                onStartRemoteControl = onStartRemoteControl,
                onStopRemoteControl = onStopRemoteControl,
                onOpenHotspotSettings = onOpenHotspotSettings,
                ntfyUserId = ntfyUserId,
                ntfyContacts = ntfyContacts,
                ntfyInboxState = ntfyInboxState,
                onRefreshNtfyInbox = { refreshNtfyInbox() },
                onCopyNtfyUserId = {
                    copyText(context, ntfyUserId)
                    onMessage("Your ID copied.")
                },
                onDeleteNtfyContact = { contact ->
                    onDeleteNtfyContact(contact)
                    onMessage("Contact removed.")
                },
                onOpenNtfyLink = { link ->
                    openWebLink(context, link)?.let(onMessage)
                },
                onOpenCollection = { collection ->
                    onOpenCollection(collection)
                    isTopDrawerOpen = false
                },
                onJumpTo = { path ->
                    onJumpTo(path)
                    isTopDrawerOpen = false
                },
                favorites = favorites,
                recentFolders = recentFolders,
                actionHistory = actionHistory,
                currentPath = currentFolderPath,
                sortMode = sortMode,
                viewMode = viewMode,
                transferTasks = transferTasks,
                onSortModeChange = onSortModeChange,
                onViewModeChange = onViewModeChange,
                onToggleFavorite = {
                    if (currentFolderPath in favoritePaths) onRemoveFavorite(currentFolderPath) else onAddFavorite(currentFolderPath)
                },
                onOpenFavorite = { path ->
                    onJumpTo(path)
                    isTopDrawerOpen = false
                },
                onReceiveLink = {
                    showReceiveLinkDialog = true
                    isTopDrawerOpen = false
                }
            )
        }

        AnimatedVisibility(
            visible = transferTasks.isNotEmpty() && !selectionMode && !moveMode,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            TransferCenterCard(
                tasks = transferTasks,
                onClearFinished = {
                    transferTasks.removeAll { it.state != TransferTaskState.Running }
                }
            )
        }

        AnimatedVisibility(
            visible = selectionMode && !moveMode,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            SelectionActionBar(
                count = selectedItems.size,
                canRename = selectedItems.size == 1,
                canShare = canShareSelection,
                canLink = canCreateLink,
                canMore = canInspectSelection,
                canArchive = selectedItems.isNotEmpty(),
                canCopy = selectedItems.isNotEmpty(),
                onClear = { clearSelection() },
                onShare = {
                    if (canShareSelection) {
                        shareSelected(selectedItems)
                    } else {
                        onMessage("Folders cannot be shared directly.")
                    }
                },
                onCopy = { copySelected(selectedItems) },
                onLink = { requestLink(selectedItems) },
                onArchive = { createArchive(selectedItems) },
                onMove = { requestMove(selectedItems) },
                onRename = { selectedItems.singleOrNull()?.let(::requestRename) },
                onDelete = { requestDelete(selectedItems) },
                onMore = { infoTarget = selectedItems.singleOrNull() }
            )
        }

        AnimatedVisibility(
            visible = moveMode,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            MoveDestinationBar(
                count = moveTargets.size,
                destinationPath = currentFolderPath,
                validationMessage = moveValidationMessage,
                onCancel = { moveTargets = emptyList() },
                onConfirm = {
                    val moved = moveTargets.toList()
                    moveFiles(moved.map { it.file }, currentFolderPath)?.let(onMessage) ?: run {
                        onMessage("Moved.")
                        moveTargets = emptyList()
                        onRefresh()
                        onActionLogged("Moved", if (moved.size == 1) moved.first().name else "${moved.size} items")
                    }
                }
            )
        }
    }

    if (renameTarget != null) {
        RenameDialog(
            value = renameValue,
            onValueChange = { renameValue = it },
            onDismiss = { renameTarget = null },
            onConfirm = {
                val target = renameTarget ?: return@RenameDialog
                renameFile(target.file, renameValue.trim())?.let(onMessage) ?: run {
                    onMessage("Renamed.")
                    onRefresh()
                    clearSelection()
                    onActionLogged("Renamed", target.name)
                }
                renameTarget = null
            }
        )
    }

    if (deleteTargets.isNotEmpty()) {
        DeleteDialog(
            count = deleteTargets.size,
            onDismiss = { deleteTargets = emptyList() },
            onConfirm = {
                moveToTrash(deleteTargets.map { it.file }, File(rootPath))?.let(onMessage) ?: run {
                    onMessage("Moved to trash.")
                    onRefresh()
                    clearSelection()
                    onActionLogged("Moved to trash", if (deleteTargets.size == 1) deleteTargets.first().name else "${deleteTargets.size} items")
                }
                deleteTargets = emptyList()
            }
        )
    }

    if (infoTarget != null) {
        InfoDialog(
            item = infoTarget!!,
            isFavorite = infoTarget!!.file.absolutePath in favoritePaths,
            onPreview = {
                previewTarget = infoTarget
                onPreviewLogged(infoTarget!!)
            },
            onToggleFavorite = {
                val path = infoTarget!!.file.absolutePath
                if (path in favoritePaths) {
                    onRemoveFavorite(path)
                    onMessage("Removed from favorites.")
                } else {
                    onAddFavorite(path)
                    onMessage("Added to favorites.")
                }
            },
            onExtractArchive = {
                val target = infoTarget!!
                if (canExtractArchive(target.file)) {
                    extractArchive(target)
                } else {
                    onMessage("Only .zip archives can be extracted here.")
                }
            },
            onDismiss = { infoTarget = null }
        )
    }

    if (linkUploadState != null) {
        LinkTransferDialog(
            state = linkUploadState!!,
            onDismiss = {
                linkUploadState = null
                linkTargets = emptyList()
            },
            onCopy = { url ->
                copyText(context, url)
                onMessage("Link copied.")
            },
            onShare = { url ->
                shareText(context, url)?.let(onMessage)
            },
            recipientId = ntfyRecipientId,
            onRecipientChange = { ntfyRecipientId = it },
            contacts = ntfyContacts,
            onPickContact = { contact ->
                ntfyRecipientId = contact.userId
            },
            onSaveContact = { userId ->
                newContactUserId = sanitizeNtfyUserId(userId)
                if (newContactUserId.isNotBlank()) {
                    val existing = ntfyContacts.firstOrNull { it.userId == newContactUserId }
                    newContactName = existing?.name.orEmpty()
                    showAddContactDialog = true
                } else {
                    onMessage("Enter recipient ID.")
                }
            },
            onSendViaNtfy = { url ->
                sendLinkViaNtfy(url)
            }
        )
    }

    if (showAddContactDialog) {
        NtfyContactDialog(
            name = newContactName,
            userId = newContactUserId,
            onNameChange = { newContactName = it },
            onDismiss = { showAddContactDialog = false },
            onConfirm = {
                val name = newContactName.trim()
                val userId = sanitizeNtfyUserId(newContactUserId)
                if (name.isBlank()) {
                    onMessage("Contact name cannot be empty.")
                } else if (userId.isBlank()) {
                    onMessage("Contact ID is invalid.")
                } else {
                    onAddNtfyContact(NtfyContact(name = name, userId = userId))
                    showAddContactDialog = false
                    onMessage("Contact saved.")
                }
            }
        )
    }

    if (previewTarget != null) {
        PreviewDialog(
            item = previewTarget!!,
            onDismiss = { previewTarget = null }
        )
    }

    if (showReceiveLinkDialog) {
        ReceiveLinkDialog(
            url = receiveLinkUrl,
            onUrlChange = { receiveLinkUrl = it },
            onDismiss = { showReceiveLinkDialog = false },
            onConfirm = { receiveLinkIntoCurrentFolder() }
        )
    }

    if (showDisplayOptionsDialog) {
        DisplayOptionsDialog(
            currentPath = currentFolderPath,
            isFavorite = currentFolderPath in favoritePaths,
            sortMode = sortMode,
            viewMode = viewMode,
            canPaste = canPaste && !moveMode,
            onDismiss = { showDisplayOptionsDialog = false },
            onToggleFavorite = {
                if (currentFolderPath in favoritePaths) {
                    onRemoveFavorite(currentFolderPath)
                    onMessage("Removed from favorites.")
                } else {
                    onAddFavorite(currentFolderPath)
                    onMessage("Added to favorites.")
                }
            },
            onSortModeChange = onSortModeChange,
            onViewModeChange = onViewModeChange,
            onPaste = {
                pasteCopiedItems()
                showDisplayOptionsDialog = false
            },
            onReceiveLink = {
                showDisplayOptionsDialog = false
                showReceiveLinkDialog = true
            }
        )
    }
}

@Composable
private fun Hero(
    folderName: String,
    folderPath: String,
    hasAccess: Boolean,
    folders: Int,
    files: Int,
    size: String,
    onGrantAccess: () -> Unit,
    onRefresh: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, DeepSea, Ink)))
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            folderName,
                            style = MaterialTheme.typography.titleLarge,
                            color = Linen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            folderPath,
                            style = MaterialTheme.typography.labelLarge,
                            color = Linen.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 14.dp)
                ) {
                    Chip(Icons.Rounded.Folder, folders.toString(), Mint)
                    Chip(Icons.Rounded.Description, files.toString(), Gold)
                    Chip(Icons.Rounded.Storage, size, Terracotta)
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 14.dp)
                ) {
                    if (!hasAccess) {
                        Button(onClick = onGrantAccess, shape = RoundedCornerShape(18.dp)) {
                            Text("Grant root access")
                        }
                    }
                    FilledTonalButton(onClick = onRefresh, shape = RoundedCornerShape(16.dp)) {
                        Icon(Icons.Rounded.Refresh, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Refresh")
                    }
                }
            }
        }
    }
}

@Composable
private fun TopPullZone(
    isDrawerOpen: Boolean,
    openThresholdPx: Float,
    onOpenDrawer: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(16.dp)
            .pointerInput(isDrawerOpen) {
                var dragDistance = 0f
                detectVerticalDragGestures(
                    onVerticalDrag = { _, dragAmount ->
                        if (!isDrawerOpen && dragAmount > 0) {
                            dragDistance += dragAmount
                            if (dragDistance >= openThresholdPx) {
                                dragDistance = 0f
                                onOpenDrawer()
                            }
                        }
                    },
                    onDragEnd = { dragDistance = 0f },
                    onDragCancel = { dragDistance = 0f }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(100))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
                .size(width = 40.dp, height = 4.dp)
        )
    }
}

@Composable
private fun ActiveSearchBar(
    query: String,
    searchMode: SearchMode,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Description,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = query,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (searchMode == SearchMode.Everywhere) "Everywhere" else "Here",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onClear,
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Close, null)
            }
        }
    }
}

@Composable
private fun SearchModeSelector(
    searchMode: SearchMode,
    onSearchModeChange: (SearchMode) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SearchModeChip(
            label = "Here",
            selected = searchMode == SearchMode.CurrentFolder,
            onClick = { onSearchModeChange(SearchMode.CurrentFolder) }
        )
        SearchModeChip(
            label = "Everywhere",
            selected = searchMode == SearchMode.Everywhere,
            onClick = { onSearchModeChange(SearchMode.Everywhere) }
        )
    }
}

@Composable
private fun SearchModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

@Composable
private fun SearchLoadingState(
    query: String,
    searchMode: SearchMode
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(100))
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = if (searchMode == SearchMode.Everywhere) {
                "Searching all storage for \"$query\"..."
            } else {
                "Searching current folder for \"$query\"..."
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ExplorerItemsList(
    items: List<ExplorerItem>,
    headerContent: (@Composable () -> Unit)? = null,
    selectedPaths: List<String>,
    selectionMode: Boolean,
    viewMode: ViewMode,
    favoritePaths: Set<String>,
    onItemClick: (ExplorerItem) -> Unit,
    onItemLongClick: (ExplorerItem) -> Unit,
    onOpenFolder: (ExplorerItem) -> Unit,
    onOpenFile: (ExplorerItem) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(if (viewMode == ViewMode.Compact) 8.dp else 12.dp),
        contentPadding = PaddingValues(bottom = 20.dp)
    ) {
        if (headerContent != null) {
            item(key = "header") {
                headerContent()
            }
        }
        items(items, key = { it.file.absolutePath }) { item ->
            ExplorerRow(
                item = item,
                selected = item.file.absolutePath in selectedPaths,
                selectionMode = selectionMode,
                compact = viewMode == ViewMode.Compact,
                favorite = item.file.absolutePath in favoritePaths,
                onClick = { onItemClick(item) },
                onLongClick = { onItemLongClick(item) }
            )
        }
    }
}

@Composable
private fun RecentFilesHeader(count: Int) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "Recent files",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "$count newest items from shared storage",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StorageRootsSection(
    storageRoots: List<StorageRootEntry>,
    currentPath: String,
    onJumpTo: (String) -> Unit
) {
    Column {
        Text(
            text = "Storage",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            storageRoots.forEach { root ->
                val isSelected = pathBelongsToRoot(currentPath, root.path)
                Surface(
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.clickable { onJumpTo(root.path) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = root.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoritesSection(
    title: String,
    items: List<FavoriteEntry>,
    onOpen: (String) -> Unit
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            items.forEach { item ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.clickable { onOpen(item.path) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Star, null, tint = Gold)
                        Spacer(Modifier.width(8.dp))
                        Text(item.label)
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityHistoryCard(items: List<ActionHistoryEntry>) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent actions",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = if (expanded) "Hide" else "Show",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (expanded) {
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items.forEach { item ->
                        Column {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = item.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatDate(item.timestamp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeCollectionsSection(
    rootPath: String,
    onAction: (ShortcutAction) -> Unit
) {
    val items = remember(rootPath) {
        listOf(
            HomeShortcut("Видео", Icons.Rounded.Movie, Color(0xFF19C7D1), ShortcutAction.OpenCollection(SmartCollection.Videos)),
            HomeShortcut("Изображ.", Icons.Rounded.Image, Color(0xFFFF3B30), ShortcutAction.OpenCollection(SmartCollection.Images)),
            HomeShortcut("Музыка", Icons.Rounded.MusicNote, Color(0xFFFF7A21), ShortcutAction.OpenCollection(SmartCollection.Music)),
            HomeShortcut("APK", Icons.Rounded.Android, Color(0xFF34A853), ShortcutAction.OpenCollection(SmartCollection.Apk)),
            HomeShortcut("Архивы", Icons.Rounded.FolderZip, Color(0xFFFF7A21), ShortcutAction.OpenCollection(SmartCollection.Archives)),
            HomeShortcut("Документы", Icons.Rounded.Description, Color(0xFFF4B400), ShortcutAction.OpenCollection(SmartCollection.Documents)),
            HomeShortcut("Загрузка", Icons.Rounded.Download, Color(0xFF34A853), ShortcutAction.OpenFolder("Download")),
            HomeShortcut("Корзина", Icons.Rounded.DeleteOutline, Color(0xFF8E55EA), ShortcutAction.OpenCollection(SmartCollection.Trash))
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)) {
            items.chunked(4).forEachIndexed { rowIndex, rowItems ->
                if (rowIndex > 0) {
                    Spacer(Modifier.height(18.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { item ->
                        HomeShortcutItem(
                            item = item,
                            modifier = Modifier.weight(1f),
                            onClick = { onAction(item.action) }
                        )
                    }
                    repeat(4 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeShortcutItem(
    item: HomeShortcut,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(item.tint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = item.tint,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = item.label,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BreadcrumbBar(
    crumbs: List<PathCrumb>,
    rootHomeMode: RootHomeMode? = null,
    onRootHomeModeChange: (RootHomeMode) -> Unit = {},
    onOptionsClick: (() -> Unit)? = null,
    pullOpenThresholdPx: Float? = null,
    onPullDown: (() -> Unit)? = null,
    onCrumbClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(pullOpenThresholdPx, onPullDown) {
                val threshold = pullOpenThresholdPx
                val openDrawer = onPullDown
                if (threshold == null || openDrawer == null) return@pointerInput
                var dragDistance = 0f
                detectVerticalDragGestures(
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount > 0) {
                            dragDistance += dragAmount
                            if (dragDistance >= threshold) {
                                dragDistance = 0f
                                openDrawer()
                            }
                        }
                    },
                    onDragEnd = { dragDistance = 0f },
                    onDragCancel = { dragDistance = 0f }
                )
            },
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                crumbs.forEachIndexed { index, crumb ->
                    if (index > 0) {
                        Text(
                            text = "/",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                    Text(
                        text = crumb.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (index == crumbs.lastIndex) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = if (crumb.path != null) {
                            Modifier.clickable { onCrumbClick(crumb.path) }
                        } else {
                            Modifier
                        }
                    )
                }
            }
            if (rootHomeMode != null) {
                Spacer(Modifier.width(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = if (rootHomeMode == RootHomeMode.Recent) "Recent" else "Root",
                        modifier = Modifier
                            .clickable {
                                onRootHomeModeChange(
                                    if (rootHomeMode == RootHomeMode.Recent) {
                                        RootHomeMode.RootFolder
                                    } else {
                                        RootHomeMode.Recent
                                    }
                                )
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (onOptionsClick != null) {
                Spacer(Modifier.width(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.clickable { onOptionsClick() }
                ) {
                    Text(
                        text = "...",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun TopDrawerOverlay(
    folderName: String,
    folderPath: String,
    hasAccess: Boolean,
    folders: Int,
    files: Int,
    size: String,
    query: String,
    searchMode: SearchMode,
    rootPath: String,
    storageRoots: List<StorageRootEntry>,
    closeThresholdPx: Float,
    onDismiss: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSearchModeChange: (SearchMode) -> Unit,
    onGrantAccess: () -> Unit,
    onRefresh: () -> Unit,
    remoteControlRunning: Boolean,
    remoteControlUrl: String?,
    remoteNetworkMode: RemoteNetworkMode,
    onStartRemoteControl: () -> Unit,
    onStopRemoteControl: () -> Unit,
    onOpenHotspotSettings: () -> Unit,
    ntfyUserId: String,
    ntfyContacts: List<NtfyContact>,
    ntfyInboxState: NtfyInboxState,
    onRefreshNtfyInbox: () -> Unit,
    onCopyNtfyUserId: () -> Unit,
    onDeleteNtfyContact: (NtfyContact) -> Unit,
    onOpenNtfyLink: (String) -> Unit,
    onOpenCollection: (SmartCollection) -> Unit,
    onJumpTo: (String) -> Unit,
    favorites: List<FavoriteEntry>,
    recentFolders: List<FavoriteEntry>,
    actionHistory: List<ActionHistoryEntry>,
    currentPath: String,
    sortMode: SortMode,
    viewMode: ViewMode,
    transferTasks: List<TransferTask>,
    onSortModeChange: (SortMode) -> Unit,
    onViewModeChange: (ViewMode) -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenFavorite: (String) -> Unit,
    onReceiveLink: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.22f))
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(onClick = onDismiss)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .pointerInput(closeThresholdPx) {
                    var dragDistance = 0f
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, dragAmount ->
                            if (dragAmount < 0) {
                                dragDistance += -dragAmount
                                if (dragDistance >= closeThresholdPx) {
                                    dragDistance = 0f
                                    onDismiss()
                                }
                            }
                        },
                        onDragEnd = { dragDistance = 0f },
                        onDragCancel = { dragDistance = 0f }
                    )
                }
        ) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
                tonalElevation = 10.dp,
                shadowElevation = 14.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Hero(
                        folderName = folderName,
                        folderPath = folderPath,
                        hasAccess = hasAccess,
                        folders = folders,
                        files = files,
                        size = size,
                        onGrantAccess = onGrantAccess,
                        onRefresh = onRefresh
                    )

                    if (storageRoots.size > 1) {
                        Spacer(Modifier.height(14.dp))

                        StorageRootsSection(
                            storageRoots = storageRoots,
                            currentPath = folderPath,
                            onJumpTo = { path ->
                                onDismiss()
                                onJumpTo(path)
                            }
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    HomeCollectionsSection(
                        rootPath = rootPath,
                        onAction = { action ->
                            when (action) {
                                is ShortcutAction.OpenCollection -> onOpenCollection(action.collection)
                                is ShortcutAction.OpenFolder -> onJumpTo(
                                    File(rootPath, action.relativePath).absolutePath
                                )
                            }
                        }
                    )

                    if (favorites.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        FavoritesSection(
                            title = "Favorites",
                            items = favorites.take(8),
                            onOpen = onOpenFavorite
                        )
                    }

                    if (recentFolders.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        FavoritesSection(
                            title = "Recent places",
                            items = recentFolders.take(8),
                            onOpen = onOpenFavorite
                        )
                    }

                    if (actionHistory.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        ActivityHistoryCard(items = actionHistory.take(5))
                    }

                    if (transferTasks.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        TransferCenterCard(
                            tasks = transferTasks,
                            onClearFinished = {}
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    RemoteControlCard(
                        isRunning = remoteControlRunning,
                        url = remoteControlUrl,
                        networkMode = remoteNetworkMode,
                        onStart = onStartRemoteControl,
                        onStop = onStopRemoteControl,
                        onOpenHotspotSettings = onOpenHotspotSettings
                    )

                    Spacer(Modifier.height(14.dp))

                    NtfyInboxCard(
                        userId = ntfyUserId,
                        contacts = ntfyContacts,
                        state = ntfyInboxState,
                        onRefresh = onRefreshNtfyInbox,
                        onCopyId = onCopyNtfyUserId,
                        onDeleteContact = onDeleteNtfyContact,
                        onOpenLink = onOpenNtfyLink
                    )

                    Spacer(Modifier.height(14.dp))

                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        leadingIcon = { Icon(Icons.Rounded.Description, null) },
                        trailingIcon = {
                            if (query.isNotBlank()) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    modifier = Modifier.clickable(onClick = { onQueryChange("") })
                                )
                            }
                        },
                        placeholder = {
                            Text(
                                if (searchMode == SearchMode.Everywhere) {
                                    "Search across all storage"
                                } else {
                                    "Search inside current folder"
                                }
                            )
                        },
                        keyboardActions = KeyboardActions(onDone = { onDismiss() })
                    )

                    Spacer(Modifier.height(12.dp))

                    SearchModeSelector(
                        searchMode = searchMode,
                        onSearchModeChange = onSearchModeChange
                    )
                }
            }
        }
    }
}

@Composable
private fun RemoteControlCard(
    isRunning: Boolean,
    url: String?,
    networkMode: RemoteNetworkMode,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onOpenHotspotSettings: () -> Unit
) {
    var showQr by rememberSaveable(url) { mutableStateOf(false) }
    val qrBitmap = remember(url) {
        url?.let { generateQrBitmap(it, 720) }
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Remote control",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium
                )
                Surface(
                    color = if (isRunning) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (isRunning) "On" else "Off",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isRunning) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                Spacer(Modifier.width(8.dp))
                if (isRunning) {
                    FilledTonalButton(
                        onClick = onStop,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Stop")
                    }
                } else {
                    Button(
                        onClick = onStart,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Start")
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (networkMode == RemoteNetworkMode.Wifi) "Wi-Fi" else "Hotspot",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (isRunning && url != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.clickable { showQr = !showQr }
                    ) {
                        Text(
                            text = if (showQr) "Hide QR" else "Show QR",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (networkMode != RemoteNetworkMode.Wifi) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "No Wi-Fi. Open hotspot settings.",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = onOpenHotspotSettings,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Hotspot")
                        }
                    }
                }
            }

            if (isRunning) {
                Spacer(Modifier.height(10.dp))
                SelectionContainer {
                    Text(
                        text = url ?: "Server is running, but the local IP address is not available yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (showQr && qrBitmap != null) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "QR code for remote control",
                                modifier = Modifier.size(160.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = if (networkMode == RemoteNetworkMode.Wifi) {
                                    "Scan to open in browser"
                                } else {
                                    "Scan after hotspot is enabled"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Start a local web server for browser access.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun NtfyInboxCard(
    userId: String,
    contacts: List<NtfyContact>,
    state: NtfyInboxState,
    onRefresh: () -> Unit,
    onCopyId: () -> Unit,
    onDeleteContact: (NtfyContact) -> Unit,
    onOpenLink: (String) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "ntfy inbox",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium
                )
                FilledTonalButton(
                    onClick = onRefresh,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Refresh")
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SelectionContainer(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = userId,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = onCopyId,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Copy ID")
                }
            }

            Spacer(Modifier.height(10.dp))

            if (contacts.isNotEmpty()) {
                Text(
                    text = "Contacts",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    contacts.take(5).forEach { contact ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = contact.name,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = contact.userId,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "Delete",
                                    modifier = Modifier.clickable { onDeleteContact(contact) },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Terracotta
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            when (state) {
                NtfyInboxState.Idle -> {
                    Text(
                        text = "No messages loaded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                NtfyInboxState.Loading -> {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(100))
                    )
                }

                is NtfyInboxState.Error -> {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = Terracotta
                    )
                }

                is NtfyInboxState.Ready -> {
                    if (state.items.isEmpty()) {
                        Text(
                            text = "Inbox is empty.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.items.take(3).forEach { item ->
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenLink(item.url) }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = item.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = formatDate(item.timestamp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickFoldersRow(rootPath: String, onJumpTo: (String) -> Unit) {
    val quickFolders = remember(rootPath) {
        listOf(
            QuickFolder("Download", Icons.Rounded.Download, File(rootPath, "Download")),
            QuickFolder("Documents", Icons.Rounded.Description, File(rootPath, "Documents")),
            QuickFolder("Pictures", Icons.Rounded.PhotoLibrary, File(rootPath, "Pictures")),
            QuickFolder("DCIM", Icons.Rounded.PhotoLibrary, File(rootPath, "DCIM"))
        ).filter { it.folder.exists() }
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState())
    ) {
        quickFolders.forEach { item ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.clickable { onJumpTo(item.folder.absolutePath) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(item.icon, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(item.label)
                }
            }
        }
    }
}

private fun buildBreadcrumbs(rootPath: String, currentPath: String): List<PathCrumb> {
    val rootFile = File(rootPath)
    if (currentPath == rootPath) {
        return listOf(PathCrumb(label = rootFile.name.ifBlank { "Root" }, path = null))
    }

    if (currentPath.startsWith(rootPath)) {
        val relative = currentPath.removePrefix(rootPath).trimStart(File.separatorChar)
        val crumbs = mutableListOf(
            PathCrumb(label = rootFile.name.ifBlank { "Root" }, path = rootPath)
        )
        var accumulated = rootPath
        relative
            .split(File.separatorChar)
            .filter { it.isNotBlank() }
            .forEachIndexed { index, segment ->
                accumulated = File(accumulated, segment).absolutePath
                crumbs += PathCrumb(
                    label = segment,
                    path = if (index == relative.split(File.separatorChar).filter { it.isNotBlank() }.lastIndex) {
                        null
                    } else {
                        accumulated
                    }
                )
            }
        return crumbs
    }

    val segments = currentPath
        .split(File.separatorChar)
        .filter { it.isNotBlank() }
    val crumbs = mutableListOf<PathCrumb>()
    var accumulated = if (currentPath.startsWith(File.separator)) File.separator else ""
    segments.forEachIndexed { index, segment ->
        accumulated = if (index == 0 && accumulated == File.separator) {
            "$accumulated$segment"
        } else if (accumulated.isBlank()) {
            segment
        } else {
            File(accumulated, segment).absolutePath
        }
        crumbs += PathCrumb(
            label = segment,
            path = if (index == segments.lastIndex) null else accumulated
        )
    }
    return crumbs.ifEmpty { listOf(PathCrumb(label = "Root", path = null)) }
}

private fun buildCollectionBreadcrumbs(
    rootPath: String,
    collection: SmartCollection
): List<PathCrumb> {
    val rootFile = File(rootPath)
    return listOf(
        PathCrumb(label = rootFile.name.ifBlank { "Root" }, path = rootPath),
        PathCrumb(label = collection.title, path = null)
    )
}

private data class QuickFolder(
    val label: String,
    val icon: ImageVector,
    val folder: File
)

private data class PathCrumb(
    val label: String,
    val path: String?
)

private data class StorageRootEntry(
    val path: String,
    val label: String,
    val isPrimary: Boolean
)

private data class HomeShortcut(
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val action: ShortcutAction
)

private data class ItemVisual(
    val icon: ImageVector,
    val tint: Color,
    val label: String
)

private sealed interface LinkUploadState {
    data object Uploading : LinkUploadState
    data class Ready(val url: String) : LinkUploadState
    data class Error(val message: String) : LinkUploadState
}

private sealed interface NtfyInboxState {
    data object Idle : NtfyInboxState
    data object Loading : NtfyInboxState
    data class Ready(val items: List<NtfyInboxMessage>) : NtfyInboxState
    data class Error(val message: String) : NtfyInboxState
}

private data class NtfyInboxMessage(
    val id: String,
    val title: String,
    val message: String,
    val url: String,
    val timestamp: Long
)

private data class NtfyContact(
    val name: String,
    val userId: String
)

@Composable
private fun Chip(icon: ImageVector, text: String, tint: Color) {
    Surface(shape = RoundedCornerShape(50), color = Linen.copy(alpha = 0.1f)) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(text, color = Linen, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun SelectionActionBar(
    count: Int,
    canRename: Boolean,
    canShare: Boolean,
    canLink: Boolean,
    canMore: Boolean,
    canArchive: Boolean,
    canCopy: Boolean,
    onClear: () -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onLink: () -> Unit,
    onArchive: () -> Unit,
    onMove: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onMore: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$count selected",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium
                )
                ActionIconButton(
                    icon = Icons.Rounded.Close,
                    label = "Clear",
                    onClick = onClear,
                    compact = true
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ActionIconButton(Icons.Rounded.Share, "Share", onShare, enabled = canShare)
                ActionIconButton(Icons.Rounded.ContentCopy, "Copy", onCopy, enabled = canCopy)
                ActionIconButton(Icons.Rounded.Link, "Link", onLink, enabled = canLink)
                ActionIconButton(Icons.Rounded.FolderZip, "Zip", onArchive, enabled = canArchive)
                ActionIconButton(Icons.Rounded.DriveFileMove, "Move", onMove)
                if (canRename) {
                    ActionIconButton(Icons.Rounded.Edit, "Rename", onRename)
                }
                ActionIconButton(Icons.Rounded.Delete, "Delete", onDelete)
                ActionIconButton(Icons.Rounded.Info, "More", onMore, enabled = canMore)
            }
        }
    }
}

@Composable
private fun LinkTransferDialog(
    state: LinkUploadState,
    onDismiss: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    recipientId: String,
    onRecipientChange: (String) -> Unit,
    contacts: List<NtfyContact>,
    onPickContact: (NtfyContact) -> Unit,
    onSaveContact: (String) -> Unit,
    onSendViaNtfy: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            if (state !is LinkUploadState.Uploading) {
                onDismiss()
            }
        },
        title = { Text("Transfer link") },
        text = {
            when (state) {
                LinkUploadState.Uploading -> {
                    Column {
                        Text(
                            "Uploading file to tmpfiles.org. The link is temporary: 100 MB max, stored for 60 minutes."
                        )
                        Spacer(Modifier.height(14.dp))
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(100))
                        )
                    }
                }

                is LinkUploadState.Error -> {
                    Text(state.message)
                }

                is LinkUploadState.Ready -> {
                    Column {
                        Text(
                            "Temporary link created. It will expire automatically, so send it right away."
                        )
                        Spacer(Modifier.height(12.dp))
                        SelectionContainer {
                            Text(
                                text = state.url,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = recipientId,
                            onValueChange = onRecipientChange,
                            singleLine = true,
                            label = { Text("Recipient ID for ntfy") }
                        )
                        if (contacts.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                contacts.forEach { contact ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.clickable { onPickContact(contact) }
                                    ) {
                                        Text(
                                            text = contact.name,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onCopy(state.url) },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Copy")
                            }
                            FilledTonalButton(
                                onClick = { onShare(state.url) },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Share")
                            }
                            FilledTonalButton(
                                onClick = { onSaveContact(recipientId) },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Save contact")
                            }
                            Button(
                                onClick = { onSendViaNtfy(state.url) },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Send via ntfy")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (state) {
                LinkUploadState.Uploading -> {
                    TextButton(onClick = {}, enabled = false) { Text("Uploading") }
                }

                is LinkUploadState.Error -> {
                    TextButton(onClick = onDismiss) { Text("Close") }
                }

                is LinkUploadState.Ready -> {
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
            }
        },
        dismissButton = {
            if (state is LinkUploadState.Uploading) {
                TextButton(onClick = {}, enabled = false) { Text("Wait") }
            }
        }
    )
}

@Composable
private fun DisplayOptionsDialog(
    currentPath: String,
    isFavorite: Boolean,
    sortMode: SortMode,
    viewMode: ViewMode,
    canPaste: Boolean,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSortModeChange: (SortMode) -> Unit,
    onViewModeChange: (ViewMode) -> Unit,
    onPaste: () -> Unit,
    onReceiveLink: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("View options") },
        text = {
            Column {
                Text(
                    text = File(currentPath).name.ifBlank { currentPath },
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(onClick = onToggleFavorite, shape = RoundedCornerShape(14.dp)) {
                        Icon(if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder, null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isFavorite) "Saved" else "Save")
                    }
                    FilledTonalButton(
                        onClick = onPaste,
                        enabled = canPaste,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Paste")
                    }
                    FilledTonalButton(onClick = onReceiveLink, shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Rounded.Download, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Get link")
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("Sort", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SortMode.entries.forEach { candidate ->
                        Surface(
                            color = if (candidate == sortMode) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.clickable { onSortModeChange(candidate) }
                        ) {
                            Text(
                                text = candidate.title,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (candidate == sortMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("Layout", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ViewMode.entries.forEach { candidate ->
                        Surface(
                            color = if (candidate == viewMode) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.clickable { onViewModeChange(candidate) }
                        ) {
                            Text(
                                text = candidate.title,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (candidate == viewMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun TransferCenterCard(
    tasks: List<TransferTask>,
    onClearFinished: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Transfers",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium
                )
                if (tasks.any { it.state != TransferTaskState.Running }) {
                    Text(
                        text = "Clear",
                        modifier = Modifier.clickable { onClearFinished() },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tasks.take(3).forEach { task ->
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = task.title,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = when (task.state) {
                                    TransferTaskState.Running -> "Running"
                                    TransferTaskState.Completed -> "Done"
                                    TransferTaskState.Failed -> "Failed"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (task.state == TransferTaskState.Failed) Terracotta else MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = task.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        task.progress?.let {
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { it.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(100))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NtfyContactDialog(
    name: String,
    userId: String,
    onNameChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save contact") },
        text = {
            Column {
                Text(
                    text = userId,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    singleLine = true,
                    label = { Text("Contact name") }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun MoveDestinationBar(
    count: Int,
    destinationPath: String,
    validationMessage: String?,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (count == 1) "Move 1 item" else "Move $count items",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium
                )
                ActionIconButton(Icons.Rounded.Close, "Cancel", onCancel)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = destinationPath,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(12.dp))
            if (validationMessage != null) {
                Text(
                    text = validationMessage,
                    style = MaterialTheme.typography.labelLarge,
                    color = Terracotta
                )
                Spacer(Modifier.height(10.dp))
            }
            Button(
                onClick = onConfirm,
                enabled = validationMessage == null,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.DriveFileMove, null)
                Spacer(Modifier.width(8.dp))
                Text("Move here")
            }
        }
    }
}

@Composable
private fun ActionIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    compact: Boolean = false
) {
    Column(
        modifier = Modifier
            .padding(start = if (compact) 0.dp else 2.dp)
            .clickable(enabled = enabled, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val tint = if (enabled) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outline
        }
        Icon(
            icon,
            null,
            tint = tint,
            modifier = Modifier.size(if (compact) 22.dp else 24.dp)
        )
        Text(
            text = label,
            style = if (compact) {
                MaterialTheme.typography.labelMedium
            } else {
                MaterialTheme.typography.labelLarge
            },
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.outline
            },
            maxLines = 1
        )
    }
}

@Composable
private fun RenameDialog(
    value: String,
    onValueChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename") },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                label = { Text("New name") }
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun DeleteDialog(
    count: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Move to trash") },
        text = { Text("Move $count selected item(s) to Explorer trash?") },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Move") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun InfoDialog(
    item: ExplorerItem,
    isFavorite: Boolean,
    onPreview: () -> Unit,
    onToggleFavorite: () -> Unit,
    onExtractArchive: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.name) },
        text = {
            Column {
                Text(
                    "Path: ${item.file.absolutePath}\n" +
                        "Type: ${resolveItemVisual(item.file).label}\n" +
                        "Size: ${formatBytes(item.size)}\n" +
                        "Modified: ${formatDate(item.modified)}"
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(onClick = onPreview, shape = RoundedCornerShape(14.dp)) {
                        Text("Preview")
                    }
                    FilledTonalButton(onClick = onToggleFavorite, shape = RoundedCornerShape(14.dp)) {
                        Text(if (isFavorite) "Unfavorite" else "Favorite")
                    }
                    if (canExtractArchive(item.file)) {
                        FilledTonalButton(onClick = onExtractArchive, shape = RoundedCornerShape(14.dp)) {
                            Text("Extract")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun ReceiveLinkDialog(
    url: String,
    onUrlChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Receive by link") },
        text = {
            Column {
                Text("Paste a direct file link or a tmpfiles.org link. The file will be downloaded to the current folder.")
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = url,
                    onValueChange = onUrlChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Link") }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Download") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun PreviewDialog(
    item: ExplorerItem,
    onDismiss: () -> Unit
) {
    val previewState by produceState<PreviewState>(
        initialValue = PreviewState.Loading,
        key1 = item.file.absolutePath
    ) {
        value = withContext(Dispatchers.IO) {
            buildPreviewState(item.file)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Preview: ${item.name}") },
        text = {
            when (val state = previewState) {
                PreviewState.Loading -> {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(100))
                    )
                }
                is PreviewState.Text -> {
                    SelectionContainer {
                        Text(
                            text = state.content,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                is PreviewState.Image -> {
                    Image(
                        bitmap = state.bitmap.asImageBitmap(),
                        contentDescription = item.name,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                is PreviewState.Info -> {
                    Text(state.message)
                }
                is PreviewState.Error -> {
                    Text(state.message, color = Terracotta)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun PermissionState(onGrantAccess: () -> Unit) {
    EmptyState(
        title = "Root access is required",
        text = "This build uses MANAGE_EXTERNAL_STORAGE to browse the shared storage root. Android will open the system settings screen where you must enable All files access for Explorer.",
        action = "Open settings",
        onClick = onGrantAccess,
        icon = Icons.Rounded.Key
    )
}

@Composable
private fun LoadingState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(100)))
        Spacer(Modifier.height(20.dp))
        Text("Loading folder contents...", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EmptyState(
    title: String,
    text: String,
    action: String,
    onClick: () -> Unit,
    icon: ImageVector = Icons.Rounded.FolderOpen
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(24.dp)) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)) {
                    Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(14.dp))
                }
                Spacer(Modifier.height(18.dp))
                Text(title, style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(10.dp))
                Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(18.dp))
                Button(onClick = onClick, shape = RoundedCornerShape(18.dp)) { Text(action) }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExplorerRow(
    item: ExplorerItem,
    selected: Boolean,
    selectionMode: Boolean,
    compact: Boolean,
    favorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val visual = remember(item.file.absolutePath, item.isDirectory) {
        resolveItemVisual(item.file)
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(24.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
        } else {
            MaterialTheme.colorScheme.surface
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = if (compact) 12.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 46.dp else 52.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(visual.tint.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    visual.icon,
                    null,
                    tint = visual.tint
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        item.name,
                        modifier = Modifier.weight(1f, fill = false),
                        style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (favorite) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = Gold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    metaLine(item),
                    style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            if (selectionMode) {
                Surface(
                    shape = CircleShape,
                    color = if (selected) visual.tint else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = if (selected) "✓" else "",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else Color.Transparent
                    )
                }
            } else {
                Chip(Icons.Rounded.Storage, if (item.isDirectory) "OPEN" else "VIEW", visual.tint)
            }
        }
    }
}

private fun loadDirectory(folder: File, rootPath: String): DirectorySnapshot {
    val target = if (folder.exists()) folder else File(rootPath)
    require(target.exists()) { "Folder does not exist: ${target.absolutePath}" }
    require(target.isDirectory) { "Path is not a directory: ${target.absolutePath}" }

    val items = target.listFiles()
        ?.map {
            ExplorerItem(
                file = it,
                name = it.name.ifBlank { it.absolutePath },
                isDirectory = it.isDirectory,
                size = it.length(),
                modified = it.lastModified()
            )
        }
        .orEmpty()
        .sortedWith(compareBy<ExplorerItem> { !it.isDirectory }.thenBy { it.name.lowercase(Locale.getDefault()) })

    val folders = items.count { it.isDirectory }
    val bytes = items.sumOf { if (it.isDirectory) 0L else it.size }

    return DirectorySnapshot(
        path = target.absolutePath,
        title = if (target.absolutePath == rootPath) "Shared storage root" else target.name,
        items = items,
        folders = folders,
        files = items.size - folders,
        bytes = bytes
    )
}

private fun loadSmartCollection(
    roots: List<File>,
    collection: SmartCollection,
    rootPath: String
): DirectorySnapshot {
    require(roots.isNotEmpty()) { "Search roots do not exist." }

    val items = mutableListOf<ExplorerItem>()
    roots.forEach { root ->
        for (file in root.walkTopDown().onEnter { it.canRead() }) {
            if (items.size >= SMART_COLLECTION_LIMIT) break
            if (file == root) continue
            if (!matchesCollection(file, collection)) continue

            items += ExplorerItem(
                file = file,
                name = file.name.ifBlank { file.absolutePath },
                isDirectory = file.isDirectory,
                size = file.length(),
                modified = file.lastModified()
            )
        }
        if (items.size >= SMART_COLLECTION_LIMIT) return@forEach
    }

    val sortedItems = items.sortedWith(
        compareBy<ExplorerItem> { !it.isDirectory }
            .thenBy { it.name.lowercase(Locale.getDefault()) }
    )
    val folders = sortedItems.count { it.isDirectory }
    val bytes = sortedItems.sumOf { if (it.isDirectory) 0L else it.size }

    return DirectorySnapshot(
        path = rootPath,
        title = collection.title,
        items = sortedItems,
        folders = folders,
        files = sortedItems.size - folders,
        bytes = bytes
    )
}

private fun loadRecentFiles(roots: List<File>): List<ExplorerItem> {
    require(roots.isNotEmpty()) { "Recent files roots do not exist." }

    val files = mutableListOf<ExplorerItem>()
    roots.forEach { root ->
        recentSeedDirectories(root).forEach { seed ->
            for (file in seed.walkTopDown().onEnter { directory ->
                directory.canRead() && !shouldSkipRecentDirectory(directory, seed)
            }) {
                if (file == seed || file.isDirectory || !shouldIncludeInRecent(file)) continue
                files += ExplorerItem(
                    file = file,
                    name = file.name.ifBlank { file.absolutePath },
                    isDirectory = false,
                    size = file.length(),
                    modified = file.lastModified()
                )
            }
        }
    }

    return files
        .distinctBy { it.file.absolutePath }
        .sortedByDescending { it.modified }
        .take(RECENT_FILES_LIMIT)
}

private fun recentSeedDirectories(root: File): List<File> {
    val candidates = listOf(
        root.resolve("DCIM"),
        root.resolve("Pictures"),
        root.resolve("Pictures/Screenshots"),
        root.resolve("DCIM/Screenshots"),
        root.resolve("Download"),
        root.resolve("Documents"),
        root.resolve("Music"),
        root.resolve("Movies"),
        root.resolve("Movies/Screen recordings"),
        root.resolve("Movies/ScreenRecords"),
        root.resolve("Screen recordings"),
        root.resolve("ScreenRecords"),
        root.resolve("Recordings"),
        root.resolve("Podcasts"),
        root.resolve("Audiobooks"),
        root.resolve("Bluetooth")
    )
    return candidates
        .filter { it.exists() && it.isDirectory && it.canRead() }
        .distinctBy { it.absolutePath }
}

private fun shouldSkipRecentDirectory(directory: File, root: File): Boolean {
    if (directory == root) return false
    val name = directory.name.lowercase(Locale.getDefault())
    val path = directory.absolutePath.replace('\\', '/').lowercase(Locale.getDefault())
    return when {
        name.startsWith(".") -> true
        name in setOf("cache", "code_cache", "tmp", "temp", ".explorertrash") -> true
        path.contains("/android/data/") -> true
        path.endsWith("/android/data") -> true
        path.contains("/android/obb/") -> true
        path.endsWith("/android/obb") -> true
        else -> false
    }
}

private fun shouldIncludeInRecent(file: File): Boolean {
    val name = file.name.lowercase(Locale.getDefault())
    val path = file.absolutePath.replace('\\', '/').lowercase(Locale.getDefault())
    val extension = file.extension.lowercase(Locale.getDefault())
    if (name.startsWith(".")) return false
    if (path.contains("/android/data/") || path.contains("/android/obb/")) return false
    if (name in setOf(".nomedia", "thumbs.db")) return false
    if (extension in setOf("db", "db-shm", "db-wal", "shm", "wal", "tmp", "temp", "bak", "lck", "lock")) {
        return false
    }
    return true
}

private fun matchesCollection(file: File, collection: SmartCollection): Boolean {
    val extension = file.extension.lowercase(Locale.getDefault())
    val name = file.name.lowercase(Locale.getDefault())
    return when (collection) {
        SmartCollection.Videos -> extension in setOf("mp4", "mkv", "avi", "mov", "webm", "3gp", "m4v")
        SmartCollection.Images -> extension in setOf("jpg", "jpeg", "png", "gif", "webp", "heic", "bmp")
        SmartCollection.Music -> extension in setOf("mp3", "wav", "flac", "aac", "ogg", "m4a")
        SmartCollection.Apk -> extension in setOf("apk", "apks", "xapk")
        SmartCollection.Archives -> extension in setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz")
        SmartCollection.Documents -> extension in setOf(
            "pdf", "txt", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "csv", "rtf", "odt"
        )
        SmartCollection.Trash -> file.isDirectory && (
            name == "trash" ||
                name == ".explorertrash" ||
                name == ".trash" ||
                name == "recycle bin" ||
                name == ".recycle"
            ) || file.absolutePath.contains("${File.separator}.Trash", ignoreCase = true) ||
            file.absolutePath.contains("${File.separator}.ExplorerTrash", ignoreCase = true)
    }
}

private fun searchEverywhere(roots: List<File>, query: String): List<ExplorerItem> {
    require(roots.isNotEmpty()) { "Search roots do not exist." }

    val results = mutableListOf<ExplorerItem>()
    roots.forEach { root ->
        for (file in root.walkTopDown().onEnter { it.canRead() }) {
            if (results.size >= GLOBAL_SEARCH_LIMIT) break
            if (file == root) continue
            if (!file.name.contains(query, ignoreCase = true)) continue

            results += ExplorerItem(
                file = file,
                name = file.name.ifBlank { file.absolutePath },
                isDirectory = file.isDirectory,
                size = file.length(),
                modified = file.lastModified()
            )
        }
        if (results.size >= GLOBAL_SEARCH_LIMIT) return@forEach
    }

    return results.sortedWith(
        compareBy<ExplorerItem> { !it.isDirectory }
            .thenBy { it.name.lowercase(Locale.getDefault()) }
    )
}

private fun renameFile(file: File, newName: String): String? {
    if (newName.isBlank()) return "Name cannot be empty."
    val destination = File(file.parentFile ?: return "Parent folder is unavailable.", newName)
    if (destination.exists()) return "A file with this name already exists."
    return if (file.renameTo(destination)) null else "Rename failed."
}

private fun validateMove(files: List<File>, destinationPath: String): String? {
    if (files.isEmpty()) return "Nothing selected."
    if (destinationPath.isBlank()) return "Destination path cannot be empty."

    val destinationDir = File(destinationPath)
    if (!destinationDir.exists() || !destinationDir.isDirectory) {
        return "Destination folder does not exist."
    }

    files.forEach { file ->
        val sourcePath = file.absolutePath
        val destinationFile = File(destinationDir, file.name)
        if (file.parentFile?.absolutePath == destinationDir.absolutePath) {
            return "${file.name} is already here."
        }
        if (destinationDir.absolutePath == sourcePath) {
            return "Cannot move ${file.name} into itself."
        }
        if (file.isDirectory && destinationDir.absolutePath.startsWith(sourcePath + File.separator)) {
            return "Cannot move ${file.name} into its own subfolder."
        }
        if (destinationFile.exists()) {
            return "Destination already contains ${file.name}."
        }
    }

    return null
}

private fun moveFiles(files: List<File>, destinationPath: String): String? {
    validateMove(files, destinationPath)?.let { return it }

    val destinationDir = File(destinationPath)
    files.forEach { file ->
        val destination = File(destinationDir, file.name)
        if (!moveOrCopy(file, destination)) return "Move failed for ${file.name}."
    }
    return null
}

private fun deleteFiles(files: List<File>): String? {
    files.forEach { file ->
        val success = if (file.isDirectory) file.deleteRecursively() else file.delete()
        if (!success) return "Delete failed for ${file.name}."
    }
    return null
}

private fun createTransferLink(context: Context, files: List<File>): Result<String> {
    return runCatching {
        require(files.isNotEmpty()) { "Nothing selected." }
        val payload = prepareTransferPayload(context, files)
        try {
            if (payload.file.length() > TMPFILES_MAX_BYTES) {
                error("tmpfiles.org accepts files up to 100 MB.")
            }
            uploadToTmpFiles(payload.file)
        } finally {
            if (payload.deleteAfterUpload) {
                payload.file.delete()
            }
        }
    }
}

private data class TransferPayload(
    val file: File,
    val deleteAfterUpload: Boolean
)

private fun prepareTransferPayload(context: Context, files: List<File>): TransferPayload {
    if (files.size == 1 && files.first().isFile) {
        return TransferPayload(
            file = files.first(),
            deleteAfterUpload = false
        )
    }

    val zipFile = File(context.cacheDir, "transfer-${UUID.randomUUID()}.zip")
    ZipOutputStream(FileOutputStream(zipFile)).use { output ->
        files.forEach { source ->
            val rootName = source.name.ifBlank { "item" }
            addToZip(
                source = source,
                entryName = rootName,
                output = output
            )
        }
    }

    return TransferPayload(
        file = zipFile,
        deleteAfterUpload = true
    )
}

private fun addToZip(
    source: File,
    entryName: String,
    output: ZipOutputStream
) {
    if (source.isDirectory) {
        val normalized = if (entryName.endsWith("/")) entryName else "$entryName/"
        output.putNextEntry(ZipEntry(normalized))
        output.closeEntry()
        source.listFiles()
            ?.sortedBy { it.name.lowercase(Locale.getDefault()) }
            .orEmpty()
            .forEach { child ->
                addToZip(
                    source = child,
                    entryName = "$normalized${child.name}",
                    output = output
                )
            }
        return
    }

    output.putNextEntry(ZipEntry(entryName))
    source.inputStream().use { input ->
        input.copyTo(output)
    }
    output.closeEntry()
}

private fun uploadToTmpFiles(file: File): String {
    val boundary = "ExplorerBoundary${System.currentTimeMillis()}"
    val lineEnd = "\r\n"
    val twoHyphens = "--"
    val connection = (URL("https://tmpfiles.org/api/v1/upload").openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        doInput = true
        doOutput = true
        useCaches = false
        connectTimeout = 30_000
        readTimeout = 60_000
        setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        setRequestProperty("Accept", "application/json")
    }

    connection.outputStream.use { outputStream ->
        outputStream.write((twoHyphens + boundary + lineEnd).toByteArray())
        outputStream.write(
            ("Content-Disposition: form-data; name=\"file\"; filename=\"${file.name}\"$lineEnd").toByteArray()
        )
        outputStream.write(("Content-Type: application/octet-stream$lineEnd$lineEnd").toByteArray())
        file.inputStream().use { input ->
            input.copyTo(outputStream)
        }
        outputStream.write(lineEnd.toByteArray())
        outputStream.write((twoHyphens + boundary + twoHyphens + lineEnd).toByteArray())
        outputStream.flush()
    }

    val responseCode = connection.responseCode
    val responseText = (if (responseCode in 200..299) connection.inputStream else connection.errorStream)
        ?.bufferedReader()
        ?.use { it.readText() }
        .orEmpty()

    if (responseCode !in 200..299) {
        error("Upload failed: HTTP $responseCode")
    }

    val pageUrl = JSONObject(responseText)
        .optJSONObject("data")
        ?.optString("url")
        ?.takeIf { it.isNotBlank() }
        ?: error("Temporary file service returned an invalid response.")

    return toTmpFilesDownloadUrl(pageUrl)
}

private fun toTmpFilesDownloadUrl(pageUrl: String): String {
    val normalized = pageUrl.replace("http://", "https://")
    return normalized.replace("https://tmpfiles.org/", "https://tmpfiles.org/dl/")
}

private fun shareFiles(context: Context, files: List<File>): String? {
    if (files.isEmpty()) return "Nothing selected."
    return try {
        val uris = ArrayList<Uri>(files.size)
        files.forEach { file ->
            uris += FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        }
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = resolveMimeType(files.first())
                putExtra(Intent.EXTRA_STREAM, uris.first())
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            }
        }.apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share with"))
        null
    } catch (_: ActivityNotFoundException) {
        "No app can share these files."
    } catch (_: IllegalArgumentException) {
        "Cannot share one of the selected files."
    }
}

private fun openFile(context: Context, file: File): String? {
    return try {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, resolveMimeType(file))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Open with"))
        null
    } catch (_: ActivityNotFoundException) {
        "No app can open this file."
    } catch (_: IllegalArgumentException) {
        "Cannot share this file through FileProvider."
    } catch (_: SecurityException) {
        "Storage permission is missing."
    }
}

private fun shareText(context: Context, text: String): String? {
    return try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share link"))
        null
    } catch (_: ActivityNotFoundException) {
        "No app can share this link."
    }
}

private fun copyText(context: Context, text: String) {
    val clipboardManager =
        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboardManager.setPrimaryClip(ClipData.newPlainText("transfer_link", text))
}

private fun getOrCreateNtfyUserId(prefs: SharedPreferences): String {
    val existing = prefs.getString(PREF_NTFY_USER_ID, null)?.takeIf { it.isNotBlank() }
    if (existing != null) return existing
    val generated = "ex${UUID.randomUUID().toString().replace("-", "").take(10)}"
    prefs.edit().putString(PREF_NTFY_USER_ID, generated).apply()
    return generated
}

private fun loadNtfyContacts(prefs: SharedPreferences): List<NtfyContact> {
    val raw = prefs.getString(PREF_NTFY_CONTACTS, null) ?: return emptyList()
    return runCatching {
        val json = org.json.JSONArray(raw)
        buildList {
            for (index in 0 until json.length()) {
                val item = json.optJSONObject(index) ?: continue
                val name = item.optString("name").trim()
                val userId = sanitizeNtfyUserId(item.optString("userId"))
                if (name.isNotBlank() && userId.isNotBlank()) {
                    add(NtfyContact(name = name, userId = userId))
                }
            }
        }
    }.getOrDefault(emptyList())
}

private fun saveNtfyContacts(
    prefs: SharedPreferences,
    contacts: List<NtfyContact>
) {
    val json = org.json.JSONArray()
    contacts.forEach { contact ->
        json.put(
            JSONObject().apply {
                put("name", contact.name)
                put("userId", contact.userId)
            }
        )
    }
    prefs.edit().putString(PREF_NTFY_CONTACTS, json.toString()).apply()
}

private fun sanitizeNtfyUserId(value: String): String =
    value.lowercase(Locale.getDefault()).filter { it.isLetterOrDigit() || it == '-' }.take(32)

private fun ntfyTopicForUser(userId: String): String =
    "explorer-${sanitizeNtfyUserId(userId)}"

private fun publishNtfyLink(
    senderId: String,
    recipientId: String,
    title: String,
    message: String,
    url: String
): Result<Unit> = runCatching {
    val topic = ntfyTopicForUser(recipientId)
    val connection = (URL("https://ntfy.sh/$topic").openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        doOutput = true
        connectTimeout = 20_000
        readTimeout = 30_000
        setRequestProperty("Title", "$title from $senderId")
        setRequestProperty("Click", url)
        setRequestProperty("Tags", "link")
        setRequestProperty("Priority", "3")
        setRequestProperty("Content-Type", "text/plain; charset=utf-8")
    }
    connection.outputStream.use { output ->
        output.write(message.toByteArray(Charsets.UTF_8))
    }
    val code = connection.responseCode
    if (code !in 200..299) {
        error("ntfy publish failed: HTTP $code")
    }
}

private fun loadNtfyInbox(userId: String): Result<List<NtfyInboxMessage>> = runCatching {
    val topic = ntfyTopicForUser(userId)
    val cutoffTime = System.currentTimeMillis() - TRANSFER_LINK_TTL_MILLIS
    val connection = (URL("https://ntfy.sh/$topic/json?poll=1&since=all").openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 20_000
        readTimeout = 30_000
        setRequestProperty("Accept", "application/x-ndjson")
    }
    val code = connection.responseCode
    if (code !in 200..299) {
        error("ntfy inbox failed: HTTP $code")
    }

    val lines = connection.inputStream.bufferedReader().use { it.readLines() }
    lines.mapNotNull { line ->
        if (line.isBlank()) return@mapNotNull null
        val json = runCatching { JSONObject(line) }.getOrNull() ?: return@mapNotNull null
        if (json.optString("event") != "message") return@mapNotNull null
        val link = json.optString("click").ifBlank {
            json.optString("message").takeIf { it.startsWith("http://") || it.startsWith("https://") }.orEmpty()
        }
        if (link.isBlank()) return@mapNotNull null
        val timestamp = json.optLong("time") * 1000L
        if (timestamp < cutoffTime) return@mapNotNull null
        NtfyInboxMessage(
            id = json.optString("id"),
            title = json.optString("title").ifBlank { "Explorer link" },
            message = json.optString("message").ifBlank { link },
            url = link,
            timestamp = timestamp
        )
    }.sortedByDescending { it.timestamp }.take(20)
}

private fun openWebLink(context: Context, url: String): String? {
    return try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        null
    } catch (_: ActivityNotFoundException) {
        "No app can open this link."
    }
}

private fun metaLine(item: ExplorerItem): String {
    val parts = mutableListOf(resolveItemVisual(item.file).label)
    if (!item.isDirectory) parts += formatBytes(item.size)
    if (item.modified > 0) parts += formatDate(item.modified)
    return parts.joinToString("  |  ")
}

private fun sortExplorerItems(items: List<ExplorerItem>, sortMode: SortMode): List<ExplorerItem> {
    return when (sortMode) {
        SortMode.Name -> items.sortedWith(compareBy<ExplorerItem> { !it.isDirectory }.thenBy { it.name.lowercase(Locale.getDefault()) })
        SortMode.Date -> items.sortedWith(compareBy<ExplorerItem> { !it.isDirectory }.thenByDescending { it.modified })
        SortMode.Size -> items.sortedWith(compareBy<ExplorerItem> { !it.isDirectory }.thenByDescending { it.size })
        SortMode.Type -> items.sortedWith(compareBy<ExplorerItem> { !it.isDirectory }.thenBy { resolveItemVisual(it.file).label }.thenBy { it.name.lowercase(Locale.getDefault()) })
    }
}

private fun loadSortMode(prefs: SharedPreferences): SortMode =
    prefs.getString(PREF_SORT_MODE, null)?.let { runCatching { SortMode.valueOf(it) }.getOrNull() } ?: SortMode.Name

private fun loadViewMode(prefs: SharedPreferences): ViewMode =
    prefs.getString(PREF_VIEW_MODE, null)?.let { runCatching { ViewMode.valueOf(it) }.getOrNull() } ?: ViewMode.Comfortable

private fun loadFavorites(prefs: SharedPreferences): List<FavoriteEntry> =
    loadFavoriteEntries(prefs.getString(PREF_FAVORITES, null))

private fun saveFavorites(prefs: SharedPreferences, favorites: List<FavoriteEntry>) {
    prefs.edit().putString(PREF_FAVORITES, favoriteEntriesToJson(favorites)).apply()
}

private fun loadRecentFolders(prefs: SharedPreferences): List<FavoriteEntry> =
    loadFavoriteEntries(prefs.getString(PREF_RECENT_FOLDERS, null))

private fun saveRecentFolders(prefs: SharedPreferences, recent: List<FavoriteEntry>) {
    prefs.edit().putString(PREF_RECENT_FOLDERS, favoriteEntriesToJson(recent)).apply()
}

private fun loadFavoriteEntries(raw: String?): List<FavoriteEntry> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val json = JSONArray(raw)
        buildList {
            for (index in 0 until json.length()) {
                val item = json.optJSONObject(index) ?: continue
                val path = item.optString("path").trim()
                if (path.isBlank()) continue
                add(FavoriteEntry(path = path, label = item.optString("label").ifBlank { File(path).name.ifBlank { path } }))
            }
        }
    }.getOrDefault(emptyList())
}

private fun favoriteEntriesToJson(entries: List<FavoriteEntry>): String =
    JSONArray().apply {
        entries.forEach {
            put(JSONObject().apply {
                put("path", it.path)
                put("label", it.label)
            })
        }
    }.toString()

private fun loadActionHistory(prefs: SharedPreferences): List<ActionHistoryEntry> {
    val raw = prefs.getString(PREF_ACTION_HISTORY, null) ?: return emptyList()
    return runCatching {
        val json = JSONArray(raw)
        buildList {
            for (index in 0 until json.length()) {
                val item = json.optJSONObject(index) ?: continue
                add(
                    ActionHistoryEntry(
                        title = item.optString("title"),
                        detail = item.optString("detail"),
                        timestamp = item.optLong("timestamp")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}

private fun saveActionHistory(prefs: SharedPreferences, items: List<ActionHistoryEntry>) {
    val json = JSONArray().apply {
        items.forEach {
            put(JSONObject().apply {
                put("title", it.title)
                put("detail", it.detail)
                put("timestamp", it.timestamp)
            })
        }
    }
    prefs.edit().putString(PREF_ACTION_HISTORY, json.toString()).apply()
}

private fun canExtractArchive(file: File): Boolean =
    file.isFile && file.extension.equals("zip", ignoreCase = true)

private fun buildArchiveName(items: List<ExplorerItem>): String {
    val base = items.firstOrNull()?.name?.substringBeforeLast('.')?.ifBlank { "archive" } ?: "archive"
    return if (items.size == 1) "$base.zip" else "archive-${System.currentTimeMillis()}.zip"
}

private fun createZipArchive(
    destinationDir: File,
    archiveName: String,
    files: List<File>,
    onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
): Result<File> = runCatching {
    require(files.isNotEmpty()) { "Nothing selected." }
    val destination = uniqueChild(destinationDir, archiveName)
    var done = 0
    val total = files.size
    ZipOutputStream(FileOutputStream(destination)).use { output ->
        files.forEach { source ->
            addToZip(source, source.name.ifBlank { "item" }, output)
            done++
            onProgress(done, total)
        }
    }
    destination
}

private fun extractArchiveToFolder(
    archive: File,
    destinationDir: File,
    onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
): String? {
    if (!canExtractArchive(archive)) return "Only .zip archives are supported."
    val targetDir = uniqueChild(destinationDir, archive.nameWithoutExtension.ifBlank { "archive" })
    targetDir.mkdirs()
    return runCatching {
        val entries = java.util.zip.ZipFile(archive).use { zip ->
            zip.entries().toList()
        }
        val total = entries.size.coerceAtLeast(1)
        var done = 0
        java.util.zip.ZipFile(archive).use { zip ->
            zip.entries().toList().forEach { entry ->
                val outFile = File(targetDir, entry.name).canonicalFile
                if (!outFile.absolutePath.startsWith(targetDir.canonicalPath + File.separator) && outFile != targetDir.canonicalFile) {
                    error("Archive contains unsafe paths.")
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    zip.getInputStream(entry).use { input ->
                        FileOutputStream(outFile).use { output -> input.copyTo(output) }
                    }
                }
                done++
                onProgress(done, total)
            }
        }
        null
    }.getOrElse { it.message ?: "Cannot extract archive." }
}

private fun copyFilesToDirectory(
    sources: List<File>,
    destinationDir: File,
    onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
): String? {
    if (!destinationDir.exists() || !destinationDir.isDirectory) return "Destination folder does not exist."
    val total = sources.size.coerceAtLeast(1)
    var done = 0
    return runCatching {
        sources.forEach { source ->
            copyFileOrDirectory(source, uniqueChild(destinationDir, source.name))
            done++
            onProgress(done, total)
        }
        null
    }.getOrElse { it.message ?: "Copy failed." }
}

private fun copyFileOrDirectory(source: File, destination: File) {
    if (source.isDirectory) {
        destination.mkdirs()
        source.listFiles().orEmpty().forEach { child ->
            copyFileOrDirectory(child, File(destination, child.name))
        }
    } else {
        destination.parentFile?.mkdirs()
        source.inputStream().use { input ->
            FileOutputStream(destination).use { output ->
                input.copyTo(output)
            }
        }
    }
}

private fun uniqueChild(parent: File, desiredName: String): File {
    var candidate = File(parent, desiredName)
    if (!candidate.exists()) return candidate
    val base = desiredName.substringBeforeLast('.', desiredName)
    val ext = desiredName.substringAfterLast('.', "")
    var index = 1
    while (candidate.exists()) {
        val nextName = if (ext.isBlank() || ext == desiredName) "$base ($index)" else "$base ($index).$ext"
        candidate = File(parent, nextName)
        index++
    }
    return candidate
}

private fun moveToTrash(files: List<File>, primaryRoot: File): String? {
    val trashRoot = File(primaryRoot, ".ExplorerTrash").apply { mkdirs() }
    files.forEach { file ->
        val destination = uniqueChild(trashRoot, "${System.currentTimeMillis()}-${file.name}")
        if (!moveOrCopy(file, destination)) {
            return "Cannot move ${file.name} to trash."
        }
    }
    return null
}

private fun moveOrCopy(source: File, destination: File): Boolean {
    if (source.renameTo(destination)) return true
    return runCatching {
        copyFileOrDirectory(source, destination)
        if (source.isDirectory) source.deleteRecursively() else source.delete()
    }.getOrDefault(false)
}

private fun buildPreviewState(file: File): PreviewState {
    if (file.isDirectory) {
        return PreviewState.Info("Folder preview is not available.\n${file.absolutePath}")
    }
    val extension = file.extension.lowercase(Locale.getDefault())
    return when {
        matchesCollection(file, SmartCollection.Images) -> {
            val bitmap = BitmapFactory.decodeFile(file.absolutePath)
            if (bitmap != null) PreviewState.Image(bitmap) else PreviewState.Error("Cannot decode image.")
        }
        extension in setOf("txt", "md", "json", "xml", "csv", "log", "kt", "java") -> {
            val text = file.reader().use { it.readText().take(PREVIEW_TEXT_LIMIT) }
            PreviewState.Text(text.ifBlank { "File is empty." })
        }
        extension == "pdf" -> PreviewState.Info("PDF preview is not embedded yet.\nUse Open to launch an external viewer.")
        extension in setOf("apk", "apks", "xapk") -> PreviewState.Info("APK package\nSize: ${formatBytes(file.length())}\nPath: ${file.absolutePath}")
        matchesCollection(file, SmartCollection.Videos) -> PreviewState.Info("Video preview is not embedded yet.\nUse Open to launch a player.")
        else -> PreviewState.Info("Inline preview is not available for this type.\nPath: ${file.absolutePath}")
    }
}

private fun downloadFileFromLink(
    url: String,
    destinationDir: File,
    onProgress: (downloaded: Long, total: Long) -> Unit = { _, _ -> }
): Result<File> = runCatching {
    require(destinationDir.exists() && destinationDir.isDirectory) { "Destination folder does not exist." }
    val normalized = toDirectDownloadUrl(url)
    val connection = (URL(normalized).openConnection() as HttpURLConnection).apply {
        connectTimeout = 30_000
        readTimeout = 60_000
        instanceFollowRedirects = true
    }
    val fileName = extractDownloadFileName(normalized, connection)
    val target = uniqueChild(destinationDir, fileName)
    val totalBytes = connection.contentLengthLong
    connection.inputStream.use { input ->
        FileOutputStream(target).use { output ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var read: Int
            var downloaded = 0L
            while (input.read(buffer).also { read = it } >= 0) {
                output.write(buffer, 0, read)
                downloaded += read
                onProgress(downloaded, totalBytes)
            }
        }
    }
    target
}

private fun toDirectDownloadUrl(url: String): String {
    val normalized = url.trim()
    return if (normalized.startsWith("https://tmpfiles.org/") && !normalized.contains("/dl/")) {
        toTmpFilesDownloadUrl(normalized)
    } else {
        normalized
    }
}

private fun extractDownloadFileName(url: String, connection: HttpURLConnection): String {
    val disposition = connection.getHeaderField("Content-Disposition").orEmpty()
    val headerName = disposition.substringAfter("filename=", "").trim().trim('"')
    if (headerName.isNotBlank()) return headerName
    return Uri.parse(url).lastPathSegment?.takeIf { it.isNotBlank() } ?: "download-${System.currentTimeMillis()}"
}

private fun resolveItemVisual(file: File): ItemVisual {
    val extension = file.extension.lowercase(Locale.getDefault())
    val name = file.name.lowercase(Locale.getDefault())

    if (file.isDirectory) {
        return when {
            name == "download" -> ItemVisual(Icons.Rounded.Download, Color(0xFF34A853), "Downloads")
            name == "documents" -> ItemVisual(Icons.Rounded.Description, Color(0xFFF4B400), "Documents")
            name == "pictures" || name == "dcim" -> ItemVisual(Icons.Rounded.Image, Color(0xFFFF3B30), "Images")
            name == "music" -> ItemVisual(Icons.Rounded.MusicNote, Color(0xFFFF7A21), "Music")
            name == "movies" || name == "video" || name == "videos" -> ItemVisual(Icons.Rounded.Movie, Color(0xFF19C7D1), "Videos")
            name == "android" -> ItemVisual(Icons.Rounded.Android, Color(0xFF34A853), "Android")
            name == "trash" || name == ".trash" || name == "recycle bin" || name == ".recycle" ->
                ItemVisual(Icons.Rounded.DeleteOutline, Color(0xFF8E55EA), "Trash")
            else -> ItemVisual(Icons.Rounded.Folder, Mint, "Folder")
        }
    }

    return when {
        matchesCollection(file, SmartCollection.Videos) -> ItemVisual(Icons.Rounded.Movie, Color(0xFF19C7D1), "Video")
        matchesCollection(file, SmartCollection.Images) -> ItemVisual(Icons.Rounded.Image, Color(0xFFFF3B30), "Image")
        matchesCollection(file, SmartCollection.Music) -> ItemVisual(Icons.Rounded.MusicNote, Color(0xFFFF7A21), "Music")
        matchesCollection(file, SmartCollection.Apk) -> ItemVisual(Icons.Rounded.Android, Color(0xFF34A853), "APK")
        matchesCollection(file, SmartCollection.Archives) -> ItemVisual(Icons.Rounded.FolderZip, Color(0xFFFF7A21), "Archive")
        matchesCollection(file, SmartCollection.Documents) -> ItemVisual(Icons.Rounded.Description, Color(0xFFF4B400), "Document")
        extension in setOf("csv", "json", "xml", "md") -> ItemVisual(Icons.Rounded.Description, Color(0xFFF4B400), "Text")
        else -> ItemVisual(Icons.Rounded.Description, Gold, readableMimeType(file))
    }
}

private fun resolveMimeType(file: File): String {
    if (file.isDirectory) return "Folder"
    val extension = file.extension.lowercase(Locale.getDefault())
    return MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) ?: "application/octet-stream"
}

private fun readableMimeType(file: File): String {
    val mime = resolveMimeType(file)
    if (!mime.contains('/')) return "File"
    return mime.substringAfter('/').replace('-', ' ').replaceFirstChar {
        if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
    }
}

private fun currentRemoteNetworkMode(context: Context): RemoteNetworkMode {
    val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return RemoteNetworkMode.Other
    return runCatching {
        val capabilities = connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
        if (capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) {
            RemoteNetworkMode.Wifi
        } else {
            RemoteNetworkMode.Other
        }
    }.getOrDefault(RemoteNetworkMode.Other)
}

private fun buildHotspotSettingsIntent(context: Context): Intent {
    val tetherIntent = Intent("android.settings.TETHER_SETTINGS").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return if (tetherIntent.resolveActivity(context.packageManager) != null) {
        tetherIntent
    } else {
        Intent(Settings.ACTION_WIRELESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}

private fun generateQrBitmap(content: String, size: Int): Bitmap? {
    return runCatching {
        val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
            put(EncodeHintType.MARGIN, 1)
            put(EncodeHintType.CHARACTER_SET, "UTF-8")
        }
        val matrix = MultiFormatWriter().encode(
            content,
            BarcodeFormat.QR_CODE,
            size,
            size,
            hints
        )
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val offset = y * size
            for (x in 0 until size) {
                pixels[offset + x] = if (matrix[x, y]) {
                    android.graphics.Color.BLACK
                } else {
                    android.graphics.Color.WHITE
                }
            }
        }
        Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, size, 0, 0, size, size)
        }
    }.getOrNull()
}

@Suppress("DEPRECATION")
private fun externalStorageRoot(): File {
    return Environment.getExternalStorageDirectory()
}

private fun discoverStorageRoots(context: Context): List<StorageRootEntry> {
    val primaryRoot = runCatching { externalStorageRoot().canonicalFile }
        .getOrElse { externalStorageRoot().absoluteFile }
    val roots = linkedMapOf<String, StorageRootEntry>()

    fun addRoot(candidate: File?, primaryHint: Boolean = false, labelHint: String? = null) {
        if (candidate == null) return
        val canonical = runCatching { candidate.canonicalFile }.getOrElse { candidate.absoluteFile }
        val path = canonical.absolutePath
        if (!canonical.exists() || !canonical.isDirectory) return
        if (path == File.separator || path == "/storage" || path == "/storage/self" || path == "/storage/emulated") {
            return
        }
        val isPrimary = primaryHint || path == primaryRoot.absolutePath
        val label = storageRootLabel(
            root = canonical,
            isPrimary = isPrimary,
            labelHint = labelHint
        )
        val existing = roots[path]
        roots[path] = StorageRootEntry(
            path = path,
            label = when {
                existing == null -> label
                isPrimary -> existing.label
                !labelHint.isNullOrBlank() -> label
                else -> existing.label
            },
            isPrimary = existing?.isPrimary == true || isPrimary
        )
    }

    addRoot(primaryRoot, primaryHint = true)
    context.getExternalFilesDirs(null)
        .filterNotNull()
        .forEach { addRoot(resolveStorageRoot(it)) }
    discoverStorageManagerRoots(context).forEach { (path, label) ->
        addRoot(File(path), labelHint = label)
    }
    discoverStorageDirectoryRoots().forEach { addRoot(it) }

    return roots.values.sortedWith(
        compareByDescending<StorageRootEntry> { it.isPrimary }
            .thenBy { it.label.lowercase(Locale.getDefault()) }
    )
}

private fun resolveStorageRoot(appSpecificDir: File): File? {
    val absolutePath = appSpecificDir.absolutePath
    val prefix = if (absolutePath.startsWith(File.separator)) File.separator else ""
    val segments = absolutePath
        .split(File.separatorChar)
        .filter { it.isNotBlank() }
    val androidIndex = segments.indexOf("Android")
    if (androidIndex <= 0) return null
    return File(prefix + segments.take(androidIndex).joinToString(File.separator))
}

private fun discoverStorageManagerRoots(context: Context): List<Pair<String, String>> {
    val storageManager = context.getSystemService(StorageManager::class.java) ?: return emptyList()
    return storageManager.storageVolumes.mapNotNull { volume ->
        val directory = resolveStorageVolumeDirectory(volume) ?: return@mapNotNull null
        directory.absolutePath to volume.getDescription(context)
    }
}

private fun resolveStorageVolumeDirectory(volume: Any): File? {
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val directory = volume.javaClass.getMethod("getDirectory").invoke(volume) as? File
            if (directory != null) return@runCatching directory
        }
        val pathFile = volume.javaClass.methods
            .firstOrNull { it.name == "getPathFile" && it.parameterCount == 0 }
            ?.invoke(volume) as? File
        if (pathFile != null) return@runCatching pathFile
        val path = volume.javaClass.methods
            .firstOrNull { it.name == "getPath" && it.parameterCount == 0 }
            ?.invoke(volume) as? String
        path?.let(::File)
    }.getOrNull()
}

private fun discoverStorageDirectoryRoots(): List<File> {
    val storageDir = File("/storage")
    return storageDir.listFiles()
        ?.filter { candidate ->
            candidate.isDirectory &&
                candidate.name !in setOf("self", "emulated") &&
                !candidate.absolutePath.startsWith("/storage/emulated/")
        }
        .orEmpty()
}

private fun storageRootLabel(root: File, isPrimary: Boolean, labelHint: String? = null): String {
    if (isPrimary) return "Internal"
    val normalizedHint = labelHint?.trim().orEmpty()
    if (normalizedHint.isNotBlank() && !normalizedHint.equals("external storage", ignoreCase = true)) {
        return normalizedHint
    }
    val name = root.name.ifBlank { "card" }
    return when {
        name.contains('-') -> "Drive $name"
        name.contains("usb", ignoreCase = true) || name.contains("otg", ignoreCase = true) -> "USB drive"
        else -> "External drive"
    }
}

private fun pathBelongsToRoot(path: String, rootPath: String): Boolean {
    return path == rootPath || path.startsWith("$rootPath${File.separator}")
}

private fun hasStorageAccess(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        val readGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
        val writeGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
        readGranted && writeGranted
    }
}

private fun buildAllFilesAccessIntent(context: Context): Intent {
    val packageUri = Uri.parse("package:${context.packageName}")
    return Intent(
        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
        packageUri
    ).also { intent ->
        if (intent.resolveActivity(context.packageManager) == null) {
            intent.action = Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION
            intent.data = null
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = listOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var index = 0
    while (value >= 1024 && index < units.lastIndex) {
        value /= 1024
        index++
    }
    val precision = if (value >= 100 || index == 0) 0 else 1
    return "%.${precision}f %s".format(Locale.US, value, units[index])
}

private fun formatDate(timestamp: Long): String {
    return DateFormat.getDateTimeInstance(
        DateFormat.MEDIUM,
        DateFormat.SHORT,
        Locale.getDefault()
    ).format(Date(timestamp))
}
