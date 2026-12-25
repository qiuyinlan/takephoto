package com.localalbum.camera

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ContentValues
import android.content.ComponentName
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshots.SnapshotStateList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.Job
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.IntOffset
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.preload.DefaultPreloadManager
import androidx.media3.exoplayer.source.preload.TargetPreloadStatusControl
import androidx.media3.ui.PlayerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.concurrent.Executor
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.roundToInt

private val Ink = Color(0xFF18313B)
private val Moss = Color(0xFF137A6B)
private val Mint = Color(0xFFDDF5EC)
private val Lime = Color(0xFFFFD166)
private val Sky = Color(0xFFDDF2FA)
private val Paper = Color(0xFFF8FCFD)
private val Muted = Color(0xFF607782)
private val BadgeGreen = Color(0xFF18A783)
private fun Modifier.bubbleSurface(baseColor: Color): Modifier = drawBehind {
    val radius = 15.dp.toPx()
    val bounds = size
    val shapePath = Path().apply {
        addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, bounds.width, bounds.height, androidx.compose.ui.geometry.CornerRadius(radius)))
    }
    drawRoundRect(Color.Black.copy(alpha = .055f), topLeft = Offset(0f, 2.dp.toPx()), cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius))
    drawRoundRect(Color.Black.copy(alpha = .035f), topLeft = Offset(0f, 3.5.dp.toPx()), cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius))
    drawRoundRect(baseColor, cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius))
    drawRoundRect(Color(0xFFDCE8EB).copy(alpha = .8f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()))
    clipPath(shapePath) {
        drawRect(Brush.linearGradient(listOf(Color.White.copy(alpha = .44f), baseColor.copy(alpha = .04f), Color.Black.copy(alpha = .035f)), start = Offset(0f, 0f), end = Offset(bounds.width, bounds.height)))
        val shadeRadius = minOf(bounds.width, bounds.height) * .42f
        drawCircle(Brush.radialGradient(listOf(Color(0xFF78B9AE).copy(alpha = .08f), Color.Transparent), radius = shadeRadius), radius = shadeRadius, center = Offset(0f, bounds.height * .5f))
        drawCircle(Brush.radialGradient(listOf(Color(0xFF78B9AE).copy(alpha = .08f), Color.Transparent), radius = shadeRadius), radius = shadeRadius, center = Offset(bounds.width, bounds.height * .5f))
        val glowRadius = minOf(bounds.width, bounds.height) * .34f
        drawOval(Brush.radialGradient(listOf(Color.White.copy(alpha = .72f), Color.White.copy(alpha = .16f), Color.Transparent), radius = glowRadius), topLeft = Offset(bounds.width - glowRadius * 1.5f, -glowRadius * .42f), size = androidx.compose.ui.geometry.Size(glowRadius * 1.7f, glowRadius * .9f))
        drawOval(Brush.radialGradient(listOf(Color.White.copy(alpha = .36f), Color.Transparent), radius = glowRadius), topLeft = Offset(-glowRadius * .45f, bounds.height - glowRadius * .52f), size = androidx.compose.ui.geometry.Size(glowRadius * 1.4f, glowRadius * .72f))
    }
}

internal data class Category(val name: String, val folderUri: String? = null)
private data class ImportFolder(val name: String, val uri: Uri, val imageCount: Int)
private data class PhotoItem(val uri: Uri, val name: String, val sourceKey: String? = null, val dateMillis: Long = 0L, val sizeBytes: Long = 0L)
private data class VideoItem(val uri: Uri, val name: String, val durationMillis: Long, val dateMillis: Long, val sizeBytes: Long = 0L, val sourceKey: String? = null)
private data class PendingVideoMove(val video: VideoItem, val target: Category)
private enum class VideoMoveResult { MOVED, NEEDS_CONFIRMATION, FAILED }
private data class MediaStorage(
    val photoCount: Int = 0,
    val videoCount: Int = 0,
    val photoBytes: Long = 0L,
    val videoBytes: Long = 0L,
)

private fun <T> List<T>.orderedByUris(uris: List<String>?, uriOf: (T) -> Uri): List<T> {
    if (uris == null) return emptyList()
    val byUri = associateBy { uriOf(it).toString() }
    return uris.mapNotNull(byUri::get)
}

private sealed interface UndoableStage {
    val organizedAmount: Int
    val origin: AppScreen
    val gameMode: Boolean
    val groupUris: List<String>?
    val previewUri: String?
    val previewWasOpen: Boolean
    data class Photos(
        val items: List<PhotoItem>,
        val reviewedItems: List<PhotoItem>,
        override val origin: AppScreen,
        val staged: Boolean = true,
        val categoryName: String? = null,
        override val gameMode: Boolean = false,
        override val groupUris: List<String>? = null,
        override val previewUri: String? = null,
        override val previewWasOpen: Boolean = false,
    ) : UndoableStage {
        override val organizedAmount: Int = reviewedItems.size
    }
    data class Video(
        val item: VideoItem,
        override val organizedAmount: Int,
        override val origin: AppScreen,
        val staged: Boolean = true,
        override val groupUris: List<String>? = null,
        override val previewUri: String? = null,
    ) : UndoableStage {
        override val gameMode: Boolean = false
        override val previewWasOpen: Boolean = false
    }
}

private fun PhotoItem.belongsTo(category: Category): Boolean =
    sourceKey == (category.folderUri ?: "DCIM/${category.name}")

private enum class AppScreen { HOME, MORE, MEMBERSHIP, CATEGORY, ORGANIZE, TRASH, IMPORT, VIDEOS, VIDEO_TRASH, IDEAS }

private const val MODE_RANDOM = "\u968f\u673a\u6574\u7406"
private const val MODE_MONTH = "\u6309\u6708\u4efd\u6574\u7406"
private const val MODE_ALL = "\u5168\u90e8\u6574\u7406"
private const val MONTH_FORMAT = "yyyy\u5e74MM\u6708"

private fun currentWeekKey(): String =
    LocalDate.now().with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString()

private fun PhotoItem.isInWeek(weekKey: String): Boolean {
    val start = LocalDate.parse(weekKey).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val end = LocalDate.parse(weekKey).plusDays(7).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    return dateMillis in start until end
}

private object WeeklyOrganizerStore {
    private const val PREFS = "weekly_photo_organizer"

    fun isComplete(context: Context, weekKey: String): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("complete_$weekKey", false)

    fun reset(context: Context, weekKey: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("complete_$weekKey", false)
            .remove("pending_$weekKey")
            .apply()
    }

    fun finish(context: Context, weekKey: String, pendingUris: Set<String>): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit()
            .putStringSet("pending_$weekKey", pendingUris)
            .putBoolean("complete_$weekKey", pendingUris.isEmpty())
            .apply()
        return pendingUris.isEmpty()
    }

    fun resolve(context: Context, weekKey: String, uris: Collection<String>): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val key = "pending_$weekKey"
        val storedPending = prefs.getStringSet(key, null) ?: return false
        if (prefs.getBoolean("complete_$weekKey", false)) return false
        val pending = storedPending.toMutableSet()
        val changed = pending.removeAll(uris.toSet())
        val complete = changed && pending.isEmpty()
        prefs.edit().putStringSet(key, pending).putBoolean("complete_$weekKey", complete).apply()
        return complete
    }
}

class MainActivity : ComponentActivity() {
    var widgetLaunch by mutableStateOf<Intent?>(null)
        private set

    fun consumeWidgetLaunch(): Intent? = widgetLaunch.also { widgetLaunch = null }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetLaunch = intent
        window.statusBarColor = android.graphics.Color.rgb(248, 252, 253)
        window.navigationBarColor = android.graphics.Color.rgb(248, 252, 253)
        window.decorView.systemUiVisibility =
            android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Moss,
                onPrimary = Color.White,
                background = Paper,
                surface = Color.White,
                onSurface = Ink,
                secondaryContainer = Mint,
            )) {
                AlbumCameraApp()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        widgetLaunch = intent
    }
}

