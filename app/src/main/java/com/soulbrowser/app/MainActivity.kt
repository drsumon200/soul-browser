package com.soulbrowser.app

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.WindowManager
import android.os.Build
import android.app.AlertDialog as NativeAlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import android.widget.EditText
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.StorageController
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebExtensionController
import org.mozilla.geckoview.WebResponse
import java.io.File
import java.net.URLDecoder
import java.util.UUID

private val Ink get() = SoulColors.Ink
private val Panel get() = SoulColors.Panel
private val Panel2 get() = SoulColors.Panel2
private val Lavender get() = SoulColors.Lavender
private val Muted get() = SoulColors.Muted

class MainActivity : ComponentActivity() {
    private val incomingUrlState = mutableStateOf<String?>(null)
    internal var keyCallbacks: BrowserKeyCallbacks? = null
    internal var volumeKeyScrollProvider: (() -> Pair<Boolean, GeckoView?>)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure 120Hz smooth scrolling refresh rate on supported devices (Honor 200 / MagicOS 10)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val display = display
                val modes = display?.supportedModes
                val highRefreshMode = modes?.maxByOrNull { it.refreshRate }
                if (highRefreshMode != null && highRefreshMode.refreshRate >= 90f) {
                    window.attributes = window.attributes.apply {
                        preferredDisplayModeId = highRefreshMode.modeId
                    }
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                window.attributes = window.attributes.apply {
                    @Suppress("DEPRECATION")
                    preferredRefreshRate = 120f
                }
            }
            window.addFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED)
        }
        incomingUrlState.value = extractIntentUrl(intent)
        val app = application as? SoulApplication
        val runtimeResult = runCatching {
            app?.requireRuntime() ?: GeckoRuntimeProvider.get(this)
        }
        val runtime = runtimeResult.getOrNull()
        val startupFailure = runtimeResult.exceptionOrNull() ?: app?.runtimeInitError
        val initialCrashLog = if (runtime == null) {
            startupFailure?.let { "GeckoRuntime startup failed:\n${Log.getStackTraceString(it)}" }
                ?: SoulApplication.loadCrashLog(this)
                ?: "Browser engine failed to initialize on startup."
        } else {
            SoulApplication.loadCrashLog(this)
        }
        if (runtime == null && startupFailure != null) {
            SoulApplication.saveCrashLog(
                this,
                "GeckoRuntime startup failed:\n${Log.getStackTraceString(startupFailure)}",
                synchronous = true
            )
        }

        setContent {
            var pendingCrashLog by remember { mutableStateOf(initialCrashLog) }
            if (runtime == null) {
                CrashDiagnosticScreen(
                    title = "Startup error detected",
                    subtitle = "Ether Browser could not initialize its web engine. Copy the diagnostic log below before dismissing.",
                    crashLog = pendingCrashLog ?: "Unknown startup error.",
                    onCopyLog = {
                        BrowserActions.copyToClipboard(
                            this@MainActivity,
                            pendingCrashLog ?: "Unknown startup error.",
                            label = "Crash Log"
                        )
                    },
                    onDismiss = {
                        SoulApplication.clearCrashLog(this@MainActivity)
                        finish()
                    }
                )
            } else if (pendingCrashLog != null) {
                CrashDiagnosticScreen(
                    title = "Previous crash detected",
                    subtitle = "Ether Browser closed unexpectedly on the last launch. Copy the stacktrace below for debugging or dismiss to continue.",
                    crashLog = pendingCrashLog.orEmpty(),
                    onCopyLog = {
                        BrowserActions.copyToClipboard(
                            this@MainActivity,
                            pendingCrashLog.orEmpty(),
                            label = "Crash Log"
                        )
                    },
                    onDismiss = {
                        SoulApplication.clearCrashLog(this@MainActivity)
                        pendingCrashLog = null
                    }
                )
            } else {
                SoulApp(
                    runtime = runtime,
                    incomingUrl = incomingUrlState.value,
                    onIncomingUrlConsumed = { incomingUrlState.value = null },
                    onRegisterKeyCallbacks = { keyCallbacks = it },
                    onRegisterVolumeProvider = { volumeKeyScrollProvider = it }
                )
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        keyCallbacks?.let { cb ->
            if (HardwareKeyDispatcher.handleKeyDown(keyCode, event, cb)) return true
        }
        volumeKeyScrollProvider?.invoke()?.let { (enabled, view) ->
            if (VolumeKeyScrollController.handleKey(enabled, keyCode, view)) return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingUrlState.value = extractIntentUrl(intent)
    }

    private fun extractIntentUrl(intent: Intent?): String? =
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.dataString?.takeIf(::isHttpUrl)
        } else null
}