@Composable
private fun AlbumCameraApp() {
    val context = LocalContext.current
    val screenScope = rememberCoroutineScope()
    var categories by remember { mutableStateOf(CategoryStore.load(context)) }
    var selectedCategory by rememberSaveable { mutableStateOf(categories.firstOrNull()?.name ?: "日常") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showFreeImportNotice by remember { mutableStateOf(false) }
    var categoryLimitMessage by remember { mutableStateOf<String?>(null) }
    var cameraChoiceCategory by remember { mutableStateOf<Category?>(null) }
    var cameraAppOptions by remember { mutableStateOf<List<ResolveInfo>>(emptyList()) }
    var pendingWidgetCategoryId by remember { mutableStateOf<Int?>(null) }
    var cameraOpen by rememberSaveable { mutableStateOf(false) }
    var screen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
    var ideas by remember { mutableStateOf(emptyList<IdeaNote>()) }
    var quickNoteVisible by remember { mutableStateOf(false) }
    val organizeTapAt = remember { mutableStateOf(0L) }
    fun beginOrganizeTap(): Boolean {
        val now = System.currentTimeMillis()
        if (now - organizeTapAt.value < 700L) return false
        organizeTapAt.value = now
        return true
    }
    LaunchedEffect(Unit) {
        ideas = withContext(Dispatchers.IO) { IdeaStore.load(context) }
    }
    LaunchedEffect(quickNoteVisible) {
        if (quickNoteVisible) ideas = withContext(Dispatchers.IO) { IdeaStore.load(context) }
    }
    var serverVerifiedMembership by remember { mutableStateOf(MembershipTokenStore.isEntitlementActive(context)) }
    var availableUpdate by remember { mutableStateOf<AppUpdate?>(null) }
    var downloadedUpdate by remember { mutableStateOf<java.io.File?>(null) }
    var updateDialogVisible by remember { mutableStateOf(false) }
    var updateBusy by remember { mutableStateOf(false) }
    var updateMessage by remember { mutableStateOf<String?>(null) }
    var organizeGameMode by rememberSaveable { mutableStateOf(false) }
    var organizeWeeklyMode by rememberSaveable { mutableStateOf(false) }
    var weeklyInputVersion by remember { mutableStateOf(0) }
    val activeWeekKey = currentWeekKey()
    var weeklyComplete by remember { mutableStateOf(WeeklyOrganizerStore.isComplete(context, activeWeekKey)) }
    var showWeeklyCompleteDialog by remember { mutableStateOf(false) }
    var weeklySessionStagedUris by remember { mutableStateOf<Set<String>>(emptySet()) }
    var previewCategory by remember { mutableStateOf<Category?>(null) }
    var trashCategory by remember { mutableStateOf<Category?>(null) }
    var trashReturnScreen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
    var restorePhotoGroupUris by remember { mutableStateOf<List<String>?>(null) }
    var restorePhotoViewerUri by remember { mutableStateOf<String?>(null) }
    var restorePhotoPreviewOpen by remember { mutableStateOf(false) }
    var undoRestoreVersion by remember { mutableStateOf(0) }
    var restoreVideoGroupUris by remember { mutableStateOf<List<String>?>(null) }
    var restoreVideoViewerUri by remember { mutableStateOf<String?>(null) }
    var organizeSessionGroupUris by remember { mutableStateOf<List<String>?>(null) }
    var organizeGameSessionGroupUris by remember { mutableStateOf<List<String>?>(null) }
    var videoSessionGroupUris by remember { mutableStateOf<List<String>?>(null) }
    var organizePhotos by remember { mutableStateOf<List<PhotoItem>>(emptyList()) }
    var trash by remember { mutableStateOf<List<PhotoItem>>(emptyList()) }
    var videos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var videoTrash by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var organizedPhotoToday by remember { mutableStateOf(StatsStore.photoToday(context)) }
    var organizedVideoToday by remember { mutableStateOf(StatsStore.videoToday(context)) }
    var organizedPhotoTotal by remember { mutableStateOf(StatsStore.photoTotal(context)) }
    var organizedVideoTotal by remember { mutableStateOf(StatsStore.videoTotal(context)) }
    var deletedCount by remember { mutableStateOf(StatsStore.deleted(context)) }
    var deletedPhotoCount by remember { mutableStateOf(StatsStore.deletedPhoto(context)) }
    var deletedVideoCount by remember { mutableStateOf(StatsStore.deletedVideo(context)) }
    var clearedBytes by remember { mutableStateOf(StatsStore.deletedBytes(context)) }
    var reviewedPhotoKeys by remember { mutableStateOf(ReviewedStore.photos(context)) }
    var reviewedVideoKeys by remember { mutableStateOf(ReviewedStore.videos(context)) }
    var dailyPhotoUsed by remember { mutableStateOf(DailyUsageStore.displayedPhotoCount(context)) }
    var dailyVideoUsed by remember { mutableStateOf(DailyUsageStore.count(context, photoUsage = false)) }
    var showRoundCompleteDialog by remember { mutableStateOf(false) }
    var loadingOrganize by remember { mutableStateOf(false) }
    var photoCatalog by remember { mutableStateOf<List<PhotoItem>?>(null) }
    var videoCatalog by remember { mutableStateOf<List<VideoItem>?>(null) }
    var mediaStorage by remember { mutableStateOf(MediaStorage()) }
    var mediaCatalogLoading by remember { mutableStateOf(false) }
    var mediaChangeToken by remember { mutableStateOf(0) }
    var openOrganizerWhenLoaded by remember { mutableStateOf(false) }
    var pendingPreview by remember { mutableStateOf<Category?>(null) }
    var pendingOrganize by remember { mutableStateOf(false) }
    var pendingWidgetOrganizerAction by remember { mutableStateOf<String?>(null) }
    var pendingCategoryName by remember { mutableStateOf("") }
    var pendingDeleteCategory by remember { mutableStateOf<Category?>(null) }
    var importFolders by remember { mutableStateOf<List<ImportFolder>>(emptyList()) }
    var importSelected by remember { mutableStateOf<Set<Uri>>(emptySet()) }
    var pendingSystemDelete by remember { mutableStateOf<List<PhotoItem>>(emptyList()) }
    var pendingVideoDelete by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var pendingVideoMove by remember { mutableStateOf<PendingVideoMove?>(null) }
    val undoableStages = remember { mutableStateListOf<UndoableStage>() }
    val activity = context as? MainActivity
    val lifecycleOwner = LocalLifecycleOwner.current
    val updateClient = remember { AppUpdateClient(context, BuildConfig.APP_UPDATE_MANIFEST_URL) }
    fun openMembership() { screen = AppScreen.MEMBERSHIP }
    fun requireCachedMembership(onAuthorized: () -> Unit) {
        serverVerifiedMembership = MembershipTokenStore.isEntitlementActive(context)
        if (serverVerifiedMembership) onAuthorized() else openMembership()
    }
    LaunchedEffect(Unit) {
        while (true) {
            serverVerifiedMembership = MembershipTokenStore.isEntitlementActive(context)
            delay(60_000)
        }
    }
    fun checkAppUpdate(manual: Boolean) {
        if (updateBusy) return
        updateBusy = true
        screenScope.launch {
            runCatching { updateClient.check() }
                .onSuccess { result ->
                    when (result) {
                        UpdateCheckResult.NotConfigured -> if (manual) updateMessage = "更新服务地址尚未配置"
                        UpdateCheckResult.UpToDate -> if (manual) updateMessage = "当前已是最新版本"
                        is UpdateCheckResult.Available -> {
                            availableUpdate = result.update
                            downloadedUpdate = null
                            updateMessage = "发现新版本 ${result.update.versionName}"
                            updateDialogVisible = true
                        }
                    }
                }
                .onFailure { error ->
                    if (manual) updateMessage = (error as? AppUpdateException)?.message ?: "检查更新失败，请稍后重试"
                }
            updateBusy = false
        }
    }
    fun downloadAndInstallUpdate() {
        val update = availableUpdate ?: return
        if (updateBusy) return
        updateBusy = true
        screenScope.launch {
            runCatching {
                downloadedUpdate?.takeIf { it.exists() } ?: updateClient.download(update).also { downloadedUpdate = it }
            }.onSuccess { apk ->
                if (!canInstallUnknownApps(context)) {
                    updateMessage = "请允许本应用安装未知应用，然后再次点击安装"
                    openUnknownAppsSettings(context)
                } else {
                    runCatching { launchUpdateInstaller(context, apk) }
                        .onFailure { updateMessage = (it as? AppUpdateException)?.message ?: "无法打开系统安装程序" }
                }
            }.onFailure { error ->
                updateMessage = (error as? AppUpdateException)?.message ?: "更新下载失败，请稍后重试"
            }
            updateBusy = false
        }
    }
    LaunchedEffect(Unit) { checkAppUpdate(manual = false) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                dailyPhotoUsed = DailyUsageStore.displayedPhotoCount(context)
                dailyVideoUsed = DailyUsageStore.count(context, photoUsage = false)
                serverVerifiedMembership = MembershipTokenStore.isEntitlementActive(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(activity?.widgetLaunch) {
        val launch = activity?.consumeWidgetLaunch() ?: return@LaunchedEffect
        if (launch.getStringExtra(CategoryCaptureWidget.ACTION_EXTRA) != null ||
            launch.getStringExtra(OrganizerWidgetActions.EXTRA) != null
        ) {
            screen = AppScreen.MEMBERSHIP
            return@LaunchedEffect
        }
        val widgetId = launch.getIntExtra(CategoryCaptureWidget.WIDGET_ID_EXTRA, AppWidgetManager.INVALID_APPWIDGET_ID)
        when (launch.getStringExtra(CategoryCaptureWidget.ACTION_EXTRA)) {
            CategoryCaptureWidget.ACTION_SELECT_CATEGORY -> {
                val savedName = if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) CategoryCaptureWidget.savedCategory(context, widgetId) else null
                val category = categories.firstOrNull { it.name == savedName }
                if (category != null) {
                    selectedCategory = category.name
                    screen = AppScreen.HOME
                    cameraOpen = true
                    CategoryCaptureWidget.confirmCategory(context, widgetId, category.name)
                    CategoryCaptureWidget.updateAll(context)
                } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    pendingWidgetCategoryId = widgetId
                }
            }
            CategoryCaptureWidget.ACTION_CAPTURE -> {
                val savedName = if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) CategoryCaptureWidget.savedCategory(context, widgetId) else null
                val requestedName = savedName ?: launch.getStringExtra(CategoryCaptureWidget.CATEGORY_EXTRA)
                val category = categories.firstOrNull { it.name == requestedName }
                if (category == null && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    pendingWidgetCategoryId = widgetId
                } else if (category != null) {
                    selectedCategory = category.name
                    screen = AppScreen.HOME
                    cameraOpen = true
                }
            }
        }
        pendingWidgetOrganizerAction = launch.getStringExtra(OrganizerWidgetActions.EXTRA)
    }
    var externalCaptureOutput by remember { mutableStateOf<Uri?>(null) }
    val externalCameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val output = externalCaptureOutput
        if (result.resultCode != android.app.Activity.RESULT_OK && output != null) {
            runCatching {
                if (DocumentsContract.isDocumentUri(context, output)) DocumentsContract.deleteDocument(context.contentResolver, output)
                else context.contentResolver.delete(output, null, null)
            }
        }
        externalCaptureOutput = null
        mediaChangeToken++
    }
    var pendingVideoReview by remember { mutableStateOf(false) }
    fun recordOrganized(amount: Int, video: Boolean = false) {
        if (amount != 0) {
            StatsStore.addOrganized(context, amount, video)
            if (video) {
                organizedVideoTotal = (organizedVideoTotal + amount).coerceAtLeast(0)
                organizedVideoToday = (organizedVideoToday + amount).coerceAtLeast(0)
            } else {
                organizedPhotoTotal = (organizedPhotoTotal + amount).coerceAtLeast(0)
                organizedPhotoToday = (organizedPhotoToday + amount).coerceAtLeast(0)
            }
        }
    }
    fun recordDeleted(amount: Int, bytes: Long = 0L, video: Boolean = false) {
        if (amount > 0) {
            StatsStore.addDeleted(context, amount, video)
            deletedCount += amount
            if (video) deletedVideoCount += amount else deletedPhotoCount += amount
        }
        if (bytes > 0L) {
            StatsStore.addDeletedBytes(context, bytes)
            clearedBytes += bytes
        }
    }
    fun markPhotosReviewed(items: Collection<PhotoItem>): List<PhotoItem> {
        val newItems = items.filter { it.uri.toString() !in reviewedPhotoKeys }
        if (newItems.isEmpty()) return emptyList()
        newItems.forEach { ReviewedStore.markPhoto(context, it.uri) }
        reviewedPhotoKeys = reviewedPhotoKeys + newItems.map { it.uri.toString() }
        recordOrganized(newItems.size)
        return newItems
    }
    fun recordDisplayedPhotoGroup(amount: Int) {
        if (amount <= 0 || serverVerifiedMembership) return
        DailyUsageStore.addDisplayedPhotos(context, amount)
        dailyPhotoUsed = DailyUsageStore.displayedPhotoCount(context)
    }
    fun markVideoReviewed(item: VideoItem): Boolean {
        val key = item.uri.toString()
        if (key in reviewedVideoKeys) return false
        ReviewedStore.markVideo(context, item.uri)
        DailyUsageStore.mark(context, item.uri, photoUsage = false)
        dailyVideoUsed = DailyUsageStore.count(context, photoUsage = false)
        reviewedVideoKeys = reviewedVideoKeys + key
        recordOrganized(1, video = true)
        return true
    }
    fun undoLastStage() {
        val action = undoableStages.removeLastOrNull() ?: return
        screen = action.origin
        when (action) {
            is UndoableStage.Photos -> {
                if (action.staged) trash = trash.filterNot { item -> action.items.any { it.uri == item.uri } }
                weeklySessionStagedUris = weeklySessionStagedUris - action.items.map { it.uri.toString() }.toSet()
                if (action.origin == AppScreen.CATEGORY) {
                    previewCategory = categories.firstOrNull { it.name == action.categoryName } ?: previewCategory
                    restorePhotoViewerUri = action.previewUri
                } else if (action.origin == AppScreen.ORGANIZE) {
                    restorePhotoGroupUris = action.groupUris ?: action.items.map { it.uri.toString() }
                    if (action.gameMode) organizeGameSessionGroupUris = restorePhotoGroupUris
                    else organizeSessionGroupUris = restorePhotoGroupUris
                    restorePhotoViewerUri = action.previewUri
                    organizeGameMode = action.gameMode
                    restorePhotoPreviewOpen = action.previewWasOpen
                }
                if (action.reviewedItems.isNotEmpty()) {
                    action.reviewedItems.forEach { ReviewedStore.unmarkPhoto(context, it.uri) }
                    reviewedPhotoKeys = reviewedPhotoKeys - action.reviewedItems.map { it.uri.toString() }.toSet()
                }
                recordOrganized(-action.organizedAmount)
            }
            is UndoableStage.Video -> {
                if (action.staged) videoTrash = videoTrash.filterNot { it.uri == action.item.uri }
                restoreVideoGroupUris = action.groupUris ?: listOf(action.item.uri.toString())
                videoSessionGroupUris = restoreVideoGroupUris
                restoreVideoViewerUri = action.previewUri
                if (action.organizedAmount > 0) {
                    ReviewedStore.unmarkVideo(context, action.item.uri)
                    DailyUsageStore.unmark(context, action.item.uri, photoUsage = false)
                    dailyVideoUsed = DailyUsageStore.count(context, photoUsage = false)
                    reviewedVideoKeys = reviewedVideoKeys - action.item.uri.toString()
                }
                recordOrganized(-action.organizedAmount, video = true)
            }
        }
        if (action.origin == AppScreen.ORGANIZE || action.origin == AppScreen.VIDEOS) undoRestoreVersion++
    }
    fun clearUndoSession() {
        undoableStages.clear()
        restorePhotoGroupUris = null
        restorePhotoViewerUri = null
        restorePhotoPreviewOpen = false
    }
    fun invalidateUndoFor(items: Collection<PhotoItem>) {
        val uris = items.mapTo(HashSet()) { it.uri }
        undoableStages.removeAll { action ->
            action is UndoableStage.Photos && action.items.any { it.uri in uris }
        }
    }
    fun resolveWeeklyTrash(items: Collection<PhotoItem>) {
        val uris = items.map { it.uri.toString() }
        weeklySessionStagedUris = weeklySessionStagedUris - uris.toSet()
        if (WeeklyOrganizerStore.resolve(context, activeWeekKey, uris)) {
            weeklyComplete = true
            showWeeklyCompleteDialog = true
        }
    }
    val deleteRequest = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            invalidateUndoFor(pendingSystemDelete)
            trash = trash.filterNot { item -> pendingSystemDelete.any { it.uri == item.uri } }
            recordDeleted(pendingSystemDelete.size, pendingSystemDelete.sumOf { it.sizeBytes })
            resolveWeeklyTrash(pendingSystemDelete)
            Toast.makeText(context, "照片已删除", Toast.LENGTH_SHORT).show()
        }
        pendingSystemDelete = emptyList()
    }
    val videoDeleteRequest = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val deletedUris = pendingVideoDelete.mapTo(HashSet()) { it.uri }
            undoableStages.removeAll { action -> action is UndoableStage.Video && action.item.uri in deletedUris }
            videos = videos.filterNot { item -> pendingVideoDelete.any { it.uri == item.uri } }
            videoTrash = videoTrash.filterNot { item -> pendingVideoDelete.any { it.uri == item.uri } }
            recordDeleted(pendingVideoDelete.size, pendingVideoDelete.sumOf { it.sizeBytes }, video = true)
            Toast.makeText(context, "视频已删除", Toast.LENGTH_SHORT).show()
        }
        pendingVideoDelete = emptyList()
    }
    val videoMoveRequest = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val move = pendingVideoMove
        if (move != null) {
            val moved = result.resultCode == android.app.Activity.RESULT_OK && runCatching {
                moveVideoToCategory(context, move.video, move.target)
            }.getOrDefault(false)
            if (moved) {
                videos = videos.filterNot { it.uri == move.video.uri }
                videoCatalog = videoCatalog?.filterNot { it.uri == move.video.uri }
                markVideoReviewed(move.video)
                Toast.makeText(context, "\u89c6\u9891\u5df2\u79fb\u52a8\u5230${move.target.name}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "\u89c6\u9891\u4fdd\u7559\u5728\u539f\u5206\u7c7b", Toast.LENGTH_SHORT).show()
            }
            pendingVideoMove = null
        }
    }
    val photoPermission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE
    val videoPermission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_EXTERNAL_STORAGE
    suspend fun refreshMediaCatalog() {
        val canReadPhotos = ContextCompat.checkSelfPermission(context, photoPermission) == PackageManager.PERMISSION_GRANTED
        val canReadVideos = ContextCompat.checkSelfPermission(context, videoPermission) == PackageManager.PERMISSION_GRANTED
        if (!canReadPhotos && !canReadVideos) {
            photoCatalog = null
            videoCatalog = null
            mediaStorage = MediaStorage()
            mediaCatalogLoading = false
            return
        }
        mediaCatalogLoading = true
        try {
            coroutineScope {
                val photos = async(Dispatchers.IO) {
                    if (canReadPhotos) queryAllPhotos(context, categories) else emptyList()
                }
                val loadedVideos = async(Dispatchers.IO) {
                    if (canReadVideos) queryAllVideos(context) else emptyList()
                }
                val loadedPhotos = photos.await()
                val loadedVideoList = loadedVideos.await()
                photoCatalog = if (canReadPhotos) loadedPhotos else null
                videoCatalog = if (canReadVideos) loadedVideoList else null
                mediaStorage = MediaStorage(
                    photoCount = loadedPhotos.size,
                    videoCount = loadedVideoList.size,
                    photoBytes = loadedPhotos.sumOf { it.sizeBytes },
                    videoBytes = loadedVideoList.sumOf { it.sizeBytes },
                )
            }
        } finally {
            mediaCatalogLoading = false
        }
    }

    DisposableEffect(context) {
        val handler = Handler(Looper.getMainLooper())
        val observer = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                mediaChangeToken++
            }
        }
        context.contentResolver.registerContentObserver(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true, observer)
        context.contentResolver.registerContentObserver(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true, observer)
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }

    LaunchedEffect(categories, mediaChangeToken) {
        if (mediaChangeToken > 0) delay(300)
        refreshMediaCatalog()
        if (openOrganizerWhenLoaded && photoCatalog != null) {
            val loaded = photoCatalog.orEmpty()
                .filter { !organizeWeeklyMode || it.isInWeek(activeWeekKey) }
                .filterNot { it.uri.toString() in reviewedPhotoKeys }
            organizePhotos = loaded
            if (organizeWeeklyMode) weeklyComplete = loaded.isEmpty()
            screen = AppScreen.ORGANIZE
            loadingOrganize = false
            openOrganizerWhenLoaded = false
        }
    }

    LaunchedEffect(photoCatalog, videoCatalog, reviewedPhotoKeys, reviewedVideoKeys) {
        val photos = photoCatalog ?: return@LaunchedEffect
        val loadedVideos = videoCatalog ?: return@LaunchedEffect
        val hasMedia = photos.isNotEmpty() || loadedVideos.isNotEmpty()
        val allReviewed = photos.all { it.uri.toString() in reviewedPhotoKeys } &&
            loadedVideos.all { it.uri.toString() in reviewedVideoKeys }
        if (hasMedia && allReviewed && !organizeWeeklyMode && !ReviewedStore.roundCompleteAnnounced(context)) {
            ReviewedStore.setRoundCompleteAnnounced(context, true)
            showRoundCompleteDialog = true
        }
    }

    val videoPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && pendingVideoReview) {
            screenScope.launch {
                refreshMediaCatalog()
                videos = videoCatalog.orEmpty().filterNot { it.uri.toString() in reviewedVideoKeys }
                screen = AppScreen.VIDEOS
            }
        } else if (!granted) {
            Toast.makeText(context, "需要视频读取权限才能整理手机视频", Toast.LENGTH_LONG).show()
        }
        pendingVideoReview = false
    }
    val photoPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && pendingPreview != null) {
            previewCategory = pendingPreview
            screen = AppScreen.CATEGORY
        } else if (granted && pendingOrganize) {
            loadingOrganize = true
            screenScope.launch {
                runCatching {
                    refreshMediaCatalog()
                    photoCatalog.orEmpty()
                }
                    .onSuccess {
                        val loaded = it.filter { photo -> !organizeWeeklyMode || photo.isInWeek(activeWeekKey) }
                            .filterNot { photo -> photo.uri.toString() in reviewedPhotoKeys }
                        organizePhotos = loaded
                        if (organizeWeeklyMode) weeklyComplete = loaded.isEmpty()
                        screen = AppScreen.ORGANIZE
                    }
                    .onFailure { Toast.makeText(context, "读取照片失败，请稍后重试", Toast.LENGTH_LONG).show() }
                loadingOrganize = false
            }
        }
        pendingPreview = null
        pendingOrganize = false
    }
    LaunchedEffect(pendingWidgetOrganizerAction) {
        when (pendingWidgetOrganizerAction) {
            OrganizerWidgetActions.PHOTOS, OrganizerWidgetActions.GAME -> {
                organizeWeeklyMode = false
                val gameMode = pendingWidgetOrganizerAction == OrganizerWidgetActions.GAME
                organizeGameMode = gameMode
                restorePhotoGroupUris = null
                organizeSessionGroupUris = null
                organizeGameSessionGroupUris = null
                if (ContextCompat.checkSelfPermission(context, photoPermission) != PackageManager.PERMISSION_GRANTED) {
                    pendingOrganize = true
                    photoPermissionLauncher.launch(photoPermission)
                } else {
                    val cachedPhotos = photoCatalog
                    if (cachedPhotos != null && !mediaCatalogLoading) {
                        organizePhotos = cachedPhotos.filterNot { it.uri.toString() in reviewedPhotoKeys }
                        screen = AppScreen.ORGANIZE
                    } else if (mediaCatalogLoading) {
                        openOrganizerWhenLoaded = true
                        loadingOrganize = true
                    } else {
                        screenScope.launch {
                            loadingOrganize = true
                            runCatching {
                                refreshMediaCatalog()
                                photoCatalog.orEmpty()
                            }.onSuccess {
                                organizePhotos = it.filterNot { photo -> photo.uri.toString() in reviewedPhotoKeys }
                                screen = AppScreen.ORGANIZE
                            }.onFailure {
                                Toast.makeText(context, "读取照片失败，请稍后重试", Toast.LENGTH_LONG).show()
                            }
                            loadingOrganize = false
                        }
                    }
                }
            }
            OrganizerWidgetActions.VIDEOS -> {
                restoreVideoGroupUris = null
                if (ContextCompat.checkSelfPermission(context, videoPermission) != PackageManager.PERMISSION_GRANTED) {
                    pendingVideoReview = true
                    videoPermissionLauncher.launch(videoPermission)
                } else {
                    screenScope.launch {
                        refreshMediaCatalog()
                        videos = videoCatalog.orEmpty().filterNot { it.uri.toString() in reviewedVideoKeys }
                        screen = AppScreen.VIDEOS
                    }
                }
            }
        }
        pendingWidgetOrganizerAction = null
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        val name = safeFolderName(pendingCategoryName).ifBlank { uri?.let { folderDisplayName(context, it) }.orEmpty() }
        if (uri != null && name.isNotBlank() && categories.none { it.name == name }) {
            if (canAddCategories(categories.size, 1, serverVerifiedMembership)) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                }
                categories = categories + Category(name, uri.toString())
                selectedCategory = name
                CategoryStore.save(context, categories)
            } else {
                categoryLimitMessage = "免费用户最多建立 3 个拍照文件夹。请删除一个分类或开通会员。"
            }
        }
        showCreateDialog = false
    }
    val picturesPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
            importFolders = queryPictureFolders(context, uri)
            importSelected = emptySet()
            screen = AppScreen.IMPORT
        }
    }

    LaunchedEffect(categories) {
        if (categories.isNotEmpty() && categories.none { it.name == selectedCategory }) selectedCategory = categories.first().name
    }

    if (quickNoteVisible) {
        IdeaEditDialog(
            title = "记一条灵感",
            initial = "",
            onDismiss = { quickNoteVisible = false },
            onConfirm = { text ->
                quickNoteVisible = false
                screenScope.launch {
                    val saved = withContext(Dispatchers.IO) {
                        val updated = IdeaStore.load(context) + IdeaNote(IdeaStore.newId(), text, System.currentTimeMillis())
                        IdeaStore.save(context, updated)
                        updated
                    }
                    ideas = saved
                    showActionFeedback(context, "已记录，共 ${saved.size} 条")
                }
            },
        )
    }

    if (cameraOpen) {
        CameraScreen(
            category = categories.firstOrNull { it.name == selectedCategory } ?: Category(selectedCategory),
            onBack = { cameraOpen = false },
            onCategoryChange = { selectedCategory = it },
            categories = categories,
        )
    } else {
        val trashedPhotoUris = remember(trash) { trash.mapTo(HashSet()) { it.uri } }
        val trashedVideoUris = remember(videoTrash) { videoTrash.mapTo(HashSet()) { it.uri } }
        AnimatedContent(
            targetState = screen,
            transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
            label = "main_screen_transition",
        ) { targetScreen ->
        when (targetScreen) {
        AppScreen.HOME -> HomeScreen(
            categories = categories,
            selectedCategory = selectedCategory,
            dailyPhotoUsed = dailyPhotoUsed,
            dailyVideoUsed = dailyVideoUsed,
            membershipActive = serverVerifiedMembership,
            trashCount = trash.size,
            videoTrashCount = videoTrash.size,
            organizeLoading = loadingOrganize,
            weeklyPhotoCount = remember(photoCatalog, activeWeekKey, reviewedPhotoKeys) {
                photoCatalog.orEmpty().count { it.isInWeek(activeWeekKey) && it.uri.toString() !in reviewedPhotoKeys }
            },
            onMore = { screen = AppScreen.MORE },
            onSelect = { category ->
                selectedCategory = category.name
                if (category.folderUri == null && ContextCompat.checkSelfPermission(context, photoPermission) != PackageManager.PERMISSION_GRANTED) {
                    pendingPreview = category
                    photoPermissionLauncher.launch(photoPermission)
                } else {
                    previewCategory = category
                    screen = AppScreen.CATEGORY
                }
            },
            onAdd = {
                if (categories.size < 3) showCreateDialog = true
                else requireCachedMembership { showCreateDialog = true }
            },
            onDelete = { name -> pendingDeleteCategory = categories.firstOrNull { it.name == name } },
            onShoot = { screen = AppScreen.HOME; cameraOpen = true },
            onShootCategory = { category -> selectedCategory = category.name; screen = AppScreen.HOME; cameraOpen = true },
            onOrganize = organize@{
                if (!beginOrganizeTap()) return@organize
                if (!serverVerifiedMembership && dailyPhotoUsed >= 100) {
                    openMembership()
                } else {
                organizeWeeklyMode = false
                organizeGameMode = false
                restorePhotoGroupUris = null
                organizeSessionGroupUris = null
                organizeGameSessionGroupUris = null
                if (loadingOrganize) {
                    Toast.makeText(context, "正在读取照片，请稍候", Toast.LENGTH_SHORT).show()
                } else if (ContextCompat.checkSelfPermission(context, photoPermission) != PackageManager.PERMISSION_GRANTED) {
                    pendingOrganize = true
                    photoPermissionLauncher.launch(photoPermission)
                } else {
                    val cachedPhotos = photoCatalog
                    if (cachedPhotos != null && !mediaCatalogLoading) {
                        loadingOrganize = true
                        screenScope.launch {
                            organizePhotos = withContext(Dispatchers.Default) {
                                cachedPhotos.filterNot { it.uri.toString() in reviewedPhotoKeys }
                            }
                            screen = AppScreen.ORGANIZE
                            loadingOrganize = false
                        }
                    } else if (mediaCatalogLoading) {
                        openOrganizerWhenLoaded = true
                        loadingOrganize = true
                        Toast.makeText(context, "正在准备照片列表…", Toast.LENGTH_SHORT).show()
                    } else {
                        loadingOrganize = true
                        screenScope.launch {
                            runCatching {
                                refreshMediaCatalog()
                                photoCatalog.orEmpty()
                            }.onSuccess {
                                organizePhotos = it.filterNot { photo -> photo.uri.toString() in reviewedPhotoKeys }
                                screen = AppScreen.ORGANIZE
                            }.onFailure {
                                Toast.makeText(context, "读取照片失败，请稍后重试", Toast.LENGTH_LONG).show()
                            }
                            loadingOrganize = false
                        }
                    }
                }
                }
            },
            onOrganizeWeek = organizeWeek@{
                if (!beginOrganizeTap()) return@organizeWeek
                requireCachedMembership {
                clearUndoSession()
                organizeWeeklyMode = true
                organizeGameMode = false
                restorePhotoGroupUris = null
                organizeSessionGroupUris = null
                weeklyComplete = false
                weeklySessionStagedUris = emptySet()
                organizeGameSessionGroupUris = null
                if (loadingOrganize) {
                    Toast.makeText(context, "正在读取照片，请稍候", Toast.LENGTH_SHORT).show()
                } else if (ContextCompat.checkSelfPermission(context, photoPermission) != PackageManager.PERMISSION_GRANTED) {
                    pendingOrganize = true
                    photoPermissionLauncher.launch(photoPermission)
                } else {
                    val cachedPhotos = photoCatalog
                    if (cachedPhotos != null && !mediaCatalogLoading) {
                        loadingOrganize = true
                        screenScope.launch {
                            val loaded = withContext(Dispatchers.Default) {
                                cachedPhotos.filter { it.isInWeek(activeWeekKey) && it.uri.toString() !in reviewedPhotoKeys }
                            }
                            organizePhotos = loaded
                            weeklyComplete = loaded.isEmpty()
                            screen = AppScreen.ORGANIZE
                            loadingOrganize = false
                        }
                    } else if (mediaCatalogLoading) {
                        openOrganizerWhenLoaded = true
                        loadingOrganize = true
                    } else {
                        loadingOrganize = true
                        screenScope.launch {
                            runCatching {
                                refreshMediaCatalog()
                                photoCatalog.orEmpty()
                            }.onSuccess { loaded ->
                                val weeklyPhotos = loaded.filter { it.isInWeek(activeWeekKey) && it.uri.toString() !in reviewedPhotoKeys }
                                organizePhotos = weeklyPhotos
                                weeklyComplete = weeklyPhotos.isEmpty()
                                screen = AppScreen.ORGANIZE
                            }.onFailure {
                                Toast.makeText(context, "读取照片失败，请稍后重试", Toast.LENGTH_LONG).show()
                            }
                            loadingOrganize = false
                        }
                    }
                }
                }
            },
            onTrash = { trashCategory = null; trashReturnScreen = AppScreen.HOME; screen = AppScreen.TRASH },
            onImport = {
                if (serverVerifiedMembership) picturesPicker.launch(null)
                else showFreeImportNotice = true
            },
            onVideos = {
                if (!serverVerifiedMembership && dailyVideoUsed >= 20) {
                    openMembership()
                } else {
                restoreVideoGroupUris = null
                if (ContextCompat.checkSelfPermission(context, videoPermission) == PackageManager.PERMISSION_GRANTED) {
                    val cachedVideos = videoCatalog
                    if (cachedVideos != null && !mediaCatalogLoading) {
                        videos = cachedVideos.filterNot { it.uri.toString() in reviewedVideoKeys }
                        screen = AppScreen.VIDEOS
                    } else if (mediaCatalogLoading) {
                        Toast.makeText(context, "正在读取视频，请稍后重试", Toast.LENGTH_SHORT).show()
                    } else {
                        screenScope.launch {
                            refreshMediaCatalog()
                            videos = videoCatalog.orEmpty().filterNot { it.uri.toString() in reviewedVideoKeys }
                            screen = AppScreen.VIDEOS
                        }
                    }
                } else {
                    pendingVideoReview = true
                    videoPermissionLauncher.launch(videoPermission)
                }
                }
            },
            onVideoTrash = { trashCategory = null; trashReturnScreen = AppScreen.HOME; screen = AppScreen.VIDEO_TRASH },
            onIdeas = { screen = AppScreen.IDEAS },
            ideaCount = ideas.size,
        )
        AppScreen.MORE -> MoreScreen(
            photoToday = organizedPhotoToday,
            videoToday = organizedVideoToday,
            photoTotal = organizedPhotoTotal,
            videoTotal = organizedVideoTotal,
            deletedCount = deletedCount,
            deletedPhoto = deletedPhotoCount,
            deletedVideo = deletedVideoCount,
            clearedBytes = clearedBytes,
            storage = mediaStorage,
            onHome = { screen = AppScreen.HOME },
            onMembership = ::openMembership,
            onCheckUpdates = { checkAppUpdate(manual = true) },
            updateBusy = updateBusy,
            updateMessage = updateMessage,
        )
        AppScreen.IDEAS -> IdeasScreen(
            onBack = { screen = AppScreen.HOME },
        )
        AppScreen.MEMBERSHIP -> MembershipScreen(
            onBack = { screen = AppScreen.HOME },
            onVerifiedEntitlement = { serverVerifiedMembership = it },
        )
        AppScreen.CATEGORY -> previewCategory?.let { category ->
            CategoryPhotosScreen(
                category = category,
                categories = categories,
                stagedPhotos = trash.filter { it.belongsTo(category) },
                canUndo = undoableStages.isNotEmpty(),
                onUndo = ::undoLastStage,
                onBack = { screen = AppScreen.HOME },
                onShoot = { selectedCategory = category.name; screen = AppScreen.HOME; cameraOpen = true },
            onStageDelete = { photos, previewUri, previewWasOpen, group ->
                    undoableStages.add(UndoableStage.Photos(photos, emptyList(), AppScreen.CATEGORY, categoryName = category.name, groupUris = group.map { it.uri.toString() }, previewUri = previewUri?.toString(), previewWasOpen = previewWasOpen))
                    trash = (trash + photos).distinctBy { it.uri }
                },
                restoreViewerUri = restorePhotoViewerUri,
            onRestoreViewerHandled = { restorePhotoGroupUris = null; restorePhotoViewerUri = null; restorePhotoPreviewOpen = false },
                onTrash = { trashCategory = category; trashReturnScreen = AppScreen.CATEGORY; screen = AppScreen.TRASH },
                onQuickNote = { quickNoteVisible = true },
            )
        }
        AppScreen.ORGANIZE -> OrganizePhotosScreen(
            photos = organizePhotos.filter { photo ->
                photo.uri !in trashedPhotoUris &&
                    (photo.uri.toString() !in reviewedPhotoKeys || restorePhotoGroupUris?.contains(photo.uri.toString()) == true)
            }.let { if (serverVerifiedMembership || organizeWeeklyMode) it else it.take((100 - dailyPhotoUsed).coerceAtLeast(0)) },
            categories = categories,
            initialGroupUris = restorePhotoGroupUris ?: organizeSessionGroupUris,
            gameSessionGroupUris = organizeGameSessionGroupUris,
            onBack = { screen = AppScreen.HOME },
            onStageDelete = { photos, previewUri, previewWasOpen, group ->
                organizeSessionGroupUris = group.map { it.uri.toString() }
                undoableStages.add(UndoableStage.Photos(
                    photos,
                    markPhotosReviewed(photos),
                    AppScreen.ORGANIZE,
                    gameMode = organizeGameMode,
                    groupUris = group.map { it.uri.toString() },
                    previewUri = previewUri?.toString(),
                    previewWasOpen = previewWasOpen,
                ))
                trash = (trash + photos).distinctBy { it.uri }
                if (organizeWeeklyMode) weeklySessionStagedUris = weeklySessionStagedUris + photos.map { it.uri.toString() }
            },
            onKeepPhoto = { photo, group, previewWasOpen ->
                val groupUris = group.map { it.uri.toString() }
                if (organizeGameMode) organizeGameSessionGroupUris = groupUris
                else organizeSessionGroupUris = groupUris
                undoableStages.add(UndoableStage.Photos(
                    items = listOf(photo),
                    reviewedItems = markPhotosReviewed(listOf(photo)),
                    origin = AppScreen.ORGANIZE,
                    staged = false,
                    gameMode = organizeGameMode,
                    groupUris = group.map { it.uri.toString() },
                    previewUri = if (previewWasOpen) photo.uri.toString() else null,
                    previewWasOpen = previewWasOpen,
                ))
            },
            onGameStageDelete = { photos, batch, previewUri, previewWasOpen ->
                organizeGameSessionGroupUris = batch.map { it.uri.toString() }
                undoableStages.add(UndoableStage.Photos(
                    photos,
                    markPhotosReviewed(photos),
                    AppScreen.ORGANIZE,
                    gameMode = true,
                    groupUris = batch.map { it.uri.toString() },
                    previewUri = previewUri?.toString(),
                    previewWasOpen = previewWasOpen,
                ))
                trash = (trash + photos).distinctBy { it.uri }
            },
            onUndo = ::undoLastStage,
            canUndo = undoableStages.isNotEmpty(),
            gameMode = organizeGameMode,
            onGameModeChange = { organizeGameMode = it },
            onRequireMembership = ::openMembership,
            membershipActive = serverVerifiedMembership,
            onGroupChanged = { group ->
                val uris = group.map { it.uri.toString() }
                if (organizeGameMode) organizeGameSessionGroupUris = uris
                else organizeSessionGroupUris = uris
            },
            onGroupPresented = ::recordDisplayedPhotoGroup,
            restoreVersion = undoRestoreVersion,
            restoreViewerUri = restorePhotoViewerUri,
            onRestoreViewerHandled = { restorePhotoGroupUris = null; restorePhotoViewerUri = null; restorePhotoPreviewOpen = false },
            onSeen = ::markPhotosReviewed,
            onTrash = { group ->
                restorePhotoGroupUris = group.map { it.uri.toString() }.takeIf { it.isNotEmpty() }
                trashCategory = null
                trashReturnScreen = AppScreen.ORGANIZE
                screen = AppScreen.TRASH
            },
            trashCount = trash.size,
            weeklyMode = organizeWeeklyMode,
            inputVersion = weeklyInputVersion,
            weeklyComplete = weeklyComplete,
            onRestartWeekly = {
                WeeklyOrganizerStore.reset(context, activeWeekKey)
                val remaining = photoCatalog.orEmpty().filter { photo ->
                    photo.isInWeek(activeWeekKey) && photo.uri !in trashedPhotoUris
                }
                remaining.forEach { ReviewedStore.unmarkPhoto(context, it.uri) }
                reviewedPhotoKeys = reviewedPhotoKeys - remaining.map { it.uri.toString() }.toSet()
                weeklyComplete = false
                weeklySessionStagedUris = emptySet()
                organizePhotos = remaining
                weeklyInputVersion++
            },
            onWeeklyComplete = {
                weeklyComplete = WeeklyOrganizerStore.finish(context, activeWeekKey, weeklySessionStagedUris)
                if (weeklyComplete) showWeeklyCompleteDialog = true
                weeklySessionStagedUris = emptySet()
                trashCategory = null
                trashReturnScreen = AppScreen.HOME
                screen = AppScreen.TRASH
            },
            onQuickNote = { quickNoteVisible = true },
            restorePreviewOpen = restorePhotoPreviewOpen,
        )
        AppScreen.TRASH -> TrashScreen(
            photos = trashCategory?.let { category -> trash.filter { it.belongsTo(category) } } ?: trash,
            categoryName = trashCategory?.name,
            onBack = { screen = trashReturnScreen; trashCategory = null },
            onRestore = { restored ->
                trash = trash.filterNot { item -> restored.any { it.uri == item.uri } }
                val restoredUris = restored.mapTo(HashSet()) { it.uri }
                val matchingActions = undoableStages.withIndex().filter { (_, entry) ->
                    entry is UndoableStage.Photos && entry.items.any { it.uri in restoredUris }
                }
                val unreviewedUris = mutableSetOf<String>()
                matchingActions.asReversed().forEach { indexed ->
                    val action = indexed.value as UndoableStage.Photos
                    val restoredItems = action.items.filter { it.uri in restoredUris }
                    val reviewedItems = action.reviewedItems.filter { it.uri in restoredUris }
                    reviewedItems.forEach { ReviewedStore.unmarkPhoto(context, it.uri) }
                    unreviewedUris += reviewedItems.map { it.uri.toString() }
                    recordOrganized(-reviewedItems.size)
                    val remainingItems = action.items.filterNot { it.uri in restoredUris }
                    if (remainingItems.isEmpty()) {
                        undoableStages.removeAt(indexed.index)
                    } else {
                        undoableStages[indexed.index] = action.copy(
                            items = remainingItems,
                            reviewedItems = action.reviewedItems.filterNot { it.uri in restoredUris },
                        )
                    }
                }
                reviewedPhotoKeys = reviewedPhotoKeys - unreviewedUris
                matchingActions.asReversed().firstOrNull { it.value.origin == AppScreen.ORGANIZE }?.let { indexed ->
                    val action = indexed.value as UndoableStage.Photos
                    restorePhotoGroupUris = action.groupUris
                    organizeGameMode = action.gameMode
                    if (action.gameMode) organizeGameSessionGroupUris = restorePhotoGroupUris
                    else organizeSessionGroupUris = restorePhotoGroupUris
                }
                if (trashReturnScreen == AppScreen.ORGANIZE && restorePhotoGroupUris == null) {
                    restorePhotoGroupUris = restored.map { it.uri.toString() }
                }
                restorePhotoViewerUri = null
                restorePhotoPreviewOpen = false
                undoRestoreVersion++
                resolveWeeklyTrash(restored)
                screen = trashReturnScreen
                trashCategory = null
            },
            onDelete = { deleted ->
                val mediaPhotos = if (Build.VERSION.SDK_INT >= 30) deleted.filter { isMediaStorePhoto(context, it) } else emptyList()
                val documentPhotos = deleted.filterNot { it in mediaPhotos }
                val removedDocuments = documentPhotos.filter { deletePhoto(context, it) }
                if (removedDocuments.isNotEmpty()) {
                    invalidateUndoFor(removedDocuments)
                    trash = trash.filterNot { item -> removedDocuments.any { it.uri == item.uri } }
                    recordDeleted(removedDocuments.size, removedDocuments.sumOf { it.sizeBytes })
                    resolveWeeklyTrash(removedDocuments)
                }
                if (removedDocuments.size < documentPhotos.size) {
                    Toast.makeText(context, "部分文件无法删除，仍保留在暂存区", Toast.LENGTH_LONG).show()
                }
                if (mediaPhotos.isNotEmpty()) {
                    runCatching {
                        val request = MediaStore.createDeleteRequest(context.contentResolver, mediaPhotos.map { it.uri })
                        pendingSystemDelete = mediaPhotos
                        deleteRequest.launch(androidx.activity.result.IntentSenderRequest.Builder(request.intentSender).build())
                    }.onFailure {
                        pendingSystemDelete = emptyList()
                        Toast.makeText(context, "系统未能发起删除确认，照片仍保留在暂存区", Toast.LENGTH_LONG).show()
                    }
                }
            },
            onNextGroup = if (trashReturnScreen == AppScreen.ORGANIZE) {
                {
                    organizeSessionGroupUris = null
                    organizeGameSessionGroupUris = null
                    restorePhotoGroupUris = null
                    restorePhotoViewerUri = null
                    restorePhotoPreviewOpen = false
                    trashCategory = null
                    screen = AppScreen.ORGANIZE
                }
            } else null,
        )
        AppScreen.IMPORT -> ImportFoldersScreen(
            folders = importFolders,
            selected = importSelected,
            onBack = { screen = AppScreen.HOME },
            onToggle = { folder -> importSelected = if (folder.uri in importSelected) importSelected - folder.uri else importSelected + folder.uri },
            onSelectAll = { importSelected = if (importSelected.size == importFolders.size) emptySet() else importFolders.map { it.uri }.toSet() },
            onImport = {
                val existing = categories.map { it.name }.toSet()
                val additions = importFolders.filter { it.uri in importSelected && it.name !in existing }
                    .distinctBy { it.name }
                    .map { Category(it.name, it.uri.toString()) }
                if (!canAddCategories(categories.size, additions.size, serverVerifiedMembership)) {
                    val available = (3 - categories.size).coerceAtLeast(0)
                    categoryLimitMessage = "免费用户最多建立 3 个拍照文件夹。当前还能导入 $available 个，本次选择 ${additions.size} 个，导入失败；请减少选择或开通会员。"
                } else {
                    if (additions.isNotEmpty()) {
                    categories = (categories + additions).distinctBy { it.name }
                    CategoryStore.save(context, categories)
                    }
                    Toast.makeText(context, "已导入 ${additions.size} 个文件夹", Toast.LENGTH_SHORT).show()
                    screen = AppScreen.HOME
                }
            },
        )
        AppScreen.VIDEOS -> VideoOrganizerScreen(
            videos = videos.filter { item ->
                item.uri !in trashedVideoUris &&
                    (item.uri.toString() !in reviewedVideoKeys || restoreVideoGroupUris?.contains(item.uri.toString()) == true)
            }.let { if (serverVerifiedMembership) it else it.take((20 - dailyVideoUsed).coerceAtLeast(0)) },
            categories = categories,
            initialGroupUris = restoreVideoGroupUris ?: videoSessionGroupUris,
            stagedCount = videoTrash.size,
            canUndo = undoableStages.isNotEmpty(),
            onBack = { restoreVideoGroupUris = null; screen = AppScreen.HOME },
            onTrash = { group ->
                restoreVideoGroupUris = group.map { it.uri.toString() }.takeIf { it.isNotEmpty() }
                trashCategory = null
                trashReturnScreen = AppScreen.VIDEOS
                screen = AppScreen.VIDEO_TRASH
            },
            onStageDelete = { video, group ->
                videoSessionGroupUris = group.map { it.uri.toString() }
                undoableStages.add(UndoableStage.Video(video, if (markVideoReviewed(video)) 1 else 0, AppScreen.VIDEOS, staged = true, groupUris = group.map { it.uri.toString() }, previewUri = video.uri.toString()))
                videoTrash = (videoTrash + video).distinctBy { it.uri }
            },
            onUndo = ::undoLastStage,
            restoreVersion = undoRestoreVersion,
            restoreViewerUri = restoreVideoViewerUri,
            onRestoreViewerHandled = { restoreVideoGroupUris = null; restoreVideoViewerUri = null },
            onGroupChanged = { group -> videoSessionGroupUris = group.map { it.uri.toString() } },
            onKeep = { video, group ->
                videoSessionGroupUris = group.map { it.uri.toString() }
                undoableStages.add(UndoableStage.Video(video, if (markVideoReviewed(video)) 1 else 0, AppScreen.VIDEOS, staged = false, groupUris = group.map { it.uri.toString() }, previewUri = video.uri.toString()))
            },
            onMove = { video, target ->
                val targetFolder = mediaStoreTarget(target)
                val sourceVolume = runCatching { MediaStore.getVolumeName(video.uri) }.getOrNull()
                val alreadyInTarget = targetFolder != null && sourceVolume.equals(targetFolder.volumeName, ignoreCase = true) && video.sourceKey?.trim('/') == targetFolder.relativePath.trim('/')
                if (targetFolder == null && target.folderUri == null) {
                    Toast.makeText(context, "\u5206\u7c7b\u4fdd\u5b58\u4f4d\u7f6e\u65e0\u6548\uff0c\u89c6\u9891\u4ecd\u4fdd\u7559\u5728\u539f\u4f4d\u7f6e", Toast.LENGTH_SHORT).show()
                    VideoMoveResult.FAILED
                } else if (alreadyInTarget) {
                    videos = videos.filterNot { it.uri == video.uri }
                    videoCatalog = videoCatalog?.filterNot { it.uri == video.uri }
                    markVideoReviewed(video)
                    VideoMoveResult.MOVED
                } else if (pendingVideoMove != null) {
                    VideoMoveResult.FAILED
                } else {
                    val pending = PendingVideoMove(video, target)
                    fun requestVideoWritePermission(): VideoMoveResult {
                        pendingVideoMove = pending
                        return runCatching {
                            val request = MediaStore.createWriteRequest(context.contentResolver, listOf(video.uri))
                            videoMoveRequest.launch(androidx.activity.result.IntentSenderRequest.Builder(request.intentSender).build())
                            VideoMoveResult.NEEDS_CONFIRMATION
                        }.getOrElse {
                            pendingVideoMove = null
                            VideoMoveResult.FAILED
                        }
                    }
                    if (Build.VERSION.SDK_INT >= 30) {
                        try {
                            if (moveVideoToCategory(context, video, target)) {
                                videos = videos.filterNot { it.uri == video.uri }
                                videoCatalog = videoCatalog?.filterNot { it.uri == video.uri }
                                markVideoReviewed(video)
                                VideoMoveResult.MOVED
                            } else requestVideoWritePermission()
                        } catch (_: SecurityException) {
                            requestVideoWritePermission()
                        }
                    } else {
                        try {
                            if (moveVideoToCategory(context, video, target)) {
                                videos = videos.filterNot { it.uri == video.uri }
                                videoCatalog = videoCatalog?.filterNot { it.uri == video.uri }
                                markVideoReviewed(video)
                                VideoMoveResult.MOVED
                            } else VideoMoveResult.FAILED
                        } catch (error: android.app.RecoverableSecurityException) {
                            pendingVideoMove = pending
                            videoMoveRequest.launch(androidx.activity.result.IntentSenderRequest.Builder(error.userAction.actionIntent.intentSender).build())
                            VideoMoveResult.NEEDS_CONFIRMATION
                        } catch (_: SecurityException) {
                            VideoMoveResult.FAILED
                        }
                    }
                }
            },
            onRequireMembership = ::openMembership,
            membershipActive = serverVerifiedMembership,
            onQuickNote = { quickNoteVisible = true },
        )
        AppScreen.VIDEO_TRASH -> VideoTrashScreen(
            videos = videoTrash,
            onBack = { screen = trashReturnScreen },
            onRestore = { restored ->
                videoTrash = videoTrash.filterNot { item -> restored.any { it.uri == item.uri } }
                val restoredUris = restored.mapTo(HashSet()) { it.uri }
                val matchingActions = undoableStages.withIndex().filter { (_, action) ->
                    action is UndoableStage.Video && action.item.uri in restoredUris
                }
                matchingActions.forEach { indexed ->
                    val action = indexed.value as UndoableStage.Video
                    if (action.organizedAmount > 0) {
                        ReviewedStore.unmarkVideo(context, action.item.uri)
                        reviewedVideoKeys = reviewedVideoKeys - action.item.uri.toString()
                        recordOrganized(-action.organizedAmount, video = true)
                    }
                    undoableStages.remove(action)
                    restoreVideoGroupUris = action.groupUris
                    videoSessionGroupUris = action.groupUris
                }
                restoreVideoViewerUri = null
                screen = trashReturnScreen
            },
            onDelete = { deleted ->
                if (Build.VERSION.SDK_INT >= 30 && deleted.isNotEmpty()) {
                    runCatching {
                        val request = MediaStore.createDeleteRequest(context.contentResolver, deleted.map { it.uri })
                        pendingVideoDelete = deleted
                        videoDeleteRequest.launch(androidx.activity.result.IntentSenderRequest.Builder(request.intentSender).build())
                    }.onFailure {
                        pendingVideoDelete = emptyList()
                        Toast.makeText(context, "系统未能发起删除确认，视频仍保留在暂存区", Toast.LENGTH_LONG).show()
                    }
                } else {
                    val removed = deleted.filter { runCatching { context.contentResolver.delete(it.uri, null, null) > 0 }.getOrDefault(false) }
                    val removedUris = removed.mapTo(HashSet()) { it.uri }
                    undoableStages.removeAll { action -> action is UndoableStage.Video && action.item.uri in removedUris }
                    videos = videos.filterNot { item -> removed.any { it.uri == item.uri } }
                    videoTrash = videoTrash.filterNot { item -> removed.any { it.uri == item.uri } }
                    recordDeleted(removed.size, removed.sumOf { it.sizeBytes }, video = true)
                    if (removed.size < deleted.size) Toast.makeText(context, "部分视频删除失败，仍保留在暂存区", Toast.LENGTH_LONG).show()
                }
            },
            onNextGroup = if (trashReturnScreen == AppScreen.VIDEOS) {
                {
                    videoSessionGroupUris = null
                    restoreVideoGroupUris = null
                    restoreVideoViewerUri = null
                    screen = AppScreen.VIDEOS
                }
            } else null,
        )
    }
        }
    }

    if (showCreateDialog) {
        CreateCategoryDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { rawName ->
                val name = safeFolderName(rawName)
                if (name.isNotBlank() && categories.none { it.name == name }) {
                    if (canAddCategories(categories.size, 1, serverVerifiedMembership)) {
                        categories = categories + Category(name)
                        selectedCategory = name
                        CategoryStore.save(context, categories)
                    } else {
                        categoryLimitMessage = "免费用户最多建立 3 个拍照文件夹。请删除一个分类或开通会员。"
                    }
                }
                showCreateDialog = false
            },
            onPickFolder = { name ->
                if (canAddCategories(categories.size, 1, serverVerifiedMembership)) {
                    pendingCategoryName = name
                    folderPicker.launch(null)
                } else {
                    showCreateDialog = false
                    categoryLimitMessage = "免费用户最多建立 3 个拍照文件夹。请删除一个分类或开通会员。"
                }
            },
        )
    }
    if (showFreeImportNotice) {
        val available = (3 - categories.size).coerceAtLeast(0)
        AlertDialog(
            onDismissRequest = { showFreeImportNotice = false },
            title = { Text("免费文件夹上限") },
            text = { Text("免费用户最多建立 3 个拍照文件夹。当前还能导入 $available 个；如果选择的新增文件夹超过名额，本次导入会失败。") },
            confirmButton = {
                TextButton(onClick = { showFreeImportNotice = false; picturesPicker.launch(null) }) { Text("继续选择") }
            },
            dismissButton = { TextButton(onClick = { showFreeImportNotice = false }) { Text("取消") } },
        )
    }
    categoryLimitMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { categoryLimitMessage = null },
            title = { Text("无法添加文件夹") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { categoryLimitMessage = null }) { Text("知道了") } },
        )
    }
    pendingWidgetCategoryId?.let { widgetId ->
        AlertDialog(
            onDismissRequest = { pendingWidgetCategoryId = null },
            title = { Text(context.getString(R.string.widget_choose_category)) },
            text = {
                Column {
                    categories.forEach { category ->
                        TextButton(
                            onClick = {
                                CategoryCaptureWidget.confirmCategory(context, widgetId, category.name)
                                CategoryCaptureWidget.updateAll(context)
                                selectedCategory = category.name
                                pendingWidgetCategoryId = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(category.name, color = Ink)
                                Text(category.displayLocation(), style = MaterialTheme.typography.labelSmall, color = Muted)
                            }
                        }
                    }
                    if (categories.isEmpty()) {
                        TextButton(onClick = { pendingWidgetCategoryId = null; showCreateDialog = true }) {
                            Text("创建分类")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pendingWidgetCategoryId = null }) { Text(context.getString(R.string.camera_choice_cancel)) } },
        )
    }
    cameraChoiceCategory?.let { category ->
        val cameraOptions = cameraAppOptions.distinctBy { "${it.activityInfo.packageName}/${it.activityInfo.name}" }
        AlertDialog(
            onDismissRequest = { cameraChoiceCategory = null },
            title = { Text(context.getString(R.string.camera_choice_title)) },
            text = {
                Column {
                    TextButton(
                        onClick = {
                            selectedCategory = category.name
                            screen = AppScreen.HOME
                            cameraOpen = true
                            cameraChoiceCategory = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(context.getString(R.string.camera_choice_internal)) }
                    cameraOptions.forEach { option ->
                        TextButton(
                            onClick = {
                                val output = createExternalCameraOutput(context, category)
                                if (output == null) {
                                    Toast.makeText(context, "无法为此分类准备照片保存位置", Toast.LENGTH_LONG).show()
                                } else {
                                    val info = option.activityInfo
                                    val capture = Intent("android.media.action.IMAGE_CAPTURE").apply {
                                        component = ComponentName(info.packageName, info.name)
                                        putExtra(MediaStore.EXTRA_OUTPUT, output)
                                        clipData = ClipData.newRawUri("photo", output)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                                    }
                                    externalCaptureOutput = output
                                    cameraChoiceCategory = null
                                    runCatching { externalCameraLauncher.launch(capture) }.onFailure {
                                        externalCaptureOutput = null
                                        deleteExternalCameraOutput(context, output)
                                        Toast.makeText(context, "无法打开所选相机", Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(option.loadLabel(context.packageManager).toString()) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { cameraChoiceCategory = null }) { Text(context.getString(R.string.camera_choice_cancel)) } },
        )
    }
    pendingDeleteCategory?.let { category ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCategory = null },
            title = { Text("删除分类？") },
            text = { Text("请选择删除方式。只删除分类会保留照片；删除分类和照片会把该分类中的图片放入系统回收站/删除位置。") },
            confirmButton = {
                Row {
                    TextButton(onClick = {
                        queryPhotos(context, category).forEach { deletePhoto(context, it) }
                        categories = categories.filterNot { it.name == category.name }
                        CategoryStore.save(context, categories)
                        pendingDeleteCategory = null
                    }) { Text("分类和照片") }
                    TextButton(onClick = {
                        categories = categories.filterNot { it.name == category.name }
                        CategoryStore.save(context, categories)
                        pendingDeleteCategory = null
                    }) { Text("只删分类") }
                }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteCategory = null }) { Text("取消") } },
        )
    }
    if (showRoundCompleteDialog) {
        AlertDialog(
            onDismissRequest = {
                ReviewedStore.setRoundCompleteAnnounced(context, true)
                showRoundCompleteDialog = false
            },
            title = { Text("这一轮整理完成") },
            text = { Text("手机里的照片和视频都已经整理过一遍了，是否要再次整理？") },
            confirmButton = {
                TextButton(onClick = {
                    ReviewedStore.clearReviewed(context)
                    reviewedPhotoKeys = emptySet()
                    reviewedVideoKeys = emptySet()
                    screen = AppScreen.HOME
                    showRoundCompleteDialog = false
                }) { Text("再次整理") }
            },
            dismissButton = {
                TextButton(onClick = { showRoundCompleteDialog = false }) { Text("稍后") }
            },
        )
    }
    if (showWeeklyCompleteDialog) {
        AlertDialog(
            onDismissRequest = { showWeeklyCompleteDialog = false },
            title = { Text("本周照片整理完成") },
            text = { Text("恭喜你，已经整理好本周照片了。") },
            confirmButton = {
                TextButton(onClick = { showWeeklyCompleteDialog = false }) { Text("知道了") }
            },
        )
    }
    if (updateDialogVisible && availableUpdate != null) {
        val update = availableUpdate!!
        AlertDialog(
            onDismissRequest = { if (!updateBusy) updateDialogVisible = false },
            title = { Text("发现新版本 ${update.versionName}") },
            text = {
                Column {
                    Text("版本 ${update.versionCode}，下载后会校验文件和应用签名，再由 Android 安装器确认安装。")
                    updateMessage?.takeIf { downloadedUpdate != null }?.let { Text(it, color = Muted, modifier = Modifier.padding(top = 8.dp)) }
                    if (updateBusy) CircularProgressIndicator(color = Moss, modifier = Modifier.padding(top = 12.dp))
                }
            },
            confirmButton = {
                TextButton(onClick = ::downloadAndInstallUpdate, enabled = !updateBusy) {
                    Text(if (downloadedUpdate != null) "立即安装" else "下载并安装")
                }
            },
            dismissButton = {
                TextButton(onClick = { updateDialogVisible = false }, enabled = !updateBusy) { Text("稍后") }
            },
        )
    }
}

private fun Modifier.pressFeedback(): Modifier = composed {
    val pressed = remember { mutableStateOf(false) }
    val scale = animateFloatAsState(if (pressed.value) 0.97f else 1f, tween(110), label = "press_scale")
    pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            pressed.value = true
            try {
                do {
                    val event = awaitPointerEvent(PointerEventPass.Final)
                } while (event.changes.any { it.pressed })
            } finally {
                pressed.value = false
            }
        }
    }.graphicsLayer { scaleX = scale.value; scaleY = scale.value }
}

@Composable
private fun Modifier.buttonFeedback(interactionSource: MutableInteractionSource, tint: Color): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .965f else 1f, tween(110), label = "button_scale")
    val elevation by animateDpAsState(if (pressed) 1.dp else 5.dp, tween(140), label = "button_elevation")
    val shadowAlpha by animateFloatAsState(if (pressed) .04f else .13f, tween(140), label = "button_shadow_alpha")
    return this
        .shadow(
            elevation = elevation,
            shape = RoundedCornerShape(15.dp),
            ambientColor = tint.copy(alpha = shadowAlpha * .45f),
            spotColor = tint.copy(alpha = shadowAlpha),
        )
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationY = if (pressed) 1.5.dp.toPx() else 0f
        }
}

private fun showActionFeedback(context: Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}

private fun sharePhoto(context: Context, photo: PhotoItem) {
    val resolver = context.contentResolver
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = resolver.getType(photo.uri) ?: "image/*"
        putExtra(Intent.EXTRA_STREAM, photo.uri)
        clipData = ClipData.newUri(resolver, photo.name, photo.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { context.startActivity(Intent.createChooser(shareIntent, "分享照片")) }
        .onFailure { Toast.makeText(context, "无法分享这张照片", Toast.LENGTH_SHORT).show() }
}

private fun shareVideo(context: Context, video: VideoItem) {
    val resolver = context.contentResolver
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = resolver.getType(video.uri) ?: "video/*"
        putExtra(Intent.EXTRA_STREAM, video.uri)
        clipData = ClipData.newUri(resolver, video.name, video.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { context.startActivity(Intent.createChooser(shareIntent, "分享视频")) }
        .onFailure { Toast.makeText(context, "无法分享这个视频", Toast.LENGTH_SHORT).show() }
}

@Composable
private fun CountBadge(count: Int, modifier: Modifier = Modifier) {
    Surface(color = BadgeGreen, shape = CircleShape, modifier = modifier.size(18.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Text(count.coerceAtMost(99).toString(), style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun CountBadgeIconButton(count: Int, contentDescription: String, onClick: () -> Unit) {
    Box(Modifier.size(48.dp)) {
        IconButton(onClick = onClick, modifier = Modifier.fillMaxSize()) {
            Icon(Icons.Filled.DeleteOutline, contentDescription = contentDescription, tint = Moss)
        }
        CountBadge(count, Modifier.align(Alignment.TopEnd))
    }
}

@Composable
private fun BatchCountSelector(
    label: String,
    countText: String,
    unit: String,
    onCountTextChange: (String) -> Unit,
) {
    val count = countText.toIntOrNull()?.coerceIn(1, 500) ?: 20
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Muted, modifier = Modifier.weight(1f))
        Surface(color = Color.White, shape = RoundedCornerShape(12.dp), modifier = Modifier.border(1.dp, Mint, RoundedCornerShape(12.dp))) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onCountTextChange((count - 1).coerceAtLeast(1).toString()) }, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.Filled.Remove, contentDescription = "减少数量", tint = Moss, modifier = Modifier.size(18.dp))
                }
                BasicTextField(
                    value = countText,
                    onValueChange = { onCountTextChange(it.filter(Char::isDigit).take(3)) },
                    singleLine = true,
                    modifier = Modifier.width(48.dp),
                    textStyle = MaterialTheme.typography.titleSmall.copy(color = Ink, textAlign = TextAlign.Center),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Text(unit, style = MaterialTheme.typography.bodySmall, color = Muted)
                IconButton(onClick = { onCountTextChange((count + 1).coerceAtMost(500).toString()) }, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.Filled.Add, contentDescription = "增加数量", tint = Moss, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun NextGroupButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(46.dp)
            .bubbleSurface(Color(0xFFE6F7F2))
            .buttonFeedback(interactionSource, Color(0xFF36A895)),
        interactionSource = interactionSource,
        shape = RoundedCornerShape(15.dp),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp, focusedElevation = 0.dp, hoveredElevation = 0.dp, disabledElevation = 0.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Ink),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp, Alignment.CenterHorizontally)) {
            Surface(color = Color(0xFF39A98E), shape = RoundedCornerShape(9.dp), modifier = Modifier.size(32.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                }
            }
            Text(label, maxLines = 1, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HomeScreen(
    categories: List<Category>,
    selectedCategory: String,
    dailyPhotoUsed: Int,
    dailyVideoUsed: Int,
    membershipActive: Boolean,
    trashCount: Int,
    videoTrashCount: Int,
    organizeLoading: Boolean,
    weeklyPhotoCount: Int,
    onMore: () -> Unit,
    onSelect: (Category) -> Unit,
    onAdd: () -> Unit,
    onDelete: (String) -> Unit,
    onShoot: () -> Unit,
    onShootCategory: (Category) -> Unit,
    onOrganize: () -> Unit,
    onOrganizeWeek: () -> Unit,
    onTrash: () -> Unit,
    onImport: () -> Unit,
    onVideos: () -> Unit,
    onVideoTrash: () -> Unit,
    onIdeas: () -> Unit,
    ideaCount: Int,
) {
    val context = LocalContext.current
    val organizeInteraction = remember { MutableInteractionSource() }
    val videoInteraction = remember { MutableInteractionSource() }
    val weeklyInteraction = remember { MutableInteractionSource() }
    Scaffold(containerColor = Paper, bottomBar = {
        NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
            NavigationBarItem(selected = true, onClick = {}, icon = { Icon(Icons.Filled.Home, "首页") }, label = { Text("首页") })
            NavigationBarItem(selected = false, onClick = onIdeas, icon = {
                Box {
                    Icon(Icons.Filled.Edit, "记录")
                    if (ideaCount > 0) CountBadge(ideaCount, Modifier.align(Alignment.TopEnd))
                }
            }, label = { Text("记录") })
            NavigationBarItem(selected = false, onClick = onMore, icon = { Icon(Icons.Filled.MoreHoriz, "更多") }, label = { Text("更多") })
        }
    }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Column(
                        Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(Modifier.padding(bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("把照片，放回故事里", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Ink)
                                Text("分类相机 · 本地影像整理", style = MaterialTheme.typography.labelMedium, color = Muted, modifier = Modifier.padding(top = 4.dp))
                            }
                            IconButton(
                                onClick = onShoot,
                                modifier = Modifier.size(46.dp),
                                colors = IconButtonDefaults.iconButtonColors(containerColor = Color(0xFFC7EEE1), contentColor = Ink),
                            ) {
                                Icon(Icons.Filled.CameraAlt, contentDescription = "拍一张", modifier = Modifier.size(21.dp))
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onOrganize,
                                enabled = !organizeLoading,
                                modifier = Modifier.weight(1f).height(52.dp).bubbleSurface(Color(0xFFE4F7EE)).buttonFeedback(organizeInteraction, Moss),
                                interactionSource = organizeInteraction,
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp, focusedElevation = 0.dp, hoveredElevation = 0.dp, disabledElevation = 0.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                shape = RoundedCornerShape(15.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Ink),
                            ) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp, Alignment.CenterHorizontally)) {
                                    Surface(color = Color(0xFF38A99A), shape = CircleShape, modifier = Modifier.size(32.dp)) {
                                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) }
                                    }
                                    Text(if (organizeLoading) "读取中" else "整理照片", maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold)
                                }
                            }
                            CountBadgeIconButton(count = trashCount, contentDescription = "删除暂存区", onClick = onTrash)
                        }
                        Text(
                            if (membershipActive) "照片整理 · Pro 已开放" else "今日照片额度：${dailyPhotoUsed.coerceAtMost(100)}/100 张",
                            style = MaterialTheme.typography.labelSmall,
                            color = Muted,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(onClick = onVideos, interactionSource = videoInteraction, color = Color.Transparent, shape = RoundedCornerShape(15.dp), modifier = Modifier.weight(1f).height(52.dp).bubbleSurface(Color(0xFFDDF3F4)).buttonFeedback(videoInteraction, Color(0xFF48AEB5))) {
                                Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp, Alignment.CenterHorizontally)) {
                                    Surface(color = Color(0xFF4FAFB0), shape = CircleShape, modifier = Modifier.size(32.dp)) {
                                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) }
                                    }
                                    Text("整理视频", color = Ink, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                            CountBadgeIconButton(count = videoTrashCount, contentDescription = "视频删除暂存区", onClick = onVideoTrash)
                        }
                        Text(
                            if (membershipActive) "视频整理 · Pro 已开放" else "今日视频额度：${dailyVideoUsed.coerceAtMost(20)}/20 个",
                            style = MaterialTheme.typography.labelSmall,
                            color = Muted,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                        Button(
                            onClick = onOrganizeWeek,
                            modifier = Modifier.fillMaxWidth().height(52.dp).bubbleSurface(Color(0xFFE4F7EE)).buttonFeedback(weeklyInteraction, Moss),
                            interactionSource = weeklyInteraction,
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp, focusedElevation = 0.dp, hoveredElevation = 0.dp, disabledElevation = 0.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            shape = RoundedCornerShape(15.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Ink),
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp, Alignment.CenterHorizontally)) {
                                Surface(color = Color(0xFF38A99A), shape = CircleShape, modifier = Modifier.size(32.dp)) {
                                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) }
                                }
                                Text("整理本周照片（$weeklyPhotoCount 张）", color = Ink, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
                item {
                    Button(onClick = onImport, modifier = Modifier.fillMaxWidth().pressFeedback(), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = Moss)) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("  导入一个/多个手机图片子文件夹")
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("你的相册", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Ink)
                            Text("按分类收好每一段记忆", style = MaterialTheme.typography.labelSmall, color = Muted)
                        }
                        Text("${categories.size} 个", style = MaterialTheme.typography.labelMedium, color = Muted)
                        IconButton(onClick = onAdd) { Icon(Icons.Filled.Add, contentDescription = "新建分类", tint = Moss) }
                    }
                }
                if (categories.isEmpty()) {
                    item {
                        Surface(color = Color.White, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = Muted, modifier = Modifier.size(28.dp))
                                Text("还没有分类", color = Muted, modifier = Modifier.padding(top = 8.dp))
                            }
                        }
                    }
                } else {
                    items(categories, key = { it.name }) { category ->
                        CategoryRow(
                            context = context,
                            category = category,
                            selected = category.name == selectedCategory,
                            canDelete = categories.size > 1,
                            onClick = { onSelect(category) },
                            onDelete = { onDelete(category.name) },
                            onShoot = { onShootCategory(category) },
                        )
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = Muted, modifier = Modifier.size(15.dp))
                        Text("  照片只保存在手机本地", style = MaterialTheme.typography.labelSmall, color = Muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun MoreScreen(
    photoToday: Int,
    videoToday: Int,
    photoTotal: Int,
    videoTotal: Int,
    deletedCount: Int,
    deletedPhoto: Int,
    deletedVideo: Int,
    clearedBytes: Long,
    storage: MediaStorage,
    onHome: () -> Unit,
    onMembership: () -> Unit,
    onCheckUpdates: () -> Unit,
    updateBusy: Boolean,
    updateMessage: String?,
) {
    BackHandler(onBack = onHome)
    val totalBytes = storage.photoBytes + storage.videoBytes
    Scaffold(containerColor = Paper, bottomBar = {
        NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
            NavigationBarItem(selected = false, onClick = onHome, icon = { Icon(Icons.Filled.Home, "首页") }, label = { Text("首页") })
            NavigationBarItem(selected = true, onClick = {}, icon = { Icon(Icons.Filled.MoreHoriz, "更多") }, label = { Text("更多") })
        }
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text("更多", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Ink)
                Text("查看本机相册的整理记录和空间占用", style = MaterialTheme.typography.bodyMedium, color = Muted, modifier = Modifier.padding(top = 5.dp))
            }
            if (!PRO_FEATURES_UNLOCKED) {
                item {
                    Surface(onClick = onMembership, color = Mint, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = Moss)
                            Text("会员与兑换码", fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.padding(start = 10.dp))
                        }
                    }
                }
            }
            item {
                Column(Modifier.fillMaxWidth()) {
                    TextButton(onClick = onCheckUpdates, enabled = !updateBusy) {
                        Text(if (updateBusy) "正在检查更新…" else "检查更新")
                    }
                    updateMessage?.let { Text(it, color = Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 12.dp)) }
                }
            }
            item {
                Surface(color = Color.White, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("今日整理成果", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Ink)
                                Text("每处理一张照片或视频，都会计入这里", style = MaterialTheme.typography.labelSmall, color = Muted, modifier = Modifier.padding(top = 3.dp))
                            }
                            Surface(color = Mint, shape = RoundedCornerShape(50)) {
                                Text("今天", style = MaterialTheme.typography.labelMedium, color = Moss, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatValue(label = "今日照片", value = "$photoToday 张", modifier = Modifier.weight(1f))
                            StatValue(label = "今日视频", value = "$videoToday 个", modifier = Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatValue(label = "累计照片", value = "$photoTotal 张", modifier = Modifier.weight(1f))
                            StatValue(label = "累计视频", value = "$videoTotal 个", modifier = Modifier.weight(1f))
                        }
                        Box(Modifier.fillMaxWidth().padding(vertical = 16.dp).height(1.dp).background(Mint))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text("已删除照片", style = MaterialTheme.typography.labelMedium, color = Muted)
                                Text("$deletedPhoto 张", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(top = 3.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text("已删除视频", style = MaterialTheme.typography.labelMedium, color = Muted)
                                Text("$deletedVideo 个", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(top = 3.dp))
                            }
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text("共删除", style = MaterialTheme.typography.labelMedium, color = Muted)
                                Text("$deletedCount 个", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.padding(top = 3.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text("已清理空间", style = MaterialTheme.typography.labelMedium, color = Muted)
                                Text(formatBytes(clearedBytes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Moss, modifier = Modifier.padding(top = 3.dp))
                            }
                        }
                    }
                }
            }
            item {
                OrganizeCalendarCard()
            }
            item {
                Surface(color = Color.White, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp)) {
                        Text("媒体总览", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Ink)
                        Text("相册共占用 ${formatBytes(totalBytes)}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Moss, modifier = Modifier.padding(top = 8.dp))
                        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StorageValue(label = "照片 ${storage.photoCount} 张", value = formatBytes(storage.photoBytes), modifier = Modifier.weight(1f))
                            StorageValue(label = "视频 ${storage.videoCount} 个", value = formatBytes(storage.videoBytes), modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            item {
                Text("空间数据来自手机本地媒体库，打开此页面时会自动刷新。", style = MaterialTheme.typography.labelSmall, color = Muted)
            }
        }
    }
}

@Composable
private fun OrganizeCalendarCard() {
    val context = LocalContext.current
    val totalByDay = StatsStore.dailyTotals(context)
    val photoByDay = StatsStore.dailyPhotoCounts(context)
    val deletedByDay = StatsStore.dailyDeletedCounts(context)
    val deletedPhotoByDay = StatsStore.dailyDeletedPhotoCounts(context)
    val today = LocalDate.now()
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(today) }

    val daysInMonth = month.lengthOfMonth()
    val monthMax = (1..daysInMonth).maxOfOrNull { totalByDay[month.atDay(it)] ?: 0 } ?: 0
    val selectedTotal = totalByDay[selectedDate] ?: 0
    val selectedPhoto = photoByDay[selectedDate] ?: 0
    val selectedVideo = (selectedTotal - selectedPhoto).coerceAtLeast(0)
    val selectedDeleted = deletedByDay[selectedDate] ?: 0
    val selectedDeletedPhoto = deletedPhotoByDay[selectedDate] ?: 0
    val selectedDeletedVideo = (selectedDeleted - selectedDeletedPhoto).coerceAtLeast(0)

    Surface(color = Color.White, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("整理日历", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Ink)
                    Text("颜色越深，当天整理得越多", style = MaterialTheme.typography.labelSmall, color = Muted, modifier = Modifier.padding(top = 3.dp))
                }
                IconButton(onClick = {
                    month = month.minusMonths(1)
                    if (YearMonth.from(selectedDate) != month) selectedDate = month.atDay(1)
                }) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = "上个月", tint = Moss)
                }
                Text(
                    "${month.year}年${month.monthValue}月",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(onDoubleTap = {
                                month = YearMonth.now()
                                selectedDate = LocalDate.now()
                            })
                        },
                )
                IconButton(onClick = {
                    month = month.plusMonths(1)
                    if (YearMonth.from(selectedDate) != month) selectedDate = month.atDay(1)
                }) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = "下个月", tint = Moss)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            val offset = (month.atDay(1).dayOfWeek.value + 6) % 7
            val rowCount = (offset + daysInMonth + 6) / 7
            for (row in 0 until rowCount) {
                Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    for (col in 0..6) {
                        val day = row * 7 + col - offset + 1
                        Box(Modifier.weight(1f).padding(2.dp)) {
                            if (day in 1..daysInMonth) {
                                val date = month.atDay(day)
                                val count = totalByDay[date] ?: 0
                                val ratio = if (monthMax <= 0) 0f else count.toFloat() / monthMax
                                val strong = count > 0 && ratio >= .55f
                                val decorated = when {
                                    date == selectedDate -> Modifier.border(2.dp, Moss, RoundedCornerShape(8.dp))
                                    date == today -> Modifier.border(1.dp, Moss.copy(alpha = .45f), RoundedCornerShape(8.dp))
                                    else -> Modifier
                                }
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .background(heatColor(count, ratio), RoundedCornerShape(8.dp))
                                        .then(decorated)
                                        .clickable { selectedDate = date },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        day.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (strong) Color.White else Ink,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Surface(color = Mint, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(
                        "${selectedDate.monthValue}月${selectedDate.dayOfMonth}日",
                        style = MaterialTheme.typography.labelMedium,
                        color = Muted,
                    )
                    Text(
                        if (selectedTotal > 0) "整理 $selectedTotal 个 · 照片 $selectedPhoto 张 · 视频 $selectedVideo 个" else "这天还没有整理记录",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (selectedTotal > 0) Ink else Muted,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                    if (selectedDeleted > 0) {
                        Text(
                            "删除 $selectedDeleted 个 · 照片 $selectedDeletedPhoto 张 · 视频 $selectedDeletedVideo 个",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = Ink,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                    }
                }
            }
            Text(
                "双击月份回到今天",
                style = MaterialTheme.typography.labelSmall,
                color = Muted,
                modifier = Modifier.padding(top = 8.dp, start = 2.dp),
            )
        }
    }
}

private fun heatColor(count: Int, ratio: Float): Color {
    if (count <= 0) return Color(0xFFEDF3F0)
    val alpha = (0.22f + 0.72f * ratio.coerceIn(0f, 1f))
    return Moss.copy(alpha = alpha)
}

@Composable
private fun IdeasScreen(
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var ideas by remember { mutableStateOf(emptyList<IdeaNote>()) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        ideas = withContext(Dispatchers.IO) { IdeaStore.load(context) }
    }
    fun persist(updated: List<IdeaNote>) {
        ideas = updated
        scope.launch { runCatching { withContext(Dispatchers.IO) { IdeaStore.save(context, updated) } } }
    }
    val clipboard = LocalClipboardManager.current
    var selecting by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showAdd by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<IdeaNote?>(null) }
    var showCopyMenu by remember { mutableStateOf(false) }
    var confirmDeleteSelected by remember { mutableStateOf(false) }

    fun copyAll() {
        if (ideas.isEmpty()) { showActionFeedback(context, "还没有记录"); return }
        val text = ideas.joinToString("\n") { "· " + it.text }
        clipboard.setText(AnnotatedString(text))
        showActionFeedback(context, "已复制 ${ideas.size} 条记录")
    }

    Scaffold(
        containerColor = Paper,
        bottomBar = {
            NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                NavigationBarItem(selected = false, onClick = onBack, icon = { Icon(Icons.Filled.Home, "首页") }, label = { Text("首页") })
                NavigationBarItem(selected = true, onClick = {}, icon = { Icon(Icons.Filled.Edit, "记录") }, label = { Text("记录") })
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 16.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(if (selecting) "已选 ${selected.size} 条" else "灵感记录", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Ink)
                    Text(if (selecting) "点选条目前后勾选" else "整理照片时随手记下，一次一条", style = MaterialTheme.typography.labelMedium, color = Muted, modifier = Modifier.padding(top = 3.dp))
                }
                if (selecting) {
                    IconButton(onClick = {
                        if (selected.isEmpty()) showActionFeedback(context, "先选几条")
                        else { clipboard.setText(AnnotatedString(ideas.filter { it.id in selected }.joinToString("\n") { "· " + it.text })); showActionFeedback(context, "已复制所选") }
                    }) { Icon(Icons.Filled.Check, "复制所选", tint = Moss) }
                    IconButton(onClick = { if (selected.isNotEmpty()) confirmDeleteSelected = true }) { Icon(Icons.Filled.DeleteOutline, "删除所选", tint = Moss) }
                    IconButton(onClick = { selecting = false; selected = emptySet() }) { Icon(Icons.Filled.Close, "取消选择", tint = Moss) }
                } else {
                    Box {
                        IconButton(onClick = { showCopyMenu = true }) { Icon(Icons.Filled.Share, "复制全部", tint = Moss) }
                        DropdownMenu(expanded = showCopyMenu, onDismissRequest = { showCopyMenu = false }) {
                            DropdownMenuItem(text = { Text("一键复制全部") }, onClick = { showCopyMenu = false; copyAll() })
                            DropdownMenuItem(text = { Text("选择条目复制") }, onClick = { showCopyMenu = false; selecting = true; selected = emptySet() })
                        }
                    }
                }
            }
            if (ideas.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.Edit, contentDescription = null, tint = Muted, modifier = Modifier.size(30.dp))
                        Text("还没有记录", color = Muted, modifier = Modifier.padding(top = 8.dp))
                        Text("点右下角 + 添加第一条", style = MaterialTheme.typography.labelSmall, color = Muted, modifier = Modifier.padding(top = 2.dp))
                    }
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 90.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(ideas, key = { it.id }) { note ->
                        val isSel = note.id in selected
                        Surface(
                            onClick = {
                                if (selecting) selected = if (isSel) selected - note.id else selected + note.id
                                else editing = note
                            },
                            color = if (isSel) Moss.copy(alpha = .14f) else Color.White,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (selecting) {
                                    Icon(
                                        if (isSel) Icons.Filled.CheckBox else Icons.Filled.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (isSel) Moss else Muted,
                                        modifier = Modifier.size(20.dp).padding(end = 0.dp),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(note.text, style = MaterialTheme.typography.bodyMedium, color = Ink)
                                    Text(
                                        formatMediaDate(note.createdMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Muted,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                }
                                if (!selecting) {
                                    IconButton(onClick = {
                                        persist(ideas.filterNot { it.id == note.id })
                                    }) {
                                        Icon(Icons.Filled.DeleteOutline, "删除", tint = Muted, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Box(Modifier.fillMaxSize().padding(padding)) {
            FilledIconButton(
                onClick = { input = ""; showAdd = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 18.dp).size(52.dp),
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Moss, contentColor = Color.White),
            ) { Icon(Icons.Filled.Add, "添加记录") }
        }
    }

    if (showAdd) {
        IdeaEditDialog(
            title = "记一条灵感",
            initial = input,
            onDismiss = { showAdd = false },
            onConfirm = { text ->
                persist(ideas + IdeaNote(IdeaStore.newId(), text, System.currentTimeMillis()))
                showAdd = false
            },
        )
    }
    editing?.let { note ->
        IdeaEditDialog(
            title = "编辑记录",
            initial = note.text,
            onDismiss = { editing = null },
            onConfirm = { text ->
                persist(ideas.map { if (it.id == note.id) it.copy(text = text) else it })
                editing = null
            },
        )
    }
    if (confirmDeleteSelected) {
        AlertDialog(
            onDismissRequest = { confirmDeleteSelected = false },
            title = { Text("删除所选记录？") },
            text = { Text("共 ${selected.size} 条，删除后不能恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    persist(ideas.filterNot { it.id in selected })
                    selected = emptySet(); selecting = false; confirmDeleteSelected = false
                }) {
                    Text("删除", color = Color(0xFFD33B3B))
                }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteSelected = false }) { Text("取消") } },
        )
    }
}

@Composable
private fun IdeaEditDialog(
    title: String,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("内容") },
                placeholder = { Text("想到什么就写什么") },
                minLines = 3,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text.trim()) }, enabled = text.isNotBlank()) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun StatValue(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(color = Mint, shape = RoundedCornerShape(12.dp), modifier = modifier) {
        Column(Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Moss)
            Text(label, style = MaterialTheme.typography.labelMedium, color = Muted, modifier = Modifier.padding(top = 3.dp))
        }
    }
}

@Composable
private fun StorageValue(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(color = Sky, shape = RoundedCornerShape(12.dp), modifier = modifier) {
        Column(Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = Muted)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(top = 5.dp))
        }
    }
}

@Composable
private fun CategoryRow(context: Context, category: Category, selected: Boolean, canDelete: Boolean, onClick: () -> Unit, onDelete: () -> Unit, onShoot: () -> Unit) {
    val coverPhoto by produceState<PhotoItem?>(initialValue = null, key1 = category) {
        value = withContext(Dispatchers.IO) { queryPhotos(context, category).firstOrNull() }
    }
    val coverBitmap by produceState<Bitmap?>(initialValue = null, key1 = coverPhoto?.uri) {
        value = coverPhoto?.let { loadPhotoBitmap(context, it, 240) }
    }
    Surface(
        onClick = onClick,
        color = Color.White,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().pressFeedback(),
    ) {
        Row(Modifier.padding(start = 8.dp, end = 5.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(color = if (selected) Mint else Paper, shape = RoundedCornerShape(10.dp), modifier = Modifier.size(width = 62.dp, height = 54.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    if (coverBitmap != null) {
                        Image(coverBitmap!!.asImageBitmap(), contentDescription = "${category.name} 相册封面", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    } else {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = Moss, modifier = Modifier.size(21.dp))
                    }
                }
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(category.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = Ink)
                Text(category.displayLocation(), style = MaterialTheme.typography.labelSmall, color = Muted, maxLines = 1)
            }
            if (selected) {
                Surface(color = Lime, shape = CircleShape) {
                    Text("当前", style = MaterialTheme.typography.labelSmall, color = Ink, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                }
            }
            IconButton(onClick = onShoot, modifier = Modifier.zIndex(1f).size(42.dp)) {
                Icon(Icons.Filled.CameraAlt, contentDescription = "拍摄到 ${category.name}", tint = Moss, modifier = Modifier.size(19.dp))
            }
            if (canDelete) {
                IconButton(onClick = onDelete, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "删除分类 ${category.name}", tint = Muted, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun CreateCategoryDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit, onPickFolder: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新建分类") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(30) },
                    singleLine = true,
                    label = { Text("分类名称") },
                    placeholder = { Text("例如：旅行、家人") },
                )
                Text("可以先输入名称，或直接选择已有文件夹并自动使用文件夹名称。", style = MaterialTheme.typography.bodySmall, color = Muted, modifier = Modifier.padding(top = 10.dp))
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = { onPickFolder(name) }) { Text("选择已有文件夹") }
                TextButton(onClick = { onCreate(name) }, enabled = name.isNotBlank()) { Text("默认位置") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun CameraScreen(
    category: Category,
    categories: List<Category>,
    onCategoryChange: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { ContextCompat.getMainExecutor(context) }
    var hasPermission by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    var capture by remember { mutableStateOf<ImageCapture?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var lensFacing by remember { mutableStateOf(CameraSelector.LENS_FACING_BACK) }
    var canSwitchCamera by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
    }
    var showCategoryMenu by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    DisposableEffect(hasPermission, previewView, lensFacing) {
        val view = previewView
        if (hasPermission && view != null) {
            var disposed = false
            var previewUseCase: Preview? = null
            var imageCaptureUseCase: ImageCapture? = null
            val providerFuture = ProcessCameraProvider.getInstance(context)
            val listener = Runnable {
                try {
                    val provider = providerFuture.get()
                    if (disposed) return@Runnable
                    canSwitchCamera = provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) && provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
                    val preview = Preview.Builder().build().also { it.surfaceProvider = view.surfaceProvider }
                    val imageCapture = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
                    previewUseCase = preview
                    imageCaptureUseCase = imageCapture
                    provider.unbindAll()
                    val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                    capture = imageCapture
                    cameraError = null
                } catch (error: Exception) {
                    cameraError = error.localizedMessage ?: "相机启动失败"
                }
            }
            providerFuture.addListener(listener, cameraExecutor)
            onDispose {
                disposed = true
                capture = null
                if (providerFuture.isDone) {
                    val provider = runCatching { providerFuture.get() }.getOrNull()
                    val useCases = listOfNotNull(previewUseCase, imageCaptureUseCase).toTypedArray()
                    if (provider != null && useCases.isNotEmpty()) {
                        Handler(Looper.getMainLooper()).postDelayed(
                            { runCatching { provider.unbind(*useCases) } },
                            120L,
                        )
                    }
                }
            }
        } else {
            onDispose { }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (hasPermission) {
            AndroidView(
                factory = { ctx -> PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    previewView = this
                } },
                modifier = Modifier.fillMaxSize(),
                update = {},
            )
        }
        Column(Modifier.fillMaxSize().padding(WindowInsets.safeDrawing.asPaddingValues())) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Color.White)
                }
                Column(Modifier.weight(1f)) {
                    Text("正在拍摄", color = Color.White.copy(alpha = .78f), style = MaterialTheme.typography.labelMedium)
                    Text(category.name, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                if (categories.size > 1) {
                    Box {
                        IconButton(onClick = { showCategoryMenu = true }) {
                            Icon(Icons.Filled.SwapHoriz, contentDescription = "选择分类", tint = Color.White)
                        }
                        DropdownMenu(expanded = showCategoryMenu, onDismissRequest = { showCategoryMenu = false }) {
                            categories.forEach { item ->
                                DropdownMenuItem(
                                    text = { Text(item.name) },
                                    onClick = { onCategoryChange(item.name); showCategoryMenu = false },
                                )
                            }
                        }
                    }
                }
                if (canSwitchCamera) {
                    IconButton(onClick = {
                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
                        cameraError = null
                    }) {
                        Icon(Icons.Filled.FlipCameraAndroid, contentDescription = "切换前后摄像头", tint = Color.White)
                    }
                }
            }
            if (!hasPermission) {
                Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("需要相机权限才能拍照", color = Color.White)
                    TextButton(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) { Text("授予权限", color = Color.White) }
                }
            } else {
                Spacer(Modifier.weight(1f))
                if (cameraError != null) {
                    Text(cameraError ?: "", color = Color.White, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 12.dp))
                }
                Text("保存到 ${category.displayLocation()}", color = Color.White.copy(alpha = .78f), style = MaterialTheme.typography.labelMedium, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 14.dp))
                FilledIconButton(
                    onClick = {
                        if (capture == null) Toast.makeText(context, "相机还在准备，请稍候", Toast.LENGTH_SHORT).show()
                        else takePhoto(context, capture, category, cameraExecutor)
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 30.dp).size(76.dp).zIndex(2f),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.White, contentColor = Moss),
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = "拍照", modifier = Modifier.size(32.dp))
                }
            }
        }
    }
}