@Composable
private fun CrashDiagnosticScreen(
    title: String,
    subtitle: String,
    crashLog: String,
    onCopyLog: () -> Unit,
    onDismiss: () -> Unit
) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Color(0xFF140D26),
            surface = Color(0xFF1F1538),
            primary = Color(0xFFA855F7),
            onBackground = Color(0xFFF1F5F9),
            onSurface = Color(0xFFF1F5F9)
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF140D26)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = title,
                        color = Color(0xFFF1F5F9),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = subtitle,
                    color = Color(0xFFCBD5E1),
                    fontSize = 13.5.sp
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    color = Color(0xFF0E081C),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFF3B2A66))
                ) {
                    Text(
                        text = crashLog.ifBlank { "No stacktrace recorded." },
                        color = Color(0xFFE2E8F0),
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, Color(0xFF3B2A66))
                    ) {
                        Text("Dismiss", color = Color(0xFFCBD5E1))
                    }
                    Button(
                        onClick = onCopyLog,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA855F7))
                    ) {
                        Text("Copy crash log", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

private fun sanitizeMimeTypes(raw: Array<String>?): Array<String> {
    if (raw.isNullOrEmpty()) return arrayOf("*/*")
    val valid = raw.map { it.trim() }.filter { it.contains("/") && it.length >= 3 }
    return if (valid.isEmpty()) arrayOf("*/*") else valid.toTypedArray()
}

private fun extractDownloadFileName(response: WebResponse): String {
    val contentDisposition = response.headers.entries
        .firstOrNull { it.key.equals("content-disposition", ignoreCase = true) }
        ?.value
    val fromHeader = contentDisposition?.let { header ->
        Regex("""filename\*?=(?:UTF-8'')?"?([^";\r\n]+)"?""", RegexOption.IGNORE_CASE)
            .find(header)
            ?.groupValues
            ?.getOrNull(1)
            ?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }
    }
    val rawName = fromHeader ?: Uri.parse(response.uri).lastPathSegment
    val cleanBase = rawName
        ?.replace(Regex("[^A-Za-z0-9._-]"), "_")
        ?.takeIf { it.isNotBlank() }
        ?: "download"
    if ('.' in cleanBase) return cleanBase
    val rawMime = response.headers.entries
        .firstOrNull { it.key.equals("content-type", ignoreCase = true) }
        ?.value?.substringBefore(';')?.trim()?.lowercase().orEmpty()
    val ext = android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(rawMime)
    return if (!ext.isNullOrBlank()) "$cleanBase.$ext" else cleanBase
}

private fun resolveCleanMimeType(fileName: String, rawHeaderMime: String?): String {
    val cleaned = rawHeaderMime?.substringBefore(';')?.trim()?.lowercase().orEmpty()
    if (cleaned.isNotBlank() && cleaned != "*/*" && cleaned != "application/octet-stream" && '/' in cleaned) {
        return cleaned
    }
    val ext = fileName.substringAfterLast('.', "").lowercase()
    val fromExt = if (ext.isNotBlank()) {
        android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
    } else null
    return fromExt ?: "application/octet-stream"
}

private fun enqueueSystemDownload(context: Context, url: String, fileName: String) {
    runCatching {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as android.app.DownloadManager
        val request = android.app.DownloadManager.Request(Uri.parse(url))
            .setTitle(fileName)
            .setDescription("Downloading file")
            .setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS, fileName)
        dm.enqueue(request)
        Toast.makeText(context, "Downloading $fileName…", Toast.LENGTH_SHORT).show()
    }.onFailure {
        Toast.makeText(context, "Download failed", Toast.LENGTH_SHORT).show()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SoulApp(
    runtime: GeckoRuntime,
    incomingUrl: String? = null,
    onIncomingUrlConsumed: () -> Unit = {},
    onRegisterKeyCallbacks: (BrowserKeyCallbacks?) -> Unit = {},
    onRegisterVolumeProvider: ((() -> Pair<Boolean, GeckoView?>)?) -> Unit = {}
) {
    val context = LocalContext.current
    val activity = context as Activity

    DisposableEffect(runtime, activity) {
        WebExtensionManager.configureInstallPrompt(activity, runtime)
        onDispose { }
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val browserViewModel: BrowserViewModel = viewModel()
    val coroutineScope = rememberCoroutineScope()

    var pendingFilePrompt by browserViewModel.pendingFilePromptState
    var pendingDownload by browserViewModel.pendingDownloadState

    var containers by browserViewModel.containersState
    var workspaces by browserViewModel.workspacesState
    var activeContainer by browserViewModel.activeContainerState
    var activeWorkspace by browserViewModel.activeWorkspaceState
    var tabs by browserViewModel.tabsState
    var bookmarks by browserViewModel.bookmarksState
    var activeTabId by browserViewModel.activeTabIdState

    var settings by remember { mutableStateOf(BrowserSettingsStore.load(context)) }
    val currentSettings by rememberUpdatedState(settings)
    var forceDarkOverrides by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    SideEffect {
        if (SoulColors.isDark != settings.isDarkMode) {
            SoulColors.isDark = settings.isDarkMode
        }
    }
    LaunchedEffect(settings.isDarkMode) {
        BrowserActions.applySystemBarTheme(activity, settings.isDarkMode)
    }

    var history by remember { mutableStateOf(HistoryStore.load(context)) }
    var speedDials by remember { mutableStateOf(SoulStore.loadSpeedDials(context)) }
    var downloadRecords by remember { mutableStateOf(DownloadHistoryStore.load(context)) }
    var readingListItems by remember { mutableStateOf(ReadingListStore.load(context)) }
    var customSearchEngines by remember { mutableStateOf(CustomSearchEngineStore.load(context)) }
    var offlineSnapshots by remember { mutableStateOf(WebArchiveSaver.listSavedSnapshots(context)) }

    var isFullscreen by remember { mutableStateOf(false) }
    var showFindBar by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showVisualTabs by remember { mutableStateOf(false) }
    var showDownloads by remember { mutableStateOf(false) }
    var showReadingList by remember { mutableStateOf(false) }
    var showPrivacyShield by remember { mutableStateOf(false) }
    var showShareCard by remember { mutableStateOf(false) }
    var showExtensions by remember { mutableStateOf(false) }
    var showZenSidebar by remember { mutableStateOf(false) }
    var showPermissionsManager by remember { mutableStateOf(false) }
    var permissionAuditRecords by remember { mutableStateOf(PermissionAuditStore.load(context)) }
    var recentlyClosedTabs by remember { mutableStateOf<List<SavedTab>>(emptyList()) }
    var installedExtensions by remember { mutableStateOf<List<WebExtension>>(emptyList()) }
    var isInstallingExtension by remember { mutableStateOf(false) }

    fun refreshInstalledExtensions() {
        runCatching {
            runtime.webExtensionController.list().accept(
                { list -> installedExtensions = list ?: emptyList() },
                { error ->
                    Toast.makeText(context, "Could not load extensions: ${error?.message ?: "unknown error"}", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    fun installExtensionFromUrl(addonUrl: String, successLabel: String = "Extension installed") {
        if (isInstallingExtension) return
        isInstallingExtension = true
        Toast.makeText(context, "Installing extension…", Toast.LENGTH_SHORT).show()
        runCatching {
            runtime.webExtensionController.install(
                addonUrl,
                WebExtensionController.INSTALLATION_METHOD_MANAGER
            ).accept(
                {
                    isInstallingExtension = false
                    refreshInstalledExtensions()
                    Toast.makeText(context, successLabel, Toast.LENGTH_SHORT).show()
                },
                { error ->
                    isInstallingExtension = false
                    Toast.makeText(context, "Extension install failed: ${error?.message ?: "unknown error"}", Toast.LENGTH_LONG).show()
                }
            )
        }.onFailure { error ->
            isInstallingExtension = false
            Toast.makeText(context, "Extension install failed: ${error?.message ?: "unknown error"}", Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(showExtensions, showZenSidebar, showMoreMenu, showSettings) {
        if (showExtensions || showZenSidebar || showMoreMenu || showSettings) refreshInstalledExtensions()
    }
    LaunchedEffect(showPermissionsManager, showPrivacyShield, showSettings) {
        if (showPermissionsManager || showPrivacyShield || showSettings) {
            permissionAuditRecords = PermissionAuditStore.load(context)
        }
    }
    LaunchedEffect(showMoreMenu, showSettings) {
        if (showMoreMenu || showSettings) {
            offlineSnapshots = WebArchiveSaver.listSavedSnapshots(context)
        }
    }
    var showViewSource by remember { mutableStateOf<String?>(null) }
    var showSpeedDialEditor by remember { mutableStateOf(false) }
    var editingSpeedDial by remember { mutableStateOf<SpeedDialItem?>(null) }
    var editingBookmark by remember { mutableStateOf<BrowserBookmark?>(null) }
    var showUserAgentPicker by remember { mutableStateOf(false) }
    var showCustomSearchDialog by remember { mutableStateOf(false) }
    var showClearDataDialog by remember { mutableStateOf(false) }
    var showOfflinePages by remember { mutableStateOf(false) }
    var pendingScannedOrVoiceQuery by remember { mutableStateOf<String?>(null) }

    var activeArticle by remember { mutableStateOf<ReaderArticle?>(null) }
    var splitViewState by remember { mutableStateOf(SplitViewState()) }
    var previousActiveTabId by remember { mutableStateOf<String?>(null) }
    var activeGeckoView by remember { mutableStateOf<GeckoView?>(null) }
    var searchSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }

    DisposableEffect(settings.volumeKeyScroll) {
        onRegisterVolumeProvider { settings.volumeKeyScroll to activeGeckoView }
        onDispose { onRegisterVolumeProvider(null) }
    }

    var ttsSpeed by remember { mutableFloatStateOf(1.0f) }
    var isTtsPlaying by remember { mutableStateOf(false) }
    val ttsEngine = remember { PageTextToSpeech(context) }

    DisposableEffect(Unit) {
        onDispose { ttsEngine.shutdown() }
    }

    var contextElement by remember { mutableStateOf<GeckoSession.ContentDelegate.ContextElement?>(null) }
    var secureByTabId by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var pendingPermCallback by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }

    val singleFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        pendingFilePrompt?.let { pending ->
            if (!pending.prompt.isComplete) {
                pending.result.complete(
                    uri?.let { pending.prompt.confirm(context.applicationContext, it) }
                        ?: pending.prompt.dismiss()
                )
            }
        }
        pendingFilePrompt = null
    }

    val multipleFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        pendingFilePrompt?.let { pending ->
            if (!pending.prompt.isComplete) {
                pending.result.complete(
                    if (uris.isNotEmpty()) {
                        pending.prompt.confirm(context.applicationContext, uris.toTypedArray())
                    } else {
                        pending.prompt.dismiss()
                    }
                )
            }
        }
        pendingFilePrompt = null
    }

    val homeCoverPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            settings = settings.copy(homeCoverUri = uri.toString())
            BrowserSettingsStore.save(context, settings)
        }
    }

    val downloadPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { destination ->
        val response = pendingDownload
        pendingDownload = null
        val body = response?.body
        if (destination != null && body != null) {
            val appContext = context.applicationContext
            val fileName = extractDownloadFileName(response)
            val mime = response.headers.entries
                .firstOrNull { it.key.equals("content-type", true) }?.value ?: "*/*"
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    destination,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            coroutineScope.launch(Dispatchers.IO) {
                var totalBytes = 0L
                val saved = try {
                    val output = appContext.contentResolver.openOutputStream(destination)
                        ?: error("Unable to open destination stream")
                    output.use { sink ->
                        body.use { source ->
                            val buffer = ByteArray(8192)
                            var read: Int
                            while (source.read(buffer).also { read = it } >= 0) {
                                sink.write(buffer, 0, read)
                                totalBytes += read
                            }
                        }
                    }
                    DownloadHistoryStore.add(
                        appContext,
                        DownloadRecord(
                            id = UUID.randomUUID().toString(),
                            fileName = fileName,
                            contentUri = destination.toString(),
                            mimeType = mime,
                            sizeBytes = totalBytes
                        )
                    )
                    true
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    false
                } finally {
                    runCatching { body.close() }
                }
                withContext(Dispatchers.Main) {
                    downloadRecords = DownloadHistoryStore.load(appContext)
                    val msg = if (saved) "Download saved: $fileName" else "Download failed"
                    Toast.makeText(appContext, msg, Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            runCatching { body?.close() }
        }
    }

    val androidPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        pendingPermCallback?.invoke(results.values.all { it })
        pendingPermCallback = null
    }

    var pendingPrivateAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingPinAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val privateUnlockLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            pendingPrivateAction?.invoke()
        } else {
            Toast.makeText(context, "Private space authentication cancelled", Toast.LENGTH_SHORT).show()
        }
        pendingPrivateAction = null
    }

    fun requestPrivateAccess(action: () -> Unit) {
        if (AppLockPinStore.hasPin(context)) {
            pendingPinAction = action
            return
        }
        if (BiometricPrivateLock.isDeviceSecured(context)) {
            val intent = BiometricPrivateLock.createUnlockIntent(context)
            if (intent != null) {
                pendingPrivateAction = action
                runCatching { privateUnlockLauncher.launch(intent) }
                    .onFailure {
                        pendingPrivateAction = null
                        action()
                    }
                return
            }
        }
        action()
    }

    // Auto-wipe private container sessions when the device screen locks
    DisposableEffect(context) {
        val receiver = AutoWipePrivateReceiver.register(context) {
            if (!currentSettings.autoWipePrivateOnExit) return@register
            val privateIds = containers.filter { it.isPrivate }.map { it.id }.toSet()
            if (privateIds.isNotEmpty()) {
                val wipedIds = tabs.filter { it.containerId in privateIds }.map { it.id }.toSet()
                tabs.filter { it.containerId in privateIds }.forEach {
                    runCatching { it.session?.close() }
                    TabThumbnailCache.remove(it.id)
                }
                tabs = tabs.filterNot { it.containerId in privateIds }
                if (activeTabId in wipedIds) {
                    val fallback = tabs.lastOrNull { it.workspaceId == activeWorkspace.id } ?: tabs.lastOrNull()
                    activeTabId = fallback?.id
                    if (fallback != null) {
                        activeContainer = containers.firstOrNull { it.id == fallback.containerId } ?: activeContainer
                    }
                }
                browserViewModel.persistCurrentTabs()
            }
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    fun triggerHapticTick() {
        if (currentSettings.hapticFeedbackEnabled) {
            HapticFeedbackEngine.tick(activeGeckoView)
        }
    }

    fun importBookmarksFromClipboard() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clipText = clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString().orEmpty()
        val imported = BookmarkHtmlPort.importNetscapeHtml(clipText)
        if (imported.isEmpty()) {
            Toast.makeText(context, "Copy Netscape bookmark HTML first", Toast.LENGTH_SHORT).show()
            return
        }
        val existingUrls = bookmarks.map { it.url }.toSet()
        val fresh = imported.filterNot { it.url in existingUrls }
        if (fresh.isEmpty()) {
            Toast.makeText(context, "All ${imported.size} bookmark(s) already saved", Toast.LENGTH_SHORT).show()
            return
        }
        bookmarks = bookmarks + fresh
        SoulStore.saveBookmarks(context, bookmarks)
        Toast.makeText(context, "Imported ${fresh.size} bookmark(s)", Toast.LENGTH_SHORT).show()
    }

    fun exportBookmarksToClipboard() {
        if (bookmarks.isEmpty()) {
            Toast.makeText(context, "No bookmarks to export", Toast.LENGTH_SHORT).show()
            return
        }
        val html = BookmarkHtmlPort.exportNetscapeHtml(bookmarks)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Soul Bookmarks HTML", html))
        Toast.makeText(context, "Bookmarks exported as HTML to clipboard", Toast.LENGTH_SHORT).show()
    }

    val permissionDelegate = remember(context, settings.blockAudibleAutoplay) {
        SoulPermissionDelegate(
            context = context,
            blockAudibleAutoplayProvider = { settings.blockAudibleAutoplay },
            requestAndroidPermissions = { permissions, callback ->
                pendingPermCallback = callback
                runCatching { androidPermLauncher.launch(permissions) }
                    .onFailure {
                        pendingPermCallback = null
                        callback(false)
                    }
            }
        )
    }
    val enhancementHooks = remember { SessionEnhancementHooks() }

    var address by remember { mutableStateOf("") }
    var isAddressFocused by remember { mutableStateOf(false) }
    var showSpaces by remember { mutableStateOf(false) }
    var editingWorkspace by remember { mutableStateOf<BrowserWorkspace?>(null) }
    var showContainers by remember { mutableStateOf(false) }
    var showBookmarks by remember { mutableStateOf(false) }
    var confirmClearContainer by remember { mutableStateOf<BrowserContainer?>(null) }
    var confirmDeleteContainer by remember { mutableStateOf<BrowserContainer?>(null) }
    var isBottomBarVisible by remember { mutableStateOf(true) }
    var createDialog by remember { mutableStateOf<String?>(null) }
    var newName by remember { mutableStateOf("") }
    var newContainerPrivate by remember { mutableStateOf(false) }

    val qrScannerLauncher = rememberLauncherForActivityResult(
        QrCodeScannerContract()
    ) { scanned ->
        if (!scanned.isNullOrBlank()) {
            focusManager.clearFocus()
            keyboardController?.hide()
            isAddressFocused = false
            pendingScannedOrVoiceQuery = scanned
        }
    }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        VoiceSearchContract()
    ) { voiceQuery ->
        if (!voiceQuery.isNullOrBlank()) {
            focusManager.clearFocus()
            keyboardController?.hide()
            isAddressFocused = false
            pendingScannedOrVoiceQuery = voiceQuery
        }
    }

    val browserPromptDelegate = remember(context) {
        object : GeckoSession.PromptDelegate {
            override fun onAlertPrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.AlertPrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                NativeAlertDialog.Builder(context)
                    .setTitle(prompt.title ?: "Website message")
                    .setMessage(prompt.message.orEmpty())
                    .setPositiveButton(android.R.string.ok) { _, _ ->
                        if (!prompt.isComplete) result.complete(prompt.dismiss())
                    }
                    .setOnCancelListener {
                        if (!prompt.isComplete) result.complete(prompt.dismiss())
                    }
                    .show()
                return result
            }

            override fun onButtonPrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.ButtonPrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                NativeAlertDialog.Builder(context)
                    .setTitle(prompt.title ?: "Website confirmation")
                    .setMessage(prompt.message.orEmpty())
                    .setPositiveButton(android.R.string.ok) { _, _ ->
                        if (!prompt.isComplete) {
                            result.complete(
                                prompt.confirm(GeckoSession.PromptDelegate.ButtonPrompt.Type.POSITIVE)
                            )
                        }
                    }
                    .setNegativeButton(android.R.string.cancel) { _, _ ->
                        if (!prompt.isComplete) {
                            result.complete(
                                prompt.confirm(GeckoSession.PromptDelegate.ButtonPrompt.Type.NEGATIVE)
                            )
                        }
                    }
                    .setOnCancelListener {
                        if (!prompt.isComplete) result.complete(prompt.dismiss())
                    }
                    .show()
                return result
            }

            override fun onTextPrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.TextPrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                val input = EditText(context).apply {
                    setText(prompt.defaultValue.orEmpty())
                    setSingleLine(true)
                }
                NativeAlertDialog.Builder(context)
                    .setTitle(prompt.title ?: "Website prompt")
                    .setMessage(prompt.message.orEmpty())
                    .setView(input)
                    .setPositiveButton(android.R.string.ok) { _, _ ->
                        if (!prompt.isComplete) result.complete(prompt.confirm(input.text.toString()))
                    }
                    .setNegativeButton(android.R.string.cancel) { _, _ ->
                        if (!prompt.isComplete) result.complete(prompt.dismiss())
                    }
                    .setOnCancelListener {
                        if (!prompt.isComplete) result.complete(prompt.dismiss())
                    }
                    .show()
                return result
            }

            override fun onChoicePrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.ChoicePrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                val choices = prompt.choices.filter { !it.disabled && !it.separator && it.items == null }
                if (choices.isEmpty()) return GeckoResult.fromValue(prompt.dismiss())
                val labels = choices.map { it.label }.toTypedArray()
                val builder = NativeAlertDialog.Builder(context)
                    .setTitle(prompt.title ?: "Choose an option")
                    .setOnCancelListener {
                        if (!prompt.isComplete) result.complete(prompt.dismiss())
                    }
                if (prompt.type == GeckoSession.PromptDelegate.ChoicePrompt.Type.MULTIPLE) {
                    val checked = BooleanArray(choices.size) { choices[it].selected }
                    builder
                        .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                            checked[which] = isChecked
                        }
                        .setPositiveButton(android.R.string.ok) { _, _ ->
                            if (!prompt.isComplete) {
                                result.complete(
                                    prompt.confirm(
                                        choices.filterIndexed { index, _ -> checked[index] }.toTypedArray()
                                    )
                                )
                            }
                        }
                        .setNegativeButton(android.R.string.cancel) { _, _ ->
                            if (!prompt.isComplete) result.complete(prompt.dismiss())
                        }
                } else {
                    builder.setItems(labels) { _, which ->
                        if (!prompt.isComplete) result.complete(prompt.confirm(choices[which]))
                    }
                }
                builder.show()
                return result
            }

            override fun onFilePrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.FilePrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                if (prompt.type == GeckoSession.PromptDelegate.FilePrompt.Type.FOLDER) {
                    return GeckoResult.fromValue(prompt.dismiss())
                }
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                pendingFilePrompt = PendingFilePrompt(prompt, result)
                val mimeTypes = sanitizeMimeTypes(prompt.mimeTypes)
                val launched = runCatching {
                    if (prompt.type == GeckoSession.PromptDelegate.FilePrompt.Type.MULTIPLE) {
                        multipleFilePicker.launch(mimeTypes)
                    } else {
                        singleFilePicker.launch(mimeTypes)
                    }
                }
                if (launched.isFailure) {
                    pendingFilePrompt = null
                    result.complete(prompt.dismiss())
                    Toast.makeText(context, "No file picker available", Toast.LENGTH_SHORT).show()
                }
                return result
            }
        }
    }

    DisposableEffect(browserViewModel, browserPromptDelegate) {
        browserViewModel.updatePromptDelegate(browserPromptDelegate)
        browserViewModel.updateSessionCallbacks(
            BrowserSessionCallbacks(
                onPageStart = { tabId, pageUrl ->
                    tabs = tabs.map { current ->
                        if (current.id == tabId) {
                            current.copy(
                                url = pageUrl,
                                title = if (pageUrl == "about:blank") "New Tab" else current.title,
                                isLoading = pageUrl != "about:blank",
                                progress = if (pageUrl == "about:blank") 100 else 10
                            )
                        } else {
                            current
                        }
                    }
                    browserViewModel.persistCurrentTabs()
                    if (activeTabId == tabId && !isAddressFocused) {
                        address = pageUrl.takeUnless { it == "about:blank" } ?: ""
                    }
                },
                onPageStop = { tabId, success ->
                    tabs = tabs.map { current ->
                        if (current.id == tabId) current.copy(isLoading = false, progress = 100) else current
                    }
                    if (success && tabId == activeTabId) {
                        val isPrivateTab = tabs.firstOrNull { it.id == tabId }?.let { t ->
                            containers.firstOrNull { it.id == t.containerId }?.isPrivate == true
                        } == true
                        if (!isPrivateTab) {
                            activeGeckoView?.let { gv ->
                                TabThumbnailCache.captureFromView(tabId, gv)
                            }
                        }
                    }
                },
                onProgressChange = { tabId, progress ->
                    tabs = tabs.map { current ->
                        if (current.id == tabId) {
                            current.copy(progress = progress, isLoading = progress in 1..99)
                        } else {
                            current
                        }
                    }
                },
                onLocationChange = { tabId, pageUrl ->
                    tabs = tabs.map { current ->
                        if (current.id == tabId) {
                            current.copy(
                                url = pageUrl,
                                title = if (pageUrl == "about:blank") "New Tab" else current.title
                            )
                        } else {
                            current
                        }
                    }
                    browserViewModel.persistCurrentTabs()
                    if (activeTabId == tabId && !isAddressFocused) {
                        address = pageUrl.takeUnless { it == "about:blank" } ?: ""
                    }
                },
                onTitleChange = { tabId, title ->
                    tabs = tabs.map { current ->
                        if (current.id == tabId) {
                            current.copy(title = title?.takeIf { it.isNotBlank() } ?: current.url)
                        } else {
                            current
                        }
                    }
                    browserViewModel.persistCurrentTabs()
                },
                onExternalResponse = { response ->
                    val rawMime = response.headers.entries
                        .firstOrNull { it.key.equals("content-type", true) }
                        ?.value?.substringBefore(';')?.trim()?.lowercase().orEmpty()
                    val cleanUriPath = response.uri.substringBefore('?').substringBefore('#')
                    val guessedName = extractDownloadFileName(response)
                    if (rawMime == "application/x-xpinstall" ||
                        cleanUriPath.endsWith(".xpi", ignoreCase = true) ||
                        guessedName.endsWith(".xpi", ignoreCase = true)
                    ) {
                        runCatching { response.body?.close() }
                        installExtensionFromUrl(response.uri)
                    } else {
                        val body = response.body
                        if (body == null) {
                            if (isHttpUrl(response.uri)) {
                                if (currentSettings.askBeforeDownload) {
                                    NativeAlertDialog.Builder(context)
                                        .setTitle("Download file?")
                                        .setMessage("Save $guessedName to Downloads?")
                                        .setPositiveButton("Download") { _, _ ->
                                            enqueueSystemDownload(context, response.uri, guessedName)
                                        }
                                        .setNegativeButton("Cancel", null)
                                        .show()
                                } else {
                                    enqueueSystemDownload(context, response.uri, guessedName)
                                }
                            } else {
                                Toast.makeText(context, "Download failed: empty response", Toast.LENGTH_SHORT).show()
                            }
                        } else if (!currentSettings.askBeforeDownload && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            val appContext = context.applicationContext
                            val fileName = extractDownloadFileName(response)
                            val mime = resolveCleanMimeType(fileName, rawMime)
                            Toast.makeText(appContext, "Downloading $fileName…", Toast.LENGTH_SHORT).show()
                            coroutineScope.launch(Dispatchers.IO) {
                                var totalBytes = 0L
                                var savedUri: Uri? = null
                                val saved = try {
                                    val values = android.content.ContentValues().apply {
                                        put(android.provider.MediaStore.Downloads.DISPLAY_NAME, fileName)
                                        put(android.provider.MediaStore.Downloads.MIME_TYPE, mime)
                                        put(android.provider.MediaStore.Downloads.IS_PENDING, 1)
                                    }
                                    val resolver = appContext.contentResolver
                                    val uri = resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                                        ?: error("Cannot create download entry")
                                    savedUri = uri
                                    resolver.openOutputStream(uri)?.use { sink ->
                                        body.use { source ->
                                            val buffer = ByteArray(8192)
                                            var read: Int
                                            while (source.read(buffer).also { read = it } >= 0) {
                                                sink.write(buffer, 0, read)
                                                totalBytes += read
                                            }
                                        }
                                    } ?: error("Cannot open output stream")
                                    values.clear()
                                    values.put(android.provider.MediaStore.Downloads.IS_PENDING, 0)
                                    resolver.update(uri, values, null, null)
                                    DownloadHistoryStore.add(
                                        appContext,
                                        DownloadRecord(
                                            id = UUID.randomUUID().toString(),
                                            fileName = fileName,
                                            contentUri = uri.toString(),
                                            mimeType = mime,
                                            sizeBytes = totalBytes
                                        )
                                    )
                                    true
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    savedUri?.let { runCatching { appContext.contentResolver.delete(it, null, null) } }
                                    false
                                } finally {
                                    runCatching { body.close() }
                                }
                                withContext(Dispatchers.Main) {
                                    downloadRecords = DownloadHistoryStore.load(appContext)
                                    Toast.makeText(
                                        appContext,
                                        if (saved) "Downloaded: $fileName" else "Download failed",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        } else {
                            runCatching { pendingDownload?.body?.close() }
                            pendingDownload = response
                            runCatching {
                                downloadPicker.launch(extractDownloadFileName(response))
                            }.onFailure {
                                runCatching { response.body?.close() }
                                pendingDownload = null
                                Toast.makeText(context, "Unable to open download picker", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                },
                onNavigationState = { tabId, canGoBack, canGoForward ->
                    tabs = tabs.map { current ->
                        if (current.id == tabId) {
                            current.copy(
                                canGoBack = canGoBack ?: current.canGoBack,
                                canGoForward = canGoForward ?: current.canGoForward
                            )
                        } else {
                            current
                        }
                    }
                },
                onNewSession = { sourceTabId, uri ->
                    val sourceTab = tabs.firstOrNull { it.id == sourceTabId }
                    val targetWorkspaceId = sourceTab?.workspaceId ?: activeWorkspace.id
                    val targetContainer = containers.firstOrNull { it.id == sourceTab?.containerId }
                        ?: activeContainer
                    val newTabId = UUID.randomUUID().toString()
                    val newSession = browserViewModel.createSession(
                        runtime = runtime,
                        tabId = newTabId,
                        container = targetContainer,
                        trackingProtection = currentSettings.trackingProtection,
                        userAgentProfile = if (currentSettings.desktopModeDefault) {
                            UserAgentProfile.DESKTOP_LINUX
                        } else {
                            currentSettings.userAgentProfile
                        },
                        isSelected = true,
                        openImmediately = false,
                        backgroundPlayEnabled = currentSettings.backgroundPlayEnabled
                    )
                    val targetUri = uri.ifBlank { "about:blank" }
                    val newTab = SoulTab(
                        id = newTabId,
                        title = if (targetUri == "about:blank") "New Tab" else targetUri,
                        url = targetUri,
                        session = newSession,
                        workspaceId = targetWorkspaceId,
                        containerId = targetContainer.id,
                        isLoading = targetUri != "about:blank",
                        progress = if (targetUri == "about:blank") 100 else 10
                    )
                    tabs = tabs + newTab
                    browserViewModel.persistCurrentTabs()
                    if (targetWorkspaceId == activeWorkspace.id) {
                        previousActiveTabId = activeTabId
                        activeTabId = newTabId
                        activeContainer = targetContainer
                    }
                    newSession
                }
            )
        )
        onDispose {
            browserViewModel.updatePromptDelegate(null)
            browserViewModel.updateSessionCallbacks(null)
        }
    }

    fun ensureSession(tabId: String, loadUrl: String? = null): GeckoSession? {
        val tab = tabs.firstOrNull { it.id == tabId } ?: return null
        val targetUrl = loadUrl ?: tab.url
        val existing = tab.session
        if (existing != null) {
            if (!loadUrl.isNullOrBlank() && loadUrl != "about:blank") {
                existing.loadUri(loadUrl)
            }
            return existing
        }
        val container = containers.firstOrNull { it.id == tab.containerId } ?: containers.first()
        val session = browserViewModel.createSession(
            runtime = runtime,
            tabId = tab.id,
            container = container,
            trackingProtection = settings.trackingProtection,
            userAgentProfile = if (settings.desktopModeDefault) {
                UserAgentProfile.DESKTOP_LINUX
            } else {
                settings.userAgentProfile
            },
            isSelected = tab.id == activeTabId,
            openImmediately = true,
            backgroundPlayEnabled = settings.backgroundPlayEnabled
        )
        if (tab.id == activeTabId) {
            WebExtensionManager.setActiveSession(session)
        }
        tabs = tabs.map { current ->
            if (current.id == tabId) {
                current.copy(
                    session = session,
                    url = targetUrl,
                    isLoading = targetUrl != "about:blank",
                    progress = if (targetUrl != "about:blank") 10 else 100,
                    lastAccessedAt = System.currentTimeMillis(),
                    isHibernated = false
                )
            } else {
                current
            }
        }
        if (targetUrl != "about:blank") {
            session.loadUri(targetUrl)
        }
        return session
    }

    fun restoreSavedTabs() {
        if (tabs.isNotEmpty()) return
        val saved = SoulStore.loadTabs(context).filter { item ->
            workspaces.any { it.id == item.workspaceId } &&
                containers.any { it.id == item.containerId && !it.isPrivate }
        }
        tabs = saved.map { item ->
            SoulTab(
                id = item.id,
                title = item.title,
                url = item.url,
                session = null,
                workspaceId = item.workspaceId,
                containerId = item.containerId
            )
        }
        val first = tabs.lastOrNull { it.workspaceId == activeWorkspace.id } ?: tabs.lastOrNull()
        if (first != null) {
            activeWorkspace = workspaces.firstOrNull { it.id == first.workspaceId } ?: activeWorkspace
            activeContainer = containers.firstOrNull { it.id == first.containerId } ?: activeContainer
            activeTabId = first.id
        }
    }

    fun createTab(
        url: String = "about:blank",
        workspace: BrowserWorkspace = activeWorkspace,
        containerOverride: BrowserContainer? = null
    ) {
        val container = containerOverride
            ?: if (workspace.id == activeWorkspace.id) {
                activeContainer
            } else {
                containers.firstOrNull { it.id == workspace.containerId } ?: activeContainer
            }
        if (containerOverride != null) {
            activeContainer = container
        }
        val tab = SoulTab(
            id = UUID.randomUUID().toString(),
            title = if (url == "about:blank") "New Tab" else url,
            url = url,
            session = null,
            workspaceId = workspace.id,
            containerId = container.id,
            isLoading = url != "about:blank",
            progress = if (url != "about:blank") 10 else 100
        )
        tabs = tabs + tab
        browserViewModel.persistCurrentTabs()
        previousActiveTabId = activeTabId
        activeTabId = tab.id
        address = if (url == "about:blank") "" else url
    }

    fun switchWorkspace(space: BrowserWorkspace) {
        activeWorkspace = space
        val targetTab = tabs.lastOrNull { it.workspaceId == space.id }
        previousActiveTabId = activeTabId
        activeTabId = targetTab?.id
        activeContainer = targetTab?.let { tab ->
            containers.firstOrNull { it.id == tab.containerId }
        } ?: containers.firstOrNull { it.id == space.containerId } ?: containers.first()
        if (targetTab == null) {
            createTab(workspace = space)
        }
    }

    fun navigateTo(targetUrl: String) {
        val resolvedUrl = upgradeToHttpsIfEnabled(targetUrl, settings.httpsOnlyMode)
        val selectedId = activeTabId
        val selectedTab = tabs.firstOrNull {
            it.id == selectedId && it.workspaceId == activeWorkspace.id
        }
        if (selectedTab == null) {
            createTab(resolvedUrl)
            return
        }
        val goingBlank = resolvedUrl == "about:blank"
        tabs = tabs.map { tab ->
            if (tab.id == selectedTab.id) {
                tab.copy(
                    url = resolvedUrl,
                    title = if (goingBlank) "New Tab" else tab.title,
                    isLoading = !goingBlank,
                    progress = if (goingBlank) 100 else 10,
                    lastAccessedAt = System.currentTimeMillis(),
                    isHibernated = false
                )
            } else {
                tab
            }
        }
        browserViewModel.persistCurrentTabs()
        address = resolvedUrl.takeUnless { goingBlank } ?: ""
        if (!goingBlank) {
            ensureSession(selectedTab.id, loadUrl = resolvedUrl)
        }
    }

    fun submitAddress() {
        val trimmed = address.trim()
        if (trimmed.isBlank()) return

        // 1. Check Bang search
        val bangTarget = BangRegistry.resolve(trimmed, customSearchEngines)
        if (bangTarget != null) {
            focusManager.clearFocus()
            keyboardController?.hide()
            isAddressFocused = false
            searchSuggestions = emptyList()
            navigateTo(bangTarget)
            return
        }

        // 2. Check Calculator
        if (settings.omniboxCalculatorEnabled) {
            val calc = OmniboxCalculator.evaluate(trimmed)
            if (calc != null) {
                address = calc
                return
            }
        }

        // 3. Normal URL / Search
        val target = normalizeAddress(trimmed, settings.searchEngine)
        if (target.isNotBlank()) {
            focusManager.clearFocus()
            keyboardController?.hide()
            isAddressFocused = false
            searchSuggestions = emptyList()
            navigateTo(target)
        }
    }

    val activeTab = tabs.firstOrNull {
        it.id == activeTabId && it.workspaceId == activeWorkspace.id
    }
    val workspaceTabCount = tabs.count { it.workspaceId == activeWorkspace.id }
    val previousTab = remember(previousActiveTabId, tabs) {
        tabs.firstOrNull { it.id == previousActiveTabId && it.id != activeTabId }
    }

    fun closeTab(tabId: String) {
        val closingTab = tabs.firstOrNull { it.id == tabId }
        val isPrivateClosing = closingTab?.let { tab ->
            containers.firstOrNull { it.id == tab.containerId }?.isPrivate == true
        } == true
        if (closingTab != null && !isPrivateClosing && closingTab.url != "about:blank") {
            recentlyClosedTabs = (listOf(
                SavedTab(closingTab.id, closingTab.title, closingTab.url, closingTab.workspaceId, closingTab.containerId)
            ) + recentlyClosedTabs).take(15)
        }
        runCatching { closingTab?.session?.close() }
        TabThumbnailCache.remove(tabId)
        val remaining = tabs.filterNot { it.id == tabId }
        tabs = remaining
        if (splitViewState.isEnabled && (splitViewState.secondaryTabId == tabId || activeTabId == tabId)) {
            splitViewState = SplitViewReducer.closeSplit()
        }
        browserViewModel.persistCurrentTabs()
        if (activeTabId == tabId) {
            val fallback = previousActiveTabId?.takeIf { prevId ->
                remaining.any { it.id == prevId && it.workspaceId == activeWorkspace.id }
            }?.let { prevId -> remaining.firstOrNull { it.id == prevId } }
                ?: remaining.lastOrNull { it.workspaceId == activeWorkspace.id }
            previousActiveTabId = null
            activeTabId = fallback?.id
            if (fallback != null) {
                activeContainer = containers.firstOrNull { it.id == fallback.containerId } ?: activeContainer
            } else {
                createTab()
            }
        }
    }

    fun reopenLastClosedTab() {
        val last = recentlyClosedTabs.firstOrNull() ?: return
        recentlyClosedTabs = recentlyClosedTabs.drop(1)
        val targetWorkspace = workspaces.firstOrNull { it.id == last.workspaceId } ?: activeWorkspace
        val targetContainer = containers.firstOrNull { it.id == last.containerId && !it.isPrivate } ?: activeContainer
        activeWorkspace = targetWorkspace
        activeContainer = targetContainer
        createTab(url = last.url, workspace = targetWorkspace, containerOverride = targetContainer)
        Toast.makeText(context, "Reopened ${last.title.ifBlank { extractDisplayHost(last.url) }}", Toast.LENGTH_SHORT).show()
    }

    fun togglePinTab(tabId: String) {
        tabs = tabs.map { if (it.id == tabId) it.copy(isPinned = !it.isPinned) else it }
        browserViewModel.persistCurrentTabs()
    }

    fun openTabInSplit(tabId: String) {
        if (tabId == activeTabId) return
        splitViewState = SplitViewReducer.openSplit(tabId)
        Toast.makeText(context, "Split view active", Toast.LENGTH_SHORT).show()
    }

    fun switchWorkspaceTabByDelta(delta: Int) {
        val wTabs = tabs.filter { it.workspaceId == activeWorkspace.id }
        if (wTabs.size < 2) return
        val idx = wTabs.indexOfFirst { it.id == activeTabId }.coerceAtLeast(0)
        val next = wTabs[(idx + delta + wTabs.size) % wTabs.size]
        previousActiveTabId = activeTabId
        activeTabId = next.id
        activeContainer = containers.firstOrNull { it.id == next.containerId } ?: activeContainer
        triggerHapticTick()
    }

    fun openPrivateTab(url: String = "about:blank") {
        val privateContainer = containers.firstOrNull { it.isPrivate }
            ?: BrowserContainer(name = "Private", color = 0xFFED8796, isPrivate = true).also {
                containers = containers + it
                SoulStore.saveContainers(context, containers)
            }
        requestPrivateAccess {
            activeContainer = privateContainer
            createTab(url = url, containerOverride = privateContainer)
        }
    }

    fun toggleActiveBookmark() {
        val current = activeTab ?: return
        val privatePage = containers.firstOrNull { it.id == current.containerId }?.isPrivate == true
        if (privatePage || current.url == "about:blank" || !isHttpUrl(current.url)) return
        val exists = bookmarks.any { it.url == current.url }
        bookmarks = if (exists) {
            bookmarks.filterNot { it.url == current.url }
        } else {
            bookmarks + BrowserBookmark(
                url = current.url,
                title = current.title.ifBlank { current.url }
            )
        }
        SoulStore.saveBookmarks(context, bookmarks)
        triggerHapticTick()
        Toast.makeText(
            context,
            if (exists) "Removed from Bookmarks" else "Saved to Bookmarks",
            Toast.LENGTH_SHORT
        ).show()
    }

    fun extractAndShowReader(targetUrl: String, speakAloud: Boolean) {
        coroutineScope.launch {
            val article = ReaderModeExtractor.fetchAndExtract(targetUrl)
            withContext(Dispatchers.Main) {
                if (article != null) {
                    activeArticle = article
                    if (speakAloud) {
                        ttsEngine.speak(article.paragraphs.joinToString("\n\n"), ttsSpeed)
                        isTtsPlaying = true
                    }
                } else {
                    Toast.makeText(
                        context,
                        if (speakAloud) "No readable text found to read aloud" else "Reader view unavailable",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    // Hardware Keyboard shortcuts
    DisposableEffect(Unit) {
        onRegisterKeyCallbacks(
            BrowserKeyCallbacks(
                onNewTab = { createTab() },
                onCloseTab = {
                    activeTab?.let { tab -> closeTab(tab.id) }
                },
                onReopenClosed = { reopenLastClosedTab() },
                onFocusAddressBar = { isAddressFocused = true },
                onFindInPage = { showFindBar = true },
                onReload = { activeTab?.session?.reload() },
                onNextTab = {
                    val wTabs = tabs.filter { it.workspaceId == activeWorkspace.id }
                    if (wTabs.size > 1) {
                        val idx = wTabs.indexOfFirst { it.id == activeTabId }
                        val next = wTabs[(idx + 1) % wTabs.size]
                        activeTabId = next.id
                    }
                }
            )
        )
        onDispose { onRegisterKeyCallbacks(null) }
    }

    fun archiveStaleTabsIfNeeded(maxIdleHours: Int) {
        if (maxIdleHours <= 0 || tabs.isEmpty()) return
        val (_, stale) = TabAutoArchiver.archiveStaleTabs(tabs, activeTabId, maxIdleHours)
        if (stale.isEmpty()) return
        val staleById = stale.associateBy { it.id }
        val newlyArchivedIds = tabs
            .filter { it.id in staleById && (!it.isHibernated || it.session != null) }
            .map { it.id }
            .toSet()
        if (newlyArchivedIds.isEmpty()) return
        tabs.forEach { t ->
            if (t.id in newlyArchivedIds) {
                runCatching { t.session?.close() }
            }
        }
        tabs = tabs.map { t ->
            if (t.id in newlyArchivedIds) staleById[t.id] ?: t else t
        }
    }

    fun applySettingsUpdate(updated: BrowserSettings) {
        val uaChanged = updated.userAgentProfile != settings.userAgentProfile
        val trackingChanged = updated.trackingProtection != settings.trackingProtection
        val forceDarkChanged = updated.forceDarkWebContent != settings.forceDarkWebContent
        val bgPlayChanged = updated.backgroundPlayEnabled != settings.backgroundPlayEnabled
        val zoomChanged = updated.textSizePercent != settings.textSizePercent
        val retentionChanged = updated.historyRetentionDays != settings.historyRetentionDays

        settings = updated
        SoulColors.isDark = updated.isDarkMode
        enhancementHooks.trackingProtection = updated.trackingProtection
        enhancementHooks.httpsOnlyMode = updated.httpsOnlyMode
        enhancementHooks.referrerSanitizationEnabled = updated.referrerSanitizationEnabled
        enhancementHooks.forceDarkWebContent = updated.forceDarkWebContent

        if (trackingChanged) {
            tabs.forEach { tab ->
                val host = tab.url.takeIf(::isHttpUrl)?.let(::extractDisplayHost).orEmpty()
                val siteAllowed = host.isNotBlank() && AdblockFilterEngine.isSiteAllowlisted(host)
                val siteTracking = if (host.isNotBlank()) PerSiteShieldStore.load(context, host).trackingProtection else true
                tab.session?.settings?.useTrackingProtection = updated.trackingProtection && !siteAllowed && siteTracking
            }
        }
        if (uaChanged) {
            UserAgentSpoofer.apply(activeTab?.session, updated.userAgentProfile, reload = true)
        }
        if (forceDarkChanged) {
            forceDarkOverrides = emptyMap()
            BrowserSessionEnhancer.clearForceDarkOverrides()
            WebExtensionManager.setGlobalDarkMode(updated.forceDarkWebContent)
            if (!updated.forceDarkWebContent) {
                tabs.forEach { tab ->
                    val session = tab.session ?: return@forEach
                    val host = tab.url.takeIf(::isHttpUrl)?.let(::extractDisplayHost).orEmpty()
                    if (host.isNotBlank() && PerSiteShieldStore.load(context, host).forceDarkMode) {
                        BrowserSessionEnhancer.setSessionForceDarkOverride(session, true)
                    }
                }
            }
        }
        if (bgPlayChanged) {
            WebExtensionManager.setBackgroundPlay(updated.backgroundPlayEnabled)
        }
        if (zoomChanged) {
            WebExtensionManager.setGlobalTextZoom(updated.textSizePercent)
        }
        if (retentionChanged && updated.historyRetentionDays > 0) {
            history = HistoryCleanupPolicy.purgeOlderThanDays(context, updated.historyRetentionDays)
        }
        BrowserSettingsStore.save(context, updated)
    }

    // Search suggestion fetcher
    LaunchedEffect(address, isAddressFocused, settings.searchSuggestionsEnabled) {
        if (settings.searchSuggestionsEnabled && isAddressFocused && address.length >= 2 && !address.startsWith("!")) {
            searchSuggestions = SearchSuggestionClient.fetchSuggestions(address)
        } else {
            searchSuggestions = emptyList()
        }
    }

    SideEffect {
        enhancementHooks.trackingProtection = settings.trackingProtection
        enhancementHooks.httpsOnlyMode = settings.httpsOnlyMode
        enhancementHooks.referrerSanitizationEnabled = settings.referrerSanitizationEnabled
        enhancementHooks.forceDarkWebContent = settings.forceDarkWebContent
        enhancementHooks.onFullScreen = { full ->
            isFullscreen = full
            BrowserActions.setImmersiveFullscreen(activity, full)
        }
        enhancementHooks.onContextMenu = { element -> contextElement = element }
        enhancementHooks.onSecurityChange = { id, secure ->
            secureByTabId = secureByTabId + (id to secure)
        }
        enhancementHooks.onCloseRequest = { id ->
            closeTab(id)
        }
        enhancementHooks.onCrashRecover = { id, session ->
            val targetUrl = tabs.firstOrNull { it.id == id }?.url?.takeIf { it != "about:blank" }
            if (targetUrl != null) {
                runCatching {
                    session.open(runtime)
                    session.loadUri(targetUrl)
                }
                Toast.makeText(context, "Recovered tab from crash", Toast.LENGTH_SHORT).show()
            }
        }
        enhancementHooks.onExternalScheme = { uri -> BrowserActions.openExternalUri(context, uri) }
        enhancementHooks.onHistoryRecord = { id, url, title ->
            val tab = tabs.firstOrNull { it.id == id }
            val isPrivate = containers.firstOrNull { it.id == tab?.containerId }?.isPrivate == true
            history = HistoryStore.record(context, url, title ?: tab?.title, isPrivate)
        }
        enhancementHooks.onHistoryTitleUpdate = { id, url, title ->
            val tab = tabs.firstOrNull { it.id == id }
            val isPrivate = containers.firstOrNull { it.id == tab?.containerId }?.isPrivate == true
            history = HistoryStore.updateTitle(context, url, title, isPrivate)
        }
        enhancementHooks.onExtensionInstallRequest = { xpiUrl ->
            installExtensionFromUrl(xpiUrl)
        }
    }

    var isAppInBackground by remember { mutableStateOf(false) }
    val currentTabs by rememberUpdatedState(tabs)
    val currentContainers by rememberUpdatedState(containers)
    val currentActiveTab by rememberUpdatedState(activeTab)
    val currentActiveGeckoView by rememberUpdatedState(activeGeckoView)

    val lifecycleOwner = activity as androidx.lifecycle.LifecycleOwner
    DisposableEffect(lifecycleOwner, settings.backgroundPlayEnabled) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> {
                    val privateIds = currentContainers.filter { it.isPrivate }.map { it.id }.toSet()
                    val active = currentActiveTab
                    val activeIsPrivate = active?.let { it.containerId in privateIds } == true
                    val mediaTab = active?.takeIf {
                        !activeIsPrivate && it.session != null && it.url != "about:blank"
                    } ?: currentTabs.firstOrNull {
                        it.session != null && it.url != "about:blank" && it.containerId !in privateIds
                    }
                    if (currentSettings.backgroundPlayEnabled && mediaTab != null) {
                        MediaPlaybackService.start(
                            context,
                            mediaTab.title.ifBlank { "Ether Browser" },
                            extractDisplayHost(mediaTab.url).ifBlank { "Background media active" }
                        )
                    }
                }
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> {
                    isAppInBackground = true
                    val active = currentActiveTab
                    val activeSession = active?.session
                    val activeIsPrivate = active?.let { t ->
                        currentContainers.any { it.id == t.containerId && it.isPrivate }
                    } == true
                    val activeIsOnWebPage = active?.url?.let { it != "about:blank" } == true
                    if (currentSettings.backgroundPlayEnabled && activeSession != null && !activeIsPrivate && activeIsOnWebPage) {
                        runCatching {
                            activeSession.setActive(true)
                            currentActiveGeckoView?.releaseSession()
                        }
                    }
                }
                androidx.lifecycle.Lifecycle.Event.ON_START,
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {
                    isAppInBackground = false
                    MediaPlaybackService.stop(context)
                    val activeSession = currentActiveTab?.session
                    val gv = currentActiveGeckoView
                    if (gv != null && activeSession != null && activeSession.isOpen) {
                        runCatching {
                            if (gv.session !== activeSession) {
                                gv.setSession(activeSession)
                            }
                            activeSession.setActive(true)
                        }
                    }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(
        tabs.map { it.id to it.session },
        permissionDelegate,
        settings.desktopModeDefault,
        settings.trackingProtection,
        settings.httpsOnlyMode,
        settings.referrerSanitizationEnabled,
        settings.forceDarkWebContent
    ) {
        tabs.forEach { tab ->
            val session = tab.session ?: return@forEach
            BrowserSessionEnhancer.attach(
                activity = activity,
                runtime = runtime,
                tabId = tab.id,
                session = session,
                permissionDelegate = permissionDelegate,
                desktopModeDefault = settings.desktopModeDefault,
                hooks = enhancementHooks,
                trackingProtection = settings.trackingProtection
            )
        }
    }

    var initialTabsRestored by remember { mutableStateOf(false) }

    LaunchedEffect(incomingUrl, initialTabsRestored) {
        if (initialTabsRestored && !incomingUrl.isNullOrBlank()) {
            createTab(url = incomingUrl)
            onIncomingUrlConsumed()
        }
    }

    LaunchedEffect(pendingScannedOrVoiceQuery) {
        val raw = pendingScannedOrVoiceQuery?.trim()
        if (!raw.isNullOrBlank()) {
            val target = BangRegistry.resolve(raw, customSearchEngines)
                ?: normalizeAddress(raw, settings.searchEngine)
            pendingScannedOrVoiceQuery = null
            if (target.isNotBlank()) navigateTo(target)
        }
    }

    BackHandler(
        enabled = activeArticle != null || isFullscreen || showFindBar ||
            splitViewState.isEnabled || activeTab?.canGoBack == true
    ) {
        when {
            activeArticle != null -> {
                activeArticle = null
                ttsEngine.stop()
                isTtsPlaying = false
            }
            isFullscreen -> activeTab?.session?.exitFullScreen()
            showFindBar -> showFindBar = false
            splitViewState.isEnabled -> splitViewState = SplitViewReducer.closeSplit()
            else -> activeTab?.session?.goBack()
        }
    }

    LaunchedEffect(activeTabId, activeWorkspace.id, settings.backgroundPlayEnabled) {
        val visibleTab = tabs.firstOrNull {
            it.id == activeTabId && it.workspaceId == activeWorkspace.id
        }
        if (visibleTab != null && (visibleTab.isHibernated || System.currentTimeMillis() - visibleTab.lastAccessedAt > 5_000L)) {
            val now = System.currentTimeMillis()
            tabs = tabs.map { t ->
                if (t.id == visibleTab.id) t.copy(lastAccessedAt = now, isHibernated = false) else t
            }
        }
        if (!isAddressFocused) {
            address = visibleTab?.url?.takeUnless { it == "about:blank" } ?: ""
        }
        if (visibleTab != null && visibleTab.session == null && visibleTab.url != "about:blank") {
            ensureSession(visibleTab.id)
        }
        val refreshedVisible = tabs.firstOrNull {
            it.id == activeTabId && it.workspaceId == activeWorkspace.id
        }
        WebExtensionManager.setActiveSession(refreshedVisible?.session)
        val visibleId = refreshedVisible?.id
        tabs.forEach { tab ->
            val session = tab.session
            if (session != null && session.isOpen) {
                val isVisible = tab.id == visibleId
                runCatching {
                    session.setActive(isVisible || (settings.backgroundPlayEnabled && tab.url != "about:blank"))
                    session.setFocused(isVisible)
                }
            }
        }
    }

    LaunchedEffect(settings.autoArchiveTabsHours) {
        val maxHours = settings.autoArchiveTabsHours
        if (maxHours <= 0) return@LaunchedEffect
        while (isActive) {
            archiveStaleTabsIfNeeded(maxHours)
            delay(5 * 60_000L)
        }
    }

    LaunchedEffect(Unit) {
        if (settings.historyRetentionDays > 0) {
            runCatching {
                history = HistoryCleanupPolicy.purgeOlderThanDays(context, settings.historyRetentionDays)
            }
        }
        val launchedWithExternalUrl = !incomingUrl.isNullOrBlank()
        restoreSavedTabs()
        if (!launchedWithExternalUrl && settings.startupMode == "home") {
            val existingBlank = tabs.lastOrNull {
                it.workspaceId == activeWorkspace.id && it.url == "about:blank"
            }
            if (existingBlank != null) {
                activeTabId = existingBlank.id
                activeContainer = containers.firstOrNull { it.id == existingBlank.containerId } ?: activeContainer
                address = ""
            } else {
                createTab(url = "about:blank")
            }
        } else if (tabs.isEmpty() && !launchedWithExternalUrl) {
            createTab()
        }
        initialTabsRestored = true
    }

    MaterialTheme(
        colorScheme = if (settings.isDarkMode) {
            darkColorScheme(
                background = Ink,
                surface = Panel,
                primary = Lavender,
                onBackground = SoulColors.Text,
                onSurface = SoulColors.Text
            )
        } else {
            lightColorScheme(
                background = Ink,
                surface = Panel,
                primary = Lavender,
                onBackground = SoulColors.Text,
                onSurface = SoulColors.Text
            )
        }
    ) {
        val activeWsIndex = workspaces.indexOfFirst { it.id == activeWorkspace.id }.coerceAtLeast(0)
        val workspacePreset = WorkspaceColorPalette.forWorkspaceIndex(activeWsIndex)
        val isActivePrivate = activeTab?.let { tab ->
            containers.firstOrNull { it.id == tab.containerId }?.isPrivate == true
        } == true
        val isActiveBookmarked = activeTab != null && bookmarks.any { it.url == activeTab.url }
        val isOnWebPage = activeTab?.url?.let { it != "about:blank" } == true
        val canStepBack = activeArticle != null || showFindBar || splitViewState.isEnabled ||
            activeTab?.canGoBack == true || isOnWebPage

        val networkStatus by remember(context) {
            NetworkConnectivityMonitor.observe(context)
        }.collectAsState(initial = NetworkStatus(isOnline = true, isMetered = false))
        var offlineBannerDismissed by remember { mutableStateOf(false) }
        LaunchedEffect(networkStatus.isOnline) {
            if (networkStatus.isOnline) {
                offlineBannerDismissed = false
            }
        }

        var showQuickTabPill by remember { mutableStateOf(false) }
        LaunchedEffect(activeTabId) {
            if (previousActiveTabId != null && previousActiveTabId != activeTabId) {
                showQuickTabPill = true
                delay(4000L)
                showQuickTabPill = false
            } else {
                showQuickTabPill = false
            }
        }

        val renderOmnibox: @Composable (Boolean) -> Unit = { bottomMode ->
            BrowserOmniboxSection(
                activeTab = activeTab,
                address = address,
                isAddressFocused = isAddressFocused,
                isBottomMode = bottomMode,
                compactMode = settings.compactMode,
                trackingProtection = settings.trackingProtection,
                isSecure = activeTab?.let { secureByTabId[it.id] == true } == true,
                isPrivatePage = isActivePrivate,
                isBookmarked = isActiveBookmarked,
                blockedCount = AdblockFilterEngine.totalBlocked(),
                workspaceTabCount = workspaceTabCount,
                customSearchEngines = customSearchEngines,
                searchSuggestions = if (settings.searchSuggestionsEnabled) searchSuggestions else emptyList(),
                onAddressChange = { address = it },
                onFocusChange = { isAddressFocused = it },
                onSubmitAddress = { submitAddress() },
                onApplySuggestion = { suggestion ->
                    address = suggestion
                    submitAddress()
                },
                onSwipeTabDelta = { delta -> switchWorkspaceTabByDelta(delta) },
                onOpenSidebar = { showZenSidebar = true },
                onOpenPrivacyShield = { threat ->
                    if (settings.phishingGuardEnabled && threat?.isSuspicious == true) {
                        Toast.makeText(context, threat.reason ?: "Suspicious URL detected", Toast.LENGTH_LONG).show()
                    }
                    showPrivacyShield = true
                },
                onToggleBookmark = { toggleActiveBookmark() },
                onReloadOrStop = {
                    activeTab?.let { tab ->
                        if (tab.isLoading) tab.session?.stop() else tab.session?.reload()
                    }
                    triggerHapticTick()
                },
                onLaunchQr = {
                    runCatching { qrScannerLauncher.launch(Unit) }
                        .onFailure { Toast.makeText(context, "QR scanner app not found", Toast.LENGTH_SHORT).show() }
                },
                onLaunchVoice = {
                    runCatching { voiceSearchLauncher.launch(Unit) }
                        .onFailure { Toast.makeText(context, "Voice search unavailable", Toast.LENGTH_SHORT).show() }
                },
                onOpenTabs = {
                    showVisualTabs = true
                    triggerHapticTick()
                },
                onOpenMenu = { showMoreMenu = true },
                omniboxCalculatorEnabled = settings.omniboxCalculatorEnabled,
                swipeToolbarToSwitchTabs = settings.swipeToolbarToSwitchTabs,
                phishingGuardEnabled = settings.phishingGuardEnabled
            )
        }

        Scaffold(
            containerColor = Ink,
            bottomBar = {
                androidx.compose.animation.AnimatedVisibility(
                    visible = !isFullscreen && (isBottomBarVisible || !isOnWebPage),
                    enter = androidx.compose.animation.slideInVertically(initialOffsetY = { it }) + androidx.compose.animation.fadeIn(),
                    exit = androidx.compose.animation.slideOutVertically(targetOffsetY = { it }) + androidx.compose.animation.fadeOut()
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        if (settings.bottomToolbar && isOnWebPage) {
                            renderOmnibox(true)
                        }
                        val parsedBottomBarOrder = remember(settings.bottomBarOrder) {
                            settings.bottomBarOrder
                                .split(",")
                                .map { it.trim() }
                                .filter { it.isNotBlank() && it != "tabs" }
                                .ifEmpty { DEFAULT_BOTTOM_BAR_ORDER }
                        }
                        ZenBottomNavigationPill(
                            compactMode = settings.compactMode,
                            isDarkMode = settings.isDarkMode,
                            canStepBack = canStepBack,
                            canGoForward = activeTab?.canGoForward == true,
                            activeContainer = activeContainer,
                            activeWorkspace = activeWorkspace,
                            workspaceAccent = workspacePreset.accent,
                            workspaceTabCount = workspaceTabCount,
                            buttonOrder = parsedBottomBarOrder,
                            onUpdateOrder = { updatedOrder ->
                                val normalized = updatedOrder
                                    .map { it.trim() }
                                    .filter { it.isNotBlank() && it != "tabs" }
                                    .ifEmpty { DEFAULT_BOTTOM_BAR_ORDER }
                                val next = settings.copy(bottomBarOrder = normalized.joinToString(","))
                                settings = next
                                BrowserSettingsStore.save(context, next)
                            },
                            onOpenSidebar = {
                                showZenSidebar = true
                                triggerHapticTick()
                            },
                            onBack = {
                                when {
                                    activeArticle != null -> {
                                        activeArticle = null
                                        ttsEngine.stop()
                                        isTtsPlaying = false
                                    }
                                    showFindBar -> showFindBar = false
                                    splitViewState.isEnabled -> splitViewState = SplitViewReducer.closeSplit()
                                    activeTab?.session != null && activeTab.canGoBack -> activeTab.session.goBack()
                                    activeTab != null && activeTab.url != "about:blank" -> {
                                        address = ""
                                        navigateTo("about:blank")
                                    }
                                }
                                triggerHapticTick()
                            },
                            onForward = {
                                activeTab?.session?.goForward()
                                triggerHapticTick()
                            },
                            onOpenContainers = {
                                showContainers = true
                                triggerHapticTick()
                            },
                            onHome = {
                                if (activeArticle != null) {
                                    activeArticle = null
                                    ttsEngine.stop()
                                    isTtsPlaying = false
                                }
                                if (splitViewState.isEnabled) {
                                    splitViewState = SplitViewReducer.closeSplit()
                                }
                                if (activeTab == null) {
                                    createTab()
                                } else if (activeTab.url != "about:blank") {
                                    address = ""
                                    navigateTo("about:blank")
                                }
                                triggerHapticTick()
                            },
                            onOpenWorkspaces = {
                                showSpaces = true
                                triggerHapticTick()
                            },
                            onOpenTabs = {
                                showVisualTabs = true
                                triggerHapticTick()
                            },
                            onNewTab = {
                                createTab()
                                triggerHapticTick()
                            }
                        )
                    }
                }
            }
        ) { padding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(Ink)
            ) {
                if (!isFullscreen && !settings.bottomToolbar && isOnWebPage) {
                    renderOmnibox(false)
                }

                // Main Content Viewport - Unrestricted Touch & Fling Delivery
                Box(
                    Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .pointerInput(isOnWebPage) {
                            if (!isOnWebPage) {
                                isBottomBarVisible = true
                                return@pointerInput
                            }
                            awaitPointerEventScope {
                                var lastY = Float.NaN
                                while (true) {
                                    val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull()
                                    if (change != null && change.pressed) {
                                        val y = change.position.y
                                        if (!lastY.isNaN()) {
                                            val dy = y - lastY
                                            if (dy < -14f) isBottomBarVisible = false
                                            else if (dy > 14f) isBottomBarVisible = true
                                        }
                                        lastY = y
                                    } else {
                                        lastY = Float.NaN
                                    }
                                }
                            }
                        }
                ) {
                    OneHandedReachContainer(enabled = settings.reachabilityEnabled && !isFullscreen) {
                        val contentBox: @Composable () -> Unit = {
                            val activeSession = activeTab?.session

                            if (activeArticle != null) {
                                ReaderModeOverlay(
                                    article = activeArticle!!,
                                    onReadAloud = { fullText ->
                                        ttsEngine.speak(fullText, ttsSpeed)
                                        isTtsPlaying = true
                                    },
                                    onSaveReadingList = {
                                        val currentUrl = activeTab?.url
                                        if (!currentUrl.isNullOrBlank() && isHttpUrl(currentUrl)) {
                                            readingListItems = ReadingListStore.add(context, currentUrl, activeArticle!!.title)
                                            Toast.makeText(context, "Saved to Reading List", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onClose = {
                                        activeArticle = null
                                        ttsEngine.stop()
                                        isTtsPlaying = false
                                    },
                                    defaultFontSp = settings.readerFontSp,
                                    defaultThemeName = settings.readerThemeName
                                )
                            } else if (activeTab == null || activeSession == null || activeTab.url == "about:blank") {
                                ZenHomePanel(
                                    modifier = Modifier.fillMaxSize(),
                                    activeWorkspace = activeWorkspace,
                                    workspaces = workspaces,
                                    activeContainer = activeContainer,
                                    containers = containers,
                                    speedDials = speedDials,
                                    tabCount = workspaceTabCount,
                                    coverImageUri = settings.homeCoverUri,
                                    onChangeCover = { homeCoverPicker.launch(arrayOf("image/*")) },
                                    onResetCover = {
                                        settings = settings.copy(homeCoverUri = null)
                                        BrowserSettingsStore.save(context, settings)
                                        Toast.makeText(context, "Wallpaper reset to default", Toast.LENGTH_SHORT).show()
                                    },
                                    onSearch = { raw ->
                                        val target = upgradeToHttpsIfEnabled(
                                            BangRegistry.resolve(raw, customSearchEngines)
                                                ?: normalizeAddress(raw, settings.searchEngine),
                                            settings.httpsOnlyMode
                                        )
                                        if (target.isNotBlank()) navigateTo(target)
                                    },
                                    onOpenSpeedDial = { item -> navigateTo(item.url) },
                                    onEditSpeedDial = { item ->
                                        editingSpeedDial = item
                                        showSpeedDialEditor = true
                                    },
                                    onAddSpeedDial = {
                                        editingSpeedDial = null
                                        showSpeedDialEditor = true
                                    },
                                    onSwitchWorkspace = { switchWorkspace(it) },
                                    onSelectContainer = { item ->
                                        val action = {
                                            activeContainer = item
                                            workspaces = workspaces.map { space ->
                                                if (space.id == activeWorkspace.id) space.copy(containerId = item.id) else space
                                            }
                                            activeWorkspace = workspaces.first { it.id == activeWorkspace.id }
                                            SoulStore.saveWorkspaces(context, workspaces)
                                            createTab(containerOverride = item)
                                        }
                                        if (item.isPrivate) requestPrivateAccess(action) else action()
                                    },
                                    onOpenWorkspaces = { showSpaces = true },
                                    onOpenContainers = { showContainers = true },
                                    onOpenTabs = { showVisualTabs = true },
                                    onOpenMenu = { showMoreMenu = true },
                                    onOpenSidebar = { showZenSidebar = true },
                                    onOpenPrivacyShield = { showPrivacyShield = true },
                                    trackersBlocked = AdblockFilterEngine.totalBlocked(),
                                    isPrivateMode = isActivePrivate
                                )
                            } else if (splitViewState.isEnabled && splitViewState.secondaryTabId != null) {
                                val secondaryTab = tabs.firstOrNull { it.id == splitViewState.secondaryTabId }
                                val secSession = secondaryTab?.let { ensureSession(it.id) }
                                if (secSession != null) {
                                    SplitViewHost(
                                        primarySession = activeSession,
                                        secondarySession = secSession,
                                        splitRatio = splitViewState.splitRatio,
                                        focusedPane = splitViewState.focusedPane,
                                        onFocusPane = { pane ->
                                            splitViewState = splitViewState.copy(focusedPane = pane)
                                        },
                                        onDragRatioDelta = { delta ->
                                            splitViewState = SplitViewReducer.adjustRatio(splitViewState, delta)
                                        },
                                        onSwapPanes = {
                                            val primaryId = activeTabId
                                            val secondaryId = splitViewState.secondaryTabId
                                            if (primaryId != null && secondaryId != null) {
                                                activeTabId = secondaryId
                                                splitViewState = splitViewState.copy(secondaryTabId = primaryId)
                                            }
                                        },
                                        onCloseSplit = {
                                            splitViewState = SplitViewReducer.closeSplit()
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            } else {
                                Box(Modifier.fillMaxSize()) {
                                    AndroidView(
                                        modifier = Modifier.fillMaxSize(),
                                        factory = { viewContext ->
                                            GeckoView(viewContext).apply {
                                                activeGeckoView = this
                                                coverUntilFirstPaint(if (settings.isDarkMode) 0xFF140D26.toInt() else 0xFFF8FAFC.toInt())
                                                setSession(activeSession)
                                            }
                                        },
                                        update = { geckoView ->
                                            activeGeckoView = geckoView
                                            if (!isAppInBackground && geckoView.session !== activeSession) {
                                                geckoView.releaseSession()
                                                geckoView.coverUntilFirstPaint(if (settings.isDarkMode) 0xFF140D26.toInt() else 0xFFF8FAFC.toInt())
                                                geckoView.setSession(activeSession)
                                            }
                                        },
                                        onRelease = { geckoView ->
                                            geckoView.releaseSession()
                                        }
                                    )

                                    if (isFullscreen) {
                                        VideoGestureOverlay(enabled = true)
                                    }
                                }
                            }
                        }

                        if (settings.edgeGesturesEnabled && isOnWebPage && !isFullscreen) {
                            EdgeSwipeNavigationOverlay(
                                canGoBack = canStepBack,
                                canGoForward = activeTab?.canGoForward == true,
                                onGoBack = {
                                    if (activeTab?.session != null && activeTab.canGoBack) {
                                        activeTab.session.goBack()
                                    } else if (isOnWebPage) {
                                        address = ""
                                        navigateTo("about:blank")
                                    }
                                    triggerHapticTick()
                                },
                                onGoForward = {
                                    activeTab?.session?.goForward()
                                    triggerHapticTick()
                                }
                            ) {
                                contentBox()
                            }
                        } else {
                            contentBox()
                        }
                    }

                    // Floating TTS Player
                    if (isTtsPlaying) {
                        Box(
                            Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 10.dp)
                        ) {
                            FloatingTtsPlayer(
                                speed = ttsSpeed,
                                onCycleSpeed = {
                                    ttsSpeed = when (ttsSpeed) {
                                        1.0f -> 1.25f
                                        1.25f -> 1.5f
                                        1.5f -> 2.0f
                                        else -> 1.0f
                                    }
                                    activeArticle?.let {
                                        ttsEngine.speak(it.paragraphs.joinToString("\n\n"), ttsSpeed)
                                    }
                                },
                                onStop = {
                                    ttsEngine.stop()
                                    isTtsPlaying = false
                                }
                            )
                        }
                    }

                    // Offline Connectivity Pill Banner
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !networkStatus.isOnline && !offlineBannerDismissed && !isFullscreen,
                        enter = androidx.compose.animation.fadeIn(),
                        exit = androidx.compose.animation.fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(
                                top = if (isTtsPlaying) 58.dp else 10.dp,
                                start = 16.dp,
                                end = 16.dp
                            )
                    ) {
                        Surface(
                            color = Panel,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, SoulColors.Amber.copy(alpha = 0.55f)),
                            shadowElevation = 4.dp
                        ) {
                            Row(
                                Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.WifiOff,
                                    contentDescription = "Offline",
                                    tint = SoulColors.Amber,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    "Offline · Viewing cached pages",
                                    color = SoulColors.Text,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isOnWebPage) {
                                    Text(
                                        "Retry",
                                        color = Lavender,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable { activeTab?.session?.reload() }
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Dismiss offline banner",
                                    tint = Muted,
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clickable { offlineBannerDismissed = true }
                                )
                            }
                        }
                    }

                    // Quick Tab Switcher Pill (auto-hides after 4s)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showQuickTabPill && previousTab != null && !isFullscreen && isOnWebPage,
                        enter = androidx.compose.animation.fadeIn(),
                        exit = androidx.compose.animation.fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 14.dp, bottom = 14.dp)
                    ) {
                        val prevTab = previousTab
                        if (prevTab != null) {
                            val targetContainer = containers.firstOrNull { it.id == prevTab.containerId } ?: activeContainer
                            val displayPrev = if (targetContainer.isPrivate && !isActivePrivate) {
                                prevTab.copy(title = "Private Tab", url = "about:blank")
                            } else {
                                prevTab
                            }
                            QuickTabSwitcherPill(
                                previousTab = displayPrev,
                                onSwitch = {
                                    val switchAction = {
                                        previousActiveTabId = activeTabId
                                        activeTabId = prevTab.id
                                        activeContainer = targetContainer
                                        activeWorkspace = workspaces.firstOrNull { it.id == prevTab.workspaceId } ?: activeWorkspace
                                        showQuickTabPill = false
                                        triggerHapticTick()
                                    }
                                    if (targetContainer.isPrivate && !isActivePrivate) {
                                        requestPrivateAccess(switchAction)
                                    } else {
                                        switchAction()
                                    }
                                }
                            )
                        }
                    }
                }

                if (showFindBar) {
                    FindInPageBar(
                        session = activeTab?.session,
                        onClose = { showFindBar = false }
                    )
                }
            }
        }

        // Arc / Zen Command Sidebar Drawer
        ZenCommandSidebarOverlay(
            visible = showZenSidebar,
            workspaces = workspaces,
            activeWorkspace = activeWorkspace,
            containers = containers,
            tabs = tabs,
            activeTabId = activeTabId,
            speedDials = speedDials,
            recentlyClosedCount = recentlyClosedTabs.size,
            trackersBlockedCount = AdblockFilterEngine.totalBlocked(),
            extensionCount = installedExtensions.count { !it.isBuiltIn },
            onSelectWorkspace = { switchWorkspace(it) },
            onOpenWorkspaceManager = { showSpaces = true },
            onSelectTab = { selected ->
                val targetContainer = containers.firstOrNull { it.id == selected.containerId } ?: activeContainer
                if (targetContainer.isPrivate && selected.id != activeTabId) {
                    requestPrivateAccess {
                        previousActiveTabId = activeTabId
                        activeTabId = selected.id
                        activeContainer = targetContainer
                    }
                } else {
                    previousActiveTabId = activeTabId
                    activeTabId = selected.id
                    activeContainer = targetContainer
                }
            },
            onCloseTab = { closeTab(it.id) },
            onTogglePinTab = { togglePinTab(it.id) },
            onSplitWithTab = { openTabInSplit(it.id) },
            onReopenClosed = { reopenLastClosedTab() },
            onNewTab = { createTab() },
            onNewPrivateTab = { openPrivateTab() },
            onOpenSpeedDial = { navigateTo(it.url) },
            onOpenBookmarks = { showBookmarks = true },
            onOpenHistory = {
                history = HistoryStore.load(context)
                showHistory = true
            },
            onOpenDownloads = { showDownloads = true },
            onOpenReadingList = { showReadingList = true },
            onOpenExtensions = { showExtensions = true },
            onOpenPrivacyShield = { showPrivacyShield = true },
            onOpenSettings = { showSettings = true },
            onDismiss = { showZenSidebar = false }
        )

        // Visual Tabs Sheet (Firefox Mobile style Tab Tray with Normal/Private toggle & Grid/List)
        if (showVisualTabs) {
            val privateContainerIds = containers.filter { it.isPrivate }.map { it.id }.toSet()
            val trayTabs = tabs.filter {
                it.workspaceId == activeWorkspace.id || it.containerId in privateContainerIds
            }
            VisualTabGridSheet(
                tabs = trayTabs,
                containers = containers,
                activeTabId = activeTabId,
                activeWorkspaceName = activeWorkspace.name,
                recentlyClosedCount = recentlyClosedTabs.size,
                onSelectTab = { selected ->
                    val targetContainer = containers.firstOrNull { it.id == selected.containerId } ?: activeContainer
                    if (targetContainer.isPrivate && selected.id != activeTabId) {
                        requestPrivateAccess {
                            previousActiveTabId = activeTabId
                            activeTabId = selected.id
                            activeContainer = targetContainer
                        }
                    } else {
                        previousActiveTabId = activeTabId
                        activeTabId = selected.id
                        activeContainer = targetContainer
                    }
                },
                onCloseTab = { tabToClose -> closeTab(tabToClose.id) },
                onTogglePinTab = { tabToPin -> togglePinTab(tabToPin.id) },
                onSplitWithTab = { splitTab -> openTabInSplit(splitTab.id) },
                onReopenClosed = { reopenLastClosedTab() },
                onCloseAllTabs = { privateOnly ->
                    val targets = trayTabs.filter {
                        if (privateOnly) it.containerId in privateContainerIds else it.containerId !in privateContainerIds && !it.isPinned
                    }
                    targets.forEach { closeTab(it.id) }
                },
                onNewTab = { createTab() },
                onNewPrivateTab = { openPrivateTab() },
                onDismiss = { showVisualTabs = false }
            )
        }

        // Privacy Shield & Tracker Dashboard
        if (showPrivacyShield) {
            val currentHost = activeTab?.url?.takeIf { isHttpUrl(it) }?.let { extractDisplayHost(it) }.orEmpty()
            var siteShieldEnabled by remember(currentHost) {
                mutableStateOf(
                    currentHost.isBlank() ||
                        (!AdblockFilterEngine.isSiteAllowlisted(currentHost) &&
                            PerSiteShieldStore.load(context, currentHost).trackingProtection)
                )
            }
            PrivacyDashboardSheet(
                trackersBlocked = AdblockFilterEngine.totalBlocked(),
                httpsUpgrades = secureByTabId.count { it.value },
                paramsStripped = AdblockFilterEngine.totalBlocked() * 2,
                currentHost = currentHost,
                isSiteShieldEnabled = siteShieldEnabled,
                permissionCount = permissionAuditRecords.size,
                httpsOnlyEnabled = settings.httpsOnlyMode,
                onToggleSiteShield = if (currentHost.isNotBlank()) {
                    {
                        val nextEnabled = !siteShieldEnabled
                        siteShieldEnabled = nextEnabled
                        AdblockFilterEngine.setSiteAllowlisted(currentHost, !nextEnabled)
                        val existingPolicy = PerSiteShieldStore.load(context, currentHost)
                        PerSiteShieldStore.save(context, existingPolicy.copy(trackingProtection = nextEnabled))
                        activeTab?.session?.let { s ->
                            s.settings.useTrackingProtection = settings.trackingProtection && nextEnabled
                            s.reload()
                        }
                    }
                } else null,
                onClearSiteData = if (currentHost.isNotBlank()) {
                    {
                        GeckoCacheController.clearCookiesAndStorageForHost(runtime, currentHost) {
                            Toast.makeText(context, "Cleared cookies & data for $currentHost", Toast.LENGTH_SHORT).show()
                        }
                    }
                } else null,
                onOpenPermissions = { showPermissionsManager = true },
                onNukeAllData = {
                    tabs.forEach {
                        runCatching { it.session?.close() }
                        TabThumbnailCache.remove(it.id)
                    }
                    tabs = emptyList()
                    createTab()
                    GeckoCacheController.nukeAllBrowsingData(runtime) {
                        Toast.makeText(context, "All cookies, cache & web data cleared", Toast.LENGTH_SHORT).show()
                    }
                },
                onDismiss = { showPrivacyShield = false }
            )
        }

        // Downloads Manager
        if (showDownloads) {
            DownloadsManagerSheet(
                records = downloadRecords,
                onDeleteRecord = { id ->
                    downloadRecords = DownloadHistoryStore.remove(context, id)
                },
                onClearAll = {
                    downloadRecords = DownloadHistoryStore.clear(context)
                },
                onDismiss = { showDownloads = false }
            )
        }

        // Reading List
        if (showReadingList) {
            ReadingListSheet(
                items = readingListItems,
                onOpen = { item ->
                    navigateTo(item.url)
                    showReadingList = false
                },
                onToggleRead = { item ->
                    readingListItems = ReadingListStore.markRead(context, item.url, !item.isRead)
                },
                onDelete = { item ->
                    readingListItems = ReadingListStore.remove(context, item.url)
                },
                onDismiss = { showReadingList = false }
            )
        }

        // Share Visual QR Card
        if (showShareCard && activeTab != null) {
            ShareVisualCardDialog(
                title = activeTab.title.ifBlank { activeTab.url },
                url = activeTab.url,
                onCopy = {
                    if (isActivePrivate && settings.autoClearPrivateClipboard) {
                        ClipboardAutoClear.copySensitive(context, coroutineScope, activeTab.url)
                        Toast.makeText(context, "Copied (auto-clears in 60s)", Toast.LENGTH_SHORT).show()
                    } else {
                        BrowserActions.copyToClipboard(context, activeTab.url)
                        Toast.makeText(context, "URL copied", Toast.LENGTH_SHORT).show()
                    }
                },
                onShare = {
                    BrowserActions.shareUrl(context, activeTab.url, activeTab.title)
                },
                onDismiss = { showShareCard = false }
            )
        }

        // View Source Dialog
        showViewSource?.let { src ->
            ViewSourceDialog(
                url = activeTab?.url.orEmpty(),
                htmlSource = src,
                onCopy = {
                    BrowserActions.copyToClipboard(context, src)
                    Toast.makeText(context, "Source code copied", Toast.LENGTH_SHORT).show()
                },
                onDismiss = { showViewSource = null }
            )
        }

        // Speed Dial Editor
        if (showSpeedDialEditor) {
            SpeedDialEditorDialog(
                initial = editingSpeedDial,
                onSave = { saved ->
                    speedDials = if (editingSpeedDial == null) {
                        speedDials + saved
                    } else {
                        speedDials.map { if (it.url == editingSpeedDial?.url) saved else it }
                    }
                    SoulStore.saveSpeedDials(context, speedDials)
                    showSpeedDialEditor = false
                    editingSpeedDial = null
                },
                onDelete = if (editingSpeedDial != null) {
                    {
                        speedDials = speedDials.filterNot { it.url == editingSpeedDial?.url }
                        SoulStore.saveSpeedDials(context, speedDials)
                        showSpeedDialEditor = false
                        editingSpeedDial = null
                    }
                } else null,
                onDismiss = {
                    showSpeedDialEditor = false
                    editingSpeedDial = null
                }
            )
        }

        // Browser More Options Menu
        if (showMoreMenu) {
            val activeHost = activeTab?.url?.takeIf(::isHttpUrl)?.let(::extractDisplayHost).orEmpty()
            val activeOverrideKey = activeTab?.let { "${it.id}|$activeHost" }
            val activeForceDark = activeTab?.let {
                forceDarkOverrides[activeOverrideKey] ?: (
                    settings.forceDarkWebContent ||
                        (activeHost.isNotBlank() && PerSiteShieldStore.load(context, activeHost).forceDarkMode)
                    )
            } ?: settings.forceDarkWebContent

            BrowserMoreMenuDialog(
                isDarkMode = settings.isDarkMode,
                onToggleDarkMode = {
                    val updated = settings.copy(isDarkMode = !settings.isDarkMode)
                    settings = updated
                    SoulColors.isDark = updated.isDarkMode
                    BrowserSettingsStore.save(context, updated)
                },
                isDesktopMode = BrowserActions.isDesktopMode(activeTab?.session),
                isCompactMode = settings.compactMode,
                hasActivePage = activeTab != null && activeTab.url != "about:blank",
                isBookmarked = activeTab != null && bookmarks.any { it.url == activeTab.url },
                canGoForward = activeTab?.canGoForward == true,
                isLoading = activeTab?.isLoading == true,
                isSplitScreen = splitViewState.isEnabled,
                currentUrl = activeTab?.url.orEmpty(),
                activeWorkspaceName = activeWorkspace.name,
                activeContainerName = activeContainer.name,
                activeContainerColor = activeContainer.color,
                userAgentLabel = settings.userAgentProfile.label,
                tabCount = workspaceTabCount,
                bookmarkCount = bookmarks.size,
                downloadCount = downloadRecords.size,
                unreadReadingCount = readingListItems.count { !it.isRead },
                trackersBlockedCount = AdblockFilterEngine.totalBlocked(),
                offlineCount = offlineSnapshots.size,
                extensionCount = installedExtensions.count { !it.isBuiltIn },
                textSizePercent = settings.textSizePercent,
                onTextSizeChange = { newPercent ->
                    val updated = settings.copy(textSizePercent = newPercent.coerceIn(75, 175))
                    applySettingsUpdate(updated)
                },
                forceDarkWeb = activeForceDark,
                onToggleForceDarkWeb = {
                    activeTab?.let { tab ->
                        val nextDark = !activeForceDark
                        val key = "${tab.id}|$activeHost"
                        forceDarkOverrides = forceDarkOverrides + (key to nextDark)
                        if (activeHost.isNotBlank()) {
                            val existingPolicy = PerSiteShieldStore.load(context, activeHost)
                            PerSiteShieldStore.save(context, existingPolicy.copy(forceDarkMode = nextDark))
                        }
                        BrowserSessionEnhancer.setSessionForceDarkOverride(tab.session, nextDark)
                    }
                },
                isPrivatePage = isActivePrivate,
                onOpenZenSidebar = { showZenSidebar = true },
                onNewTab = { createTab() },
                onNewPrivateTab = { openPrivateTab() },
                onOpenTabs = { showVisualTabs = true },
                onGoForward = { activeTab?.session?.goForward() },
                onToggleBookmark = { toggleActiveBookmark() },
                onReloadOrStop = {
                    activeTab?.let { tab ->
                        if (tab.isLoading) tab.session?.stop() else tab.session?.reload()
                    }
                },
                onSaveToReadingList = {
                    activeTab?.let { tab ->
                        if (isHttpUrl(tab.url)) {
                            readingListItems = ReadingListStore.add(context, tab.url, tab.title)
                            Toast.makeText(context, "Saved to Reading List", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onTranslatePage = {
                    activeTab?.let { tab ->
                        if (isHttpUrl(tab.url)) {
                            navigateTo(PageTranslateHelper.buildTranslatedUrl(tab.url))
                        }
                    }
                },
                onTakeScreenshot = {
                    FullPageScreenshotter.captureAndSave(context, activeGeckoView)
                },
                onReadAloud = {
                    activeTab?.let { tab ->
                        if (isHttpUrl(tab.url)) {
                            extractAndShowReader(tab.url, speakAloud = true)
                        }
                    }
                },
                onOpenOfflinePages = {
                    offlineSnapshots = WebArchiveSaver.listSavedSnapshots(context)
                    showOfflinePages = true
                },
                onOpenUserAgent = { showUserAgentPicker = true },
                onOpenCustomSearch = { showCustomSearchDialog = true },
                onOpenClearData = { showClearDataDialog = true },
                onOpenBookmarks = { showBookmarks = true },
                onOpenWorkspaces = { showSpaces = true },
                onOpenContainers = { showContainers = true },
                onOpenExtensions = { showExtensions = true },
                onToggleDesktopMode = {
                    BrowserActions.setDesktopMode(activeTab?.session, !BrowserActions.isDesktopMode(activeTab?.session))
                },
                onToggleCompactMode = {
                    val updated = settings.copy(compactMode = !settings.compactMode)
                    settings = updated
                    BrowserSettingsStore.save(context, updated)
                },
                onFindInPage = { showFindBar = true },
                onShare = { activeTab?.let { BrowserActions.shareUrl(context, it.url, it.title) } },
                onCopyUrl = {
                    activeTab?.let {
                        val isPrivate = containers.firstOrNull { c -> c.id == it.containerId }?.isPrivate == true
                        if (isPrivate && settings.autoClearPrivateClipboard) {
                            ClipboardAutoClear.copySensitive(context, coroutineScope, it.url)
                            Toast.makeText(context, "Copied (auto-clears in 60s)", Toast.LENGTH_SHORT).show()
                        } else {
                            BrowserActions.copyToClipboard(context, it.url)
                            Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onOpenHistory = {
                    history = HistoryStore.load(context)
                    showHistory = true
                },
                onOpenSettings = { showSettings = true },
                onOpenDownloads = { showDownloads = true },
                onOpenReadingList = { showReadingList = true },
                onOpenPrivacyShield = { showPrivacyShield = true },
                onOpenShareCard = { showShareCard = true },
                onViewSource = {
                    activeTab?.let { tab ->
                        coroutineScope.launch(Dispatchers.IO) {
                            val src = runCatching {
                                SafeHttpFetcher.fetchHtml(tab.url, maxBytes = 60_000, timeoutMs = 6000)
                            }.getOrNull() ?: "<!-- Unable to fetch HTML source directly -->"
                            withContext(Dispatchers.Main) {
                                showViewSource = src
                            }
                        }
                    }
                },
                onSaveOffline = {
                    activeTab?.let { tab ->
                        coroutineScope.launch {
                            val file = WebArchiveSaver.saveOfflineSnapshot(context, tab.url, tab.title)
                            withContext(Dispatchers.Main) {
                                offlineSnapshots = WebArchiveSaver.listSavedSnapshots(context)
                                Toast.makeText(
                                    context,
                                    if (file != null) "Page saved offline: ${file.name}" else "Offline save failed",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                },
                onReaderMode = {
                    activeTab?.let { tab ->
                        if (isHttpUrl(tab.url)) {
                            extractAndShowReader(tab.url, speakAloud = false)
                        }
                    }
                },
                onSplitScreen = {
                    if (splitViewState.isEnabled) {
                        splitViewState = SplitViewReducer.closeSplit()
                        Toast.makeText(context, "Split view closed", Toast.LENGTH_SHORT).show()
                    } else {
                        val secondary = tabs.firstOrNull {
                            it.id != activeTabId && it.workspaceId == activeWorkspace.id
                        } ?: tabs.firstOrNull { it.id != activeTabId }
                        if (secondary != null) {
                            splitViewState = SplitViewReducer.openSplit(secondary.id)
                            Toast.makeText(context, "Split view active", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Open at least two tabs to split", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onDismiss = { showMoreMenu = false }
            )
        }

        // Extensions Manager
        if (showExtensions) {
            ExtensionsManagerSheet(
                extensions = installedExtensions,
                isInstalling = isInstallingExtension,
                onInstallUblock = {
                    if (installedExtensions.none { it.id == WebExtensionManager.UBLOCK_EXTENSION_ID }) {
                        installExtensionFromUrl(WebExtensionManager.UBLOCK_XPI_URL, "uBlock Origin installed")
                    }
                },
                onBrowseAddons = {
                    navigateTo("https://addons.mozilla.org/en-US/android/")
                },
                onInstallCustomUrl = { addonUrl ->
                    installExtensionFromUrl(addonUrl)
                },
                onToggle = { extension, enable ->
                    val operation = if (enable) {
                        runtime.webExtensionController.enable(extension, WebExtensionController.EnableSource.USER)
                    } else {
                        runtime.webExtensionController.disable(extension, WebExtensionController.EnableSource.USER)
                    }
                    operation.accept(
                        { refreshInstalledExtensions() },
                        { error ->
                            Toast.makeText(context, "Could not update extension: ${error?.message ?: "unknown error"}", Toast.LENGTH_SHORT).show()
                        }
                    )
                },
                onUninstall = { extension ->
                    NativeAlertDialog.Builder(context)
                        .setTitle("Remove extension?")
                        .setMessage("Uninstall ${extension.metaData.name ?: extension.id} and remove its stored data?")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Remove") { _, _ ->
                            runtime.webExtensionController.uninstall(extension).accept(
                                {
                                    refreshInstalledExtensions()
                                    Toast.makeText(context, "Extension removed", Toast.LENGTH_SHORT).show()
                                },
                                { error ->
                                    Toast.makeText(context, "Could not remove extension: ${error?.message ?: "unknown error"}", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                        .show()
                },
                onDismiss = { showExtensions = false }
            )
        }

        // History Dialog
        if (showHistory) {
            BrowserHistoryDialog(
                entries = history,
                onOpenUrl = { navigateTo(it) },
                onDeleteEntry = { history = HistoryStore.remove(context, it) },
                onClearAll = { history = HistoryStore.clear(context) },
                onDismiss = { showHistory = false }
            )
        }

        // Settings Sheet
        if (showSettings) {
            BrowserSettingsSheet(
                settings = settings,
                onUpdate = { updated -> applySettingsUpdate(updated) },
                onDismiss = { showSettings = false },
                customSearchEngines = customSearchEngines,
                onSaveCustomSearchEngines = { updatedList ->
                    customSearchEngines = updatedList
                    CustomSearchEngineStore.save(context, updatedList)
                },
                onOpenCustomSearch = { showCustomSearchDialog = true },
                onChangeHomeCover = { homeCoverPicker.launch(arrayOf("image/*")) },
                onResetHomeCover = {
                    val updated = settings.copy(homeCoverUri = null)
                    settings = updated
                    BrowserSettingsStore.save(context, updated)
                },
                onOpenPermissions = { showPermissionsManager = true },
                onOpenClearData = { showClearDataDialog = true },
                onOpenDownloads = { showDownloads = true },
                onOpenOfflinePages = {
                    offlineSnapshots = WebArchiveSaver.listSavedSnapshots(context)
                    showOfflinePages = true
                },
                onOpenWorkspaces = { showSpaces = true },
                onOpenContainers = { showContainers = true },
                onOpenExtensions = { showExtensions = true },
                onImportBookmarksHtml = { importBookmarksFromClipboard() },
                onExportBookmarksHtml = { exportBookmarksToClipboard() },
                onPurgeHistoryNow = { days ->
                    history = HistoryCleanupPolicy.purgeOlderThanDays(context, days)
                },
                permissionCount = permissionAuditRecords.size,
                downloadCount = downloadRecords.size,
                offlineCount = offlineSnapshots.size,
                bookmarkCount = bookmarks.size,
                extensionCount = installedExtensions.count { !it.isBuiltIn },
                workspacesCount = workspaces.size,
                containersCount = containers.size,
                activeWorkspaceName = activeWorkspace.name,
                activeContainerName = activeContainer.name
            )
        }

        if (showPermissionsManager) {
            PermissionsManagerDialog(
                records = permissionAuditRecords,
                onRevoke = { record ->
                    permissionAuditRecords = PermissionAuditStore.revoke(context, record)
                    Toast.makeText(context, "Revoked ${record.permissionName} for ${record.host}", Toast.LENGTH_SHORT).show()
                },
                onRevokeAll = {
                    permissionAuditRecords.toList().forEach { record ->
                        PermissionAuditStore.revoke(context, record)
                    }
                    permissionAuditRecords = PermissionAuditStore.load(context)
                    Toast.makeText(context, "All site permissions revoked", Toast.LENGTH_SHORT).show()
                },
                onDismiss = { showPermissionsManager = false }
            )
        }

        // Context Menu Dialog
        contextElement?.let { element ->
            BrowserContextMenuDialog(
                element = element,
                onOpenNewTab = { createTab(it) },
                onOpenPrivateTab = { url -> openPrivateTab(url) },
                onDownloadUrl = { url ->
                    if (isHttpUrl(url)) {
                        val name = Uri.parse(url).lastPathSegment
                            ?.replace(Regex("[^A-Za-z0-9._-]"), "_")
                            ?.takeIf { it.isNotBlank() } ?: "download"
                        if (settings.askBeforeDownload) {
                            NativeAlertDialog.Builder(context)
                                .setTitle("Download file?")
                                .setMessage("Save $name to Downloads?")
                                .setPositiveButton("Download") { _, _ ->
                                    enqueueSystemDownload(context, url, name)
                                }
                                .setNegativeButton("Cancel", null)
                                .show()
                        } else {
                            enqueueSystemDownload(context, url, name)
                        }
                    } else {
                        Toast.makeText(context, "Cannot download this link directly", Toast.LENGTH_SHORT).show()
                    }
                },
                onCopyUrl = {
                    if (isActivePrivate && settings.autoClearPrivateClipboard) {
                        ClipboardAutoClear.copySensitive(context, coroutineScope, it)
                        Toast.makeText(context, "Copied (auto-clears in 60s)", Toast.LENGTH_SHORT).show()
                    } else {
                        BrowserActions.copyToClipboard(context, it)
                        Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                    }
                },
                onShareUrl = { BrowserActions.shareUrl(context, it) },
                onDismiss = { contextElement = null }
            )
        }

        // Zen-style Workspaces sheet
        if (showSpaces) {
            ZenWorkspaceSheet(
                workspaces = workspaces,
                activeWorkspace = activeWorkspace,
                tabs = tabs,
                onSelect = { space ->
                    switchWorkspace(space)
                    showSpaces = false
                },
                onEdit = { editingWorkspace = it },
                onCreate = {
                    createDialog = "workspace"
                    newName = ""
                    showSpaces = false
                },
                onDismiss = { showSpaces = false }
            )
        }

        editingWorkspace?.let { targetWorkspace ->
            RenameWorkspaceDialog(
                workspace = targetWorkspace,
                canDelete = workspaces.size > 1,
                onRename = { newWorkspaceName ->
                    workspaces = workspaces.map { item ->
                        if (item.id == targetWorkspace.id) item.copy(name = newWorkspaceName) else item
                    }
                    SoulStore.saveWorkspaces(context, workspaces)
                    if (activeWorkspace.id == targetWorkspace.id) {
                        activeWorkspace = activeWorkspace.copy(name = newWorkspaceName)
                    }
                },
                onDelete = {
                    val remainingWorkspaces = workspaces.filterNot { it.id == targetWorkspace.id }
                    tabs.filter { it.workspaceId == targetWorkspace.id }.forEach {
                        runCatching { it.session?.close() }
                    }
                    tabs = tabs.filterNot { it.workspaceId == targetWorkspace.id }
                    workspaces = remainingWorkspaces
                    SoulStore.saveWorkspaces(context, remainingWorkspaces)
                    browserViewModel.persistCurrentTabs()
                    if (activeWorkspace.id == targetWorkspace.id) {
                        switchWorkspace(remainingWorkspaces.first())
                    }
                },
                onDismiss = { editingWorkspace = null }
            )
        }

        // Zen-style Containers sheet
        if (showContainers) {
            ZenContainerSheet(
                containers = containers,
                activeContainer = activeContainer,
                onSelect = { item ->
                    val action = {
                        activeContainer = item
                        workspaces = workspaces.map { space ->
                            if (space.id == activeWorkspace.id) space.copy(containerId = item.id) else space
                        }
                        activeWorkspace = workspaces.first { it.id == activeWorkspace.id }
                        SoulStore.saveWorkspaces(context, workspaces)
                        showContainers = false
                        createTab(containerOverride = item)
                    }
                    if (item.isPrivate) requestPrivateAccess(action) else action()
                },
                onClear = { target ->
                    if (target.isPrivate) {
                        requestPrivateAccess { confirmClearContainer = target }
                    } else {
                        confirmClearContainer = target
                    }
                },
                onDelete = { target ->
                    if (target.isPrivate) {
                        requestPrivateAccess { confirmDeleteContainer = target }
                    } else {
                        confirmDeleteContainer = target
                    }
                },
                onCreate = {
                    createDialog = "container"
                    newName = ""
                    newContainerPrivate = false
                    showContainers = false
                },
                onDismiss = { showContainers = false }
            )
        }

        confirmClearContainer?.let { targetContainer ->
            AlertDialog(
                onDismissRequest = { confirmClearContainer = null },
                containerColor = Panel,
                title = { Text("Clear ${targetContainer.name} data?", color = SoulColors.Text) },
                text = {
                    Text(
                        "This closes tabs in this container and deletes its cookies, session storage, and site cache.",
                        color = SoulColors.Text
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val removedIds = tabs
                                .filter { it.containerId == targetContainer.id }
                                .map { it.id }
                                .toSet()
                            tabs.filter { it.containerId == targetContainer.id }
                                .forEach { runCatching { it.session?.close() } }
                            tabs = tabs.filterNot { it.containerId == targetContainer.id }
                            if (!targetContainer.isPrivate) {
                                runtime.storageController.clearDataForSessionContext(targetContainer.id)
                            }
                            browserViewModel.persistCurrentTabs()
                            if (activeTabId in removedIds) {
                                activeTabId = null
                                createTab(containerOverride = activeContainer)
                            }
                            confirmClearContainer = null
                            Toast.makeText(context, "${targetContainer.name} data cleared", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Text("Clear data", color = SoulColors.Rose)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmClearContainer = null }) { Text("Cancel", color = Muted) }
                }
            )
        }

        confirmDeleteContainer?.let { targetContainer ->
            AlertDialog(
                onDismissRequest = { confirmDeleteContainer = null },
                containerColor = Panel,
                title = { Text("Delete ${targetContainer.name}?", color = SoulColors.Text) },
                text = {
                    Text(
                        "This permanently deletes the container, closes its tabs, and clears its cookies and site data.",
                        color = SoulColors.Text
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val removedIds = tabs.filter { it.containerId == targetContainer.id }.map { it.id }.toSet()
                            tabs.filter { it.containerId == targetContainer.id }.forEach { runCatching { it.session?.close() } }
                            tabs = tabs.filterNot { it.containerId == targetContainer.id }
                            if (!targetContainer.isPrivate) {
                                runtime.storageController.clearDataForSessionContext(targetContainer.id)
                            }
                            val remainingContainers = containers.filterNot { it.id == targetContainer.id }
                            if (remainingContainers.isNotEmpty()) {
                                val fallbackContainer = remainingContainers.first()
                                containers = remainingContainers
                                SoulStore.saveContainers(context, remainingContainers)
                                workspaces = workspaces.map { ws ->
                                    if (ws.containerId == targetContainer.id) ws.copy(containerId = fallbackContainer.id) else ws
                                }
                                SoulStore.saveWorkspaces(context, workspaces)
                                if (activeWorkspace.containerId == targetContainer.id) {
                                    activeWorkspace = activeWorkspace.copy(containerId = fallbackContainer.id)
                                }
                                if (activeContainer.id == targetContainer.id) {
                                    activeContainer = fallbackContainer
                                }
                            }
                            browserViewModel.persistCurrentTabs()
                            if (activeTabId in removedIds) {
                                activeTabId = null
                                createTab(containerOverride = activeContainer)
                            }
                            confirmDeleteContainer = null
                            Toast.makeText(context, "${targetContainer.name} deleted", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Text("Delete", color = SoulColors.Rose)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDeleteContainer = null }) { Text("Cancel", color = Muted) }
                }
            )
        }

        // Bookmarks Library Sheet
        if (showBookmarks) {
            BookmarkLibraryDialog(
                bookmarks = bookmarks,
                pinnedUrls = speedDials.map { it.url }.toSet(),
                onOpen = { item -> navigateTo(item.url) },
                onEdit = { item -> editingBookmark = item },
                onPinToSpeedDial = { item ->
                    val alreadyPinned = speedDials.any { it.url == item.url }
                    if (alreadyPinned) {
                        speedDials = speedDials.filterNot { it.url == item.url }
                        SoulStore.saveSpeedDials(context, speedDials)
                        Toast.makeText(context, "Unpinned from Home shortcuts", Toast.LENGTH_SHORT).show()
                    } else {
                        val speedDial = SpeedDialItem(item.title, item.url)
                        speedDials = listOf(speedDial) + speedDials
                        SoulStore.saveSpeedDials(context, speedDials)
                        Toast.makeText(context, "Pinned to Home shortcuts", Toast.LENGTH_SHORT).show()
                    }
                },
                onDelete = { item ->
                    bookmarks = bookmarks.filterNot { it.url == item.url }
                    SoulStore.saveBookmarks(context, bookmarks)
                },
                onImportBookmarks = { fresh ->
                    bookmarks = bookmarks + fresh
                    SoulStore.saveBookmarks(context, bookmarks)
                },
                onExportBookmarks = { exportBookmarksToClipboard() },
                onDismiss = { showBookmarks = false }
            )
        }

        editingBookmark?.let { targetBookmark ->
            BookmarkEditorDialog(
                bookmark = targetBookmark,
                onSave = { updatedBookmark ->
                    bookmarks = bookmarks.map { if (it.url == targetBookmark.url) updatedBookmark else it }
                        .distinctBy { it.url }
                    SoulStore.saveBookmarks(context, bookmarks)
                    editingBookmark = null
                },
                onPinToSpeedDial = { dialItem ->
                    speedDials = listOf(dialItem) + speedDials.filterNot { it.url == dialItem.url }
                    SoulStore.saveSpeedDials(context, speedDials)
                    Toast.makeText(context, "Pinned to Home shortcuts", Toast.LENGTH_SHORT).show()
                },
                onDismiss = { editingBookmark = null }
            )
        }

        if (showUserAgentPicker) {
            UserAgentPickerDialog(
                selected = settings.userAgentProfile,
                onSelect = { profile ->
                    val updated = settings.copy(userAgentProfile = profile)
                    settings = updated
                    BrowserSettingsStore.save(context, updated)
                    UserAgentSpoofer.apply(activeTab?.session, profile, reload = true)
                    Toast.makeText(context, "User-Agent: ${profile.label}", Toast.LENGTH_SHORT).show()
                },
                onDismiss = { showUserAgentPicker = false }
            )
        }

        if (showCustomSearchDialog) {
            CustomSearchEnginesDialog(
                engines = customSearchEngines,
                onSaveList = { updatedList ->
                    customSearchEngines = updatedList
                    CustomSearchEngineStore.save(context, updatedList)
                },
                onDismiss = { showCustomSearchDialog = false }
            )
        }

        if (showClearDataDialog) {
            ClearBrowsingDataDialog(
                onClearHistory = {
                    history = HistoryStore.clear(context)
                    Toast.makeText(context, "Browsing history cleared", Toast.LENGTH_SHORT).show()
                },
                onClearCaches = {
                    GeckoCacheController.clearAllCaches(runtime) {
                        Toast.makeText(context, "Cached images & files cleared", Toast.LENGTH_SHORT).show()
                    }
                },
                onClearAllData = {
                    history = HistoryStore.clear(context)
                    tabs.forEach {
                        runCatching { it.session?.close() }
                        TabThumbnailCache.remove(it.id)
                    }
                    tabs = emptyList()
                    splitViewState = SplitViewReducer.closeSplit()
                    createTab()
                    GeckoCacheController.nukeAllBrowsingData(runtime) {
                        Toast.makeText(context, "All browsing data cleared", Toast.LENGTH_SHORT).show()
                    }
                },
                onClearCookiesAndSiteData = {
                    val flags = StorageController.ClearFlags.COOKIES or
                        StorageController.ClearFlags.DOM_STORAGES
                    runtime.storageController.clearData(flags).accept(
                        {
                            Toast.makeText(context, "Cookies & site data cleared", Toast.LENGTH_SHORT).show()
                        },
                        {
                            Toast.makeText(context, "Cookies & site data cleared", Toast.LENGTH_SHORT).show()
                        }
                    )
                },
                onCloseAllTabs = {
                    tabs.forEach {
                        runCatching { it.session?.close() }
                        TabThumbnailCache.remove(it.id)
                    }
                    tabs = emptyList()
                    splitViewState = SplitViewReducer.closeSplit()
                    createTab()
                    Toast.makeText(context, "All open tabs closed", Toast.LENGTH_SHORT).show()
                },
                onClearHistoryRange = { range ->
                    val maxAge = range.maxAgeMs
                    if (maxAge == null) {
                        history = HistoryStore.clear(context)
                        Toast.makeText(context, "Browsing history cleared", Toast.LENGTH_SHORT).show()
                    } else {
                        val cutoff = System.currentTimeMillis() - maxAge
                        HistoryStore.load(context)
                            .filter { it.visitedAt >= cutoff }
                            .forEach { HistoryStore.remove(context, it.url) }
                        history = HistoryStore.load(context)
                        Toast.makeText(
                            context,
                            "Cleared history (${range.label.lowercase()})",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onDismiss = { showClearDataDialog = false }
            )
        }

        if (showOfflinePages) {
            OfflinePagesDialog(
                snapshots = offlineSnapshots,
                onOpenSnapshot = { file ->
                    coroutineScope.launch(Dispatchers.IO) {
                        val html = runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
                        val article = html?.let { ReaderModeExtractor.extractFromHtml(file.nameWithoutExtension, it) }
                        withContext(Dispatchers.Main) {
                            if (article != null) {
                                activeArticle = article
                            } else {
                                navigateTo("file://${file.absolutePath}")
                            }
                        }
                    }
                },
                onDeleteSnapshot = { file ->
                    WebArchiveSaver.deleteSnapshot(file)
                    offlineSnapshots = WebArchiveSaver.listSavedSnapshots(context)
                },
                onDismiss = { showOfflinePages = false }
            )
        }

        // Creation Dialog (Workspace or Container)
        if (createDialog != null) {
            AlertDialog(
                onDismissRequest = { createDialog = null },
                containerColor = Panel,
                title = {
                    Text(if (createDialog == "workspace") "New workspace" else "New container", color = SoulColors.Text)
                },
                text = {
                    Column {
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            label = { Text("Name") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = SoulColors.Text,
                                unfocusedTextColor = SoulColors.Text,
                                cursorColor = Lavender,
                                focusedBorderColor = Lavender,
                                unfocusedBorderColor = SoulColors.Border,
                                focusedLabelColor = Lavender,
                                unfocusedLabelColor = Muted
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (createDialog == "container") {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = newContainerPrivate,
                                    onCheckedChange = { newContainerPrivate = it }
                                )
                                Column {
                                    Text("Private container", fontSize = 14.sp, color = SoulColors.Text)
                                    Text(
                                        "Excludes tabs and history from persistent storage",
                                        color = Muted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (newName.isNotBlank()) {
                                if (createDialog == "workspace") {
                                    val item = BrowserWorkspace(
                                        name = newName.trim(),
                                        containerId = activeContainer.id
                                    )
                                    workspaces = workspaces + item
                                    SoulStore.saveWorkspaces(context, workspaces)
                                    switchWorkspace(item)
                                } else {
                                    val palette = listOf(0xFFFFB86B, 0xFF8BD5CA, 0xFFC6A0F6, 0xFFED8796)
                                    val item = BrowserContainer(
                                        name = newName.trim(),
                                        color = palette[containers.size % palette.size],
                                        isPrivate = newContainerPrivate
                                    )
                                    containers = containers + item
                                    activeContainer = item
                                    SoulStore.saveContainers(context, containers)
                                    createTab(containerOverride = item)
                                }
                            }
                            createDialog = null
                        }
                    ) {
                        Text("Create", color = Lavender)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { createDialog = null }) { Text("Cancel", color = Muted) }
                }
            )
        }

        if (pendingPinAction != null) {
            AppLockPinVerifyDialog(
                onVerify = { pin -> AppLockPinStore.verifyPin(context, pin) },
                onSuccess = {
                    val act = pendingPinAction
                    pendingPinAction = null
                    act?.invoke()
                },
                onDismiss = {
                    pendingPinAction = null
                    Toast.makeText(context, "Private space authentication cancelled", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}