private fun takePhoto(context: Context, imageCapture: ImageCapture?, category: Category, executor: Executor) {
    val currentCapture = imageCapture ?: return
    val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
    val prepared = runCatching {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$timestamp.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (category.folderUri == null) put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/${category.name}")
        }
        val targetDoc = category.folderUri?.let { DocumentsContract.createDocument(context.contentResolver, Uri.parse(it), "image/jpeg", "$timestamp.jpg") }
        if (category.folderUri != null && targetDoc == null) error("无法在所选文件夹中创建照片")
        val temp = if (targetDoc != null) File(context.cacheDir, "$timestamp.jpg") else null
        val output = if (temp != null) ImageCapture.OutputFileOptions.Builder(temp).build()
        else ImageCapture.OutputFileOptions.Builder(context.contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values).build()
        Triple(output, targetDoc, temp)
    }.getOrElse {
        Toast.makeText(context, "无法准备保存位置，请重新选择文件夹", Toast.LENGTH_LONG).show()
        return
    }
    val output = prepared.first
    val targetDoc = prepared.second
    val temp = prepared.third
    currentCapture.takePicture(output, executor, object : ImageCapture.OnImageSavedCallback {
        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
            val saved = runCatching {
                if (temp != null && targetDoc != null) {
                    context.contentResolver.openOutputStream(targetDoc, "w")!!.use { outputStream -> temp.inputStream().use { it.copyTo(outputStream) } }
                    temp.delete()
                }
                true
            }.getOrDefault(false)
            (context as? ComponentActivity)?.runOnUiThread { Toast.makeText(context, if (saved) "已保存到 ${category.name}" else "照片已拍摄，但写入分类失败", Toast.LENGTH_SHORT).show() }
        }
        override fun onError(exception: ImageCaptureException) {
            temp?.delete()
            if (targetDoc != null) runCatching { DocumentsContract.deleteDocument(context.contentResolver, targetDoc) }
            (context as? ComponentActivity)?.runOnUiThread { Toast.makeText(context, "保存失败：${exception.message ?: "请重试"}", Toast.LENGTH_LONG).show() }
        }
    })
}

private fun createExternalCameraOutput(context: Context, category: Category): Uri? = runCatching {
    val filename = "${SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())}.jpg"
    if (category.folderUri != null) {
        DocumentsContract.createDocument(
            context.contentResolver,
            Uri.parse(category.folderUri),
            "image/jpeg",
            filename,
        )
    } else {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/${category.name}")
        }
        context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
    }
}.getOrNull()

private fun deleteExternalCameraOutput(context: Context, uri: Uri) {
    runCatching {
        if (DocumentsContract.isDocumentUri(context, uri)) DocumentsContract.deleteDocument(context.contentResolver, uri)
        else context.contentResolver.delete(uri, null, null)
    }
}

internal fun canAddCategories(currentCount: Int, additions: Int, membershipActive: Boolean): Boolean =
    membershipActive || currentCount + additions <= 3

internal object CategoryStore {
    private const val PREFS = "categories"
    private const val KEY_NAMES = "names"

    fun load(context: Context): List<Category> = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY_NAMES, setOf("日常", "家人", "旅行" )).orEmpty().mapNotNull {
        val p = it.split("|", limit = 2); Category(p[0], p.getOrNull(1)).takeIf { c -> c.name.isNotBlank() }
    }.sortedBy { it.name }

    fun save(context: Context, categories: List<Category>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putStringSet(KEY_NAMES, categories.map { it.name + (it.folderUri?.let { u -> "|$u" } ?: "") }.toSet())
            .apply()
        CategoryCaptureWidget.updateAll(context)
    }
}

private data class IdeaNote(val id: String, val text: String, val createdMillis: Long)

private object IdeaStore {
    private const val PREFS = "idea_notes"
    private const val KEY = "items"

    fun load(context: Context): List<IdeaNote> = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getString(KEY, null)?.let { raw ->
            runCatching {
                val arr = org.json.JSONArray(raw)
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val text = o.optString("text")
                    if (text.isBlank()) null else IdeaNote(
                        id = o.optString("id").ifBlank { System.currentTimeMillis().toString() },
                        text = text,
                        createdMillis = o.optLong("created"),
                    )
                }
            }.getOrDefault(emptyList())
        } ?: emptyList()

    fun save(context: Context, notes: List<IdeaNote>) {
        val arr = org.json.JSONArray()
        notes.forEach { n ->
            arr.put(org.json.JSONObject().put("id", n.id).put("text", n.text).put("created", n.createdMillis))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }

    fun newId(): String = "${System.currentTimeMillis()}-${(0..999).random()}"
}

private object StatsStore {
    private const val PREFS = "organize_stats"
    private const val ORGANIZED = "organized_count"
    private const val DELETED = "deleted_count"
    private const val DELETED_PHOTO = "deleted_photo"
    private const val DELETED_VIDEO = "deleted_video"
    private const val DELETED_SPLIT_MIGRATED = "deleted_split_migrated"
    private const val DELETED_BYTES = "deleted_bytes"
    private const val TODAY_KEY = "organized_today"
    private const val TODAY_DATE_KEY = "organized_today_date"
    private const val PHOTO_TOTAL = "photo_total"
    private const val VIDEO_TOTAL = "video_total"
    private const val PHOTO_TODAY = "photo_today"
    private const val VIDEO_TODAY = "video_today"
    private const val SPLIT_MIGRATED = "split_migrated"
    private const val DAY_TOTAL_PREFIX = "day_total_"
    private const val DAY_PHOTO_PREFIX = "day_photo_"
    private const val DAY_DELETED_PREFIX = "day_deleted_"
    private const val DAY_DELETED_PHOTO_PREFIX = "day_deleted_photo_"
    private const val DAY_SYNCED = "day_synced_v2"

    // 旧版本只记了照片+视频混在一起的数，首次读新字段时把老数据并进照片计数
    private fun shared(context: Context): SharedPreferences {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        val sameDay = prefs.getString(TODAY_DATE_KEY, null) == today
        if (!prefs.getBoolean(SPLIT_MIGRATED, false)) {
            val legacyToday = if (sameDay) prefs.getInt(TODAY_KEY, 0) else 0
            prefs.edit()
                .putInt(PHOTO_TOTAL, prefs.getInt(ORGANIZED, 0))
                .putInt(PHOTO_TODAY, legacyToday)
                .putBoolean(SPLIT_MIGRATED, true)
                .apply()
        }
        // 旧版删除数没分照片/视频，首次升级时整体归到照片，视频从 0 开始
        if (!prefs.getBoolean(DELETED_SPLIT_MIGRATED, false)) {
            prefs.edit()
                .putInt(DELETED_PHOTO, prefs.getInt(DELETED, 0))
                .putInt(DELETED_VIDEO, 0)
                .putBoolean(DELETED_SPLIT_MIGRATED, true)
                .apply()
        }
        // 日历的按天计数从 v0.11.50 才开始写，首次升级时把今天已有的统计补进当天格子，保证和上面卡片一致
        if (!prefs.getBoolean(DAY_SYNCED, false)) {
            val statsPhoto = if (sameDay) prefs.getInt(PHOTO_TODAY, 0) else 0
            val statsVideo = if (sameDay) prefs.getInt(VIDEO_TODAY, 0) else 0
            val dayTotalKey = DAY_TOTAL_PREFIX + today
            val dayPhotoKey = DAY_PHOTO_PREFIX + today
            val dayTotal = prefs.getInt(dayTotalKey, 0)
            val dayPhoto = prefs.getInt(dayPhotoKey, 0)
            prefs.edit()
                .putInt(dayTotalKey, maxOf(dayTotal, statsPhoto + statsVideo))
                .putInt(dayPhotoKey, maxOf(dayPhoto, statsPhoto))
                .putBoolean(DAY_SYNCED, true)
                .apply()
        }
        return prefs
    }

    fun photoTotal(context: Context): Int = shared(context).getInt(PHOTO_TOTAL, 0)

    fun videoTotal(context: Context): Int = shared(context).getInt(VIDEO_TOTAL, 0)

    fun photoToday(context: Context): Int {
        val prefs = shared(context)
        return if (prefs.getString(TODAY_DATE_KEY, null) == LocalDate.now().toString()) prefs.getInt(PHOTO_TODAY, 0) else 0
    }

    fun videoToday(context: Context): Int {
        val prefs = shared(context)
        return if (prefs.getString(TODAY_DATE_KEY, null) == LocalDate.now().toString()) prefs.getInt(VIDEO_TODAY, 0) else 0
    }

    fun deleted(context: Context): Int = shared(context).getInt(DELETED, 0)

    fun deletedPhoto(context: Context): Int = shared(context).getInt(DELETED_PHOTO, 0)

    fun deletedVideo(context: Context): Int = shared(context).getInt(DELETED_VIDEO, 0)

    fun deletedBytes(context: Context): Long = shared(context).getLong(DELETED_BYTES, 0L)

    fun addOrganized(context: Context, amount: Int, video: Boolean = false) {
        if (amount == 0) return
        val prefs = shared(context)
        val today = LocalDate.now().toString()
        val sameDay = prefs.getString(TODAY_DATE_KEY, null) == today
        fun todayCount(key: String): Int = if (sameDay) prefs.getInt(key, 0) else 0
        val totalKey = if (video) VIDEO_TOTAL else PHOTO_TOTAL
        val todayKey = if (video) VIDEO_TODAY else PHOTO_TODAY
        val dayTotalKey = DAY_TOTAL_PREFIX + today
        val dayPhotoKey = DAY_PHOTO_PREFIX + today
        prefs.edit()
            .putInt(totalKey, (prefs.getInt(totalKey, 0) + amount).coerceAtLeast(0))
            .putInt(todayKey, (todayCount(todayKey) + amount).coerceAtLeast(0))
            .putInt(ORGANIZED, (prefs.getInt(ORGANIZED, 0) + amount).coerceAtLeast(0))
            .putInt(TODAY_KEY, (todayCount(TODAY_KEY) + amount).coerceAtLeast(0))
            .putInt(dayTotalKey, (prefs.getInt(dayTotalKey, 0) + amount).coerceAtLeast(0))
            .putInt(dayPhotoKey, (prefs.getInt(dayPhotoKey, 0) + if (video) 0 else amount).coerceAtLeast(0))
            .putString(TODAY_DATE_KEY, today)
            .apply()
    }

    // 每天整理的媒体总数（照片 + 视频），用于日历热力图
    fun dailyTotals(context: Context): Map<LocalDate, Int> {
        val result = daily(context, DAY_TOTAL_PREFIX).toMutableMap()
        val today = LocalDate.now()
        // 今天的格子直接取统计卡片的口径，保证两边永远一致
        result[today] = photoToday(context) + videoToday(context)
        return result
    }

    // 每天整理的视频个数 = 总数 - 照片数
    fun dailyVideoCounts(context: Context): Map<LocalDate, Int> {
        val totals = dailyTotals(context)
        val photos = dailyPhotoCounts(context)
        return totals.mapValues { (date, total) -> (total - (photos[date] ?: 0)).coerceAtLeast(0) }
    }

    fun dailyPhotoCounts(context: Context): Map<LocalDate, Int> {
        val result = daily(context, DAY_PHOTO_PREFIX).toMutableMap()
        val today = LocalDate.now()
        result[today] = photoToday(context)
        return result
    }

    fun dailyDeletedCounts(context: Context): Map<LocalDate, Int> = daily(context, DAY_DELETED_PREFIX)

    fun dailyDeletedPhotoCounts(context: Context): Map<LocalDate, Int> = daily(context, DAY_DELETED_PHOTO_PREFIX)

    private fun daily(context: Context, prefix: String): Map<LocalDate, Int> {
        val result = mutableMapOf<LocalDate, Int>()
        shared(context).all.forEach { (key, value) ->
            if (!key.startsWith(prefix)) return@forEach
            val date = runCatching { LocalDate.parse(key.removePrefix(prefix)) }.getOrNull() ?: return@forEach
            val count = (value as? Int) ?: return@forEach
            if (count > 0) result[date] = count
        }
        return result
    }

    fun addDeleted(context: Context, amount: Int, video: Boolean = false) {
        if (amount <= 0) return
        val prefs = shared(context)
        val today = LocalDate.now().toString()
        val typeKey = if (video) DELETED_VIDEO else DELETED_PHOTO
        val dayDeletedKey = DAY_DELETED_PREFIX + today
        val dayDeletedPhotoKey = DAY_DELETED_PHOTO_PREFIX + today
        prefs.edit()
            .putInt(DELETED, (prefs.getInt(DELETED, 0) + amount).coerceAtLeast(0))
            .putInt(typeKey, (prefs.getInt(typeKey, 0) + amount).coerceAtLeast(0))
            .putInt(dayDeletedKey, (prefs.getInt(dayDeletedKey, 0) + amount).coerceAtLeast(0))
            .putInt(dayDeletedPhotoKey, (prefs.getInt(dayDeletedPhotoKey, 0) + if (video) 0 else amount).coerceAtLeast(0))
            .apply()
    }

    fun addDeletedBytes(context: Context, amount: Long) {
        if (amount <= 0L) return
        val prefs = shared(context)
        prefs.edit().putLong(DELETED_BYTES, prefs.getLong(DELETED_BYTES, 0L) + amount).apply()
    }
}

private fun Category.displayLocation(): String {
    val selectedFolder = folderUri ?: return "DCIM/$name"
    val uri = Uri.parse(selectedFolder)
    val documentId = runCatching { DocumentsContract.getTreeDocumentId(uri) }
        .recoverCatching { DocumentsContract.getDocumentId(uri) }
        .getOrNull()
        ?: return selectedFolder
    val parts = documentId.split(':', limit = 2)
    if (parts.size != 2) return documentId
    val root = when (parts[0].lowercase(Locale.ROOT)) {
        "primary", "external_primary" -> "/storage/emulated/0"
        else -> "/storage/${parts[0]}"
    }
    val relativePath = parts[1].trim('/')
    return if (relativePath.isEmpty()) root else "$root/$relativePath"
}

private object ReviewedStore {
    private const val PREFS = "reviewed_media"
    private const val PHOTOS = "photos"
    private const val VIDEOS = "videos"
    private const val ROUND_COMPLETE_ANNOUNCED = "round_complete_announced"

    fun photos(context: Context): Set<String> = load(context, PHOTOS)

    fun videos(context: Context): Set<String> = load(context, VIDEOS)

    fun markPhoto(context: Context, uri: Uri) = mark(context, PHOTOS, uri)

    fun markVideo(context: Context, uri: Uri) = mark(context, VIDEOS, uri)

    fun unmarkPhoto(context: Context, uri: Uri) = unmark(context, PHOTOS, uri)

    fun unmarkVideo(context: Context, uri: Uri) = unmark(context, VIDEOS, uri)

    fun roundCompleteAnnounced(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(ROUND_COMPLETE_ANNOUNCED, false)

    fun setRoundCompleteAnnounced(context: Context, announced: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(ROUND_COMPLETE_ANNOUNCED, announced)
            .apply()
    }

    fun clearReviewed(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(PHOTOS)
            .remove(VIDEOS)
            .putBoolean(ROUND_COMPLETE_ANNOUNCED, false)
            .apply()
    }

    private fun load(context: Context, key: String): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(key, emptySet()).orEmpty().toSet()

    private fun mark(context: Context, key: String, uri: Uri) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val updated = prefs.getStringSet(key, emptySet()).orEmpty().toMutableSet().apply { add(uri.toString()) }
        prefs.edit().putStringSet(key, updated).apply()
    }

    private fun unmark(context: Context, key: String, uri: Uri) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val updated = prefs.getStringSet(key, emptySet()).orEmpty().toMutableSet().apply { remove(uri.toString()) }
        prefs.edit().putStringSet(key, updated).apply()
    }
}

private object DailyUsageStore {
    private const val PREFS = "daily_free_usage"
    private const val PHOTOS = "photos"
    private const val VIDEOS = "videos"
    private const val DISPLAYED_PHOTOS = "displayed_photos"
    private const val DATE = "date"

    private fun current(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).let { prefs ->
        val today = LocalDate.now().toString()
        if (prefs.getString(DATE, null) != today) {
            prefs.edit().putString(DATE, today)
                .putStringSet(PHOTOS, emptySet())
                .putStringSet(VIDEOS, emptySet())
                .putInt(DISPLAYED_PHOTOS, 0)
                .apply()
        }
        prefs
    }

    fun displayedPhotoCount(context: Context): Int = current(context).getInt(DISPLAYED_PHOTOS, 0)

    fun addDisplayedPhotos(context: Context, amount: Int) {
        if (amount <= 0) return
        val prefs = current(context)
        prefs.edit().putInt(DISPLAYED_PHOTOS, displayedPhotoCount(context) + amount).apply()
    }

    fun count(context: Context, photoUsage: Boolean): Int =
        current(context).getStringSet(if (photoUsage) PHOTOS else VIDEOS, emptySet()).orEmpty().size

    fun mark(context: Context, uri: Uri, photoUsage: Boolean) = update(context, uri, photoUsage, add = true)

    fun unmark(context: Context, uri: Uri, photoUsage: Boolean) = update(context, uri, photoUsage, add = false)

    private fun update(context: Context, uri: Uri, photoUsage: Boolean, add: Boolean) {
        val prefs = current(context)
        val key = if (photoUsage) PHOTOS else VIDEOS
        val updated = prefs.getStringSet(key, emptySet()).orEmpty().toMutableSet()
        if (add) updated.add(uri.toString()) else updated.remove(uri.toString())
        prefs.edit().putStringSet(key, updated).apply()
    }
}

@Composable
private fun CategoryPhotosScreen(
    category: Category,
    categories: List<Category>,
    stagedPhotos: List<PhotoItem>,
    canUndo: Boolean,
    onUndo: () -> Unit,
    onBack: () -> Unit,
    onShoot: () -> Unit,
    onStageDelete: (List<PhotoItem>, Uri?, Boolean, List<PhotoItem>) -> Unit,
    restoreViewerUri: String?,
    onRestoreViewerHandled: () -> Unit,
    onTrash: () -> Unit,
    onQuickNote: () -> Unit = {},
) {
    val context = LocalContext.current
    var photos by remember(category) { mutableStateOf(emptyList<PhotoItem>()) }
    var loadingPhotos by remember(category) { mutableStateOf(true) }
    var selecting by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Set<Uri>>(emptySet()) }
    var viewerIndex by remember { mutableStateOf<Int?>(null) }
    var previewIndex by remember { mutableStateOf<Int?>(null) }
    val selectionBounds = remember { mutableStateMapOf<Uri, Rect>() }
    var selectionGridOrigin by remember { mutableStateOf(Offset.Zero) }
    val stagedPhotoUris = remember(stagedPhotos) { stagedPhotos.mapTo(HashSet()) { it.uri } }
    var previousStagedPhotos by remember(category) { mutableStateOf(stagedPhotos) }
    LaunchedEffect(category) {
        loadingPhotos = true
        val loaded = withContext(Dispatchers.IO) { queryPhotos(context, category) }
        photos = loaded.filterNot { it.uri in stagedPhotoUris }
        previousStagedPhotos = stagedPhotos
        loadingPhotos = false
    }
    LaunchedEffect(stagedPhotos) {
        val currentStagedUris = stagedPhotos.mapTo(HashSet()) { it.uri }
        val restoredPhotos = previousStagedPhotos.filterNot { it.uri in currentStagedUris }
        photos = (photos + restoredPhotos).distinctBy { it.uri }.filterNot { it.uri in currentStagedUris }
        previousStagedPhotos = stagedPhotos
    }
    LaunchedEffect(restoreViewerUri, photos) {
        val uri = restoreViewerUri ?: return@LaunchedEffect
        val index = photos.indexOfFirst { it.uri.toString() == uri }
        if (index >= 0) {
            viewerIndex = index
            onRestoreViewerHandled()
        }
    }
    BackHandler(onBack = onBack)
    Scaffold(containerColor = Paper, topBar = {
        Row(Modifier.fillMaxWidth().padding(WindowInsets.safeDrawing.asPaddingValues()).padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") }
            Column(Modifier.weight(1f)) {
                Text(category.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${photos.size} 张 · 分类相册", style = MaterialTheme.typography.labelSmall, color = Muted)
            }
            IconButton(onClick = onUndo, enabled = canUndo) { Icon(Icons.Filled.Undo, "撤回上一次暂存删除", tint = if (canUndo) Moss else Muted) }
            IconButton(onClick = {
                if (!selecting) {
                    onTrash()
                } else if (selected.isEmpty()) {
                    Toast.makeText(context, "请先选择照片", Toast.LENGTH_SHORT).show()
                } else {
                    val group = photos
                    val removed = photos.filter { it.uri in selected }
                    photos = photos.filterNot { it.uri in selected }
                    selected = emptySet()
                    selecting = false
                    onStageDelete(removed, null, false, group)
                    Toast.makeText(context, "已放入删除暂存区", Toast.LENGTH_SHORT).show()
                }
            }) {
                Box {
                    Icon(Icons.Filled.DeleteOutline, if (selecting) "暂存所选照片" else "${category.name} 删除暂存区", tint = Moss)
                    if (!selecting) {
                        CountBadge(stagedPhotos.size, Modifier.align(Alignment.TopEnd))
                    }
                }
            }
            IconButton(onClick = { selecting = !selecting; selected = emptySet() }) {
                Icon(if (selecting) Icons.Filled.Close else Icons.Filled.CheckBox, if (selecting) "取消选择" else "选择照片", tint = Moss)
            }
            TextButton(onClick = onShoot, shape = RoundedCornerShape(10.dp), colors = ButtonDefaults.textButtonColors(contentColor = Ink)) {
                Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = Ink, modifier = Modifier.size(17.dp))
                Text(" 拍摄")
            }
        }
    }) { p ->
        if (loadingPhotos) Box(Modifier.fillMaxSize().padding(p), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Moss) }
        else if (photos.isEmpty()) Box(Modifier.fillMaxSize().padding(p), contentAlignment = Alignment.Center) { Text("这个分类还没有照片", color = Muted) }
        else Box(
            Modifier.fillMaxSize().padding(p)
                .onGloballyPositioned { selectionGridOrigin = it.positionInRoot() }
                .photoGridDragSelection(selecting, photos, selected, selectionBounds, selectionGridOrigin) { uri, shouldSelect ->
                    selected = if (shouldSelect) selected + uri else selected - uri
                },
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 5.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(photos, key = { it.uri.toString() }) { photo ->
                    PhotoThumb(photo, selected = photo.uri in selected, selectionMode = selecting, onBoundsChanged = { rect -> if (rect == null) selectionBounds.remove(photo.uri) else selectionBounds[photo.uri] = rect }, onClick = {
                        if (selecting) selected = if (photo.uri in selected) selected - photo.uri else selected + photo.uri
                        else viewerIndex = photos.indexOfFirst { it.uri == photo.uri }
                    }, onLongClick = { if (!selecting) viewerIndex = photos.indexOfFirst { it.uri == photo.uri } })
                }
            }
        }
    }
    viewerIndex?.let { index ->
        PhotoViewerScreen(
            photos = photos,
            initialIndex = index,
            categories = categories,
            onClose = { viewerIndex = null },
            onOpenTrash = { viewerIndex = null; onTrash() },
            onStageDelete = { photo, previewWasOpen ->
                val group = photos
                photos = photos.filterNot { it.uri == photo.uri }
                onStageDelete(listOf(photo), photo.uri, previewWasOpen, group)
                Toast.makeText(context, "已放入删除暂存区", Toast.LENGTH_SHORT).show()
            },
            onMove = { photo, target ->
                if (movePhoto(context, photo, target)) {
                    photos = photos.filterNot { it.uri == photo.uri }
                }
            },
            stagedCount = stagedPhotos.size,
            canUndo = canUndo,
            onUndo = onUndo,
            showDonePage = false,
            onQuickNote = onQuickNote,
        )
    }
    previewIndex?.let { index ->
        PhotoPreviewScreen(photos = photos, initialIndex = index, onClose = { previewIndex = null })
    }
}

@Composable
private fun Modifier.photoGridDragSelection(
    enabled: Boolean,
    photos: List<PhotoItem>,
    selected: Set<Uri>,
    bounds: Map<Uri, Rect>,
    gridOrigin: Offset,
    onSelectionChange: (Uri, Boolean) -> Unit,
): Modifier {
    val latestEnabled = rememberUpdatedState(enabled)
    val latestPhotos = rememberUpdatedState(photos)
    val latestSelected = rememberUpdatedState(selected)
    val latestBounds = rememberUpdatedState(bounds)
    val latestOrigin = rememberUpdatedState(gridOrigin)
    val latestOnSelectionChange = rememberUpdatedState(onSelectionChange)
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(pass = PointerEventPass.Initial, requireUnconsumed = false)
            if (!latestEnabled.value) return@awaitEachGesture
            val downRoot = down.position + latestOrigin.value
            val startPhoto = latestPhotos.value.firstOrNull { latestBounds.value[it.uri]?.contains(downRoot) == true }
                ?: return@awaitEachGesture
            val baseSelected = latestSelected.value
            val shouldSelect = startPhoto.uri !in baseSelected
            val marqueeUris = mutableSetOf<Uri>()
            var selectingDrag = false
            var finished = false

            // 拖选按“起手点到当前点围成的矩形”算，不是只管手指划过的路径。
            fun updateMarquee(currentRoot: Offset) {
                val left = minOf(downRoot.x, currentRoot.x)
                val right = maxOf(downRoot.x, currentRoot.x)
                val top = minOf(downRoot.y, currentRoot.y)
                val bottom = maxOf(downRoot.y, currentRoot.y)
                val inside = latestPhotos.value.filter { photo ->
                    val rect = latestBounds.value[photo.uri] ?: return@filter false
                    rect.right >= left && rect.left <= right && rect.bottom >= top && rect.top <= bottom
                }.mapTo(HashSet()) { it.uri }
                inside.forEach { uri ->
                    if (uri !in marqueeUris) latestOnSelectionChange.value(uri, shouldSelect)
                }
                (marqueeUris - inside).forEach { uri ->
                    // 矩形缩回来时，恢复这些照片在起手前的选中状态
                    latestOnSelectionChange.value(uri, uri in baseSelected)
                }
                marqueeUris.clear()
                marqueeUris.addAll(inside)
            }

            while (!finished) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                val point = change.position
                if (change.pressed) {
                    if (!selectingDrag && (point - down.position).getDistance() > viewConfiguration.touchSlop) {
                        selectingDrag = true
                        change.consume()
                        updateMarquee(downRoot)
                    }
                    if (selectingDrag) {
                        change.consume()
                        updateMarquee(point + latestOrigin.value)
                    }
                } else finished = true
            }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun PhotoThumb(
    photo: PhotoItem,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    kept: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    onBoundsChanged: ((Rect?) -> Unit)? = null,
) {
    val context = LocalContext.current
    val bitmapState = produceState<Bitmap?>(
        initialValue = PhotoBitmapCache.get(photo, 480),
        key1 = photo.uri,
    ) { value = loadPhotoBitmap(context, photo, 480) }
    DisposableEffect(photo.uri) {
        onDispose { onBoundsChanged?.invoke(null) }
    }
    Box(modifier.padding(2.dp).fillMaxWidth().aspectRatio(1f).onGloballyPositioned { coordinates -> onBoundsChanged?.invoke(coordinates.boundsInRoot()) }.combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        val bitmap: Bitmap? = bitmapState.value
        if (bitmap != null) Image(bitmap = bitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        if (selectionMode) {
            Surface(
                color = if (selected) Moss else Color.Black.copy(alpha = .48f),
                shape = CircleShape,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(26.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        if (selected) Icons.Filled.Check else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = if (selected) "已选择" else "未选择",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        } else if (kept) {
            Surface(
                color = Moss.copy(alpha = .92f),
                shape = RoundedCornerShape(50),
                modifier = Modifier.align(Alignment.BottomStart).padding(6.dp),
            ) {
                Row(
                    Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                    Text("已保留", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 3.dp))
                }
            }
        }
    }
}

@Composable
private fun PhotoPreviewScreen(
    photos: List<PhotoItem>,
    initialIndex: Int,
    onClose: () -> Unit,
    onSeen: (PhotoItem) -> Unit = {},
) {
    if (photos.isEmpty()) {
        onClose()
        return
    }
    val context = LocalContext.current
    val pagerState = rememberPagerState(initialPage = initialIndex.coerceIn(0, photos.lastIndex), pageCount = { photos.size })
    val currentPhoto = photos.getOrNull(pagerState.currentPage)
    var expandedImage by remember { mutableStateOf(false) }
    LaunchedEffect(currentPhoto?.uri) { currentPhoto?.let(onSeen) }
    BackHandler(onBack = onClose)
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Surface(color = Color.Black, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(WindowInsets.safeDrawing.asPaddingValues()).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回", tint = Color.White) }
            Column(Modifier.weight(1f).padding(start = 4.dp)) {
                Text(currentPhoto?.name.orEmpty(), color = Color.White, maxLines = 1, style = MaterialTheme.typography.bodySmall)
                Text(formatMediaDate(currentPhoto?.dateMillis ?: 0L), color = Color.White.copy(alpha = .72f), style = MaterialTheme.typography.labelSmall)
            }
            Text("${pagerState.currentPage + 1} / ${photos.size}", color = Color.White, style = MaterialTheme.typography.labelLarge)
            IconButton(onClick = { currentPhoto?.let { sharePhoto(context, it) } }, enabled = currentPhoto != null) {
                Icon(Icons.Filled.Share, "分享照片", tint = Color.White)
            }
        }
        }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1,
                key = { page -> photos[page].uri },
            ) { page ->
                ZoomablePhotoPageImage(photos[page], onLongPress = { expandedImage = !expandedImage })
            }
        }
    }
}

private const val PHOTO_VIEWER_PREFS = "photo_viewer_settings"
private const val KEY_DOUBLE_TAP_KEEPS = "double_tap_keeps" // 旧版布尔值，仅用于迁移
private const val KEY_VIEWER_MODE = "viewer_mode"
private const val VIEWER_MODE_KEEP = "keep" // 双击保留，上下滑删除
private const val VIEWER_MODE_DELETE = "delete" // 双击删除，上下滑保留
private const val VIEWER_MODE_KEEP_BROWSE = "keep_browse" // 双击保留，上下滑只浏览
private const val VIEWER_MODE_DELETE_BROWSE = "delete_browse" // 双击删除，上下滑只浏览
private const val VIEWER_MODE_BROWSE_LEGACY = "browse" // v0.11.53 的旧值
private const val KEY_SHOW_FLOATING_BUTTONS = "show_floating_buttons"
private const val KEY_FLOATING_ON_LEFT = "floating_on_left"

private fun readViewerMode(prefs: SharedPreferences): String {
    return when (val saved = prefs.getString(KEY_VIEWER_MODE, null)) {
        VIEWER_MODE_BROWSE_LEGACY -> VIEWER_MODE_KEEP_BROWSE
        null -> if (prefs.getBoolean(KEY_DOUBLE_TAP_KEEPS, true)) VIEWER_MODE_KEEP else VIEWER_MODE_DELETE
        else -> saved
    }
}

private fun viewerDoubleTapKeeps(mode: String): Boolean =
    mode == VIEWER_MODE_KEEP || mode == VIEWER_MODE_KEEP_BROWSE

private fun viewerSwipeDecides(mode: String): Boolean =
    mode == VIEWER_MODE_KEEP || mode == VIEWER_MODE_DELETE

private fun saveViewerMode(prefs: SharedPreferences, mode: String) {
    prefs.edit()
        .putString(KEY_VIEWER_MODE, mode)
        .putBoolean(KEY_DOUBLE_TAP_KEEPS, viewerDoubleTapKeeps(mode))
        .apply()
}

private const val ORGANIZE_PREFS = "organize_settings"
private const val KEY_PHOTO_GROUP_SIZE = "photo_group_size"
private const val KEY_VIDEO_GROUP_SIZE = "video_group_size"
private const val KEY_GAME_ROUND_SIZE = "game_round_size"
private const val KEY_GAME_CLICK_KEEPS = "game_click_keeps"

@Composable
private fun ViewerSettingRow(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) Moss.copy(alpha = .16f) else Color.White,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = Ink,
            )
            if (selected) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = Moss, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun GroupDonePanel(
    keptCount: Int,
    deletedCount: Int,
    stagedCount: Int,
    nextEnabled: Boolean,
    onNextGroup: () -> Unit,
    onViewTrash: () -> Unit,
    onExitOverview: () -> Unit,
) {
    val context = LocalContext.current
    val photoToday = StatsStore.photoToday(context)
    val videoToday = StatsStore.videoToday(context)
    val photoTotal = StatsStore.photoTotal(context)
    val videoTotal = StatsStore.videoTotal(context)
    Box(
        Modifier.fillMaxSize().background(Paper),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(64.dp).background(Mint, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = Moss, modifier = Modifier.size(34.dp))
            }
            Text(
                "本组已整理完",
                color = Ink,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 16.dp),
            )
            Text(
                "保留 $keptCount · 删除 $deletedCount" + if (stagedCount > 0) " · 暂存区 $stagedCount" else "",
                color = Muted,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 6.dp),
            )
            Text(
                "今天 $photoToday 张照片 · $videoToday 个视频",
                color = Moss,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 10.dp),
            )
            Text(
                "累计 $photoTotal 张照片 · $videoTotal 个视频",
                color = Muted,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
            NextGroupButton(
                label = "下一组",
                onClick = onNextGroup,
                enabled = nextEnabled,
                modifier = Modifier.fillMaxWidth(0.8f).padding(top = 24.dp),
            )
            Surface(
                onClick = onViewTrash,
                shape = RoundedCornerShape(15.dp),
                color = Color.White,
                modifier = Modifier.fillMaxWidth(0.8f).padding(top = 10.dp).height(46.dp).border(1.dp, Mint, RoundedCornerShape(15.dp)),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        if (stagedCount > 0) "查看暂存区（$stagedCount）" else "查看暂存区",
                        color = Ink,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            TextButton(onClick = onExitOverview, modifier = Modifier.padding(top = 4.dp)) { Text("退出到总览", color = Moss) }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun PhotoViewerScreen(
    photos: List<PhotoItem>,
    initialIndex: Int,
    categories: List<Category>,
    onClose: () -> Unit,
    onOpenTrash: () -> Unit,
    onStageDelete: (PhotoItem, Boolean) -> Unit,
    onMove: (PhotoItem, Category) -> Unit,
    onKeep: (PhotoItem) -> Unit = {},
    onSeen: (PhotoItem) -> Unit = {},
    stagedCount: Int,
    canUndo: Boolean,
    onUndo: () -> Unit,
    autoPlayEnabled: Boolean = false,
    onNextGroup: () -> List<PhotoItem> = { emptyList() },
    onExitOverview: () -> Unit = {},
    showDonePage: Boolean = true,
    onQuickNote: (() -> Unit)? = null,
) {
    val startItems = remember { photos }
    var items by remember { mutableStateOf(startItems) }
    if (items.isEmpty()) { onClose(); return }
    val context = LocalContext.current
    val pagerState = rememberPagerState(initialPage = initialIndex.coerceIn(0, startItems.lastIndex), pageCount = { items.size + (if (showDonePage) 1 else 0) })
    val scope = rememberCoroutineScope()
    var autoPlaying by remember { mutableStateOf(false) }
    var autoDeleteDelayMillis by remember { mutableStateOf(1500L) }
    var expandedImage by remember { mutableStateOf(false) }
    var pendingPhotoMove by remember { mutableStateOf<Pair<PhotoItem, Category>?>(null) }
    val latestOnMove = rememberUpdatedState(onMove)

    val viewerPrefs = remember(context) { context.getSharedPreferences(PHOTO_VIEWER_PREFS, Context.MODE_PRIVATE) }
    var viewerMode by remember { mutableStateOf(readViewerMode(viewerPrefs)) }
    val doubleTapKeeps = viewerDoubleTapKeeps(viewerMode)
    val swipeDecides = viewerSwipeDecides(viewerMode)
    fun setViewerMode(mode: String) {
        viewerMode = mode
        saveViewerMode(viewerPrefs, mode)
    }
    var settingsOpen by remember { mutableStateOf(false) }
    var keptUris by remember { mutableStateOf(setOf<String>()) }
    var deletedUris by remember { mutableStateOf(setOf<String>()) }
    var showFloatingButtons by remember { mutableStateOf(viewerPrefs.getBoolean(KEY_SHOW_FLOATING_BUTTONS, true)) }
    var floatingOnLeft by remember { mutableStateOf(viewerPrefs.getBoolean(KEY_FLOATING_ON_LEFT, false)) }
    val decisionStack = remember { mutableStateListOf<Pair<String, Boolean>>() }

    var ignoreNextSettle by remember { mutableStateOf(false) }
    // 本组照片在浏览期间保持稳定：保留不从这里移除，可以来回滑
    fun dropLocally(photo: PhotoItem) {
        val index = items.indexOfFirst { it.uri == photo.uri }
        if (index < 0) return
        val next = items.filterNot { it.uri == photo.uri }
        items = next
        if (next.isEmpty()) { onClose(); return }
        val target = index.coerceIn(0, next.lastIndex)
        ignoreNextSettle = true
        scope.launch { pagerState.scrollToPage(target) }
    }

    val photoMoveRequest = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val move = pendingPhotoMove
        pendingPhotoMove = null
        if (result.resultCode == android.app.Activity.RESULT_OK && move != null) {
            runCatching { latestOnMove.value(move.first, move.second) }
                .onFailure { Toast.makeText(context, "照片移动失败，仍保留在原位置", Toast.LENGTH_SHORT).show() }
        }
    }
    val currentPhoto = if (pagerState.currentPage < items.size) items[pagerState.currentPage] else null
    val onDonePage = showDonePage && pagerState.currentPage >= items.size

    // 决定先只记在本地，退出浏览时统一生效，所以随时能改回来
    fun decidePhoto(photo: PhotoItem, keep: Boolean) {
        val key = photo.uri.toString()
        if (keep) {
            deletedUris = deletedUris - key
            keptUris = keptUris + key
        } else {
            keptUris = keptUris - key
            deletedUris = deletedUris + key
        }
        decisionStack.removeAll { it.first == key }
        decisionStack.add(key to keep)
    }
    fun toggleDecision(photo: PhotoItem) {
        val key = photo.uri.toString()
        val nextKeep = when {
            key in keptUris -> false
            key in deletedUris -> true
            else -> doubleTapKeeps
        }
        decidePhoto(photo, nextKeep)
    }
    fun undoDecision(): Boolean {
        val last = decisionStack.removeLastOrNull() ?: return false
        if (last.second) keptUris = keptUris - last.first else deletedUris = deletedUris - last.first
        return true
    }
    fun goNextPage() {
        val page = pagerState.currentPage
        val lastPage = items.size + (if (showDonePage) 1 else 0) - 1
        if (page >= lastPage) return
        ignoreNextSettle = true
        scope.launch { pagerState.animateScrollToPage(page + 1) }
    }
    var appliedDecision by remember { mutableStateOf(false) }
    fun applyDecisions() {
        if (appliedDecision) return
        appliedDecision = true
        val kept = keptUris
        val deleted = deletedUris
        items.forEach { photo ->
            val key = photo.uri.toString()
            when {
                key in kept -> onKeep(photo)
                key in deleted -> onStageDelete(photo, false)
            }
        }
    }
    fun closeAndApply() {
        applyDecisions()
        onClose()
    }
    fun finishGroup(action: () -> Unit) {
        applyDecisions()
        onClose()
        action()
    }

    LaunchedEffect(currentPhoto?.uri) { expandedImage = false }
    LaunchedEffect(autoPlayEnabled, autoPlaying, autoDeleteDelayMillis, currentPhoto?.uri) {
        if (autoPlayEnabled && autoPlaying) {
            delay(autoDeleteDelayMillis)
            val photo = currentPhoto ?: return@LaunchedEffect
            val key = photo.uri.toString()
            if (key !in keptUris && key !in deletedUris) decidePhoto(photo, keep = false)
            if (pagerState.currentPage < items.size) goNextPage() else autoPlaying = false
        }
    }
    BackHandler(onBack = {
        if (expandedImage) {
            expandedImage = false
        } else if (pagerState.currentPage >= items.size && items.isNotEmpty()) {
            ignoreNextSettle = true
            scope.launch { pagerState.animateScrollToPage(items.lastIndex) }
        } else {
            closeAndApply()
        }
    })
    // 上下滑只做一件事：按当前模式给刚离开的那张下决定，然后画面已经是下一张
    var lastSettledPage by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(pagerState.settledPage) {
        val page = pagerState.settledPage
        val previousPage = lastSettledPage
        lastSettledPage = page
        if (ignoreNextSettle) {
            ignoreNextSettle = false
            return@LaunchedEffect
        }
        if (previousPage == null || previousPage == page) return@LaunchedEffect
        val previousPhoto = items.getOrNull(previousPage) ?: return@LaunchedEffect
        if (!swipeDecides) return@LaunchedEffect
        val key = previousPhoto.uri.toString()
        if (key in keptUris || key in deletedUris) return@LaunchedEffect
        decidePhoto(previousPhoto, keep = !doubleTapKeeps)
    }
    // 下一组：在同一个大屏里直接换成下一组的第一张，不退回总览
    fun loadNextGroup() {
        applyDecisions()
        val next = onNextGroup()
        if (next.isEmpty()) {
            onClose()
            return
        }
        items = next
        keptUris = emptySet()
        deletedUris = emptySet()
        decisionStack.clear()
        appliedDecision = false
        expandedImage = false
        autoPlaying = false
        lastSettledPage = 0
        ignoreNextSettle = true
        scope.launch { pagerState.scrollToPage(0) }
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1,
            key = { page -> if (page < items.size) "photo-${items[page].uri}" else "group-done" },
        ) { page ->
            if (page >= items.size) {
                GroupDonePanel(
                    keptCount = keptUris.size,
                    deletedCount = deletedUris.size,
                    stagedCount = stagedCount + deletedUris.size,
                    nextEnabled = true,
                    onNextGroup = { loadNextGroup() },
                    onViewTrash = { finishGroup(onOpenTrash) },
                    onExitOverview = { finishGroup(onExitOverview) },
                )
            } else {
                val pagePhoto = items[page]
                ZoomablePhotoPageImage(
                    pagePhoto,
                    onLongPress = { expandedImage = !expandedImage },
                    onTap = {
                        if (expandedImage) expandedImage = false
                        else if (autoPlaying) autoPlaying = false
                    },
                    onDoubleTap = {
                        toggleDecision(pagePhoto)
                        goNextPage()
                    },
                )
            }
        }
        if (!expandedImage && !onDonePage) {
            Row(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = .66f), Color.Transparent)))
                    .padding(WindowInsets.safeDrawing.asPaddingValues())
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { closeAndApply() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回", tint = Color.White) }
                Column(Modifier.weight(1f)) {
                    Text(if (onDonePage) "整理完成" else "${pagerState.currentPage + 1} / ${items.size}", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (onDonePage) "本组照片已全部处理" else when (viewerMode) {
                            VIEWER_MODE_KEEP -> "双击保留·跳下一张 · 上下滑删除"
                            VIEWER_MODE_DELETE -> "双击删除·跳下一张 · 上下滑保留"
                            VIEWER_MODE_KEEP_BROWSE -> "双击保留·跳下一张 · 上下滑只浏览"
                            else -> "双击删除·跳下一张 · 上下滑只浏览"
                        },
                        color = Color.White.copy(alpha = .72f),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                    )
                }
                IconButton(onClick = { settingsOpen = true }) {
                    Icon(Icons.Filled.Settings, "浏览设置", tint = Color.White)
                }
                IconButton(
                    onClick = { if (!undoDecision()) onUndo() },
                    enabled = decisionStack.isNotEmpty() || canUndo,
                ) {
                    Icon(
                        Icons.Filled.Undo,
                        "撤回上一步",
                        tint = if (decisionStack.isNotEmpty() || canUndo) Color.White else Color.White.copy(alpha = .35f),
                    )
                }
                IconButton(onClick = { currentPhoto?.let { sharePhoto(context, it) } }, enabled = currentPhoto != null) {
                    Icon(Icons.Filled.Share, "分享照片", tint = Color.White)
                }
                IconButton(onClick = { closeAndApply(); onOpenTrash() }) {
                    Box {
                        Icon(Icons.Filled.DeleteOutline, "照片删除暂存区", tint = Color.White)
                        CountBadge(stagedCount + deletedUris.size, Modifier.align(Alignment.TopEnd))
                    }
                }
            }
            // 当前照片的决策状态：❤️ 保留 / ✗ 已删
            currentPhoto?.let { photo ->
                val key = photo.uri.toString()
                val keptNow = key in keptUris
                val deletedNow = key in deletedUris
                if (keptNow || deletedNow) {
                    Row(
                        Modifier
                            .align(Alignment.TopStart)
                            .padding(WindowInsets.safeDrawing.asPaddingValues())
                            .padding(start = 16.dp, top = 64.dp)
                            .background(Color.Black.copy(alpha = .5f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (keptNow) Icons.Filled.Favorite else Icons.Filled.Close,
                            contentDescription = null,
                            tint = if (keptNow) Color(0xFFFF5A7A) else Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            if (keptNow) "已保留" else "已删除",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
            }
            // 大屏沉浸模式：留一个明确的「退出大屏」按钮，避免只剩长按才能还原
            if (expandedImage && !onDonePage) {
                Row(
                    Modifier
                        .align(Alignment.TopEnd)
                        .zIndex(6f)
                        .padding(WindowInsets.safeDrawing.asPaddingValues())
                        .padding(top = 8.dp, end = 12.dp)
                        .background(Color.Black.copy(alpha = .42f), RoundedCornerShape(50))
                        .clickable { expandedImage = false }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Filled.FullscreenExit,
                        contentDescription = "退出大屏",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        "退出大屏",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
            // 悬浮按钮：默认显示，可在设置里隐藏 / 换边
            if (showFloatingButtons && !expandedImage && !onDonePage) {
                Column(
                    Modifier
                        .align(if (floatingOnLeft) Alignment.CenterStart else Alignment.CenterEnd)
                        .padding(start = if (floatingOnLeft) 12.dp else 0.dp, end = if (floatingOnLeft) 0.dp else 12.dp)
                        .zIndex(5f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (autoPlayEnabled) {
                        Box(
                            Modifier
                                .size(46.dp)
                                .background(Color.Black.copy(alpha = .45f), CircleShape)
                                .clickable { autoPlaying = !autoPlaying },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (autoPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (autoPlaying) "暂停自动整理" else "开始自动整理",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Box(
                        Modifier
                            .size(46.dp)
                            .background(Color.Black.copy(alpha = .45f), CircleShape)
                            .clickable {
                                currentPhoto?.let { photo ->
                                    decidePhoto(photo, keep = true)
                                    goNextPage()
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = "保留", tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                    Box(
                        Modifier
                            .size(46.dp)
                            .background(Color.Black.copy(alpha = .45f), CircleShape)
                            .clickable {
                                currentPhoto?.let { photo ->
                                    decidePhoto(photo, keep = false)
                                    goNextPage()
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "删除", tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                    Box(
                        Modifier
                            .size(46.dp)
                            .background(Color.Black.copy(alpha = .45f), CircleShape)
                            .clickable { onQuickNote?.invoke() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "记录灵感", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
            }
            // 底部悬浮：名称 / 日期 / 分类
            if (!onDonePage) Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .78f))))
                    .padding(WindowInsets.safeDrawing.asPaddingValues())
                    .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 10.dp),
            ) {
                Text(
                    currentPhoto?.name.orEmpty(),
                    color = Color.White,
                    maxLines = 1,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    formatMediaDate(currentPhoto?.dateMillis ?: 0L),
                    color = Color.White.copy(alpha = .66f),
                    maxLines = 1,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(top = 2.dp),
                )
                LazyRow(
                    modifier = Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(categories, key = { it.name }) { target ->
                        TextButton(
                            onClick = {
                                val photo = currentPhoto ?: return@TextButton
                                try {
                                    onMove(photo, target)
                                    dropLocally(photo)
                                } catch (error: android.app.RecoverableSecurityException) {
                                    pendingPhotoMove = photo to target
                                    photoMoveRequest.launch(androidx.activity.result.IntentSenderRequest.Builder(error.userAction.actionIntent.intentSender).build())
                                } catch (_: SecurityException) {
                                    if (Build.VERSION.SDK_INT >= 30) {
                                        runCatching {
                                            val request = MediaStore.createWriteRequest(context.contentResolver, listOf(photo.uri))
                                            pendingPhotoMove = photo to target
                                            photoMoveRequest.launch(androidx.activity.result.IntentSenderRequest.Builder(request.intentSender).build())
                                        }.onFailure {
                                            pendingPhotoMove = null
                                            Toast.makeText(context, "没有权限修改照片，无法移到「${target.name}」", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        Toast.makeText(context, "系统版本过低，无法移到「${target.name}」", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.background(Color.White.copy(alpha = .14f), CircleShape),
                        ) {
                            Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = Color(0xFFB9E7C8), modifier = Modifier.size(14.dp))
                            Text(" ${target.name}", color = Color.White, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
        if (settingsOpen) {
            AlertDialog(
                onDismissRequest = { settingsOpen = false },
                title = { Text("照片浏览设置") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("整理方式", style = MaterialTheme.typography.labelLarge, color = Muted)
                        ViewerSettingRow("双击保留 · 上下滑删除", viewerMode == VIEWER_MODE_KEEP) {
                            setViewerMode(VIEWER_MODE_KEEP)
                        }
                        ViewerSettingRow("双击删除 · 上下滑保留", viewerMode == VIEWER_MODE_DELETE) {
                            setViewerMode(VIEWER_MODE_DELETE)
                        }
                        ViewerSettingRow("双击保留 · 上下滑只浏览", viewerMode == VIEWER_MODE_KEEP_BROWSE) {
                            setViewerMode(VIEWER_MODE_KEEP_BROWSE)
                        }
                        ViewerSettingRow("双击删除 · 上下滑只浏览", viewerMode == VIEWER_MODE_DELETE_BROWSE) {
                            setViewerMode(VIEWER_MODE_DELETE_BROWSE)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("悬浮按钮", style = MaterialTheme.typography.labelLarge, color = Muted)
                        ViewerSettingRow(if (showFloatingButtons) "显示" else "隐藏", showFloatingButtons) {
                            showFloatingButtons = !showFloatingButtons
                            viewerPrefs.edit().putBoolean(KEY_SHOW_FLOATING_BUTTONS, showFloatingButtons).apply()
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ViewerSettingRow("显示在左侧", floatingOnLeft, Modifier.weight(1f)) {
                                floatingOnLeft = true
                                viewerPrefs.edit().putBoolean(KEY_FLOATING_ON_LEFT, true).apply()
                            }
                            ViewerSettingRow("显示在右侧", !floatingOnLeft, Modifier.weight(1f)) {
                                floatingOnLeft = false
                                viewerPrefs.edit().putBoolean(KEY_FLOATING_ON_LEFT, false).apply()
                            }
                        }
                        if (autoPlayEnabled) {
                            Spacer(Modifier.height(6.dp))
                            Text("自动整理", style = MaterialTheme.typography.labelLarge, color = Muted)
                            ViewerSettingRow(if (autoPlaying) "自动整理：开" else "自动整理：关", autoPlaying) {
                                autoPlaying = !autoPlaying
                            }
                            Text("每张停留", style = MaterialTheme.typography.bodySmall, color = Muted)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(1000L, 1500L, 2000L, 2500L).forEach { option ->
                                    val selected = option == autoDeleteDelayMillis
                                    Surface(
                                        onClick = { autoDeleteDelayMillis = option },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) Moss else Color.White,
                                        contentColor = if (selected) Color.White else Ink,
                                    ) {
                                        Text(
                                            if (option % 1000 == 0L) "${option / 1000} 秒" else "${option / 1000}.5 秒",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { settingsOpen = false }) { Text("完成") } },
            )
        }
    }
}
@Composable
private fun DeleteBurstOverlay(trigger: Int, modifier: Modifier = Modifier) {
    var burstKey by remember { mutableStateOf(0) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(trigger) {
        if (trigger <= 0) return@LaunchedEffect
        burstKey += 1
        visible = true
        delay(650)
        visible = false
    }
    if (!visible) return
    val progress = remember(burstKey) { Animatable(0f) }
    LaunchedEffect(burstKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing))
    }
    val p = progress.value
    val scale = if (p < 0.35f) 0.6f + (p / 0.35f) * 0.7f else 1.3f - (p - 0.35f) / 0.65f * 0.3f
    val alpha = if (p < 0.6f) 1f else (1f - (p - 0.6f) / 0.4f).coerceIn(0f, 1f)
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(148.dp)
                .graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.Close,
                contentDescription = "删除",
                tint = Color(0xFFFF6B5B),
                modifier = Modifier.size(112.dp).graphicsLayer { this.alpha = 0.42f },
            )
            Icon(
                Icons.Filled.Close,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(84.dp).graphicsLayer { this.alpha = 0.9f },
            )
        }
    }
}

@Composable
private fun AutoSpeedMenu(
    expanded: Boolean,
    delayMillis: Long,
    onDismiss: () -> Unit,
    onPick: (Long) -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = Color(0xFFF3FAFC),
        modifier = Modifier.width(248.dp),
    ) {
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                "自动整理速度",
                color = Ink,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Text(
                "每张照片停留时间",
                color = Muted,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
            )
            listOf(1000L, 1500L, 2000L, 2500L).forEach { option ->
                val selected = option == delayMillis
                val seconds = option / 1000
                val label = if (option % 1000 == 0L) "$seconds 秒" else "${seconds}.5 秒"
                Surface(
                    onClick = { onPick(option) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) Moss else Color.White,
                    contentColor = if (selected) Color.White else Ink,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            label,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        )
                        if (selected) {
                            Text("当前", style = MaterialTheme.typography.labelSmall)
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeepLikeOverlay(trigger: Int, modifier: Modifier = Modifier) {
    var burstKey by remember { mutableStateOf(0) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(trigger) {
        if (trigger <= 0) return@LaunchedEffect
        burstKey += 1
        visible = true
        delay(650)
        visible = false
    }
    if (!visible) return
    val progress = remember(burstKey) { Animatable(0f) }
    LaunchedEffect(burstKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing))
    }
    val p = progress.value
    val scale = if (p < 0.35f) 0.6f + (p / 0.35f) * 0.7f else 1.3f - (p - 0.35f) / 0.65f * 0.3f
    val alpha = if (p < 0.6f) 1f else (1f - (p - 0.6f) / 0.4f).coerceIn(0f, 1f)
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(148.dp)
                .graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.Check,
                contentDescription = "保留",
                tint = Color.White,
                modifier = Modifier.size(112.dp).graphicsLayer { this.alpha = 0.42f },
            )
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(84.dp).graphicsLayer { this.alpha = 0.8f },
            )
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                tint = Color(0xFFB9E7C8),
                modifier = Modifier.size(64.dp).graphicsLayer { this.alpha = 0.35f },
            )
        }
    }
}

@Composable
private fun PhotoPageImage(photo: PhotoItem) {
    val context = LocalContext.current
    val bitmapState = produceState<Bitmap?>(initialValue = null, key1 = photo.uri) { value = loadPhotoBitmap(context, photo, 2048) }
    val bitmap: Bitmap? = bitmapState.value
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (bitmap != null) Image(bitmap = bitmap.asImageBitmap(), contentDescription = photo.name, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
    }
}

@Composable
private fun ZoomablePhotoPageImage(
    photo: PhotoItem,
    onLongPress: (() -> Unit)? = null,
    onTap: (() -> Unit)? = null,
    onDoubleTap: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val bitmapState = produceState<Bitmap?>(initialValue = null, key1 = photo.uri) {
        value = loadPhotoBitmap(context, photo, 4096)
    }
    var scale by remember(photo.uri) { mutableStateOf(1f) }
    var translation by remember(photo.uri) { mutableStateOf(Offset.Zero) }
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(photo.uri) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.none { it.pressed }) break
                        if (event.changes.count { it.pressed } >= 2) {
                            scale = (scale * event.calculateZoom()).coerceIn(1f, 6f)
                            translation += event.calculatePan()
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
            }
            .pointerInput(photo.uri) {
                detectTapGestures(
                    onTap = onTap?.let { callback -> { _: Offset -> callback() } },
                    onLongPress = onLongPress?.let { callback -> { _: Offset -> callback() } },
                    onDoubleTap = {
                    if (onDoubleTap != null) onDoubleTap()
                    else {
                        scale = if (scale > 1.05f) 1f else 2f
                        if (scale == 1f) translation = Offset.Zero
                    }
                })
            },
        contentAlignment = Alignment.Center,
    ) {
        bitmapState.value?.let { bitmap ->
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = photo.name,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = translation.x
                    translationY = translation.y
                },
                contentScale = ContentScale.Fit,
            )
        }
    }
}

private object PhotoBitmapCache {
    private const val MAX_BYTES = 48 * 1024 * 1024
    private val cache = object : LruCache<String, Bitmap>(MAX_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount
    }

    private fun key(photo: PhotoItem, maxDimension: Int): String =
        "${photo.uri}|${photo.dateMillis}|${photo.sizeBytes}|$maxDimension"

    fun get(photo: PhotoItem, maxDimension: Int): Bitmap? = synchronized(cache) { cache.get(key(photo, maxDimension)) }

    fun put(photo: PhotoItem, maxDimension: Int, bitmap: Bitmap) {
        synchronized(cache) { cache.put(key(photo, maxDimension), bitmap) }
    }

    fun diskFile(context: Context, photo: PhotoItem, maxDimension: Int): File {
        val key = key(photo, maxDimension)
        val hash = MessageDigest.getInstance("SHA-256").digest(key.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return File(File(context.cacheDir, "photo-thumbnails"), "$hash.jpg")
    }
}

private suspend fun loadPhotoBitmap(context: Context, photo: PhotoItem, maxDimension: Int): Bitmap? = withContext(Dispatchers.IO) {
    PhotoBitmapCache.get(photo, maxDimension)?.let { return@withContext it }
    val diskFile = if (maxDimension <= 480) PhotoBitmapCache.diskFile(context, photo, maxDimension) else null
    diskFile?.takeIf { it.isFile }?.let { cachedFile ->
        BitmapFactory.decodeFile(cachedFile.absolutePath)?.let { bitmap ->
            PhotoBitmapCache.put(photo, maxDimension, bitmap)
            return@withContext bitmap
        }
    }
    decodePhotoBitmap(context, photo, maxDimension)?.also { bitmap ->
        PhotoBitmapCache.put(photo, maxDimension, bitmap)
        if (diskFile != null) runCatching {
            diskFile.parentFile?.mkdirs()
            val temporary = File(diskFile.parentFile, "${diskFile.name}.${Thread.currentThread().id}.tmp")
            FileOutputStream(temporary).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 84, it) }
            if (!temporary.renameTo(diskFile)) temporary.delete()
        }
    }
}

private fun decodePhotoBitmap(context: Context, photo: PhotoItem, maxDimension: Int): Bitmap? = runCatching {
    val source = ImageDecoder.createSource(context.contentResolver, photo.uri)
    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        val sourceMax = maxOf(info.size.width, info.size.height)
        if (sourceMax > maxDimension) {
            val scale = maxDimension.toFloat() / sourceMax
            decoder.setTargetSize(
                (info.size.width * scale).toInt().coerceAtLeast(1),
                (info.size.height * scale).toInt().coerceAtLeast(1),
            )
        }
    }
}.getOrNull()

@Composable
private fun OrganizePhotosScreen(
    photos: List<PhotoItem>,
    categories: List<Category>,
    initialGroupUris: List<String>?,
    gameSessionGroupUris: List<String>?,
    onBack: () -> Unit,
    onStageDelete: (List<PhotoItem>, Uri?, Boolean, List<PhotoItem>) -> Unit,
    onKeepPhoto: (PhotoItem, List<PhotoItem>, Boolean) -> Unit,
    onGameStageDelete: (List<PhotoItem>, List<PhotoItem>, Uri?, Boolean) -> Unit,
    canUndo: Boolean,
    onUndo: () -> Unit,
    gameMode: Boolean,
    onGameModeChange: (Boolean) -> Unit,
    onRequireMembership: () -> Unit,
    membershipActive: Boolean,
    restoreVersion: Int,
    restoreViewerUri: String?,
    onRestoreViewerHandled: () -> Unit,
    onSeen: (Collection<PhotoItem>) -> Unit,
    onTrash: (List<PhotoItem>) -> Unit,
    trashCount: Int,
    weeklyMode: Boolean,
    inputVersion: Int,
    weeklyComplete: Boolean,
    onRestartWeekly: () -> Unit,
    onWeeklyComplete: () -> Unit,
    onQuickNote: () -> Unit,
    restorePreviewOpen: Boolean,
    onGroupChanged: (List<PhotoItem>) -> Unit,
    onGroupPresented: (Int) -> Unit,
) {
    val quickNote: () -> Unit = onQuickNote
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val organizeScope = rememberCoroutineScope()
    val sourcePhotos = remember(restoreVersion, inputVersion, photos) { photos }
    var selected by remember { mutableStateOf<Set<Uri>>(emptySet()) }
    var selecting by remember { mutableStateOf(false) }
    val selectionBounds = remember { mutableStateMapOf<Uri, Rect>() }
    var selectionGridOrigin by remember { mutableStateOf(Offset.Zero) }
    var viewerIndex by remember { mutableStateOf<Int?>(null) }
    var previewIndex by remember { mutableStateOf<Int?>(null) }
    var modeMenuExpanded by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf(MODE_RANDOM) }
    val organizePrefs = remember(context) { context.getSharedPreferences(ORGANIZE_PREFS, Context.MODE_PRIVATE) }
    var countText by remember { mutableStateOf(organizePrefs.getInt(KEY_PHOTO_GROUP_SIZE, 20).coerceIn(1, 500).toString()) }
    var selectedMonth by remember { mutableStateOf<String?>(null) }
    val count = countText.toIntOrNull()?.coerceIn(1, 500) ?: 20
    val restoredPhotos = sourcePhotos.orderedByUris(initialGroupUris) { it.uri }
    var batchPhotos by remember { mutableStateOf(if (initialGroupUris != null) restoredPhotos else if (weeklyMode) sourcePhotos else sourcePhotos.shuffled().take(count)) }
    var visiblePhotos by remember { mutableStateOf(batchPhotos) }
    var processedUris by remember { mutableStateOf<Set<Uri>>(emptySet()) }
    // 本次会话里已保留的照片：留在总览网格里（带“已保留”角标），但不再进大图决策流
    var keptUris by remember { mutableStateOf<Set<Uri>>(emptySet()) }
    val viewerPhotos = visiblePhotos.filterNot { it.uri in keptUris }
    var restoredGroupPending by remember { mutableStateOf(initialGroupUris != null) }
    var restoredPreviewPending by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!weeklyMode && !gameMode) onGroupPresented(visiblePhotos.size)
    }
    LaunchedEffect(visiblePhotos) { onGroupChanged(visiblePhotos) }
    LaunchedEffect(restoreVersion) {
        if (restoreVersion == 0 || initialGroupUris == null) return@LaunchedEffect
        val restored = sourcePhotos.orderedByUris(initialGroupUris) { it.uri }
        val restoredUris = restored.mapTo(HashSet()) { it.uri }
        batchPhotos = restored
        visiblePhotos = restored
        processedUris = processedUris - restoredUris
        keptUris = keptUris - restoredUris
        if (restorePreviewOpen) {
            restoredPreviewPending = true
        }
    }
    val monthOptions = remember(sourcePhotos) {
        sourcePhotos.mapNotNull { if (it.dateMillis > 0) SimpleDateFormat(MONTH_FORMAT, Locale.CHINA).format(Date(it.dateMillis)) else null }.distinct()
    }
    LaunchedEffect(mode, selectedMonth, weeklyMode) {
        if (restoredGroupPending) {
            restoredGroupPending = false
            return@LaunchedEffect
        }
        val available = sourcePhotos.filterNot { it.uri in processedUris }
        val nextBatch = if (weeklyMode) available else when (mode) {
            MODE_RANDOM -> available.shuffled().take(count)
            MODE_ALL -> available
            else -> available.filter { item -> selectedMonth == null || (item.dateMillis > 0 && SimpleDateFormat(MONTH_FORMAT, Locale.CHINA).format(Date(item.dateMillis)) == selectedMonth) }
        }
        batchPhotos = nextBatch
        visiblePhotos = nextBatch
        keptUris = emptySet()
    }
    LaunchedEffect(restoredPreviewPending, restoreViewerUri, visiblePhotos) {
        if (!restoredPreviewPending) return@LaunchedEffect
        val index = viewerPhotos.indexOfFirst { it.uri.toString() == restoreViewerUri }
        if (index >= 0) {
            viewerIndex = index
            restoredPreviewPending = false
        }
    }
    val remainingCount = sourcePhotos.count { it.uri !in processedUris }
    val batchComplete = batchPhotos.isNotEmpty() && batchPhotos.all { it.uri in processedUris }
    LaunchedEffect(restoreViewerUri, visiblePhotos) {
        if (gameMode) return@LaunchedEffect
        val uri = restoreViewerUri ?: return@LaunchedEffect
        val index = viewerPhotos.indexOfFirst { it.uri.toString() == uri }
        if (index >= 0) {
            viewerIndex = index
            onRestoreViewerHandled()
        }
    }
    BackHandler(onBack = onBack)
    if (weeklyMode && (weeklyComplete || photos.isEmpty())) {
        Scaffold(containerColor = Paper, topBar = {
            Row(Modifier.fillMaxWidth().padding(WindowInsets.safeDrawing.asPaddingValues()).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") }
                Text("整理本周照片", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = Moss, modifier = Modifier.size(44.dp))
                Text("本周没有待整理的照片", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp))
                Button(onClick = onRestartWeekly, modifier = Modifier.padding(top = 20.dp), shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFA25B), contentColor = Ink)) {
                    Text("重新整理")
                }
            }
        }
        return
    }
    // ORGANIZE_MODE_SWITCH
    if (gameMode) {
        PhotoDeleteGameScreen(
            photos = sourcePhotos,
            categories = categories,
            stagedCount = trashCount,
            canUndo = canUndo,
            onUndo = onUndo,
            onBack = onBack,
            onStageDelete = onGameStageDelete,
            onKeepPhoto = onKeepPhoto,
            initialBatchUris = if (weeklyMode) null else gameSessionGroupUris,
            restoreVersion = restoreVersion,
            restoreViewerUri = restoreViewerUri,
            onRestoreViewerHandled = onRestoreViewerHandled,
            onSeen = onSeen,
            onTrash = onTrash,
            onExitGame = { onGameModeChange(false) },
            onGroupChanged = onGroupChanged,
            onQuickNote = onQuickNote,
            onHome = { onBack() },
        )
        return
    }
    Scaffold(containerColor = Paper, topBar = {
        Row(Modifier.fillMaxWidth().padding(WindowInsets.safeDrawing.asPaddingValues()).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {

            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") }
            Column(Modifier.weight(1f)) { Text(if (weeklyMode) "整理本周照片" else "整理照片", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Text(if (weeklyMode) "本周 ${photos.size} 张" else "本次 ${photos.size} 张", style = MaterialTheme.typography.labelSmall, color = Muted) }
            if (!weeklyMode) {
                Box {
                    IconButton(onClick = { modeMenuExpanded = true }) { Icon(Icons.Filled.SwapHoriz, "切换整理模式", tint = Moss) }
                    if (modeMenuExpanded) {
                        AlertDialog(
                            onDismissRequest = { modeMenuExpanded = false },
                            containerColor = Mint,
                            title = { Text("选择整理方式", color = Ink, fontWeight = FontWeight.Bold) },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    listOf("普通整理" to true, "游戏删照片" to false).forEach { (label, selected) ->
                                        Surface(
                                            onClick = {
                                                onGameModeChange(!selected)
                                                modeMenuExpanded = false
                                            },
                                            color = if (selected) Color(0xFFB9EBDD) else Color.White,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth().pressFeedback(),
                                        ) {
                                            Row(
                                                Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(label, color = Ink, fontWeight = FontWeight.SemiBold)
                                                    Text(
                                                        if (selected) "当前模式" else "像切片游戏一样快速清理",
                                                        color = Muted,
                                                        style = MaterialTheme.typography.labelSmall,
                                                    )
                                                }
                                                if (selected) Icon(Icons.Filled.Check, "当前模式", tint = Moss)
                                            }
                                        }
                                    }
                                }
                            },
                            confirmButton = {},
                        )
                    }
                }
            }
            IconButton(onClick = onUndo, enabled = canUndo) { Icon(Icons.Filled.Undo, "撤回上一次暂存删除", tint = if (canUndo) Moss else Muted) }
            IconButton(onClick = { onTrash(visiblePhotos) }) {
                Box {
                    Icon(Icons.Filled.DeleteOutline, "删除暂存区", tint = Moss)
                    CountBadge(trashCount, Modifier.align(Alignment.TopEnd))
                }
            }
        }
    }) { p ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(p)
                .pointerInput(focusManager) {
                    awaitEachGesture {
                        awaitFirstDown(pass = PointerEventPass.Initial, requireUnconsumed = false)
                        focusManager.clearFocus()
                    }
                }
        ) {
            if (!weeklyMode) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(MODE_RANDOM, MODE_MONTH, MODE_ALL).forEach { item ->
                        TextButton(onClick = { if (item == MODE_RANDOM || membershipActive) mode = item else onRequireMembership() }) { Text(item, color = if (mode == item) Moss else Muted, fontWeight = if (mode == item) FontWeight.Bold else FontWeight.Normal) }
                    }
                }
            }
            if (!weeklyMode && mode == MODE_RANDOM) {
                if (membershipActive) BatchCountSelector("本次整理", countText, "张") { value ->
                    countText = value
                    value.toIntOrNull()?.coerceIn(1, 500)?.let { organizePrefs.edit().putInt(KEY_PHOTO_GROUP_SIZE, it).apply() }
                }
                else TextButton(onClick = onRequireMembership, modifier = Modifier.padding(horizontal = 12.dp)) { Text("自定义每组数量 · 会员") }
            } else if (!weeklyMode && monthOptions.isNotEmpty()) {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(monthOptions) { month ->
                        TextButton(onClick = { selectedMonth = month }) { Text(month, color = if (selectedMonth == month) Moss else Muted, fontWeight = if (selectedMonth == month) FontWeight.Bold else FontWeight.Normal) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (selecting) "已选 ${selected.size} 张"
                    else if (keptUris.isEmpty()) "共 ${visiblePhotos.size} 张，点击照片查看"
                    else "共 ${visiblePhotos.size} 张 · 已保留 ${keptUris.size} 张",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                    modifier = Modifier.weight(1f),
                )
                if (selecting) {
                    IconButton(onClick = {
                        if (selected.isEmpty()) {
                            Toast.makeText(context, "请先选择照片", Toast.LENGTH_SHORT).show()
                        } else {
                            val group = visiblePhotos
                            val staged = visiblePhotos.filter { it.uri in selected }
                            val finishedWeeklyBatch = weeklyMode && staged.size == visiblePhotos.size
                            processedUris = processedUris + staged.map { it.uri }
                            keptUris = keptUris - selected
                            visiblePhotos = visiblePhotos.filterNot { it.uri in selected }
                            onStageDelete(staged, null, false, group)
                            selected = emptySet()
                            selecting = false
                            Toast.makeText(context, "已放入删除暂存区", Toast.LENGTH_SHORT).show()
                            if (finishedWeeklyBatch) onWeeklyComplete()
                        }
                    }) { Icon(Icons.Filled.DeleteOutline, "暂存所选照片", tint = Moss) }
                }
                IconButton(onClick = { selecting = !selecting; selected = emptySet() }) { Icon(if (selecting) Icons.Filled.Close else Icons.Filled.CheckBox, if (selecting) "取消选择" else "选择照片", tint = Moss) }
            }
            if (!weeklyMode && mode == MODE_RANDOM) {
                NextGroupButton(
                    label = "下一组",
                    onClick = {
                        val nextBatch = sourcePhotos.filterNot { it.uri in processedUris }.shuffled().take(count)
                        batchPhotos = nextBatch
                        visiblePhotos = nextBatch
                        keptUris = emptySet()
                        selected = emptySet()
                        onGroupPresented(nextBatch.size)
                    },
                    enabled = remainingCount > 0,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            if (visiblePhotos.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("没有找到可整理的照片", color = Muted) }
            else Box(
                Modifier.fillMaxSize()
                    .onGloballyPositioned { selectionGridOrigin = it.positionInRoot() }
                    .photoGridDragSelection(selecting, visiblePhotos, selected, selectionBounds, selectionGridOrigin) { uri, shouldSelect ->
                        selected = if (shouldSelect) selected + uri else selected - uri
                    },
            ) {
                LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize(), contentPadding = PaddingValues(4.dp)) {
                    items(visiblePhotos, key = { it.uri.toString() }) { photo ->
                        val keptPhoto = photo.uri in keptUris
                        PhotoThumb(photo, selected = photo.uri in selected, selectionMode = selecting, kept = keptPhoto && !selecting, onBoundsChanged = { rect -> if (rect == null) selectionBounds.remove(photo.uri) else selectionBounds[photo.uri] = rect }, onClick = {
                            if (selecting) selected = if (photo.uri in selected) selected - photo.uri else selected + photo.uri
                            else if (keptPhoto) previewIndex = visiblePhotos.indexOfFirst { it.uri == photo.uri }
                            else viewerIndex = viewerPhotos.indexOfFirst { it.uri == photo.uri }
                        }, onLongClick = {
                            if (!selecting) {
                                if (keptPhoto) previewIndex = visiblePhotos.indexOfFirst { it.uri == photo.uri }
                                else viewerIndex = viewerPhotos.indexOfFirst { it.uri == photo.uri }
                            }
                        })
                    }
                }
            }
        }
    }
    val goNextGroup: () -> List<PhotoItem> = {
        if (weeklyMode) {
            val remaining = sourcePhotos.filterNot { it.uri in processedUris }
            if (remaining.isEmpty()) {
                onWeeklyComplete()
                emptyList()
            } else {
                batchPhotos = remaining
                visiblePhotos = remaining
                keptUris = emptySet()
                selected = emptySet()
                onGroupPresented(remaining.size)
                remaining
            }
        } else {
            val nextBatch = sourcePhotos.filterNot { it.uri in processedUris }.shuffled().take(count)
            if (nextBatch.isEmpty()) {
                emptyList()
            } else {
                batchPhotos = nextBatch
                visiblePhotos = nextBatch
                keptUris = emptySet()
                selected = emptySet()
                onGroupPresented(nextBatch.size)
                nextBatch
            }
        }
    }
    viewerIndex?.let { index ->
        PhotoViewerScreen(
            photos = viewerPhotos,
            initialIndex = index,
            categories = categories,
            onClose = { viewerIndex = null },
            onOpenTrash = { viewerIndex = null; onTrash(visiblePhotos) },
            onNextGroup = goNextGroup,
            onExitOverview = { viewerIndex = null },
            onStageDelete = { photo, previewWasOpen ->
                val group = visiblePhotos
                processedUris = processedUris + photo.uri
                keptUris = keptUris - photo.uri
                onStageDelete(listOf(photo), photo.uri, previewWasOpen, group)
                visiblePhotos = visiblePhotos.filterNot { it.uri == photo.uri }
            },
            onKeep = { photo ->
                val firstKeep = photo.uri !in processedUris
                processedUris = processedUris + photo.uri
                if (firstKeep) onKeepPhoto(photo, visiblePhotos, viewerIndex != null)
                // 保留后不从总览网格移除，方便退出大图后还能看到刚保留的照片
                keptUris = keptUris + photo.uri
            },
            onSeen = {},
            onMove = { photo, target ->
                if (movePhoto(context, photo, target)) {
                    processedUris = processedUris + photo.uri
                    visiblePhotos = visiblePhotos.filterNot { it.uri == photo.uri }
                    onSeen(listOf(photo))
                }
            },
            stagedCount = trashCount,
            canUndo = canUndo,
            onUndo = onUndo,
            autoPlayEnabled = true,
            onQuickNote = onQuickNote,
        )
    }
    previewIndex?.let { index ->
        PhotoPreviewScreen(
            photos = visiblePhotos,
            initialIndex = index,
            onClose = { previewIndex = null },
            onSeen = {},
        )
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun PhotoDeleteGameScreen(
    photos: List<PhotoItem>,
    categories: List<Category>,
    stagedCount: Int,
    canUndo: Boolean,
    onUndo: () -> Unit,
    onBack: () -> Unit,
    onStageDelete: (List<PhotoItem>, List<PhotoItem>, Uri?, Boolean) -> Unit,
    onKeepPhoto: (PhotoItem, List<PhotoItem>, Boolean) -> Unit,
    initialBatchUris: List<String>?,
    restoreVersion: Int,
    restoreViewerUri: String?,
    onRestoreViewerHandled: () -> Unit,
    onSeen: (Collection<PhotoItem>) -> Unit,
    onTrash: (List<PhotoItem>) -> Unit,
    onExitGame: () -> Unit,
    onGroupChanged: (List<PhotoItem>) -> Unit,
    onQuickNote: () -> Unit,
    onHome: () -> Unit,
) {
    val context = LocalContext.current
    val gameScope = rememberCoroutineScope()
    val gamePrefs = remember(context) { context.getSharedPreferences(ORGANIZE_PREFS, Context.MODE_PRIVATE) }
    var modeMenuExpanded by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var previewIndex by remember { mutableStateOf<Int?>(null) }
    var gameClickKeeps by remember { mutableStateOf(gamePrefs.getBoolean(KEY_GAME_CLICK_KEEPS, false)) }
    var roundSize by rememberSaveable { mutableStateOf(gamePrefs.getInt(KEY_GAME_ROUND_SIZE, 6).coerceIn(1, 100)) }
    var roundSizeText by remember { mutableStateOf(roundSize.toString()) }
    fun applyRoundSize(size: Int) {
        roundSize = size.coerceIn(1, 100)
        roundSizeText = roundSize.toString()
        gamePrefs.edit().putInt(KEY_GAME_ROUND_SIZE, roundSize).apply()
    }
    val restoredBatch = photos.orderedByUris(initialBatchUris) { it.uri }
    val restoredBatchUris = remember(restoredBatch) { restoredBatch.mapTo(HashSet()) { it.uri } }
    // Keep the current game round stable when the parent removes a reviewed photo.
    // Re-keying this state by `photos` reshuffles the round after every keep/delete.
    var remaining by remember {
        mutableStateOf(if (initialBatchUris == null) photos else photos.filterNot { it.uri in restoredBatchUris })
    }
    var batch by remember {
        mutableStateOf(if (initialBatchUris == null) remaining.shuffled().take(roundSize) else restoredBatch)
    }
    val cardBounds = remember { mutableStateMapOf<Uri, Rect>() }
    val swipeTrail = remember { mutableStateListOf<Offset>() }
    val cutThisStroke = remember { mutableSetOf<Uri>() }
    var gameRootOrigin by remember { mutableStateOf(Offset.Zero) }
    var comboCount by remember { mutableStateOf(0) }
    var comboToken by remember { mutableStateOf(0) }
    var roundReviewedCount by remember { mutableStateOf(0) }
    val flyingPhotos = remember { mutableStateMapOf<Uri, Triple<PhotoItem, Rect, Offset>>() }
    var cutDirection by remember { mutableStateOf(Offset(1f, -1f)) }
    LaunchedEffect(batch) { onGroupChanged(batch) }
    LaunchedEffect(restoreVersion) {
        if (restoreVersion == 0 || initialBatchUris == null) return@LaunchedEffect
        batch = restoredBatch
        remaining = photos.filterNot { it.uri in restoredBatchUris }
        roundReviewedCount = 0
        if (restoreViewerUri != null) {
            val index = restoredBatch.indexOfFirst { it.uri.toString() == restoreViewerUri }
            if (index >= 0) previewIndex = index
        }
    }
    LaunchedEffect(roundSize) {
        if (initialBatchUris == null) batch = remaining.shuffled().take(roundSize)
    }
    LaunchedEffect(restoreViewerUri, batch) {
        val uri = restoreViewerUri ?: return@LaunchedEffect
        val index = batch.indexOfFirst { it.uri.toString() == uri }
        if (index >= 0) {
            previewIndex = index
            onRestoreViewerHandled()
        }
    }

    fun stage(photosToStage: Collection<PhotoItem>, previewUri: Uri? = null, direction: Offset = cutDirection, previewWasOpen: Boolean = false) {
        val staged = photosToStage.distinctBy { it.uri }.filter { photo -> batch.any { it.uri == photo.uri } }
        if (staged.isEmpty()) return
        val originalBatch = batch
        staged.forEach { photo -> cardBounds[photo.uri]?.let { bounds -> flyingPhotos[photo.uri] = Triple(photo, bounds, direction) } }
        gameScope.launch {
            delay(340)
            staged.forEach { flyingPhotos.remove(it.uri) }
        }
        val stagedUris = staged.mapTo(mutableSetOf()) { it.uri }
        remaining = remaining.filterNot { it.uri in stagedUris }
        batch = batch.filterNot { it.uri in stagedUris }
        roundReviewedCount += staged.size
        onStageDelete(staged, originalBatch, previewUri, previewWasOpen)
    }
    val latestBatch = rememberUpdatedState(batch)
    val latestStage = rememberUpdatedState<(Collection<PhotoItem>) -> Unit>({ photosToStage -> stage(photosToStage, direction = cutDirection) })
    val latestRootOrigin = rememberUpdatedState(gameRootOrigin)

    fun keep(photo: PhotoItem, previewWasOpen: Boolean = false) {
        if (batch.none { it.uri == photo.uri }) return
        onKeepPhoto(photo, batch, previewWasOpen)
        remaining = remaining.filterNot { it.uri == photo.uri }
        batch = batch.filterNot { it.uri == photo.uri }
        roundReviewedCount += 1
    }

    fun move(photo: PhotoItem, target: Category) {
        if (movePhoto(context, photo, target)) {
            remaining = remaining.filterNot { it.uri == photo.uri }
            batch = batch.filterNot { it.uri == photo.uri }
            onSeen(listOf(photo))
        }
    }

    LaunchedEffect(comboToken) {
        if (comboCount > 0) {
            delay(900)
            comboCount = 0
        }
    }
BackHandler(onBack = onBack)
    Scaffold(containerColor = Paper, topBar = {
        Row(
            Modifier.fillMaxWidth().padding(WindowInsets.safeDrawing.asPaddingValues()).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回", tint = Ink) }
            Box {
                IconButton(onClick = { modeMenuExpanded = true }) {
                    Icon(Icons.Filled.SwapHoriz, "切换整理模式", tint = Moss)
                }
                if (modeMenuExpanded) {
                    AlertDialog(
                        onDismissRequest = { modeMenuExpanded = false },
                        containerColor = Mint,
                        title = { Text("选择整理方式", color = Ink, fontWeight = FontWeight.Bold) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                listOf("普通整理" to false, "切片游戏" to true).forEach { (label, selected) ->
                                    Surface(
                                        onClick = {
                                            if (!selected) onExitGame()
                                            modeMenuExpanded = false
                                        },
                                        color = if (selected) Color(0xFFB9EBDD) else Color.White,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(label, color = Ink, fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    if (selected) "当前模式" else "逐张查看和整理照片",
                                                    color = Muted,
                                                    style = MaterialTheme.typography.labelSmall,
                                                )
                                            }
                                            if (selected) Icon(Icons.Filled.Check, "当前模式", tint = Moss)
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = {},
                    )
                }
            }
            Column(Modifier.weight(1f).padding(start = 4.dp)) {
                Text("游戏删照片", color = Ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("像切水果一样快速清理", color = Muted, style = MaterialTheme.typography.labelSmall)
            }
            IconButton(onClick = { settingsOpen = true }) { Icon(Icons.Filled.Settings, "游戏整理设置", tint = Moss) }
            IconButton(onClick = onUndo, enabled = canUndo) { Icon(Icons.Filled.Undo, "撤回上一次暂存删除", tint = if (canUndo) Moss else Muted.copy(alpha = .38f)) }
            IconButton(onClick = { onTrash(batch) }) {
                Box {
                    Icon(Icons.Filled.DeleteOutline, "打开删除暂存区", tint = Moss)
                    if (stagedCount > 0) CountBadge(stagedCount, Modifier.align(Alignment.TopEnd))
                }
            }
        }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("本轮 ${batch.size} 张", color = Ink, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                listOf(4, 6, 8).forEach { size ->
                    TextButton(onClick = { applyRoundSize(size) }) {
                        Text("${size}张", color = if (roundSize == size) Moss else Muted, fontWeight = if (roundSize == size) FontWeight.Bold else FontWeight.Normal)
                    }
                }
                TextButton(onClick = { settingsOpen = true }) {
                    Text(
                        if (roundSize in listOf(4, 6, 8)) "自定义" else "${roundSize}张",
                        color = if (roundSize in listOf(4, 6, 8)) Muted else Moss,
                        fontWeight = if (roundSize in listOf(4, 6, 8)) FontWeight.Normal else FontWeight.Bold,
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NextGroupButton(
                    label = "下一组",
                    onClick = {
                        batch = remaining.shuffled().take(roundSize)
                        roundReviewedCount = 0
                    },
                    enabled = remaining.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    onClick = onQuickNote,
                    shape = RoundedCornerShape(15.dp),
                    color = Mint,
                    modifier = Modifier.height(46.dp),
                ) {
                    Row(
                        Modifier.padding(horizontal = 14.dp).height(46.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "记录灵感", tint = Moss, modifier = Modifier.size(18.dp))
                        Text("记录", color = Ink, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            if (batch.isEmpty()) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Box(
                        Modifier.size(64.dp).background(Mint, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = Moss, modifier = Modifier.size(34.dp))
                    }
                    Text(
                        "本组已整理 $roundReviewedCount 张",
                        color = Ink,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 14.dp),
                    )
                    Text(
                        "今天 ${StatsStore.photoToday(context)} 张照片 · ${StatsStore.videoToday(context)} 个视频",
                        color = Muted,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    if (remaining.isNotEmpty()) {
                        NextGroupButton(
                            label = "下一组",
                            onClick = {
                                batch = remaining.shuffled().take(roundSize)
                                roundReviewedCount = 0
                            },
                            modifier = Modifier.fillMaxWidth(0.72f).padding(top = 18.dp),
                        )
                    } else {
                        Text(
                            "今天的照片都看完了",
                            color = Muted,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 14.dp),
                        )
                    }
                    Button(
                        onClick = onHome,
                        modifier = Modifier.padding(top = 12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFA25B), contentColor = Ink),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    ) { Text("回首页", maxLines = 1) }
                    if (stagedCount > 0) TextButton(onClick = { onTrash(batch) }) { Text("查看删除暂存区", color = Moss) }
                }
            } else {
                Text(
                    if (gameClickKeeps) "单击保留一张，按住划过删除多张，长按预览" else "单击暂存一张，按住划过多张连切，长按预览",
                    color = Muted,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { gameRootOrigin = it.positionInRoot() }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val strokeBatch = latestBatch.value
                                val photosHitThisStroke = linkedMapOf<Uri, PhotoItem>()
                                cutThisStroke.clear()
                                swipeTrail.clear()
                                swipeTrail.add(down.position)
                                var previous = down.position
                                var moved = false
                                var released = false
                                while (!released) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    val point = change.position
                                    if (change.pressed) {
                                        if ((point - down.position).getDistance() > viewConfiguration.touchSlop) {
                                            moved = true
                                            change.consume()
                                        }
                                        if (moved) {
                                            if ((point - (swipeTrail.lastOrNull() ?: down.position)).getDistance() >= 10.dp.toPx()) swipeTrail.add(point)
                                            val previousRoot = previous + latestRootOrigin.value
                                            val pointRoot = point + latestRootOrigin.value
                                            strokeBatch.forEach { photo ->
                                                if (photo.uri !in cutThisStroke) {
                                                    val bounds = cardBounds[photo.uri] ?: return@forEach
                                                    if (segmentIntersectsRect(previousRoot, pointRoot, bounds)) {
                                                        cutThisStroke.add(photo.uri)
                                                        comboCount += 1
                                                        comboToken++
                                                        photosHitThisStroke[photo.uri] = photo
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        released = true
                                    }
                                    previous = point
                                }
                                if (moved && photosHitThisStroke.isNotEmpty()) {
                                    cutDirection = (previous - down.position).let { if (it.getDistance() > 1f) it else Offset(1f, -1f) }
                                    latestStage.value(photosHitThisStroke.values.toList())
                                } else if (!moved && comboCount > 0) {
                                    comboCount = 0
                                }
                                gameScope.launch {
                                    delay(260)
                                    swipeTrail.clear()
                                }
                            }
                        },
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(batch, key = { it.uri.toString() }) { photo ->
                            val bitmapState = produceState<Bitmap?>(initialValue = null, key1 = photo.uri) {
                                value = loadPhotoBitmap(context, photo, 720)
                            }
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(14.dp),
                                shadowElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.86f)
                                    .onGloballyPositioned { cardBounds[photo.uri] = it.boundsInRoot() }
                                    .combinedClickable(
                                        onClick = {
                                            comboCount = 0
                                            if (gameClickKeeps) keep(photo) else stage(listOf(photo))
                                        },
                                        onLongClick = { previewIndex = batch.indexOfFirst { it.uri == photo.uri } },
                                    ),
                            ) {
                                Box(Modifier.fillMaxSize()) {
                                    bitmapState.value?.let { bitmap ->
                                        Image(bitmap.asImageBitmap(), contentDescription = photo.name, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                    }
                                    Surface(color = Mint.copy(alpha = .94f), modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                                        Text(photo.name, color = Ink, maxLines = 1, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                                    }
                                }
                            }
                        }
                    }
                    Canvas(Modifier.fillMaxSize().zIndex(2f)) {
                        if (swipeTrail.size > 1) {
                            val path = Path().apply {
                                moveTo(swipeTrail.first().x, swipeTrail.first().y)
                                swipeTrail.drop(1).forEach { lineTo(it.x, it.y) }
                            }
                            drawPath(path, Color(0xFFFF875B).copy(alpha = .28f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round))
                            drawPath(path, Color(0xFFFFC39A), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round))
                            drawPath(path, Color.White, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                        }
                    }
                    if (comboCount > 1) {
                        Surface(
                            color = Color(0xFFFFA25B),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp).zIndex(3f)
                                .graphicsLayer { val pulse = if (comboCount > 2) 1.12f else 1f; scaleX = pulse; scaleY = pulse },
                        ) {
                            Text("${comboCount} 连击", color = Ink, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                        }
                    }
                    flyingPhotos.values.toList().forEach { (photo, bounds, direction) ->
                        val bitmapState = produceState<Bitmap?>(initialValue = null, key1 = photo.uri) {
                            value = loadPhotoBitmap(context, photo, 720)
                        }
                        SlicedPhotoEffect(
                            photo = photo,
                            bitmap = bitmapState.value,
                            bounds = bounds,
                            rootOrigin = gameRootOrigin,
                            direction = direction,
                            onFinished = { flyingPhotos.remove(photo.uri) },
                        )
                    }
                }
            }
        }
    }
    previewIndex?.let { index ->
        PhotoViewerScreen(
            photos = batch,
            initialIndex = index,
            categories = categories,
            onClose = { previewIndex = null },
            onOpenTrash = { previewIndex = null; onTrash(batch) },
            onNextGroup = {
                roundReviewedCount = 0
                remaining.shuffled().take(roundSize).also { next -> batch = next }
            },
            onExitOverview = { previewIndex = null },
            onStageDelete = { photo, previewWasOpen ->
                stage(listOf(photo), photo.uri, previewWasOpen = previewWasOpen)
            },
            onKeep = { photo ->
                keep(photo, previewWasOpen = true)
            },
            onSeen = { photo -> onSeen(listOf(photo)) },
            onMove = { photo, target ->
                move(photo, target)
            },
            stagedCount = stagedCount,
            canUndo = canUndo,
            onUndo = onUndo,
            onQuickNote = onQuickNote,
        )
    }
    if (settingsOpen) {
        AlertDialog(
            onDismissRequest = { settingsOpen = false },
            containerColor = Mint,
            title = { Text("游戏整理设置", color = Ink, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("点击照片时", style = MaterialTheme.typography.labelLarge, color = Muted)
                    ViewerSettingRow("保留，接着看下一张", gameClickKeeps) {
                        gameClickKeeps = true
                        gamePrefs.edit().putBoolean(KEY_GAME_CLICK_KEEPS, true).apply()
                    }
                    ViewerSettingRow("放进删除暂存区", !gameClickKeeps) {
                        gameClickKeeps = false
                        gamePrefs.edit().putBoolean(KEY_GAME_CLICK_KEEPS, false).apply()
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("每组照片数量", style = MaterialTheme.typography.labelLarge, color = Muted)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(4, 6, 8).forEach { size ->
                            val selected = roundSize == size
                            Surface(
                                onClick = { applyRoundSize(size) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) Moss else Color.White,
                                contentColor = if (selected) Color.White else Ink,
                            ) {
                                Text("${size} 张", modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = roundSizeText,
                            onValueChange = { roundSizeText = it.filter(Char::isDigit).take(3) },
                            label = { Text("自定义张数") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { roundSizeText.toIntOrNull()?.let { applyRoundSize(it) } }) {
                            Text("应用", color = Moss, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text("一旦设置，下次进入仍沿用，直到再次调整。", style = MaterialTheme.typography.labelSmall, color = Muted)
                }
            },
            confirmButton = { TextButton(onClick = { settingsOpen = false }) { Text("完成", color = Moss) } },
        )
    }
}

private fun segmentIntersectsRect(start: Offset, end: Offset, bounds: Rect): Boolean {
    var minimum = 0f
    var maximum = 1f
    val dx = end.x - start.x
    val dy = end.y - start.y

    fun clip(p: Float, q: Float): Boolean {
        if (p == 0f) return q >= 0f
        val ratio = q / p
        if (p < 0f) {
            if (ratio > maximum) return false
            if (ratio > minimum) minimum = ratio
        } else {
            if (ratio < minimum) return false
            if (ratio < maximum) maximum = ratio
        }
        return true
    }

    return clip(-dx, start.x - bounds.left) &&
        clip(dx, bounds.right - start.x) &&
        clip(-dy, start.y - bounds.top) &&
        clip(dy, bounds.bottom - start.y)
}

@Composable
private fun SlicedPhotoEffect(
    photo: PhotoItem,
    bitmap: Bitmap?,
    bounds: Rect,
    rootOrigin: Offset,
    direction: Offset,
    onFinished: () -> Unit,
) {
    val progress = remember(photo.uri) { Animatable(0f) }
    LaunchedEffect(photo.uri) { progress.animateTo(1f, tween(380)); onFinished() }
    val density = LocalDensity.current
    val width = with(density) { bounds.width.toDp() }
    val height = with(density) { bounds.height.toDp() }
    val cut = Offset(direction.x, direction.y).let {
        val length = it.getDistance().coerceAtLeast(1f)
        Offset(it.x / length, it.y / length)
    }
    val separation = Offset(-cut.y, cut.x)
    Canvas(
        Modifier
            .offset { IntOffset((bounds.left - rootOrigin.x).roundToInt(), (bounds.top - rootOrigin.y).roundToInt()) }
            .size(width, height)
            .zIndex(4f),
    ) {
        val image = bitmap?.asImageBitmap() ?: return@Canvas
        val center = Offset(size.width / 2f, size.height / 2f)
        val spread = size.width * .38f * progress.value
        val gravity = size.height * .17f * progress.value * progress.value
        val dstSize = androidx.compose.ui.unit.IntSize(size.width.roundToInt(), size.height.roundToInt())
        val leftShift = Offset(-separation.x * spread, -separation.y * spread + gravity)
        val rightShift = Offset(separation.x * spread, separation.y * spread + gravity)
        val extent = size.maxDimension * 2f
        fun halfPath(side: Float) = Path().apply {
            val along = Offset(cut.x * extent, cut.y * extent)
            val normal = Offset(separation.x * side * extent, separation.y * side * extent)
            moveTo(center.x - along.x, center.y - along.y)
            lineTo(center.x + along.x, center.y + along.y)
            lineTo(center.x + along.x + normal.x, center.y + along.y + normal.y)
            lineTo(center.x - along.x + normal.x, center.y - along.y + normal.y)
            close()
        }
        withTransform({
            translate(leftShift.x, leftShift.y)
            rotate(-14f * progress.value, center)
            scale(1f - .08f * progress.value, 1f - .08f * progress.value, center)
        }) {
            clipPath(halfPath(-1f)) {
                drawImage(image, dstSize = dstSize)
            }
        }
        withTransform({
            translate(rightShift.x, rightShift.y)
            rotate(14f * progress.value, center)
            scale(1f - .08f * progress.value, 1f - .08f * progress.value, center)
        }) {
            clipPath(halfPath(1f)) {
                drawImage(image, dstSize = dstSize)
            }
        }
        val flash = (1f - progress.value / .18f).coerceIn(0f, 1f)
        if (flash > 0f) drawRect(Color.White.copy(alpha = flash * .38f))
    }
}

@Composable
private fun TrashScreen(
    photos: List<PhotoItem>,
    categoryName: String?,
    onBack: () -> Unit,
    onRestore: (List<PhotoItem>) -> Unit,
    onDelete: (List<PhotoItem>) -> Unit,
    onNextGroup: (() -> Unit)? = null,
) {
    var selected by remember { mutableStateOf<Set<Uri>>(emptySet()) }
    var previewIndex by remember { mutableStateOf<Int?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var handledInSession by remember { mutableStateOf(false) }
    BackHandler(onBack = onBack)
    Scaffold(containerColor = Paper, topBar = {
        Row(Modifier.fillMaxWidth().padding(WindowInsets.safeDrawing.asPaddingValues()).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") }
            Text(categoryName?.let { "$it 删除暂存区" } ?: "删除暂存区", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("${photos.size} 张", style = MaterialTheme.typography.labelMedium, color = Muted)
        }
    }, bottomBar = {
        if (photos.isNotEmpty()) Row(Modifier.fillMaxWidth().background(Color.White).padding(WindowInsets.safeDrawing.asPaddingValues()).padding(horizontal = 22.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(onClick = { onRestore(if (selected.isEmpty()) photos else photos.filter { it.uri in selected }); selected = emptySet(); handledInSession = true }) { Icon(Icons.Filled.Undo, null); Text("  恢复") }
            TextButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, null); Text("  删除") }
        }
    }) { p ->
        if (photos.isEmpty() && onNextGroup != null && handledInSession) {
            Column(
                Modifier.fillMaxSize().padding(p).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(Modifier.size(60.dp).background(Mint, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = Moss, modifier = Modifier.size(32.dp))
                }
                Text("暂存区已处理完", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp))
                Text("可以接着整理下一组了", color = Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                NextGroupButton(
                    label = "下一组",
                    onClick = { handledInSession = false; onNextGroup() },
                    modifier = Modifier.fillMaxWidth(0.62f).padding(top = 18.dp),
                )
                TextButton(onClick = onBack, modifier = Modifier.padding(top = 2.dp)) { Text("先不整理", color = Muted) }
            }
        } else if (photos.isEmpty()) Box(Modifier.fillMaxSize().padding(p), contentAlignment = Alignment.Center) { Text(if (categoryName == null) "暂存区为空" else "这个分类的暂存区为空", color = Muted) }
        else LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize().padding(p), contentPadding = PaddingValues(4.dp)) {
            items(photos, key = { it.uri.toString() }) { photo ->
                PhotoThumb(
                    photo,
                    photo.uri in selected,
                    selectionMode = true,
                    onClick = { selected = if (photo.uri in selected) selected - photo.uri else selected + photo.uri },
                    onLongClick = { previewIndex = photos.indexOfFirst { it.uri == photo.uri } },
                )
            }
        }
    }
    previewIndex?.let { index ->
        PhotoPreviewScreen(photos = photos, initialIndex = index, onClose = { previewIndex = null })
    }
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("确认永久删除？") }, text = { Text(if (selected.isEmpty()) "将删除暂存区内的全部照片。" else "将删除已选择的 ${selected.size} 张照片。") }, confirmButton = { TextButton(onClick = { onDelete(if (selected.isEmpty()) photos else photos.filter { it.uri in selected }); selected = emptySet(); confirmDelete = false; handledInSession = true }) { Text("确认删除") } }, dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("取消") } })
}

@Composable
private fun VideoPoster(video: VideoItem) {
    val context = LocalContext.current
    val bitmapState = produceState<Bitmap?>(initialValue = VideoThumbnailCache.get(video.uri.toString()), key1 = video.uri) {
        value = withContext(Dispatchers.IO) { loadVideoThumbnail(context, video) }
    }
    Box(Modifier.fillMaxSize().background(Color(0xFF202422)), contentAlignment = Alignment.Center) {
        bitmapState.value?.let { bitmap ->
            Image(bitmap.asImageBitmap(), contentDescription = video.name, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        }
    }
}

private object VideoThumbnailCache {
    private val cache = object : LruCache<String, Bitmap>(6) {}

    fun get(key: String): Bitmap? = synchronized(cache) { cache.get(key) }

    fun put(key: String, bitmap: Bitmap) {
        synchronized(cache) { cache.put(key, bitmap) }
    }
}

private fun loadVideoThumbnail(context: Context, video: VideoItem): Bitmap? {
    val key = video.uri.toString()
    VideoThumbnailCache.get(key)?.let { return it }
    return runCatching {
        MediaMetadataRetriever().use { retriever ->
            retriever.setDataSource(context, video.uri)
            retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        }
    }.getOrNull()?.also { VideoThumbnailCache.put(key, it) }
}

@Composable
private fun VideoThumb(video: VideoItem, selecting: Boolean, selected: Boolean, kept: Boolean = false, onClick: () -> Unit) {
    val context = LocalContext.current
    val bitmapState = produceState<Bitmap?>(initialValue = null, key1 = video.uri) {
        value = withContext(Dispatchers.IO) { loadVideoThumbnail(context, video) }
    }
    Surface(
        onClick = onClick,
        color = Color(0xFF202422),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth().aspectRatio(0.82f),
    ) {
        Box(Modifier.fillMaxSize()) {
            bitmapState.value?.let { bitmap ->
                Image(bitmap.asImageBitmap(), contentDescription = video.name, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            Surface(color = Color.Black.copy(alpha = .58f), modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                Row(Modifier.padding(horizontal = 8.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text(video.name, color = Color.White, maxLines = 1, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f).padding(start = 4.dp))
                    Text(formatDuration(video.durationMillis), color = Color.White.copy(alpha = .8f), style = MaterialTheme.typography.labelSmall)
                }
            }
            if (selecting) {
                Surface(
                    color = if (selected) Moss else Color.Black.copy(alpha = .48f),
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(28.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (selected) Icons.Filled.Check else Icons.Filled.RadioButtonUnchecked,
                            contentDescription = if (selected) "已选择" else "未选择",
                            tint = Color.White,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            } else if (kept) {
                Surface(
                    color = Moss.copy(alpha = .92f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                ) {
                    Row(
                        Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                        Text("已保留", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 3.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoOrganizerScreen(
    videos: List<VideoItem>,
    categories: List<Category>,
    initialGroupUris: List<String>?,
    stagedCount: Int,
    canUndo: Boolean,
    restoreVersion: Int,
    onBack: () -> Unit,
    onTrash: (List<VideoItem>) -> Unit,
    onUndo: () -> Unit,
    onGroupChanged: (List<VideoItem>) -> Unit,
    restoreViewerUri: String?,
    onRestoreViewerHandled: () -> Unit,
    onStageDelete: (VideoItem, List<VideoItem>) -> Unit,
    onKeep: (VideoItem, List<VideoItem>) -> Unit,
    onMove: (VideoItem, Category) -> VideoMoveResult,
    onRequireMembership: () -> Unit,
    membershipActive: Boolean,
    onQuickNote: () -> Unit,
) {
    val quickNote: () -> Unit = onQuickNote
    val context = LocalContext.current
    val sourceVideos = remember(initialGroupUris, videos) { videos }
    var mode by rememberSaveable { mutableStateOf(MODE_RANDOM) }
    val videoPrefs = remember(context) { context.getSharedPreferences(ORGANIZE_PREFS, Context.MODE_PRIVATE) }
    var countText by rememberSaveable { mutableStateOf(videoPrefs.getInt(KEY_VIDEO_GROUP_SIZE, 20).coerceIn(1, 500).toString()) }
    var selecting by remember { mutableStateOf(false) }
    var selectedUris by remember { mutableStateOf<Set<Uri>>(emptySet()) }
    var selectedMonth by remember { mutableStateOf<String?>(null) }
    val restoredVideos = sourceVideos.orderedByUris(initialGroupUris) { it.uri }
    var visibleVideos by remember { mutableStateOf(if (initialGroupUris != null) restoredVideos else sourceVideos.shuffled().take(countText.toIntOrNull()?.coerceIn(1, 500) ?: 20)) }
    var processedUris by remember { mutableStateOf<Set<Uri>>(emptySet()) }
    // 本次会话里已保留的视频：留在总览网格里（带“已保留”角标），但不再参与大图整理
    var keptUris by remember { mutableStateOf<Set<Uri>>(emptySet()) }
    var restoredGroupPending by remember { mutableStateOf(initialGroupUris != null) }
    var viewerUri by remember { mutableStateOf<Uri?>(null) }
    var viewerSession by remember { mutableStateOf(0) }
    LaunchedEffect(visibleVideos) { onGroupChanged(visibleVideos) }
    LaunchedEffect(restoreVersion) {
        if (restoreVersion == 0 || initialGroupUris == null) return@LaunchedEffect
        visibleVideos = restoredVideos
        processedUris = processedUris - restoredVideos.map { it.uri }.toSet()
        keptUris = keptUris - restoredVideos.map { it.uri }.toSet()
    }
    LaunchedEffect(restoreViewerUri, visibleVideos) {
        val uri = restoreViewerUri ?: return@LaunchedEffect
        if (visibleVideos.any { it.uri.toString() == uri }) {
            viewerUri = Uri.parse(uri)
            onRestoreViewerHandled()
        }
    }
    fun advanceVideoGroup() {
        val available = sourceVideos.filterNot { it.uri in processedUris }
        val next = when (mode) {
            MODE_RANDOM -> available.shuffled().take(countText.toIntOrNull()?.coerceIn(1, 500) ?: 20)
            MODE_ALL -> available
            else -> available.filter { video -> selectedMonth == null || (video.dateMillis > 0 && SimpleDateFormat(MONTH_FORMAT, Locale.CHINA).format(Date(video.dateMillis)) == selectedMonth) }
        }
        visibleVideos = next
        keptUris = emptySet()
        // 下一组直接进大屏预览（第一个视频），不回总览
        viewerSession++
        viewerUri = next.firstOrNull()?.uri
    }
    val count = countText.toIntOrNull()?.coerceIn(1, 500) ?: 20
    val monthOptions = remember(sourceVideos) {
        sourceVideos.mapNotNull { if (it.dateMillis > 0) SimpleDateFormat(MONTH_FORMAT, Locale.CHINA).format(Date(it.dateMillis)) else null }.distinct()
    }
    // A reviewed item is removed from the parent source list after each action.
    // That source refresh must not silently create a new round while this round
    // is being completed; the user controls the next round explicitly.
    LaunchedEffect(mode, selectedMonth) {
        if (restoredGroupPending) {
            restoredGroupPending = false
            return@LaunchedEffect
        }
        val available = sourceVideos.filterNot { it.uri in processedUris }
        visibleVideos = when (mode) {
            MODE_RANDOM -> available.shuffled().take(count)
            MODE_ALL -> available
            else -> available.filter { video -> selectedMonth == null || (video.dateMillis > 0 && SimpleDateFormat(MONTH_FORMAT, Locale.CHINA).format(Date(video.dateMillis)) == selectedMonth) }
        }
        keptUris = emptySet()
    }
    val remainingCount = sourceVideos.count { it.uri !in processedUris }
    BackHandler(onBack = onBack)
    val selectedViewerUri = viewerUri
    val reviewingKeptVideo = selectedViewerUri != null && visibleVideos.any { it.uri == selectedViewerUri && it.uri in keptUris }
    val reviewVideos = when {
        selectedViewerUri == null -> emptyList()
        // 点已保留的视频：只读预览，不把整批已保留的再拉回来参与决策
        reviewingKeptVideo -> visibleVideos.filter { it.uri == selectedViewerUri }
        else -> visibleVideos.filterNot { it.uri in keptUris }
    }
    if (selectedViewerUri != null) {
        key(viewerSession) {
        VideoReviewScreen(
            videos = reviewVideos,
            initialUri = selectedViewerUri,
            previewOnly = reviewingKeptVideo,
            categories = categories,
            stagedCount = stagedCount,
            canUndo = canUndo,
            onBack = { viewerUri = null },
            onTrash = { viewerUri = null; onTrash(visibleVideos) },
            onUndo = onUndo,
            onStageDelete = { video, group ->
                val currentIndex = visibleVideos.indexOfFirst { it.uri == video.uri }
                val nextVideo = visibleVideos.getOrNull(currentIndex + 1)
                processedUris = processedUris + video.uri
                keptUris = keptUris - video.uri
                visibleVideos = visibleVideos.filterNot { it.uri == video.uri }
                onStageDelete(video, group)
                viewerUri = nextVideo?.uri
            },
            onKeep = { video ->
                val group = visibleVideos
                val currentIndex = visibleVideos.indexOfFirst { it.uri == video.uri }
                val nextVideo = visibleVideos.getOrNull(currentIndex + 1)
                val firstKeep = video.uri !in processedUris
                processedUris = processedUris + video.uri
                if (firstKeep) onKeep(video, group)
                // 保留后不从总览网格移除，退出大图后还能看到刚保留的视频
                keptUris = keptUris + video.uri
                viewerUri = nextVideo?.uri
            },
            onMove = { video, target ->
                val result = onMove(video, target)
                if (result == VideoMoveResult.MOVED) {
                    val currentIndex = visibleVideos.indexOfFirst { it.uri == video.uri }
                    val nextVideo = visibleVideos.getOrNull(currentIndex + 1)
                    processedUris = processedUris + video.uri
                    keptUris = keptUris - video.uri
                    visibleVideos = visibleVideos.filterNot { it.uri == video.uri }
                    viewerUri = nextVideo?.uri
                }
                result
            },
            onNextGroup = { advanceVideoGroup() },
            onExitOverview = { viewerUri = null },
        )
        }
        return
    }
    Scaffold(
        containerColor = Paper,
        topBar = {
            Row(Modifier.fillMaxWidth().padding(WindowInsets.safeDrawing.asPaddingValues()).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") }
                Column(Modifier.weight(1f)) {
                    Text("整理视频", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("本次 ${sourceVideos.size} 个", style = MaterialTheme.typography.labelSmall, color = Muted)
                }
                IconButton(onClick = onUndo, enabled = canUndo) { Icon(Icons.Filled.Undo, "撤回上一次暂存删除", tint = if (canUndo) Moss else Muted) }
                IconButton(onClick = { onTrash(visibleVideos) }) {
                    Box {
                        Icon(Icons.Filled.DeleteOutline, "打开删除暂存区", tint = Moss)
                        if (stagedCount > 0) CountBadge(stagedCount, Modifier.align(Alignment.TopEnd))
                    }
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(MODE_RANDOM, MODE_MONTH, MODE_ALL).forEach { item ->
                    TextButton(onClick = { if (item == MODE_RANDOM || membershipActive) { mode = item; selectedMonth = if (item == MODE_MONTH) selectedMonth else null } else onRequireMembership() }) {
                        Text(item, color = if (mode == item) Moss else Muted, fontWeight = if (mode == item) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
            if (mode == MODE_RANDOM) {
                if (membershipActive) BatchCountSelector("本次整理", countText, "个") { value ->
                    countText = value
                    value.toIntOrNull()?.coerceIn(1, 500)?.let { videoPrefs.edit().putInt(KEY_VIDEO_GROUP_SIZE, it).apply() }
                }
                else TextButton(onClick = onRequireMembership, modifier = Modifier.padding(horizontal = 12.dp)) { Text("自定义每组数量 · 会员") }
            } else if (mode == MODE_MONTH && monthOptions.isNotEmpty()) {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(monthOptions) { month ->
                        TextButton(onClick = { selectedMonth = month }) { Text(month, color = if (selectedMonth == month) Moss else Muted, fontWeight = if (selectedMonth == month) FontWeight.Bold else FontWeight.Normal) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (selecting) "已选 ${selectedUris.size} 个"
                    else if (keptUris.isEmpty()) "共 ${visibleVideos.size} 个，点击视频预览"
                    else "共 ${visibleVideos.size} 个 · 已保留 ${keptUris.size} 个",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                    modifier = Modifier.weight(1f),
                )
                if (selecting) {
                    IconButton(onClick = {
                        val staged = visibleVideos.filter { it.uri in selectedUris }
                        if (staged.isEmpty()) {
                            Toast.makeText(context, "请先选择视频", Toast.LENGTH_SHORT).show()
                        } else {
                            val group = visibleVideos
                            processedUris = processedUris + staged.map { it.uri }
                            keptUris = keptUris - selectedUris
                            visibleVideos = visibleVideos.filterNot { it.uri in selectedUris }
                            selectedUris = emptySet()
                            selecting = false
                            staged.forEach { onStageDelete(it, group) }
                            Toast.makeText(context, "已放入删除暂存区", Toast.LENGTH_SHORT).show()
                        }
                    }) { Icon(Icons.Filled.DeleteOutline, "暂存所选视频", tint = Moss) }
                }
                IconButton(onClick = { selecting = !selecting; selectedUris = emptySet() }) {
                    Icon(if (selecting) Icons.Filled.Close else Icons.Filled.CheckBox, if (selecting) "取消选择" else "选择视频", tint = Moss)
                }
                if (mode == MODE_RANDOM) {
                    NextGroupButton(
                        label = if (remainingCount > 0) "下一组" else "本轮已完成",
                        onClick = { visibleVideos = sourceVideos.filterNot { it.uri in processedUris }.shuffled().take(count); keptUris = emptySet() },
                        enabled = remainingCount > 0,
                        modifier = Modifier.width(142.dp),
                    )
                }
            }
            if (visibleVideos.isEmpty()) {
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Filled.VideoLibrary, null, tint = Moss, modifier = Modifier.size(42.dp))
                    Text(
                        when {
                            remainingCount == 0 && processedUris.isNotEmpty() -> "视频已整理完成"
                            processedUris.isNotEmpty() -> "本组已整理完成"
                            else -> "没有找到可整理的视频"
                        },
                        color = Ink,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    if (remainingCount > 0 && processedUris.isNotEmpty()) {
                        Button(
                            onClick = ::advanceVideoGroup,
                            modifier = Modifier.padding(top = 16.dp),
                        ) { Text("下一组 · 剩余 $remainingCount 个") }
                    }
                    if (stagedCount > 0) {
                        TextButton(onClick = { onTrash(emptyList()) }) {
                            Text("查看暂存区（$stagedCount）", color = Moss)
                        }
                    }
                    TextButton(onClick = onBack) { Text("总览", color = Moss) }
                }
            } else {
                LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxSize(), contentPadding = PaddingValues(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(visibleVideos, key = { it.uri.toString() }) { video ->
                        VideoThumb(video, selecting = selecting, selected = video.uri in selectedUris, kept = video.uri in keptUris && !selecting) {
                            if (selecting) {
                                selectedUris = if (video.uri in selectedUris) selectedUris - video.uri else selectedUris + video.uri
                            } else {
                                viewerUri = video.uri
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoReviewScreen(
    videos: List<VideoItem>,
    initialUri: Uri?,
    categories: List<Category>,
    stagedCount: Int,
    canUndo: Boolean,
    onBack: () -> Unit,
    onTrash: () -> Unit,
    onUndo: () -> Unit,
    onStageDelete: (VideoItem, List<VideoItem>) -> Unit,
    onKeep: (VideoItem) -> Unit,
    onMove: (VideoItem, Category) -> VideoMoveResult,
    onNextGroup: () -> Unit = {},
    onExitOverview: () -> Unit = {},
    onQuickNote: () -> Unit = {},
    previewOnly: Boolean = false,
) {
    val quickNote: () -> Unit = onQuickNote
    val context = LocalContext.current
    var currentUri by remember(initialUri) { mutableStateOf(initialUri ?: videos.firstOrNull()?.uri) }
    var showDone by remember { mutableStateOf(false) }
    var heldSpeed by remember { mutableStateOf<Int?>(null) }
    var playbackPosition by remember { mutableStateOf(0L) }
    var playbackDuration by remember { mutableStateOf(0L) }
    var sliderPosition by remember { mutableStateOf(0f) }
    var isScrubbing by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var lastTapAt by remember { mutableStateOf(0L) }
    var pendingTapJob by remember { mutableStateOf<Job?>(null) }
    val viewerPrefs = remember(context) { context.getSharedPreferences(PHOTO_VIEWER_PREFS, Context.MODE_PRIVATE) }
    var viewerMode by remember { mutableStateOf(readViewerMode(viewerPrefs)) }
    val doubleTapKeeps = viewerDoubleTapKeeps(viewerMode)
    val swipeDecides = viewerSwipeDecides(viewerMode)
    fun setViewerMode(mode: String) {
        viewerMode = mode
        saveViewerMode(viewerPrefs, mode)
    }
    var settingsOpen by remember { mutableStateOf(false) }
    var showFloatingButtons by remember { mutableStateOf(viewerPrefs.getBoolean(KEY_SHOW_FLOATING_BUTTONS, true)) }
    var floatingOnLeft by remember { mutableStateOf(viewerPrefs.getBoolean(KEY_FLOATING_ON_LEFT, false)) }
    var keptUris by remember { mutableStateOf(setOf<String>()) }
    var deletedUris by remember { mutableStateOf(setOf<String>()) }
    val decisionStack = remember { mutableStateListOf<Pair<String, Boolean>>() }
    val swipeOffset = remember { Animatable(0f) }
    val swipeScope = rememberCoroutineScope()
    LaunchedEffect(currentUri, videos) {
        withContext(Dispatchers.IO) {
            val index = videos.indexOfFirst { it.uri == currentUri }
            listOfNotNull(videos.getOrNull(index - 1), videos.getOrNull(index + 1))
                .forEach { loadVideoThumbnail(context, it) }
        }
    }
    LaunchedEffect(videos) {
        if (videos.none { it.uri == currentUri }) currentUri = videos.firstOrNull()?.uri
    }
    val currentIndex = videos.indexOfFirst { it.uri == currentUri }
    val currentVideo = videos.getOrNull(currentIndex)

    // 和照片浏览一致：决定先记在本地，退出时统一生效，随时能改
    fun decideVideo(video: VideoItem, keep: Boolean) {
        if (previewOnly) return
        val key = video.uri.toString()
        if (keep) {
            deletedUris = deletedUris - key
            keptUris = keptUris + key
        } else {
            keptUris = keptUris - key
            deletedUris = deletedUris + key
        }
        decisionStack.removeAll { it.first == key }
        decisionStack.add(key to keep)
    }
    fun toggleVideoDecision(video: VideoItem) {
        val key = video.uri.toString()
        val nextKeep = when {
            key in keptUris -> false
            key in deletedUris -> true
            else -> doubleTapKeeps
        }
        decideVideo(video, nextKeep)
    }
    fun undoVideoDecision(): Boolean {
        val last = decisionStack.removeLastOrNull() ?: return false
        if (last.second) keptUris = keptUris - last.first else deletedUris = deletedUris - last.first
        return true
    }
    fun closeAndApplyVideos() {
        val kept = keptUris
        val deleted = deletedUris
        videos.forEach { video ->
            val key = video.uri.toString()
            when {
                key in kept -> onKeep(video)
                key in deleted -> onStageDelete(video, videos)
            }
        }
        onBack()
    }
    val playingIndexState = rememberUpdatedState(currentIndex)
    val targetPreloadStatusControl = remember(context) {
        object : TargetPreloadStatusControl<Int> {
            override fun getTargetPreloadStatus(index: Int): TargetPreloadStatusControl.PreloadStatus? {
                return when (kotlin.math.abs(index - playingIndexState.value)) {
                    1 -> DefaultPreloadManager.Status(DefaultPreloadManager.Status.STAGE_LOADED_FOR_DURATION_MS, 3_000L)
                    2 -> DefaultPreloadManager.Status(DefaultPreloadManager.Status.STAGE_TRACKS_SELECTED)
                    in 3..4 -> DefaultPreloadManager.Status(DefaultPreloadManager.Status.STAGE_SOURCE_PREPARED)
                    else -> DefaultPreloadManager.Status(DefaultPreloadManager.Status.STAGE_SOURCE_PREPARED)
                }
            }
        }
    }
    val preloadManagerBuilder = remember(context) { DefaultPreloadManager.Builder(context, targetPreloadStatusControl) }
    val preloadManager = remember(preloadManagerBuilder) { preloadManagerBuilder.build() }
    val player = remember(preloadManagerBuilder) { preloadManagerBuilder.buildExoPlayer() }
    val frameReadyForCurrent = remember(currentVideo?.uri) { mutableStateOf(false) }
    val latestFrameReady = rememberUpdatedState(frameReadyForCurrent)
    val latestCurrentUri = rememberUpdatedState(currentVideo?.uri)
    val mediaItems = remember(videos) { videos.map { ExoMediaItem.fromUri(it.uri) } }
    val managedMediaItems = remember(preloadManager) { mutableMapOf<Uri, Pair<Int, ExoMediaItem>>() }
    LaunchedEffect(videos, currentIndex, mediaItems) {
        if (currentIndex !in videos.indices) return@LaunchedEffect
        val desiredIndices = (maxOf(0, currentIndex - 4)..minOf(videos.lastIndex, currentIndex + 4)).toSet()
        val staleEntries = managedMediaItems.filter { (uri, entry) ->
            val newIndex = videos.indexOfFirst { it.uri == uri }
            newIndex !in desiredIndices || newIndex != entry.first
        }
        staleEntries.forEach { (uri, entry) ->
            preloadManager.remove(entry.second)
            managedMediaItems.remove(uri)
        }
        desiredIndices.forEach { index ->
            val video = videos[index]
            if (video.uri !in managedMediaItems) {
                val mediaItem = mediaItems[index]
                preloadManager.add(mediaItem, index)
                managedMediaItems[video.uri] = index to mediaItem
            }
        }
        preloadManager.setCurrentPlayingIndex(currentIndex)
        preloadManager.invalidate()
    }
    fun togglePlayback() {
        if (player.playbackState == androidx.media3.common.Player.STATE_ENDED) {
            player.seekTo(0L)
            player.play()
        } else if (player.isPlaying || player.playWhenReady) {
            player.pause()
        } else {
            player.play()
        }
        isPlaying = player.playWhenReady && player.playbackState != androidx.media3.common.Player.STATE_ENDED
    }
    DisposableEffect(player) {
        val listener = object : androidx.media3.common.Player.Listener {
            override fun onRenderedFirstFrame() {
                val renderedUri = player.currentMediaItem?.localConfiguration?.uri
                if (renderedUri != null && renderedUri == latestCurrentUri.value) {
                    latestFrameReady.value.value = true
                }
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(currentVideo?.uri) {
        frameReadyForCurrent.value = false
        player.setPlaybackParameters(PlaybackParameters(1f))
        heldSpeed = null
        playbackPosition = 0L
        playbackDuration = 0L
        sliderPosition = 0f
        if (currentVideo != null && currentIndex in mediaItems.indices) {
            val mediaItem = mediaItems[currentIndex]
            val registeredItem = managedMediaItems[currentVideo.uri]
            if (registeredItem?.first != currentIndex || registeredItem.second != mediaItem) {
                registeredItem?.let { preloadManager.remove(it.second) }
                preloadManager.add(mediaItem, currentIndex)
                managedMediaItems[currentVideo.uri] = currentIndex to mediaItem
            }
            preloadManager.setCurrentPlayingIndex(currentIndex)
            preloadManager.invalidate()
            val preloadedSource = preloadManager.getMediaSource(mediaItem)
            if (preloadedSource != null) player.setMediaSource(preloadedSource) else player.setMediaItem(mediaItem)
            player.prepare()
            player.playWhenReady = true
        } else {
            player.stop()
            player.clearMediaItems()
        }
    }
    LaunchedEffect(currentVideo?.uri) {
        while (currentVideo != null) {
            playbackDuration = player.duration.coerceAtLeast(0L)
            isPlaying = player.isPlaying
            if (!isScrubbing) {
                playbackPosition = player.currentPosition.coerceAtLeast(0L)
                sliderPosition = if (playbackDuration > 0L) playbackPosition.toFloat() / playbackDuration else 0f
            }
            delay(200)
        }
        isPlaying = false
    }
    DisposableEffect(player, preloadManager) { onDispose { player.release(); preloadManager.release() } }
    BackHandler(onBack = { if (showDone) showDone = false else closeAndApplyVideos() })

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val viewportHeight = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val contentHeight = (viewportHeight - with(LocalDensity.current) { 242.dp.toPx() }).coerceAtLeast(1f)
        val swipeTargetIndex = when {
            swipeOffset.value < 0f -> currentIndex + 1
            swipeOffset.value > 0f -> currentIndex - 1
            else -> -1
        }
        suspend fun slideToVideo(target: VideoItem, afterSlide: () -> Unit) {
            val targetIndex = videos.indexOfFirst { it.uri == target.uri }
            val direction = if (targetIndex >= currentIndex) -1f else 1f
            swipeOffset.animateTo(direction * contentHeight, tween(180))
            currentUri = target.uri
            afterSlide()
            swipeOffset.snapTo(0f)
        }
        fun advanceOrDone() {
            if (previewOnly) return
            val nextVideo = videos.getOrNull(currentIndex + 1)
            if (nextVideo != null) swipeScope.launch { slideToVideo(nextVideo) { } } else showDone = true
        }
        if (swipeOffset.value != 0f && swipeTargetIndex in videos.indices) {
            val targetVideo = videos[swipeTargetIndex]
            val targetPlacement = swipeOffset.value + if (swipeOffset.value < 0f) contentHeight else -contentHeight
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(top = 72.dp, bottom = 170.dp)
                    .offset { IntOffset(0, targetPlacement.roundToInt()) }
                    .zIndex(0f),
            ) {
                VideoPoster(targetVideo)
            }
        }
        if (currentVideo != null) {
            AndroidView(
                    factory = { ctx ->
                        (android.view.LayoutInflater.from(ctx).inflate(R.layout.video_player_view, null, false) as PlayerView).apply {
                            useController = false
                            setKeepContentOnPlayerReset(false)
                            resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
                            this.player = player
                        }
                    },
                    update = { it.player = player },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 72.dp, bottom = 170.dp)
                        .offset { IntOffset(0, swipeOffset.value.roundToInt()) }
                        .graphicsLayer { alpha = if (frameReadyForCurrent.value) 1f else 0f }
                        .zIndex(1f)
                        .pointerInput(currentVideo.uri) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var totalVertical = 0f
                            var totalHorizontal = 0f
                            var releasedChange: androidx.compose.ui.input.pointer.PointerInputChange? = null
                            val longPressWait = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull false
                                    totalVertical += change.position.y - change.previousPosition.y
                                    totalHorizontal += change.position.x - change.previousPosition.x
                                    if (!change.pressed) {
                                        releasedChange = change
                                        return@withTimeoutOrNull false
                                    }
                                    val moved = kotlin.math.hypot(totalVertical.toDouble(), totalHorizontal.toDouble()).toFloat()
                                    if (moved >= viewConfiguration.touchSlop) return@withTimeoutOrNull false
                                }
                                @Suppress("UNREACHABLE_CODE")
                                true
                            }
                            val fastForwarding = longPressWait == null
                            val speedStep = 48.dp.toPx()
                            if (fastForwarding) {
                                heldSpeed = 2
                                player.setPlaybackParameters(PlaybackParameters(2f))
                                var released = false
                                while (!released) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    totalVertical += change.position.y - change.previousPosition.y
                                    totalHorizontal += change.position.x - change.previousPosition.x
                                    val speed = (2f - totalVertical / speedStep).roundToInt().coerceIn(1, 5)
                                    player.setPlaybackParameters(PlaybackParameters(speed.toFloat()))
                                    heldSpeed = speed
                                    change.consume()
                                    released = !change.pressed
                                }
                                player.setPlaybackParameters(PlaybackParameters(1f))
                                heldSpeed = null
                            } else {
                                var released = releasedChange != null
                                var swipeJob: Job? = null
                                while (!released) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    totalVertical += change.position.y - change.previousPosition.y
                                    totalHorizontal += change.position.x - change.previousPosition.x
                                    if (kotlin.math.abs(totalVertical) > kotlin.math.abs(totalHorizontal) && kotlin.math.abs(totalVertical) > viewConfiguration.touchSlop) {
                                        val dragOffset = totalVertical.coerceIn(-contentHeight, contentHeight)
                                        swipeJob?.cancel()
                                        swipeJob = swipeScope.launch { swipeOffset.snapTo(dragOffset) }
                                        change.consume()
                                    }
                                    released = !change.pressed
                                }
                                val swipeThreshold = contentHeight * 0.22f
                                // 单击暂停/播放；双击按当前模式保留/删除，然后跳下一个
                                if (kotlin.math.abs(totalVertical) < viewConfiguration.touchSlop && kotlin.math.abs(totalHorizontal) < viewConfiguration.touchSlop) {
                                    val now = System.currentTimeMillis()
                                    if (now - lastTapAt < 300L) {
                                        lastTapAt = 0L
                                        pendingTapJob?.cancel()
                                        pendingTapJob = null
                                        val video = currentVideo
                                        if (video != null && !previewOnly) {
                                            toggleVideoDecision(video)
                                            advanceOrDone()
                                        }
                                    } else {
                                        lastTapAt = now
                                        pendingTapJob?.cancel()
                                        pendingTapJob = swipeScope.launch {
                                            delay(300L)
                                            if (lastTapAt == now) {
                                                lastTapAt = 0L
                                                togglePlayback()
                                            }
                                        }
                                    }
                                    return@awaitEachGesture
                                }
                                val nextIndex = when {
                                    totalVertical < -swipeThreshold -> currentIndex + 1
                                    totalVertical > swipeThreshold -> currentIndex - 1
                                    else -> -1
                                }
                                if (nextIndex in videos.indices) {
                                    val targetVideo = videos[nextIndex]
                                    val leaving = currentVideo
                                    if (leaving != null && swipeDecides) {
                                        val key = leaving.uri.toString()
                                        if (key !in keptUris && key !in deletedUris) decideVideo(leaving, keep = !doubleTapKeeps)
                                    }
                                    val finalOffset = if (totalVertical < 0f) -contentHeight else contentHeight
                                    swipeJob?.cancel()
                                    swipeScope.launch {
                                        swipeOffset.animateTo(finalOffset, tween(180))
                                        currentUri = targetVideo.uri
                                        swipeOffset.snapTo(0f)
                                    }
                                } else if (totalVertical < -swipeThreshold) {
                                    // 已经是最后一个，再往前滑 → 本组整理完
                                    val leaving = currentVideo
                                    if (leaving != null && swipeDecides) {
                                        val key = leaving.uri.toString()
                                        if (key !in keptUris && key !in deletedUris) decideVideo(leaving, keep = !doubleTapKeeps)
                                    }
                                    swipeJob?.cancel()
                                    swipeScope.launch { swipeOffset.animateTo(0f, tween(180)) }
                                    if (!previewOnly) showDone = true
                                } else if (kotlin.math.abs(totalVertical) > viewConfiguration.touchSlop) {
                                    swipeJob?.cancel()
                                    swipeScope.launch { swipeOffset.animateTo(0f, tween(180)) }
                                }
                            }
                        }
                        },
                )
            if (!frameReadyForCurrent.value) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(top = 72.dp, bottom = 170.dp)
                        .zIndex(2f),
                ) {
                    VideoPoster(currentVideo)
                }
            }
            Column(Modifier.fillMaxSize().padding(WindowInsets.safeDrawing.asPaddingValues()).zIndex(3f)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { closeAndApplyVideos() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回", tint = Color.White) }
                    Column(Modifier.weight(1f)) {
                        Text(if (previewOnly) "视频预览" else "整理视频", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${currentIndex + 1} / ${videos.size}", color = Color.White.copy(alpha = .75f), style = MaterialTheme.typography.labelSmall)
                        Text(
                            if (previewOnly) "预览模式 · 返回回到总览"
                            else when (viewerMode) {
                                VIEWER_MODE_KEEP -> "双击保留·跳下一个 · 上下滑删除"
                                VIEWER_MODE_DELETE -> "双击删除·跳下一个 · 上下滑保留"
                                VIEWER_MODE_KEEP_BROWSE -> "双击保留·跳下一个 · 上下滑只浏览"
                                else -> "双击删除·跳下一个 · 上下滑只浏览"
                            },
                            color = Color.White.copy(alpha = .62f),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                    IconButton(onClick = { currentVideo?.let { shareVideo(context, it) } }, enabled = currentVideo != null) {
                        Icon(Icons.Filled.Share, "分享视频", tint = Color.White)
                    }
                    if (!previewOnly) {
                        IconButton(onClick = { settingsOpen = true }) {
                            Icon(Icons.Filled.Settings, "浏览设置", tint = Color.White)
                        }
                        IconButton(
                            onClick = { if (!undoVideoDecision()) onUndo() },
                            enabled = decisionStack.isNotEmpty() || canUndo,
                        ) {
                            Icon(
                                Icons.Filled.Undo,
                                "撤回上一步",
                                tint = if (decisionStack.isNotEmpty() || canUndo) Color.White else Color.White.copy(alpha = .35f),
                            )
                        }
                        IconButton(onClick = { closeAndApplyVideos(); onTrash() }) {
                            Box {
                                Icon(Icons.Filled.DeleteOutline, "视频删除暂存区", tint = Color.White)
                                if (stagedCount + deletedUris.size > 0) CountBadge(stagedCount + deletedUris.size, Modifier.align(Alignment.TopEnd))
                            }
                        }
                    }
                }
                // 当前视频的决策状态：❤️ 保留 / ✗ 已删
                currentVideo?.let { video ->
                    val key = video.uri.toString()
                    val keptNow = key in keptUris
                    val deletedNow = key in deletedUris
                    if (keptNow || deletedNow) {
                        Row(
                            Modifier
                                .padding(start = 16.dp, top = 4.dp)
                                .background(Color.Black.copy(alpha = .5f), RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                if (keptNow) Icons.Filled.Favorite else Icons.Filled.Close,
                                contentDescription = null,
                                tint = if (keptNow) Color(0xFFFF5A7A) else Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                if (keptNow) "已保留" else "已删除",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                // 悬浮操作键：播放 / 保留(✓) / 删除(✗)，默认显示，可在设置里隐藏 / 换边
                if (showFloatingButtons && !previewOnly) {
                    Column(
                        Modifier
                            .align(if (floatingOnLeft) Alignment.Start else Alignment.End)
                            .padding(start = if (floatingOnLeft) 12.dp else 0.dp, end = if (floatingOnLeft) 0.dp else 12.dp)
                            .zIndex(5f),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .size(46.dp)
                                .background(Color.Black.copy(alpha = .45f), CircleShape)
                                .clickable { togglePlayback() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (isPlaying) "暂停视频" else "播放视频", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Box(
                            Modifier
                                .size(46.dp)
                                .background(Color.Black.copy(alpha = .45f), CircleShape)
                                .clickable {
                                    val video = currentVideo ?: return@clickable
                                    decideVideo(video, keep = true)
                                    advanceOrDone()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = "保留", tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                        Box(
                            Modifier
                                .size(46.dp)
                                .background(Color.Black.copy(alpha = .45f), CircleShape)
                                .clickable {
                                    currentVideo?.let { video ->
                                        decideVideo(video, keep = false)
                                        advanceOrDone()
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "暂存删除", tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                        Box(
                            Modifier
                                .size(46.dp)
                                .background(Color.Black.copy(alpha = .45f), CircleShape)
                                .clickable { quickNote() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "记录灵感", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                if (!previewOnly) {
                    Surface(color = Color(0xFF111111).copy(alpha = .92f), modifier = Modifier.fillMaxWidth()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(categories, key = { it.name }) { target ->
                            TextButton(
                                onClick = {
                                    currentVideo?.let { video ->
                                        when (onMove(video, target)) {
                                            VideoMoveResult.MOVED -> {
                                                val movedKey = video.uri.toString()
                                                keptUris = keptUris - movedKey
                                                deletedUris = deletedUris - movedKey
                                                decisionStack.removeAll { it.first == movedKey }
                                                currentUri = videos.getOrNull(currentIndex + 1)?.uri
                                                    ?: videos.getOrNull(currentIndex - 1)?.uri
                                            }
                                            VideoMoveResult.NEEDS_CONFIRMATION -> Toast.makeText(context, "要移到「${target.name}」，系统会问是否允许修改这个视频", Toast.LENGTH_SHORT).show()
                                            VideoMoveResult.FAILED -> Toast.makeText(context, "没有权限修改视频，无法移到「${target.name}」", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                            ) {
                                Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = Color(0xFFB9E7C8), modifier = Modifier.size(16.dp))
                                Text(" ${target.name}", color = Color.White, maxLines = 1)
                            }
                        }
                    }
                }
                }
                Column(Modifier.fillMaxWidth().background(Color(0xFF111111)).padding(WindowInsets.safeDrawing.asPaddingValues()).padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Text(formatMediaDate(currentVideo.dateMillis), color = Color.White.copy(alpha = .72f), maxLines = 1, style = MaterialTheme.typography.labelSmall, modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp))
                    Text(currentVideo.name, color = Color.White, maxLines = 1, style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(formatDuration(if (isScrubbing) (sliderPosition * playbackDuration).toLong() else playbackPosition), color = Color.White, style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = sliderPosition.coerceIn(0f, 1f),
                            onValueChange = { value -> isScrubbing = true; sliderPosition = value },
                            onValueChangeFinished = {
                                if (playbackDuration > 0L) player.seekTo((sliderPosition * playbackDuration).toLong())
                                playbackPosition = (sliderPosition * playbackDuration).toLong()
                                isScrubbing = false
                            },
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                            colors = SliderDefaults.colors(thumbColor = Color(0xFFFFA25B), activeTrackColor = Color(0xFFFFA25B), inactiveTrackColor = Color.White.copy(alpha = .35f)),
                        )
                        Text(formatDuration(playbackDuration), color = Color.White, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            if (settingsOpen) {
                AlertDialog(
                    onDismissRequest = { settingsOpen = false },
                    title = { Text("视频浏览设置") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("整理方式", style = MaterialTheme.typography.labelLarge, color = Muted)
                            ViewerSettingRow("双击保留 · 上下滑删除", viewerMode == VIEWER_MODE_KEEP) {
                                setViewerMode(VIEWER_MODE_KEEP)
                            }
                            ViewerSettingRow("双击删除 · 上下滑保留", viewerMode == VIEWER_MODE_DELETE) {
                                setViewerMode(VIEWER_MODE_DELETE)
                            }
                            ViewerSettingRow("双击保留 · 上下滑只浏览", viewerMode == VIEWER_MODE_KEEP_BROWSE) {
                                setViewerMode(VIEWER_MODE_KEEP_BROWSE)
                            }
                            ViewerSettingRow("双击删除 · 上下滑只浏览", viewerMode == VIEWER_MODE_DELETE_BROWSE) {
                                setViewerMode(VIEWER_MODE_DELETE_BROWSE)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("悬浮按钮", style = MaterialTheme.typography.labelLarge, color = Muted)
                            ViewerSettingRow(if (showFloatingButtons) "显示" else "隐藏", showFloatingButtons) {
                                showFloatingButtons = !showFloatingButtons
                                viewerPrefs.edit().putBoolean(KEY_SHOW_FLOATING_BUTTONS, showFloatingButtons).apply()
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ViewerSettingRow("显示在左侧", floatingOnLeft, Modifier.weight(1f)) {
                                    floatingOnLeft = true
                                    viewerPrefs.edit().putBoolean(KEY_FLOATING_ON_LEFT, true).apply()
                                }
                                ViewerSettingRow("显示在右侧", !floatingOnLeft, Modifier.weight(1f)) {
                                    floatingOnLeft = false
                                    viewerPrefs.edit().putBoolean(KEY_FLOATING_ON_LEFT, false).apply()
                                }
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = { settingsOpen = false }) { Text("完成") } },
                )
            }
            heldSpeed?.let { speed ->
                Box(Modifier.fillMaxSize().zIndex(5f)) {
                    Row(
                        Modifier.align(Alignment.TopCenter).padding(top = 104.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
                            (1..5).forEach { level ->
                                val active = level == speed
                                Box(
                                    Modifier
                                        .width(if (active) 5.dp else 3.dp)
                                        .height((7 + level * 3 + if (active) 4 else 0).dp)
                                        .background(if (level <= speed) Color(0xFFFFA25B) else Color.White.copy(alpha = .45f), RoundedCornerShape(2.dp))
                                )
                            }
                        }
                        Column {
                            Text("x$speed", color = Color(0xFFFFA25B), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text("上下滑动改变播放速度", color = Color.White, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(WindowInsets.safeDrawing.asPaddingValues()), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Filled.VideoLibrary, null, tint = Color.White.copy(alpha = .65f), modifier = Modifier.size(48.dp))
                Text(if (videos.isEmpty()) "手机里没有可整理的视频" else "视频已整理完", color = Color.White, modifier = Modifier.padding(top = 12.dp))
                Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(onClick = onBack) { Text("返回", color = Color.White) }
                    if (stagedCount > 0) TextButton(onClick = onTrash) { Text("查看暂存区 ($stagedCount)", color = Color(0xFFFFA25B)) }
                }
            }
        }
        if (showDone) {
            Box(Modifier.fillMaxSize().zIndex(10f)) {
                GroupDonePanel(
                    keptCount = keptUris.size,
                    deletedCount = deletedUris.size,
                    stagedCount = stagedCount + deletedUris.size,
                    nextEnabled = true,
                    onNextGroup = { closeAndApplyVideos(); onNextGroup() },
                    onViewTrash = { closeAndApplyVideos(); onTrash() },
                    onExitOverview = { closeAndApplyVideos(); onExitOverview() },
                )
            }
        }
    }
}

@Composable
private fun VideoTrashScreen(
    videos: List<VideoItem>,
    onBack: () -> Unit,
    onRestore: (List<VideoItem>) -> Unit,
    onDelete: (List<VideoItem>) -> Unit,
    onNextGroup: (() -> Unit)? = null,
) {
    var selected by remember { mutableStateOf<Set<Uri>>(emptySet()) }
    var handledInSession by remember { mutableStateOf(false) }
    BackHandler(onBack = onBack)
    Scaffold(containerColor = Paper, topBar = {
        Row(Modifier.fillMaxWidth().padding(WindowInsets.safeDrawing.asPaddingValues()).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") }
            Text("视频删除暂存区", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("${videos.size} 个", style = MaterialTheme.typography.labelMedium, color = Muted)
        }
    }, bottomBar = {
        if (videos.isNotEmpty()) Row(Modifier.fillMaxWidth().background(Color.White).padding(WindowInsets.safeDrawing.asPaddingValues()).padding(horizontal = 22.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(onClick = { onRestore(if (selected.isEmpty()) videos else videos.filter { it.uri in selected }); selected = emptySet(); handledInSession = true }) { Icon(Icons.Filled.Undo, null); Text("  恢复") }
            TextButton(onClick = { onDelete(if (selected.isEmpty()) videos else videos.filter { it.uri in selected }); selected = emptySet(); handledInSession = true }) { Icon(Icons.Filled.Delete, null); Text("  删除") }
        }
    }) { padding ->
        if (videos.isEmpty() && onNextGroup != null && handledInSession) {
            Column(
                Modifier.fillMaxSize().padding(padding).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(Modifier.size(60.dp).background(Mint, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = Moss, modifier = Modifier.size(32.dp))
                }
                Text("暂存区已处理完", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp))
                Text("可以接着整理下一组了", color = Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                NextGroupButton(
                    label = "下一组",
                    onClick = { handledInSession = false; onNextGroup() },
                    modifier = Modifier.fillMaxWidth(0.62f).padding(top = 18.dp),
                )
                TextButton(onClick = onBack, modifier = Modifier.padding(top = 2.dp)) { Text("先不整理", color = Muted) }
            }
        } else if (videos.isEmpty()) Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { Text("视频暂存区为空", color = Muted) }
        else LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(videos, key = { it.uri.toString() }) { video ->
                Surface(onClick = { selected = if (video.uri in selected) selected - video.uri else selected + video.uri }, color = if (video.uri in selected) Mint else Color.White, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = Color(0xFF202422), shape = RoundedCornerShape(6.dp), modifier = Modifier.size(104.dp, 68.dp)) {
                            Box {
                                VideoPoster(video)
                                Surface(color = Color.Black.copy(alpha = .62f), shape = CircleShape, modifier = Modifier.align(Alignment.BottomEnd).padding(5.dp).size(23.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = "视频封面", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (video.uri in selected) {
                                    Surface(color = Moss, shape = CircleShape, modifier = Modifier.align(Alignment.TopEnd).padding(5.dp).size(22.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.Check, contentDescription = "已选", tint = Color.White, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }
                            }
                        }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(video.name, maxLines = 1, fontWeight = FontWeight.Medium)
                            Text("${formatDuration(video.durationMillis)}  ·  ${SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(video.dateMillis))}", style = MaterialTheme.typography.labelSmall, color = Muted)
                        }
                    }
                }
            }
        }
    }
}

private fun formatDuration(durationMillis: Long): String {
    val seconds = durationMillis / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}

private fun formatMediaDate(dateMillis: Long): String =
    if (dateMillis > 0L) SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(dateMillis)) else "日期未知"

@Composable
private fun ImportFoldersScreen(
    folders: List<ImportFolder>,
    selected: Set<Uri>,
    onBack: () -> Unit,
    onToggle: (ImportFolder) -> Unit,
    onSelectAll: () -> Unit,
    onImport: () -> Unit,
) {
    BackHandler(onBack = onBack)
    Scaffold(containerColor = Paper, topBar = {
        Row(Modifier.fillMaxWidth().padding(WindowInsets.safeDrawing.asPaddingValues()).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") }
            Column(Modifier.weight(1f)) {
                Text("导入 Pictures 文件夹", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("选择后会按原文件夹名称加入分类，不复制照片", style = MaterialTheme.typography.labelSmall, color = Muted)
            }
            IconButton(onClick = onSelectAll) { Icon(Icons.Filled.Check, "全选", tint = Moss) }
        }
    }, bottomBar = {
        Surface(color = Color.White, modifier = Modifier.fillMaxWidth()) {
            Button(onClick = onImport, enabled = selected.isNotEmpty(), modifier = Modifier.fillMaxWidth().padding(WindowInsets.safeDrawing.asPaddingValues()).padding(horizontal = 18.dp, vertical = 10.dp), shape = RoundedCornerShape(8.dp)) {
                Text("导入已选 ${selected.size} 个文件夹")
            }
        }
    }) { p ->
        if (folders.isEmpty()) Box(Modifier.fillMaxSize().padding(p), contentAlignment = Alignment.Center) { Text("这个文件夹下没有图片子文件夹", color = Muted) }
        else LazyColumn(Modifier.fillMaxSize().padding(p), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(folders, key = { it.uri.toString() }) { folder ->
                val checked = folder.uri in selected
                Surface(onClick = { onToggle(folder) }, color = if (checked) Mint else Color.White, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (checked) Icons.Filled.Check else Icons.Filled.RadioButtonUnchecked, if (checked) "已选" else "未选", tint = Moss)
                        Column(Modifier.padding(start = 12.dp).weight(1f)) {
                            Text(folder.name, fontWeight = FontWeight.Medium)
                            Text("${folder.imageCount} 张图片", style = MaterialTheme.typography.labelSmall, color = Muted)
                        }
                    }
                }
            }
        }
    }
}

private fun queryPhotos(context: Context, category: Category): List<PhotoItem> {
    val uris = mutableListOf<PhotoItem>()
    if (category.folderUri != null) runCatching {
        val folderUri = Uri.parse(category.folderUri)
        val folderDocumentId = DocumentsContract.getDocumentId(folderUri)
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(folderUri, folderDocumentId)
        context.contentResolver.query(children, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE, DocumentsContract.Document.COLUMN_LAST_MODIFIED, DocumentsContract.Document.COLUMN_SIZE), null, null, null)?.use { c ->
            while (c.moveToNext()) if (c.getString(2)?.startsWith("image/") == true) {
                val id = c.getString(0)
                val size = if (c.isNull(4)) 0L else c.getLong(4)
                uris += PhotoItem(DocumentsContract.buildDocumentUriUsingTree(folderUri, id), c.getString(1), category.folderUri, c.getLong(3), size)
            }
        }
    } else context.contentResolver.query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME, MediaStore.Images.Media.DATE_ADDED, MediaStore.MediaColumns.SIZE), "${MediaStore.Images.Media.RELATIVE_PATH}=?", arrayOf("DCIM/${category.name}/"), "${MediaStore.Images.Media.DATE_ADDED} DESC")?.use { c -> while (c.moveToNext()) uris += PhotoItem(Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, c.getString(0)), c.getString(1), "DCIM/${category.name}", c.getLong(2) * 1000L, if (c.isNull(3)) 0L else c.getLong(3)) }
    return uris
}

private fun folderDisplayName(context: Context, treeUri: Uri): String? = runCatching {
    val documentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, DocumentsContract.getTreeDocumentId(treeUri))
    context.contentResolver.query(documentUri, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
}.getOrNull()

private fun queryPictureFolders(context: Context, picturesTree: Uri): List<ImportFolder> {
    val result = mutableListOf<ImportFolder>()
    runCatching {
        val childUri = DocumentsContract.buildChildDocumentsUriUsingTree(picturesTree, DocumentsContract.getTreeDocumentId(picturesTree))
        context.contentResolver.query(childUri, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE), null, null, DocumentsContract.Document.COLUMN_DISPLAY_NAME)?.use { c ->
            while (c.moveToNext()) {
                if (c.getString(2) != DocumentsContract.Document.MIME_TYPE_DIR) continue
                val id = c.getString(0)
                val folderUri = DocumentsContract.buildDocumentUriUsingTree(picturesTree, id)
                val imageCount = countImagesInTree(context, picturesTree, id)
                if (imageCount > 0) result += ImportFolder(c.getString(1), folderUri, imageCount)
            }
        }
    }
    return result
}

private fun countImagesInTree(context: Context, treeUri: Uri, documentId: String): Int {
    val childUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId)
    var count = 0
    runCatching {
        context.contentResolver.query(childUri, arrayOf(DocumentsContract.Document.COLUMN_MIME_TYPE), null, null, null)?.use { c ->
            while (c.moveToNext()) if (c.getString(0)?.startsWith("image/") == true) count++
        }
    }
    return count
}

private fun queryAllPhotos(context: Context, categories: List<Category>): List<PhotoItem> {
    val byUri = LinkedHashMap<String, PhotoItem>()
    val volumes = runCatching { MediaStore.getExternalVolumeNames(context) }.getOrDefault(emptySet())
    (volumes.ifEmpty { setOf("external_primary") }).forEach { volumeName ->
        val collection = MediaStore.Images.Media.getContentUri(volumeName)
        runCatching {
            context.contentResolver.query(
                collection,
                arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME, MediaStore.Images.Media.DATE_ADDED, MediaStore.Images.Media.RELATIVE_PATH, MediaStore.MediaColumns.SIZE),
                null, null, "${MediaStore.Images.Media.DATE_ADDED} DESC",
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val item = PhotoItem(
                        Uri.withAppendedPath(collection, cursor.getString(0)),
                        cursor.getString(1),
                        cursor.getString(3),
                        cursor.getLong(2) * 1000L,
                        if (cursor.isNull(4)) 0L else cursor.getLong(4),
                    )
                    byUri.putIfAbsent(item.uri.toString(), item)
                }
            }
        }
    }
    categories.forEach { category ->
        queryPhotos(context, category).forEach { item -> byUri.putIfAbsent(item.uri.toString(), item) }
    }
    return byUri.values.sortedByDescending { it.dateMillis }
}

private fun queryAllVideos(context: Context): List<VideoItem> {
    val videos = mutableListOf<VideoItem>()
    val volumes = runCatching { MediaStore.getExternalVolumeNames(context) }.getOrDefault(emptySet())
    (volumes.ifEmpty { setOf("external_primary") }).forEach { volumeName ->
        val collection = MediaStore.Video.Media.getContentUri(volumeName)
        runCatching {
            context.contentResolver.query(
                collection,
                arrayOf(MediaStore.Video.Media._ID, MediaStore.Video.Media.DISPLAY_NAME, MediaStore.Video.Media.DURATION, MediaStore.Video.Media.DATE_ADDED, MediaStore.MediaColumns.SIZE, MediaStore.Video.Media.RELATIVE_PATH),
                null, null, "${MediaStore.Video.Media.DATE_ADDED} DESC",
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    videos += VideoItem(
                        uri = Uri.withAppendedPath(collection, cursor.getString(0)),
                        name = cursor.getString(1) ?: "video",
                        durationMillis = cursor.getLong(2),
                        dateMillis = cursor.getLong(3) * 1000L,
                        sizeBytes = if (cursor.isNull(4)) 0L else cursor.getLong(4),
                        sourceKey = cursor.getString(5),
                    )
                }
            }
        }
    }
    return videos.sortedByDescending { it.dateMillis }
}
private fun queryMediaStorage(context: Context): MediaStorage = MediaStorage(
    photoBytes = queryMediaBytes(context, MediaStore.Images.Media.EXTERNAL_CONTENT_URI),
    videoBytes = queryMediaBytes(context, MediaStore.Video.Media.EXTERNAL_CONTENT_URI),
)

private fun queryMediaBytes(context: Context, collection: Uri): Long {
    var total = 0L
    runCatching {
        context.contentResolver.query(collection, arrayOf(MediaStore.MediaColumns.SIZE), null, null, null)?.use { cursor ->
            val sizeIndex = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
            if (sizeIndex >= 0) {
                while (cursor.moveToNext()) {
                    if (!cursor.isNull(sizeIndex)) total += cursor.getLong(sizeIndex).coerceAtLeast(0L)
                }
            }
        }
    }
    return total
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unitIndex = -1
    while (value >= 1024.0 && unitIndex < units.lastIndex) {
        value /= 1024.0
        unitIndex++
    }
    return if (value >= 100.0 || unitIndex == 0) "%.0f %s".format(Locale.getDefault(), value, units[unitIndex])
    else "%.1f %s".format(Locale.getDefault(), value, units[unitIndex])
}

private fun isMediaStorePhoto(context: Context, photo: PhotoItem): Boolean =
    photo.uri.authority == "media" && !DocumentsContract.isDocumentUri(context, photo.uri)

private fun deletePhoto(context: Context, photo: PhotoItem): Boolean = runCatching {
    if (DocumentsContract.isDocumentUri(context, photo.uri)) DocumentsContract.deleteDocument(context.contentResolver, photo.uri)
    else context.contentResolver.delete(photo.uri, null, null) > 0
}.getOrDefault(false)

private data class MediaStoreTarget(val volumeName: String, val relativePath: String)

private fun mediaStoreTarget(target: Category): MediaStoreTarget? {
    if (target.folderUri == null) return MediaStoreTarget("external_primary", "DCIM/${target.name}/")
    val targetUri = Uri.parse(target.folderUri)
    val documentId = runCatching { DocumentsContract.getDocumentId(targetUri) }
        .getOrElse { runCatching { DocumentsContract.getTreeDocumentId(targetUri) }.getOrNull() }
        ?: return null
    val volumeAndPath = documentId.split(':', limit = 2)
    if (volumeAndPath.size != 2) return null
    val volumeName = when (volumeAndPath[0].lowercase(Locale.ROOT)) {
        "primary", "external_primary" -> "external_primary"
        else -> volumeAndPath[0]
    }
    val path = volumeAndPath[1].trim('/')
    return MediaStoreTarget(volumeName, if (path.isEmpty()) "" else "$path/")
}

private fun moveMediaStoreItem(context: Context, uri: Uri, target: Category): Boolean? {
    if (uri.authority != "media") return null
    val destination = mediaStoreTarget(target) ?: return null
    val sourceVolume = runCatching { MediaStore.getVolumeName(uri) }.getOrNull() ?: return null
    if (!sourceVolume.equals(destination.volumeName, ignoreCase = true)) return null
    val values = ContentValues().apply { put(MediaStore.MediaColumns.RELATIVE_PATH, destination.relativePath) }
    return context.contentResolver.update(uri, values, null, null) > 0
}

private fun movePhoto(context: Context, photo: PhotoItem, target: Category): Boolean {
    val targetKey = target.folderUri ?: "DCIM/${target.name}"
    if (photo.sourceKey == targetKey) return true
    val resolver = context.contentResolver
    if (target.folderUri != null && DocumentsContract.isDocumentUri(context, photo.uri) && photo.sourceKey != null) {
        val sourceParent = Uri.parse(photo.sourceKey)
        val targetParent = Uri.parse(target.folderUri)
        if (sourceParent.authority == targetParent.authority) {
            val movedUri = runCatching {
                DocumentsContract.moveDocument(resolver, photo.uri, sourceParent, targetParent)
            }.getOrNull()
            if (movedUri != null) return true
        }
    }
    val directMove = moveMediaStoreItem(context, photo.uri, target)
    if (directMove != null) return directMove
    val targetUri = runCatching {
        if (target.folderUri != null) {
            DocumentsContract.createDocument(resolver, Uri.parse(target.folderUri), resolver.getType(photo.uri) ?: "image/jpeg", photo.name)
        } else {
            val destination = mediaStoreTarget(target) ?: return false
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, photo.name)
                put(MediaStore.Images.Media.MIME_TYPE, resolver.getType(photo.uri) ?: "image/jpeg")
                put(MediaStore.MediaColumns.RELATIVE_PATH, destination.relativePath)
            }
            resolver.insert(MediaStore.Images.Media.getContentUri(destination.volumeName), values)
        }
    }.getOrNull() ?: return false
    val copied = runCatching {
        resolver.openInputStream(photo.uri)?.use { input ->
            resolver.openOutputStream(targetUri, "w")?.use { output -> input.copyTo(output) }
                ?: error("Unable to open destination photo")
        } ?: error("Unable to open source photo")
        true
    }.getOrDefault(false)
    if (!copied || !deletePhoto(context, photo)) {
        runCatching { deletePhoto(context, PhotoItem(targetUri, photo.name)) }
        return false
    }
    return true
}
private fun moveVideoToCategory(context: Context, video: VideoItem, target: Category): Boolean {
    val directMove = moveMediaStoreItem(context, video.uri, target)
    if (directMove != null) return directMove
    val resolver = context.contentResolver
    val destination = mediaStoreTarget(target)
    val targetUri = runCatching {
        if (target.folderUri != null) {
            DocumentsContract.createDocument(
                resolver,
                Uri.parse(target.folderUri),
                resolver.getType(video.uri) ?: "video/mp4",
                video.name,
            )
        } else {
            val folder = destination ?: return false
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, video.name)
                put(MediaStore.Video.Media.MIME_TYPE, resolver.getType(video.uri) ?: "video/mp4")
                put(MediaStore.MediaColumns.RELATIVE_PATH, folder.relativePath)
            }
            resolver.insert(MediaStore.Video.Media.getContentUri(folder.volumeName), values)
        }
    }.getOrNull() ?: return false
    val copied = runCatching {
        resolver.openInputStream(video.uri)?.use { source ->
            resolver.openOutputStream(targetUri, "w")?.use { destinationStream ->
                source.copyTo(destinationStream)
            } ?: error("Unable to open destination video")
        } ?: error("Unable to open source video")
        true
    }.getOrDefault(false)
    if (!copied || !deleteVideoUri(context, video.uri)) {
        runCatching { deleteVideoUri(context, targetUri) }
        return false
    }
    return true
}
private fun deleteVideoUri(context: Context, uri: Uri): Boolean = runCatching {
    if (DocumentsContract.isDocumentUri(context, uri)) DocumentsContract.deleteDocument(context.contentResolver, uri)
    else context.contentResolver.delete(uri, null, null) > 0
}.getOrDefault(false)

private fun safeFolderName(value: String): String = value
    .trim()
    .replace(Regex("[/\\\\:*?\"<>|]"), "_")
    .trim('.')
