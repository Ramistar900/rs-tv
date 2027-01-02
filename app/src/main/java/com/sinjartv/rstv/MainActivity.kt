package com.sinjartv.rstv

import com.rami.client.remote.RoyalSharedAppConfigStore
import androidx.compose.runtime.collectAsState

import com.rami.client.remote.RoyalAppGatekeeper

import android.view.LayoutInflater
import android.view.TextureView
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.Info
import androidx.compose.foundation.BorderStroke
import com.royal.adaptive.LocalRoyalAdaptiveProfile
import com.royal.adaptive.RoyalAdaptiveHost

import com.sinjartv.rstv.royalsounds.RoyalUiSound
import com.sinjartv.rstv.royalsounds.RoyalUiSounds

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.ContextWrapper
import android.graphics.BitmapFactory
import android.util.Base64
import android.widget.ImageView
import android.content.ComponentName
import android.content.res.Configuration
import android.net.Uri
import android.media.MediaMetadataRetriever
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.google.common.util.concurrent.MoreExecutors
import com.bumptech.glide.Glide
import com.sinjartv.rstv.StreamPlaybackDiagnostic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val ScreenBlack = Color(0xFF08090C)
private val PanelBlack = Color(0xFF151515)
private val PanelRaised = Color(0xFF211D12)
private val AccentRed = Color(0xFFD6B45A)
private val SoftWhite = Color(0xFFF7F3E8)
private val MutedText = Color(0xFFAAA49A)
private val Silver = Color(0xFFE3D1A0)

private enum class RSTVTab(
    val title: String,
    val icon: ImageVector
) {
    HOME("الرئيسية", Icons.Outlined.Home),
    LIVE("البث المباشر", Icons.Outlined.Tv),
    SOURCES("مصادر IPTV", Icons.Outlined.CloudDownload),
    MOVIES("أفلام ومسلسلات", Icons.Outlined.VideoLibrary),
    FAVORITES("المفضلة", Icons.Outlined.Favorite),
    GUIDE("دليل البرامج", Icons.Outlined.CalendarToday),
    SEARCH("البحث", Icons.Outlined.Search),
    SETTINGS("الإعدادات", Icons.Outlined.Settings)
}

// Bottom bar matches the design: home, favourites, guide, search, settings (RTL order).
// IPTV sources live inside settings; the movies tab was removed from navigation.
private val primaryNavigationTabs = listOf(
    RSTVTab.HOME,
    RSTVTab.FAVORITES,
    RSTVTab.GUIDE,
    RSTVTab.SEARCH,
    RSTVTab.SETTINGS
)

private enum class ClearAction(val title: String, val message: String) {
    PLAYLIST("حذف القائمة المحفوظة", "سيتم حذف قائمة القنوات المحلية من هذا الجهاز."),
    HISTORY("مسح سجل المشاهدة", "سيتم مسح سجل القنوات التي شاهدتها."),
    FAVORITES("مسح المفضلة", "سيتم إزالة جميع القنوات من قائمة المفضلة."),
    SOURCE_LIBRARY("مسح مكتبة مصادر IPTV", "سيتم حذف نسخ قوائم المصادر المجمّعة فقط، دون حذف قائمة المستخدم أو المفضلة."),
}

private data class DerivedChannelCollections(
    val adultStreamKeys: Set<String> = emptySet(),
    val channelByStreamUrl: Map<String, RSTVChannel> = emptyMap(),
    val regularChannels: List<RSTVChannel> = emptyList(),
    val regularSourceLibraryChannels: List<RSTVChannel> = emptyList(),
    val favoriteChannels: List<RSTVChannel> = emptyList(),
    val recentChannels: List<RSTVChannel> = emptyList(),
    val visibleChannels: List<RSTVChannel> = emptyList(),
    val visibleSourceLibraryChannels: List<RSTVChannel> = emptyList()
)

private fun deriveChannelCollections(
    userChannels: List<RSTVChannel>,
    sourceChannels: List<RSTVChannel>,
    favoriteUrls: Set<String>,
    historyUrls: List<String>,
    searchQuery: String
): DerivedChannelCollections {
    val knownByKey = linkedMapOf<String, RSTVChannel>()
    (userChannels + sourceChannels).forEach { channel ->
        val key = RemotePlaylistMerger.canonicalStreamKey(channel.streamUrl, channel.httpHeaders)
        val existing = knownByKey[key]
        if (existing == null || (!AdultContentPolicy.isAdult(existing) && AdultContentPolicy.isAdult(channel))) {
            knownByKey[key] = channel
        }
    }

    val adultKeys = knownByKey.filterValues(AdultContentPolicy::isAdult).keys
    val integratedRamiChannels = sourceChannels.filter { channel ->
        "rami-cloud-tv" in channel.sourceIds || "rami-ad-scene" in channel.sourceIds
    }
    val regularUser = (userChannels + integratedRamiChannels)
        .distinctBy(::channelLazyItemKey)
        .filter { channel ->
            RemotePlaylistMerger.canonicalStreamKey(channel.streamUrl, channel.httpHeaders) !in adultKeys
        }
    val regularSources = sourceChannels.filter { channel ->
        "rami-cloud-tv" !in channel.sourceIds &&
            "rami-ad-scene" !in channel.sourceIds &&
            RemotePlaylistMerger.canonicalStreamKey(channel.streamUrl, channel.httpHeaders) !in adultKeys
    }
    val knownByStreamUrl = knownByKey.values.associateBy { it.streamUrl }
    val favorites = (userChannels + sourceChannels)
        .filter { !AdultContentPolicy.isAdult(it) && it.streamUrl in favoriteUrls }
        .distinctBy { it.streamUrl }
    val recent = historyUrls.mapNotNull { knownByStreamUrl[it] }
        .filterNot(AdultContentPolicy::isAdult)
        .distinctByStreamIdentity()
    val query = searchQuery.trim()

    return DerivedChannelCollections(
        adultStreamKeys = adultKeys,
        channelByStreamUrl = knownByStreamUrl,
        regularChannels = regularUser,
        regularSourceLibraryChannels = regularSources,
        favoriteChannels = favorites,
        recentChannels = recent,
        visibleChannels = regularUser.filter { channel ->
            query.isBlank() ||
                channel.name.contains(query, ignoreCase = true) ||
                channel.group.orEmpty().contains(query, ignoreCase = true)
        },
        visibleSourceLibraryChannels = regularSources.filter { channel ->
            query.isBlank() ||
                channel.name.contains(query, ignoreCase = true) ||
                channel.group.orEmpty().contains(query, ignoreCase = true)
        }
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AutomaticIptvSyncScheduler.enqueue(applicationContext)
        RoyalUiSounds.initialize(applicationContext, setOf(
            RoyalUiSound.NAV_BACK,
            RoyalUiSound.NAV_SELECT,
            RoyalUiSound.ACTION_ERROR,
            RoyalUiSound.NAV_OPEN_MENU,
            RoyalUiSound.ACTION_WARNING,
            RoyalUiSound.TV_CHANNEL_CHANGE,
            RoyalUiSound.ACTION_REMOVE,
            RoyalUiSound.ACTION_FAVORITE,
            RoyalUiSound.ACTION_DELETE,
            RoyalUiSound.ACTION_DOWNLOAD,
            RoyalUiSound.MEDIA_FULLSCREEN_EXIT,
            RoyalUiSound.MEDIA_FULLSCREEN_ENTER,
            RoyalUiSound.ACTION_ADD
        ))
        setContent {
            val sharedThemeConfig by RoyalSharedAppConfigStore.config.collectAsState()
            val sharedGold = remember(sharedThemeConfig.primaryGold) {
                runCatching { Color(android.graphics.Color.parseColor(sharedThemeConfig.primaryGold)) }
                    .getOrDefault(Color(0xFFE5B94C))
            }
            val sharedBackground = remember(sharedThemeConfig.backgroundDark) {
                runCatching { Color(android.graphics.Color.parseColor(sharedThemeConfig.backgroundDark)) }
                    .getOrDefault(Color(0xFF0A0C10))
            }
            RoyalAppGatekeeper(
                appId = "sinjar",
                currentVersion = BuildConfig.VERSION_NAME
            ) {

            RoyalAdaptiveHost {
                MaterialTheme(
                    colorScheme = darkColorScheme(
                        primary = sharedGold,
                        secondary = Silver,
                        background = sharedBackground,
                        surface = sharedBackground,
                        surfaceVariant = PanelRaised,
                        onPrimary = SoftWhite,
                        onBackground = SoftWhite,
                        onSurface = SoftWhite,
                        onSurfaceVariant = MutedText
                    )
                ) {
                    RSTVHome()
                }
            }
        
            }
}
    }

    override fun onDestroy() {
        RoyalUiSounds.release()
        super.onDestroy()
    }

    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        if (event.action == android.view.KeyEvent.ACTION_DOWN && event.repeatCount == 0 &&
            event.keyCode == android.view.KeyEvent.KEYCODE_BACK
        ) {
            RoyalUiSounds.play(RoyalUiSound.NAV_BACK)
        }
        return super.dispatchKeyEvent(event)
    }
}

@Composable
private fun RSTVHome() {
    val context = LocalContext.current
    val adaptiveProfile = LocalRoyalAdaptiveProfile.current
    // Use the shared device + current-window profile for TV, tablet and phone layouts.
    val isTelevision = adaptiveProfile.isTelevision
    val isTablet = adaptiveProfile.isTablet
    val activity = remember(context) {
        var current: Context? = context
        while (current != null && current !is Activity) {
            current = (current as? ContextWrapper)?.baseContext
        }
        current as? Activity
    }
    val scope = rememberCoroutineScope()
    val libraryWriteMutex = remember { Mutex() }
    val channels = remember { mutableStateListOf<RSTVChannel>() }
    val sourceLibraryChannels = remember { mutableStateListOf<RSTVChannel>() }
    var sourceLibraryStatus by remember { mutableStateOf("لم تتم إضافة مصادر بعد") }
    var sourceLibraryCount by remember { mutableIntStateOf(0) }
    var countryPackageSources by remember { mutableStateOf(RemotePlaylistSources.countryPackages(emptyList()) + RemotePlaylistSources.douboCountryPackages()) }
    var remoteCatalogSources by remember { mutableStateOf<List<RemoteCatalogSourceDefinition>>(emptyList()) }
    var remoteCatalogChannels by remember { mutableStateOf<List<RSTVChannel>>(emptyList()) }
    var cloudRamiChannels by remember { mutableStateOf<List<RSTVChannel>>(emptyList()) }
    var remoteCatalogRevision by remember { mutableIntStateOf(0) }
    var remoteCatalogRefreshMinutes by remember { mutableIntStateOf(15) }
    val availablePlaylistSources = remember(countryPackageSources, remoteCatalogSources) {
        RemotePlaylistSources.withCatalogSources(
            builtInSources = RemotePlaylistSources.playlists + countryPackageSources,
            catalogSources = remoteCatalogSources.map { it.source }
        )
    }
    var remotePlaylistStatus by remember { mutableStateOf("اختر قائمة من المصادر لتنزيل قنواتها إلى التطبيق.") }
    val programmes = remember { mutableStateListOf<GuideProgramme>() }
    var selectedChannel by remember { mutableStateOf<RSTVChannel?>(null) }
    var useLibVlcFallback by remember { mutableStateOf(false) }
    var failedMedia3Url by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableStateOf(RSTVTab.HOME) }
    val backgroundPrefs = remember(context) { context.getSharedPreferences("sinjar_ui", Context.MODE_PRIVATE) }
    var selectedBackground by remember {
        mutableIntStateOf(backgroundPrefs.getInt("background_res", R.drawable.sinjar_bg_royal_waves))
    }
    var searchQuery by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("مرحباً بك في RS TV") }
    var skippedUnsafeLinks by remember { mutableIntStateOf(0) }
    var favouriteRevision by remember { mutableIntStateOf(0) }
    var libraryRevision by remember { mutableIntStateOf(0) }
    var historyRevision by remember { mutableIntStateOf(0) }
    var derivedCollections by remember { mutableStateOf(DerivedChannelCollections()) }
    var favoriteUrls by remember { mutableStateOf<Set<String>>(emptySet()) }
    // The merged source list only changes when its inputs change, not on every channel switch.
    var mergedSourceSnapshot by remember { mutableStateOf<List<RSTVChannel>>(emptyList()) }
    LaunchedEffect(libraryRevision, sourceLibraryChannels, cloudRamiChannels) {
        mergedSourceSnapshot = withContext(Dispatchers.Default) {
            // Only downloaded/saved IPTV playlists and RAMI cloud channels belong in Live TV.
            // The remote catalog is a source directory; it must not expose channels before download.
            (sourceLibraryChannels.toList() + cloudRamiChannels)
                .distinctBy(::channelLazyItemKey)
        }
    }
    LaunchedEffect(libraryRevision, favouriteRevision, historyRevision, searchQuery, remoteCatalogRevision, cloudRamiChannels, mergedSourceSnapshot) {
        val userSnapshot = channels.toList()
        val sourceSnapshot = mergedSourceSnapshot
        val (favoriteSnapshot, historySnapshot) = withContext(Dispatchers.IO) {
            LocalLibraryStore.favoriteStreams(context) to LocalLibraryStore.history(context)
        }
        favoriteUrls = favoriteSnapshot
        derivedCollections = withContext(Dispatchers.Default) {
            deriveChannelCollections(
                userChannels = userSnapshot,
                sourceChannels = sourceSnapshot,
                favoriteUrls = favoriteSnapshot,
                historyUrls = historySnapshot,
                searchQuery = searchQuery
            )
        }
    }
    var pendingClear by remember { mutableStateOf<ClearAction?>(null) }
    var showAdminPin by remember { mutableStateOf(false) }
    var adminPin by remember { mutableStateOf("") }
    var adminPinError by remember { mutableStateOf(false) }
    var adminPinBusy by remember { mutableStateOf(false) }
    var adminPinMessage by remember { mutableStateOf("") }
    var adminSessionToken by remember { mutableStateOf("") }
    var showRamiCloudAdmin by remember { mutableStateOf(false) }
    var isFullscreenPlayer by remember { mutableStateOf(false) }
    var keepPlaybackInBackground by remember(context) {
        mutableStateOf(context.getSharedPreferences(RamiTvOnePlaybackService.SETTINGS_PREFS, Context.MODE_PRIVATE)
            .getBoolean(RamiTvOnePlaybackService.KEY_KEEP_BACKGROUND, false))
    }
    var uiSoundsEnabled by remember(context) { mutableStateOf(RoyalUiSounds.isEnabled(context)) }
    var uiSoundVolume by remember(context) { mutableFloatStateOf(RoyalUiSounds.getVolume(context)) }
    var playbackController by remember { mutableStateOf<MediaController?>(null) }
    DisposableEffect(context) {
        val token = SessionToken(context, ComponentName(context, RamiTvOnePlaybackService::class.java))
        val iptvFuture = MediaController.Builder(context, token).buildAsync()
        iptvFuture.addListener({
            playbackController = runCatching { iptvFuture.get() }.getOrNull()
        }, MoreExecutors.directExecutor())
        onDispose {
            MediaController.releaseFuture(iptvFuture)
            playbackController = null
        }
    }
    val exoPlayer = playbackController
    var activePlaybackType by remember(context) {
        mutableStateOf(
            context.getSharedPreferences("rs_tv_playback_state", Context.MODE_PRIVATE)
                .getString("active_media_type", "stopped") ?: "stopped"
        )
    }

    fun navigateToTab(tab: RSTVTab) {
        if (selectedTab != tab) {
            RoyalUiSounds.play(context, RoyalUiSound.NAV_SELECT)
        }
        selectedTab = tab
    }

    fun isRestrictedAdultChannel(channel: RSTVChannel): Boolean {
        val targetKey = RemotePlaylistMerger.canonicalStreamKey(channel.streamUrl, channel.httpHeaders)
        return AdultContentPolicy.isAdult(channel) || targetKey in derivedCollections.adultStreamKeys
    }

    DisposableEffect(isFullscreenPlayer, activity) {
        val window = activity?.window
        val controller = window?.let { WindowInsetsControllerCompat(it, it.decorView) }
        if (isFullscreenPlayer) {
            activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // A stream can stall in BUFFERING without ever emitting onPlayerError.
    // Give Media3 its normal HLS retry window, then try LibVLC once for eligible public IPTV.
    LaunchedEffect(selectedChannel?.streamUrl, exoPlayer, activePlaybackType) {
        val channel = selectedChannel ?: return@LaunchedEffect
        val streamUrl = channel.streamUrl
        if (streamUrl.isBlank() || activePlaybackType != "iptv") return@LaunchedEffect
        if ("rami-cloud-tv" in channel.sourceIds || "rami-ad-scene" in channel.sourceIds) {
            return@LaunchedEffect
        }
        val headersSupported = channel.httpHeaders.keys.all { key ->
            key.equals("User-Agent", ignoreCase = true) ||
                key.equals("Referer", ignoreCase = true) ||
                key.equals("Referrer", ignoreCase = true)
        }
        if (!headersSupported) return@LaunchedEffect
        delay(18_000L)
        val currentPlayer = exoPlayer ?: return@LaunchedEffect
        val sameChannel = selectedChannel?.streamUrl == streamUrl
        val stillBuffering = currentPlayer.playbackState == Player.STATE_BUFFERING ||
            currentPlayer.playbackState == Player.STATE_IDLE
        if (sameChannel && stillBuffering && !useLibVlcFallback) {
            useLibVlcFallback = true
            status = "استمر التحميل دون بدء الصورة؛ جارٍ تجربة محرك VLC البديل..."
        }
    }

    LaunchedEffect(failedMedia3Url, selectedChannel?.streamUrl, exoPlayer) {
        val failedUrl = failedMedia3Url ?: return@LaunchedEffect
        if (failedUrl != selectedChannel?.streamUrl) return@LaunchedEffect
        delay(1_800L)
        val activeController = exoPlayer
        val stillFailed = activeController != null &&
            activeController.playbackState == Player.STATE_IDLE &&
            activeController.currentMediaItem?.localConfiguration?.uri?.toString() == failedUrl
        val failedChannel = selectedChannel
        val isRamiManaged = failedChannel != null &&
            ("rami-cloud-tv" in failedChannel.sourceIds || "rami-ad-scene" in failedChannel.sourceIds)
        val vlcHeaderCompatible = failedChannel?.httpHeaders?.keys?.all { key ->
            key.equals("User-Agent", ignoreCase = true) ||
                key.equals("Referer", ignoreCase = true) ||
                key.equals("Referrer", ignoreCase = true)
        } == true
        if (stillFailed && !isRamiManaged && vlcHeaderCompatible) {
            useLibVlcFallback = true
            status = "تعذر تشغيل القناة بمحرك Media3؛ جارٍ تجربة محرك VLC البديل..."
        } else if (stillFailed && !isRamiManaged) {
            status = "تعذر التشغيل؛ القناة تتطلب ترويسات HTTP لا يدعمها محرك VLC 3."
        }
        failedMedia3Url = null
    }

    DisposableEffect(exoPlayer) {
        val activePlayer = exoPlayer
        if (activePlayer == null) {
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    val currentUrl = mediaItem?.localConfiguration?.uri?.toString()
                    val currentChannel = currentUrl?.let { derivedCollections.channelByStreamUrl[it] }
                    if (currentChannel != null) {
                        selectedChannel = currentChannel
                        status = "القناة الحالية: ${currentChannel.name}"
                    }
                }
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_READY) {
                        useLibVlcFallback = false
                        failedMedia3Url = null
                    }
                    status = when (playbackState) {
                        Player.STATE_BUFFERING -> "جارٍ تحميل بث القناة..."
                        Player.STATE_READY -> "القناة جاهزة للتشغيل"
                        Player.STATE_ENDED -> "انتهى البث"
                        else -> status
                    }
                }
                override fun onPlayerError(error: PlaybackException) {
                    failedMedia3Url = selectedChannel?.streamUrl
                    RoyalUiSounds.play(context, RoyalUiSound.ACTION_ERROR)
                    val causes = generateSequence(error.cause) { it.cause }.take(6).toList()
                    val httpError = causes.filterIsInstance<androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException>().firstOrNull()
                    val causeNames = causes.map { it.javaClass.simpleName }.filter { it.isNotBlank() }.distinct()
                    status = buildString {
                        append("تعذر تشغيل القناة: ${error.errorCodeName}")
                        if (httpError != null) append(" • HTTP ${httpError.responseCode}")
                        if (causeNames.isNotEmpty()) append(" • ${causeNames.joinToString(" ← ")}")
                    }
                }
            }
            activePlayer.addListener(listener)
            onDispose { activePlayer.removeListener(listener) }
        }
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            LocalLibraryStore.loadPlaylist(context)
        }?.let { saved ->
            val parsed = withContext(Dispatchers.Default) {
                M3uPlaylistParser.parse(saved)
            }
            if (parsed.isValidPlaylist) {
                channels.clear()
                channels.addAll(parsed.channels)
                libraryRevision++
                skippedUnsafeLinks = parsed.skippedUnsafeLinks
                status = "تمت استعادة ${parsed.channels.size} قناة محفوظة"
            }
        }
        runCatching {
            val savedSources = withContext(Dispatchers.IO) {
                LocalLibraryStore.loadRemoteSources(context)
            }
            val mergedSources = withContext(Dispatchers.Default) {
                RemotePlaylistMerger.merge(savedSources)
            }
            sourceLibraryChannels.clear()
            sourceLibraryChannels.addAll(mergedSources)
            libraryRevision++
            sourceLibraryCount = savedSources.size
            sourceLibraryStatus = "تمت استعادة ${savedSources.size} قوائم مصدر و${mergedSources.size} قناة بعد إزالة التكرار"
        }.onFailure {
            sourceLibraryStatus = "تعذر استعادة مكتبة المصادر: ${it.message ?: "خطأ غير معروف"}"
        }
        val savedGuide = withContext(Dispatchers.IO) {
            LocalLibraryStore.loadGuide(context)
        }
        if (!savedGuide.isNullOrBlank()) {
            runCatching { withContext(Dispatchers.Default) { XmltvGuideParser.parse(savedGuide) } }
                .onSuccess { programmes.addAll(it) }
                .onFailure { status = "تعذر استعادة دليل البرامج المحفوظ" }
        }
        runCatching {
            val catalogJson = withContext(Dispatchers.IO) {
                context.assets.open("candidates.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
            withContext(Dispatchers.Default) {
                WorldChannelCatalogParser.parseCountryCodes(catalogJson)
            }
        }.onSuccess { countryCodes ->
            countryPackageSources = RemotePlaylistSources.countryPackages(countryCodes) + RemotePlaylistSources.douboCountryPackages()
        }.onFailure {
            countryPackageSources = RemotePlaylistSources.countryPackages(emptyList()) + RemotePlaylistSources.douboCountryPackages()
        }
    }

    LaunchedEffect(Unit) {
        suspend fun refreshRamiChannels() {
            runCatching {
                withContext(Dispatchers.IO) { RamiTvCloudCatalog.loadChannels(context) }
            }.onSuccess { cloudRamiChannels = it }
                .onFailure { if (cloudRamiChannels.isEmpty()) status = "تعذر تحميل قنوات RAMİ TV المشتركة" }

            remoteCatalogRevision++
        }
        refreshRamiChannels()
        // Refresh shared Worker channels every five minutes.
        while (true) {
            delay(5 * 60 * 1000L)
            refreshRamiChannels()
        }
    }

    LaunchedEffect(Unit) {
        val syncPreferences = context.getSharedPreferences("rs_tv_remote_iptv_sync", Context.MODE_PRIVATE)

        suspend fun refreshCatalogAndSavedSources() {
            val catalog = withContext(Dispatchers.IO) { RemoteIptvCatalog.loadOrCached(context) }
            remoteCatalogSources = catalog.sources
            remoteCatalogChannels = catalog.channels.filterNot(AdultContentPolicy::isAdult)
            remoteCatalogRefreshMinutes = catalog.refreshMinutes
            remoteCatalogRevision++
            catalog.iptvOrgCountryCodes?.let { iptvOrgCodes ->
                countryPackageSources = RemotePlaylistSources.countryPackages(iptvOrgCodes) +
                    RemotePlaylistSources.douboCountryPackages(catalog.douboCountryCodes)
            }

            val savedSources = withContext(Dispatchers.IO) { LocalLibraryStore.loadRemoteSources(context) }
            val definitions = (RemotePlaylistSources.playlists + countryPackageSources + catalog.sources.map { it.source })
                .associateBy { it.id }
            val catalogDefinitions = catalog.sources.associateBy { it.source.id }
            val candidates = linkedMapOf<String, Pair<RemotePlaylistSource, Int>>()

            savedSources.forEach { saved ->
                definitions[saved.id]?.let { source ->
                    candidates[source.id] = source to (catalogDefinitions[source.id]?.refreshIntervalMinutes ?: 360)
                }
            }
            catalog.sources.filter { it.autoSync }.forEach { definition ->
                candidates[definition.source.id] = definition.source to definition.refreshIntervalMinutes
            }

            val now = System.currentTimeMillis()
            var refreshedCount = 0
            var failedCount = 0
            candidates.values.forEach { (source, intervalMinutes) ->
                val lastRefresh = syncPreferences.getLong("last_refresh_${source.id}", 0L)
                if (now - lastRefresh < intervalMinutes * 60_000L) return@forEach
                runCatching {
                    val content = withContext(Dispatchers.IO) { RemotePlaylistDownloader.download(source) }
                    val parsed = withContext(Dispatchers.Default) { M3uPlaylistParser.parse(content) }
                    require(parsed.isValidPlaylist && parsed.channels.isNotEmpty()) {
                        "لم يُرجع المصدر قائمة قنوات صالحة"
                    }
                    val snapshot = RemoteSourceSnapshot(
                        id = source.id,
                        name = source.name,
                        provider = source.provider,
                        attribution = source.attribution,
                        content = content
                    )
                    withContext(Dispatchers.IO) { LocalLibraryStore.saveRemoteSource(context, snapshot) }
                    syncPreferences.edit().putLong("last_refresh_${source.id}", now).apply()
                }.onSuccess {
                    refreshedCount++
                }.onFailure {
                    failedCount++
                }
            }

            if (refreshedCount > 0 || savedSources.isEmpty()) {
                val latestSources = withContext(Dispatchers.IO) { LocalLibraryStore.loadRemoteSources(context) }
                val merged = withContext(Dispatchers.Default) { RemotePlaylistMerger.merge(latestSources) }
                sourceLibraryChannels.clear()
                sourceLibraryChannels.addAll(merged)
                sourceLibraryCount = latestSources.size
                libraryRevision++
            }
            sourceLibraryStatus = buildString {
                append("مصادر محفوظة: $sourceLibraryCount • قنوات القوائم: ${sourceLibraryChannels.size}")
                append(" • قنوات الكتالوج المركزي: ${remoteCatalogChannels.size}")
                if (refreshedCount > 0) append(" • تم تحديث $refreshedCount مصدر")
                if (failedCount > 0) append(" • تعذّر تحديث $failedCount مصدر")
            }
        }

        runCatching { refreshCatalogAndSavedSources() }
            .onFailure { remotePlaylistStatus = "تعذر تحديث الكتالوج المركزي: ${it.message ?: "خطأ اتصال"}" }
        while (true) {
            delay(remoteCatalogRefreshMinutes * 60_000L)
            runCatching { refreshCatalogAndSavedSources() }
                .onFailure { remotePlaylistStatus = "تعذر تحديث الكتالوج المركزي: ${it.message ?: "خطأ اتصال"}" }
        }
    }

    val playlistPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            status = "جارٍ استيراد قائمة القنوات..."
            scope.launch {
                runCatching {
                    val text = withContext(Dispatchers.IO) {
                        readBoundedDocument(context, uri)
                    }
                    val parsed = withContext(Dispatchers.Default) {
                        M3uPlaylistParser.parse(text)
                    }
                    require(parsed.isValidPlaylist) { "الملف المحدد ليس قائمة M3U صالحة" }
                    withContext(Dispatchers.IO) { LocalLibraryStore.savePlaylist(context, text) }
                    exoPlayer?.stop()
                    exoPlayer?.clearMediaItems()
                    selectedChannel = null
                    channels.clear()
                    channels.addAll(parsed.channels)
                    libraryRevision++
                    skippedUnsafeLinks = parsed.skippedUnsafeLinks
                    status = if (parsed.channels.isEmpty()) {
                        "القائمة صحيحة، لكنها لا تحتوي روابط HTTPS صالحة للتشغيل"
                    } else {
                        "تم استيراد ${parsed.channels.size} قناة وحفظ القائمة على الجهاز"
                    }
                    selectedTab = RSTVTab.LIVE
                }.onFailure {
                    status = "فشل استيراد القائمة: ${it.message ?: "خطأ غير معروف"}"
                }
            }
        }
    }

    val guidePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            status = "جارٍ استيراد دليل البرامج..."
            scope.launch {
                runCatching {
                    val text = withContext(Dispatchers.IO) {
                        readBoundedDocument(context, uri)
                    }
                    val parsed = withContext(Dispatchers.Default) {
                        XmltvGuideParser.parse(text)
                    }
                    withContext(Dispatchers.IO) { LocalLibraryStore.saveGuide(context, text) }
                    programmes.clear()
                    programmes.addAll(parsed)
                    status = "تم تحميل ${parsed.size} برنامج من دليل XMLTV"
                    selectedTab = RSTVTab.GUIDE
                }.onFailure {
                    status = "تعذر استيراد دليل البرامج: ${it.message ?: "ملف غير صالح"}"
                }
            }
        }
    }

    fun addRemotePlaylistPackageToLibrary(playlistPackage: RemotePlaylistPackage) {
        remotePlaylistStatus = "جارٍ جمع باقة ${playlistPackage.name} من ${playlistPackage.sources.size} مصادر..."
        scope.launch {
            val downloadedSources = mutableListOf<String>()
            val failedSources = mutableListOf<String>()
            var importedChannelCount = 0
            val sourceImportSummaries = mutableListOf<String>()

            playlistPackage.sources.distinctBy { it.playlistUrl }.forEach { source ->
                runCatching {
                    val content = withContext(Dispatchers.IO) {
                        RemotePlaylistDownloader.download(source)
                    }
                    val parsed = withContext(Dispatchers.Default) {
                        M3uPlaylistParser.parse(content)
                    }
                    require(parsed.isValidPlaylist) { "المصدر لم يُرجع قائمة M3U صالحة" }
                    require(parsed.channels.isNotEmpty()) { "لم نجد روابط HTTP أو HTTPS صالحة في هذه القائمة" }

                    val snapshot = RemoteSourceSnapshot(
                        id = source.id,
                        name = source.name,
                        provider = source.provider,
                        attribution = source.attribution,
                        content = content
                    )
                    withContext(Dispatchers.IO) {
                        LocalLibraryStore.saveRemoteSource(context, snapshot)
                    }
                    Triple(parsed.channels.size, parsed.skippedUnsafeLinks, parsed.invalidEntries)
                }.onSuccess { (count, skippedUnsafe, invalidEntries) ->
                    importedChannelCount += count
                    downloadedSources += source.provider
                    sourceImportSummaries += "${source.name}: ${count} قناة مقروءة، ${skippedUnsafe} روابط مستبعدة لأسباب أمان، ${invalidEntries} إدخالات غير صالحة أو مكررة"
                }.onFailure { error ->
                    failedSources += "${source.provider}: ${error.message ?: "تعذر التنزيل"}"
                }
            }

            if (downloadedSources.isEmpty()) {
                remotePlaylistStatus = "تعذر تنزيل باقة ${playlistPackage.name}: ${failedSources.joinToString("؛ ")}"
                return@launch
            }

            runCatching {
                val savedSources = withContext(Dispatchers.IO) {
                    LocalLibraryStore.loadRemoteSources(context)
                }
                val mergedSources = withContext(Dispatchers.Default) {
                    RemotePlaylistMerger.merge(savedSources)
                }
                sourceLibraryChannels.clear()
                sourceLibraryChannels.addAll(mergedSources)
                libraryRevision++
                sourceLibraryCount = savedSources.size
                sourceLibraryStatus = "المكتبة تضم ${savedSources.size} مصادر محفوظة و${mergedSources.size} قناة فريدة بعد إزالة التكرار"
                remotePlaylistStatus = buildString {
                    append("تم جمع باقة ${playlistPackage.name}: ${downloadedSources.size} من ${playlistPackage.sources.size} مصادر، و${importedChannelCount} مدخلاً قبل إزالة التكرار. ")
                    append("أصبحت المكتبة تضم ${mergedSources.size} قناة فريدة.")
                    if (playlistPackage.sources.size <= 15 && sourceImportSummaries.isNotEmpty()) {
                        append(" تفاصيل القراءة: ${sourceImportSummaries.joinToString("؛ ")}.")
                    }
                    if (failedSources.isNotEmpty()) append(" تعذر بعض المصادر: ${failedSources.joinToString("؛ ")}")
                    append(" قائمتك المحلية لم تتغير.")
                }
            }.onFailure { error ->
                remotePlaylistStatus = "تم تنزيل بعض مصادر ${playlistPackage.name} لكن تعذر تحديث المكتبة: ${error.message ?: "خطأ غير معروف"}"
            }
        }
    }

    fun showSourceLibrary() {
        RoyalUiSounds.play(context, RoyalUiSound.NAV_OPEN_MENU)
        searchQuery = ""
        status = "تم تحديث قائمة البث المباشر بالقنوات المحمّلة."
        libraryRevision++
        selectedTab = RSTVTab.LIVE
    }


    // Recent-history refresh is debounced so quick channel switching does not rebuild the lists each time.
    var historyRefreshJob by remember { mutableStateOf<Job?>(null) }
    fun scheduleHistoryRefresh() {
        historyRefreshJob?.cancel()
        historyRefreshJob = scope.launch {
            delay(2_000L)
            historyRevision++
        }
    }

    fun playChannel(channel: RSTVChannel) {
        useLibVlcFallback = false
        failedMedia3Url = null
        if ("rami-ad-scene" in channel.sourceIds) {
            val channelId = channel.tvgId?.removePrefix("rami-ad-scene-")
                ?.toIntOrNull()?.toString()
            if (channelId == null) {
                status = "معرّف قناة RAMI الإعلانية غير صالح."
                return
            }
            RoyalUiSounds.play(context, RoyalUiSound.TV_CHANNEL_CHANGE)
            selectedChannel = channel
            selectedTab = RSTVTab.LIVE
            activePlaybackType = "ad-scene"
            exoPlayer?.stop()
            exoPlayer?.clearMediaItems()
            status = "جارٍ تحميل مشاهد ${channel.name}..."
            return
        }
        if ("rami-cloud-tv" in channel.sourceIds) {
            val channelId = channel.tvgId?.removePrefix("rami-cloud-")
                ?.toIntOrNull()?.toString()
            if (channelId == null) {
                status = "معرّف قناة RAMİ TV المشتركة غير صالح."
                return
            }
            RoyalUiSounds.play(context, RoyalUiSound.TV_CHANNEL_CHANGE)
            selectedChannel = channel
            selectedTab = RSTVTab.LIVE
            activePlaybackType = "iptv"
            status = "جارٍ مزامنة ${channel.name}..."
            scope.launch {
                runCatching {
                    val playback = withContext(Dispatchers.IO) {
                        RamiTvCloudCatalog.loadPlayback(channelId)
                    }
                    val orderedUrls = if (playback.scheduled) {
                        listOf(playback.videos[playback.itemIndex].url)
                    } else {
                        (playback.videos.drop(playback.itemIndex) +
                            playback.videos.take(playback.itemIndex)).map { it.url }
                    }
                    val started = RamiPlaybackCommands.playIptvPlaylist(
                        exoPlayer,
                        orderedUrls,
                        (playback.offsetSeconds * 1000.0).toLong()
                    )
                    require(started) { "مشغل القنوات غير جاهز" }
                    status = "متصل بقناة ${channel.name} • التوقيت الموحد UTC"
                }.onFailure {
                    status = "تعذر تشغيل ${channel.name}: ${it.message ?: "خطأ اتصال"}"
                }
            }
            return
        }
        if (isRestrictedAdultChannel(channel)) {
            RoyalUiSounds.play(context, RoyalUiSound.ACTION_WARNING)
            status = "هذه القناة مصنّفة +18 وموقوفة حتى التحقق من ترخيص مصدرها. لا تُشغّل من القوائم العامة."
            return
        }
        RoyalUiSounds.play(context, RoyalUiSound.TV_CHANNEL_CHANGE)
        selectedChannel = channel
        selectedTab = RSTVTab.LIVE
        activePlaybackType = "iptv"
        status = "جارٍ تجهيز قناة ${channel.name}..."
        scope.launch {
            libraryWriteMutex.withLock {
                withContext(Dispatchers.IO) {
                    LocalLibraryStore.addToHistory(context, channel.streamUrl)
                }
            }
            scheduleHistoryRefresh()
        }
        if (!RamiPlaybackCommands.playIptv(exoPlayer, channel.streamUrl, channel.httpHeaders)) {
            status = "مشغل البث غير جاهز بعد. حاول بعد لحظة."
        }
    }

    fun toggleFavourite(channel: RSTVChannel) {
        if (isRestrictedAdultChannel(channel)) return
        RoyalUiSounds.play(
            context,
            if (channel.streamUrl in favoriteUrls) RoyalUiSound.ACTION_REMOVE
            else RoyalUiSound.ACTION_FAVORITE
        )
        scope.launch {
            libraryWriteMutex.withLock {
                withContext(Dispatchers.IO) {
                    LocalLibraryStore.toggleFavorite(context, channel.streamUrl)
                }
            }
            favouriteRevision++
        }
    }

    val regularChannels = derivedCollections.regularChannels
    val regularSourceLibraryChannels = derivedCollections.regularSourceLibraryChannels
    val favoriteChannels = derivedCollections.favoriteChannels
    val recentChannels = derivedCollections.recentChannels
    val visibleChannels = derivedCollections.visibleChannels
    val visibleSourceLibraryChannels = derivedCollections.visibleSourceLibraryChannels

    if (showAdminPin) {
        AlertDialog(
            onDismissRequest = {
                showAdminPin = false
                adminPin = ""
                adminPinError = false
                adminPinMessage = ""
            },
            title = { Text("دخول الإدارة", color = SoftWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("أدخل رمز PIN للتحقق من Worker وفتح إعدادات قنوات RAMİ TV.", color = MutedText)
                    OutlinedTextField(
                        value = adminPin,
                        onValueChange = { value ->
                            adminPin = value.filter(Char::isDigit).take(6)
                            adminPinError = false
                            adminPinMessage = ""
                        },
                        label = { Text("رمز PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                    if (adminPinError) {
                        Text(
                            adminPinMessage.ifBlank { "تعذر التحقق من رمز PIN" },
                            color = AccentRed
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !adminPinBusy && adminPin.length == 6,
                    onClick = {
                        val enteredPin = adminPin
                        adminPinBusy = true
                        adminPinError = false
                        adminPinMessage = ""
                        scope.launch {
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    RamiTvCloudCatalog.createAdminSession(enteredPin)
                                }
                            }.onSuccess { session ->
                                adminSessionToken = session
                                showAdminPin = false
                                showRamiCloudAdmin = true
                                adminPin = ""
                                adminPinError = false
                                adminPinMessage = ""
                            }.onFailure { error ->
                                adminPinError = true
                                adminPinMessage = error.message ?: "تعذر تسجيل الدخول"
                            }
                            adminPinBusy = false
                        }
                    }
                ) {
                    Text(if (adminPinBusy) "جارٍ التحقق..." else "دخول", color = AccentRed)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAdminPin = false
                    adminPin = ""
                    adminPinError = false
                    adminPinMessage = ""
                }) { Text("إلغاء") }
            },
            containerColor = PanelRaised,
            titleContentColor = SoftWhite,
            textContentColor = MutedText
        )
    }

    var showAdvancedAdmin by remember { mutableStateOf(false) }
    if (showRamiCloudAdmin) {
        Dialog(
            onDismissRequest = {
                showRamiCloudAdmin = false
                adminSessionToken = ""
                libraryRevision++
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = ScreenBlack) {
                if (showAdvancedAdmin) {
                RamiCloudAdminContent(
                    adminSessionToken = adminSessionToken,
                    onClose = { showAdvancedAdmin = false },
                    onCloudCatalogChanged = {
                        scope.launch {
                            runCatching {
                                withContext(Dispatchers.IO) { RamiTvCloudCatalog.loadChannels() }
                            }.onSuccess {
                                cloudRamiChannels = it
                                remoteCatalogRevision++
                            }
                        }
                    },
                )
                } else {
                    RamiAdminRedesign(
                        adminSessionToken = adminSessionToken,
                        onClose = {
                            showRamiCloudAdmin = false
                            adminSessionToken = ""
                            libraryRevision++
                        },
                        onCloudCatalogChanged = {
                            scope.launch {
                                runCatching {
                                    withContext(Dispatchers.IO) { RamiTvCloudCatalog.loadChannels() }
                                }.onSuccess {
                                    cloudRamiChannels = it
                                    remoteCatalogRevision++
                                }
                            }
                        },
                        onOpenAdvanced = { showAdvancedAdmin = true }
                    )
                }
            }
        }
    }

    pendingClear?.let { action ->
        AlertDialog(
            onDismissRequest = { pendingClear = null },
            title = { Text(action.title) },
            text = { Text(action.message) },
            confirmButton = {
                TextButton(onClick = {
                    RoyalUiSounds.play(context, RoyalUiSound.ACTION_DELETE)
                    pendingClear = null
                    scope.launch {
                        runCatching {
                            libraryWriteMutex.withLock {
                                withContext(Dispatchers.IO) {
                                    when (action) {
                                        ClearAction.PLAYLIST -> LocalLibraryStore.clearPlaylist(context)
                                        ClearAction.HISTORY -> LocalLibraryStore.clearHistory(context)
                                        ClearAction.FAVORITES -> LocalLibraryStore.clearFavorites(context)
                                        ClearAction.SOURCE_LIBRARY -> LocalLibraryStore.clearRemoteSources(context)
                                    }
                                }
                            }
                        }.onSuccess {
                            when (action) {
                                ClearAction.PLAYLIST -> {
                                    channels.clear()
                                    libraryRevision++
                                    exoPlayer?.stop()
                                    exoPlayer?.clearMediaItems()
                                    selectedChannel = null
                                    status = "تم حذف القائمة المحلية"
                                }
                                ClearAction.HISTORY -> {
                                    historyRevision++
                                    status = "تم مسح سجل المشاهدة"
                                }
                                ClearAction.FAVORITES -> {
                                    favouriteRevision++
                                    status = "تم مسح المفضلة"
                                }
                                ClearAction.SOURCE_LIBRARY -> {
                                    sourceLibraryChannels.clear()
                                    libraryRevision++
                                    sourceLibraryCount = 0
                                    sourceLibraryStatus = "تم مسح مكتبة المصادر"
                                    status = "تم حذف مكتبة مصادر IPTV دون المساس بقائمة المستخدم"
                                }
                            }
                        }.onFailure { error ->
                            status = "تعذر إكمال الحذف: ${error.message ?: "خطأ غير معروف"}"
                        }
                    }
                }) { Text("تأكيد", color = AccentRed) }
            },
            dismissButton = {
                TextButton(onClick = { pendingClear = null }) { Text("إلغاء") }
            },
            containerColor = PanelRaised,
            titleContentColor = SoftWhite,
            textContentColor = MutedText
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Transparent,
        contentColor = SoftWhite
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().onPreviewKeyEvent { event ->
                false
            }
        ) {
            Image(
                painter = painterResource(id = selectedBackground),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.68f)))
            val wideLayout = adaptiveProfile.prefersWideLayout || maxWidth >= 840.dp
            if (isFullscreenPlayer && selectedChannel != null) {
                ScreenBody(
                    onAdminRequest = { showAdminPin = true; adminPin = ""; adminPinError = false },
                    tab = selectedTab,
                    backgroundRes = selectedBackground,
                    onSelectBackground = { resourceId ->
                        selectedBackground = resourceId
                        backgroundPrefs.edit().putInt("background_res", resourceId).apply()
                    },
                    playlistSources = availablePlaylistSources,
                    remotePlaylistStatus = remotePlaylistStatus,
                    sourceLibraryStatus = sourceLibraryStatus,
                    sourceLibraryCount = sourceLibraryCount,
                    sourceLibraryChannelCount = sourceLibraryChannels.size + cloudRamiChannels.size,
                    onAddSourceToLibrary = { playlistPackage ->
                        RoyalUiSounds.play(context, RoyalUiSound.ACTION_DOWNLOAD)
                        addRemotePlaylistPackageToLibrary(playlistPackage)
                    },
                    onShowSourceLibrary = ::showSourceLibrary,
                    channels = when (selectedTab) {
                        RSTVTab.FAVORITES -> favoriteChannels
                        RSTVTab.SOURCES -> visibleSourceLibraryChannels.distinctBy(::channelLazyItemKey)
                        RSTVTab.MOVIES -> (regularChannels + regularSourceLibraryChannels)
                            .distinctBy(::channelLazyItemKey)
                        RSTVTab.HOME -> (cloudRamiChannels + visibleChannels.filterNot { it.isCommunityOnlySourceChannel() } + visibleSourceLibraryChannels.filterNot { it.isCommunityOnlySourceChannel() }).distinctBy(::channelLazyItemKey)
                        RSTVTab.LIVE -> (visibleChannels.filterNot { it.isCommunityOnlySourceChannel() } + visibleSourceLibraryChannels.filterNot { it.isCommunityOnlySourceChannel() }).distinctBy(::channelLazyItemKey)
                        else -> (visibleChannels + visibleSourceLibraryChannels)
                            .distinctBy(::channelLazyItemKey)
                        },
                    recentChannels = recentChannels,
                    programmes = programmes.toList(),
                    selectedChannel = selectedChannel,
                    useLibVlcFallback = useLibVlcFallback,
                    isFullscreenPlayer = isFullscreenPlayer,
                    onExitFullscreen = {
                        RoyalUiSounds.play(context, RoyalUiSound.MEDIA_FULLSCREEN_EXIT)
                        isFullscreenPlayer = false
                    },
                    onEnterFullscreen = {
                        RoyalUiSounds.play(context, RoyalUiSound.MEDIA_FULLSCREEN_ENTER)
                        isFullscreenPlayer = true
                    },
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    onPlay = ::playChannel,
                    onToggleFavorite = ::toggleFavourite,
                    isFavorite = { it.streamUrl in favoriteUrls },
                    player = exoPlayer,
                    status = status,
                    skippedUnsafeLinks = skippedUnsafeLinks,
                    onNavigate = ::navigateToTab,
                    onImportPlaylist = {
                        RoyalUiSounds.play(context, RoyalUiSound.ACTION_ADD)
                        playlistPicker.launch(arrayOf("*/*"))
                    },
                    onImportGuide = {
                        RoyalUiSounds.play(context, RoyalUiSound.ACTION_DOWNLOAD)
                        guidePicker.launch(arrayOf("*/*"))
                    },
                    onClear = { pendingClear = it },
                    keepPlaybackInBackground = keepPlaybackInBackground,
                    uiSoundsEnabled = uiSoundsEnabled,
                    uiSoundVolume = uiSoundVolume,
                    onToggleUiSounds = {
                        uiSoundsEnabled = !uiSoundsEnabled
                        RoyalUiSounds.setEnabled(context, uiSoundsEnabled)
                    },
                    onUiSoundVolumeChange = { value ->
                        uiSoundVolume = value
                        RoyalUiSounds.setVolume(context, value)
                    },
                    activePlaybackType = activePlaybackType,
                    onToggleBackgroundPlayback = {
                        keepPlaybackInBackground = !keepPlaybackInBackground
                        context.getSharedPreferences(RamiTvOnePlaybackService.SETTINGS_PREFS, Context.MODE_PRIVATE)
                            .edit().putBoolean(RamiTvOnePlaybackService.KEY_KEEP_BACKGROUND, keepPlaybackInBackground).apply()
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else if (wideLayout) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        modifier = Modifier.width(if (isTelevision) adaptiveProfile.largeIconSize * 2.8f else adaptiveProfile.standardIconSize * 3.5f),
                        containerColor = if (isTelevision) Color(0xF20A0E18) else PanelBlack,
                        contentColor = SoftWhite,
                        header = {
                            Column(
                                modifier = Modifier.padding(vertical = adaptiveProfile.sectionSpacing),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                BrandMark()
                                Text(
                                    "RS TV",
                                    color = SoftWhite,
                                    fontWeight = FontWeight.Black,
                                    fontSize = if (isTelevision) 18.sp else 14.sp
                                )
                            }
                        }
                    ) {
                        primaryNavigationTabs.forEach { tab ->
                            NavigationRailItem(
                                selected = selectedTab == tab,
                                onClick = { navigateToTab(tab) },
                                icon = {
                                    Icon(
                                        tab.icon,
                                        contentDescription = tab.title,
                                        modifier = Modifier.size(adaptiveProfile.iconSize(22.dp))
                                    )
                                },
                                label = {
                                    Text(tab.title, fontSize = if (isTelevision) 14.sp else if (isTablet) 12.sp else 10.sp)
                                },
                                alwaysShowLabel = true
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = adaptiveProfile.pageHorizontalPadding, vertical = adaptiveProfile.pageVerticalPadding)
                    ) {
                        if (selectedTab != RSTVTab.HOME && selectedTab != RSTVTab.LIVE) TopHeader(
                            onAdminDoubleTap = { showAdminPin = true; adminPin = ""; adminPinError = false },
                            onImportPlaylist = {
                                RoyalUiSounds.play(context, RoyalUiSound.ACTION_ADD)
                                playlistPicker.launch(arrayOf("*/*"))
                            },
                            channelCount = regularChannels.size
                        )
                        ScreenBody(
                            onAdminRequest = { showAdminPin = true; adminPin = ""; adminPinError = false },
                            tab = selectedTab,
                            backgroundRes = selectedBackground,
                            onSelectBackground = { resourceId ->
                                selectedBackground = resourceId
                                backgroundPrefs.edit().putInt("background_res", resourceId).apply()
                            },
                            playlistSources = availablePlaylistSources,
                            remotePlaylistStatus = remotePlaylistStatus,
                            sourceLibraryStatus = sourceLibraryStatus,
                            sourceLibraryCount = sourceLibraryCount,
                            sourceLibraryChannelCount = sourceLibraryChannels.size + cloudRamiChannels.size,
                            onAddSourceToLibrary = { playlistPackage ->
                        RoyalUiSounds.play(context, RoyalUiSound.ACTION_DOWNLOAD)
                        addRemotePlaylistPackageToLibrary(playlistPackage)
                    },
                            onShowSourceLibrary = ::showSourceLibrary,
                            channels = when (selectedTab) {
                                RSTVTab.FAVORITES -> favoriteChannels
                                RSTVTab.SOURCES -> visibleSourceLibraryChannels.distinctBy(::channelLazyItemKey)
                                RSTVTab.MOVIES -> (regularChannels + regularSourceLibraryChannels)
                                    .distinctBy(::channelLazyItemKey)
                                RSTVTab.HOME -> (cloudRamiChannels + visibleChannels.filterNot { it.isCommunityOnlySourceChannel() } + visibleSourceLibraryChannels.filterNot { it.isCommunityOnlySourceChannel() }).distinctBy(::channelLazyItemKey)
                                RSTVTab.LIVE -> (visibleChannels.filterNot { it.isCommunityOnlySourceChannel() } + visibleSourceLibraryChannels.filterNot { it.isCommunityOnlySourceChannel() }).distinctBy(::channelLazyItemKey)
                                else -> (visibleChannels + visibleSourceLibraryChannels)
                                    .distinctBy(::channelLazyItemKey)
                                },
                            recentChannels = recentChannels,
                            programmes = programmes.toList(),
                            selectedChannel = selectedChannel,
                            useLibVlcFallback = useLibVlcFallback,
                            isFullscreenPlayer = isFullscreenPlayer,
                            onExitFullscreen = {
                                RoyalUiSounds.play(context, RoyalUiSound.MEDIA_FULLSCREEN_EXIT)
                                isFullscreenPlayer = false
                            },
                            onEnterFullscreen = {
                                RoyalUiSounds.play(context, RoyalUiSound.MEDIA_FULLSCREEN_ENTER)
                                isFullscreenPlayer = true
                            },
                            searchQuery = searchQuery,
                            onSearchChange = { searchQuery = it },
                            onPlay = ::playChannel,
                            onToggleFavorite = ::toggleFavourite,
                            isFavorite = { it.streamUrl in favoriteUrls },
                            player = exoPlayer,
                            status = status,
                            skippedUnsafeLinks = skippedUnsafeLinks,
                            onNavigate = ::navigateToTab,
                            onImportPlaylist = {
                                RoyalUiSounds.play(context, RoyalUiSound.ACTION_ADD)
                                playlistPicker.launch(arrayOf("*/*"))
                            },
                            onImportGuide = {
                                RoyalUiSounds.play(context, RoyalUiSound.ACTION_DOWNLOAD)
                                guidePicker.launch(arrayOf("*/*"))
                            },
                            onClear = { pendingClear = it },
                            keepPlaybackInBackground = keepPlaybackInBackground,
                            uiSoundsEnabled = uiSoundsEnabled,
                            uiSoundVolume = uiSoundVolume,
                            onToggleUiSounds = {
                                uiSoundsEnabled = !uiSoundsEnabled
                                RoyalUiSounds.setEnabled(context, uiSoundsEnabled)
                            },
                            onUiSoundVolumeChange = { value ->
                                uiSoundVolume = value
                                RoyalUiSounds.setVolume(context, value)
                            },
                            activePlaybackType = activePlaybackType,
                            onToggleBackgroundPlayback = {
                                keepPlaybackInBackground = !keepPlaybackInBackground
                                context.getSharedPreferences(RamiTvOnePlaybackService.SETTINGS_PREFS, Context.MODE_PRIVATE)
                                    .edit().putBoolean(RamiTvOnePlaybackService.KEY_KEEP_BACKGROUND, keepPlaybackInBackground).apply()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        if (selectedTab != RSTVTab.HOME && selectedTab != RSTVTab.LIVE) TopHeader(
                            onAdminDoubleTap = { showAdminPin = true; adminPin = ""; adminPinError = false },
                            onImportPlaylist = {
                                RoyalUiSounds.play(context, RoyalUiSound.ACTION_ADD)
                                playlistPicker.launch(arrayOf("*/*"))
                            },
                            channelCount = regularChannels.size
                        )
                        ScreenBody(
                            onAdminRequest = { showAdminPin = true; adminPin = ""; adminPinError = false },
                            tab = selectedTab,
                            backgroundRes = selectedBackground,
                            onSelectBackground = { resourceId ->
                                selectedBackground = resourceId
                                backgroundPrefs.edit().putInt("background_res", resourceId).apply()
                            },
                            playlistSources = availablePlaylistSources,
                            remotePlaylistStatus = remotePlaylistStatus,
                            sourceLibraryStatus = sourceLibraryStatus,
                            sourceLibraryCount = sourceLibraryCount,
                            sourceLibraryChannelCount = sourceLibraryChannels.size + cloudRamiChannels.size,
                            onAddSourceToLibrary = { playlistPackage ->
                        RoyalUiSounds.play(context, RoyalUiSound.ACTION_DOWNLOAD)
                        addRemotePlaylistPackageToLibrary(playlistPackage)
                    },
                            onShowSourceLibrary = ::showSourceLibrary,
                            channels = when (selectedTab) {
                                RSTVTab.FAVORITES -> favoriteChannels
                                RSTVTab.MOVIES -> (regularChannels + regularSourceLibraryChannels)
                                    .distinctBy(::channelLazyItemKey)
                                RSTVTab.HOME -> (cloudRamiChannels + visibleChannels.filterNot { it.isCommunityOnlySourceChannel() } + visibleSourceLibraryChannels.filterNot { it.isCommunityOnlySourceChannel() }).distinctBy(::channelLazyItemKey)
                                RSTVTab.LIVE -> (visibleChannels.filterNot { it.isCommunityOnlySourceChannel() } + visibleSourceLibraryChannels.filterNot { it.isCommunityOnlySourceChannel() }).distinctBy(::channelLazyItemKey)
                                else -> (visibleChannels + visibleSourceLibraryChannels)
                                    .distinctBy(::channelLazyItemKey)
                                },
                            recentChannels = recentChannels,
                            programmes = programmes.toList(),
                            selectedChannel = selectedChannel,
                            useLibVlcFallback = useLibVlcFallback,
                            isFullscreenPlayer = isFullscreenPlayer,
                            onExitFullscreen = {
                                RoyalUiSounds.play(context, RoyalUiSound.MEDIA_FULLSCREEN_EXIT)
                                isFullscreenPlayer = false
                            },
                            onEnterFullscreen = {
                                RoyalUiSounds.play(context, RoyalUiSound.MEDIA_FULLSCREEN_ENTER)
                                isFullscreenPlayer = true
                            },
                            searchQuery = searchQuery,
                            onSearchChange = { searchQuery = it },
                            onPlay = ::playChannel,
                            onToggleFavorite = ::toggleFavourite,
                            isFavorite = { it.streamUrl in favoriteUrls },
                            player = exoPlayer,
                            status = status,
                            skippedUnsafeLinks = skippedUnsafeLinks,
                            onNavigate = ::navigateToTab,
                            onImportPlaylist = {
                                RoyalUiSounds.play(context, RoyalUiSound.ACTION_ADD)
                                playlistPicker.launch(arrayOf("*/*"))
                            },
                            onImportGuide = {
                                RoyalUiSounds.play(context, RoyalUiSound.ACTION_DOWNLOAD)
                                guidePicker.launch(arrayOf("*/*"))
                            },
                            onClear = { pendingClear = it },
                            keepPlaybackInBackground = keepPlaybackInBackground,
                            uiSoundsEnabled = uiSoundsEnabled,
                            uiSoundVolume = uiSoundVolume,
                            onToggleUiSounds = {
                                uiSoundsEnabled = !uiSoundsEnabled
                                RoyalUiSounds.setEnabled(context, uiSoundsEnabled)
                            },
                            onUiSoundVolumeChange = { value ->
                                uiSoundVolume = value
                                RoyalUiSounds.setVolume(context, value)
                            },
                            activePlaybackType = activePlaybackType,
                            onToggleBackgroundPlayback = {
                                keepPlaybackInBackground = !keepPlaybackInBackground
                                context.getSharedPreferences(RamiTvOnePlaybackService.SETTINGS_PREFS, Context.MODE_PRIVATE)
                                    .edit().putBoolean(RamiTvOnePlaybackService.KEY_KEEP_BACKGROUND, keepPlaybackInBackground).apply()
                            },
                                    modifier = Modifier.weight(1f)
                        )
                    }
                    NavigationBar(
                        containerColor = PanelBlack,
                        contentColor = SoftWhite
                    ) {
                        primaryNavigationTabs.forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { navigateToTab(tab) },
                                icon = { Icon(tab.icon, contentDescription = tab.title) },
                                label = { Text(tab.title, fontSize = 10.sp) },
                                alwaysShowLabel = true,
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = Color(0xFF3B2F7A),
                                    selectedIconColor = Color.White,
                                    selectedTextColor = Color.White,
                                    unselectedIconColor = Color(0xFF9A9A9A),
                                    unselectedTextColor = Color(0xFF9A9A9A)
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerWatermark(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id = R.drawable.sinjar_show_logo),
        contentDescription = "SINJAR SHOW",
        modifier = modifier.size(width = 88.dp, height = 34.dp),
        alpha = 0.48f
    )
}

@Composable
private fun BrandMark() {
    Image(
        painter = painterResource(id = R.drawable.sinjar_show_logo),
        contentDescription = "SINJAR SHOW",
        modifier = Modifier.size(width = 88.dp, height = 34.dp)
    )
}

@Composable
private fun TopHeader(
    onAdminDoubleTap: () -> Unit,
    onImportPlaylist: () -> Unit,
    channelCount: Int
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
    ) {
        val logoWidth = (maxWidth * 0.18f).coerceIn(68.dp, 116.dp)
        Row(
            modifier = Modifier.fillMaxWidth().padding(end = logoWidth + 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("RS TV", color = SoftWhite, fontSize = 23.sp, fontWeight = FontWeight.Black)
                Text("SINJAR TV SHOW", color = MutedText, fontSize = 9.sp, letterSpacing = 2.sp)
            }
            Text(
                text = "$channelCount قناة",
                color = Silver,
                fontSize = 11.sp
            )
            Button(
                onClick = onImportPlaylist,
                colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("استيراد")
            }
        }
        Image(
            painter = painterResource(id = R.drawable.sinjar_show_logo),
            contentDescription = "SINJAR TV SHOW",
            modifier = Modifier
                .align(Alignment.TopEnd)
                .width(logoWidth)
                .aspectRatio(176f / 68f)
        )
    }
}

@Composable
private fun ScreenBody(
    onAdminRequest: () -> Unit,
    tab: RSTVTab,
    backgroundRes: Int,
    onSelectBackground: (Int) -> Unit,
    playlistSources: List<RemotePlaylistSource>,
    remotePlaylistStatus: String,
    sourceLibraryStatus: String,
    sourceLibraryCount: Int,
    sourceLibraryChannelCount: Int,
    onAddSourceToLibrary: (RemotePlaylistPackage) -> Unit,
    onShowSourceLibrary: () -> Unit,
    channels: List<RSTVChannel>,
    recentChannels: List<RSTVChannel>,
    programmes: List<GuideProgramme>,
    selectedChannel: RSTVChannel?,
    useLibVlcFallback: Boolean,
    isFullscreenPlayer: Boolean,
    onExitFullscreen: () -> Unit,
    onEnterFullscreen: () -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onPlay: (RSTVChannel) -> Unit,
    onToggleFavorite: (RSTVChannel) -> Unit,
    isFavorite: (RSTVChannel) -> Boolean,
    player: MediaController?,
    status: String,
    skippedUnsafeLinks: Int,
    onNavigate: (RSTVTab) -> Unit,
    onImportPlaylist: () -> Unit,
    onImportGuide: () -> Unit,
    onClear: (ClearAction) -> Unit,
    keepPlaybackInBackground: Boolean,
    onToggleBackgroundPlayback: () -> Unit,
    uiSoundsEnabled: Boolean,
    uiSoundVolume: Float,
    onToggleUiSounds: () -> Unit,
    onUiSoundVolumeChange: (Float) -> Unit,
    activePlaybackType: String,
    modifier: Modifier = Modifier
 ) {
    val sharedConfig by RoyalSharedAppConfigStore.config.collectAsState()
    if (!sharedConfig.featureFlags.getOrDefault("enable_live_tv", true) &&
        tab in setOf(RSTVTab.HOME, RSTVTab.LIVE)
    ) {
        Box(
            modifier = modifier.fillMaxSize().background(Color(0xFF0A0C10)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "تم إيقاف البث المباشر مؤقتاً من لوحة المطور.",
                color = Color(0xFFE5B94C),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
        return
    }
    val context = LocalContext.current
    when (tab) {
        RSTVTab.SOURCES -> OnlineSourcesContent(
            status = remotePlaylistStatus,
            sourceLibraryStatus = sourceLibraryStatus,
            sourceLibraryCount = sourceLibraryCount,
            sourceLibraryChannelCount = sourceLibraryChannelCount,
            sources = playlistSources,
            onAddToLibrary = onAddSourceToLibrary,
            onShowLibrary = onShowSourceLibrary,
            channels = channels,
            onPlay = onPlay,
            modifier = modifier
        )
        RSTVTab.MOVIES -> MoviesLibraryContent(
            channels = channels,
            selectedChannel = selectedChannel,
            onPlay = onPlay,
            onToggleFavorite = onToggleFavorite,
            isFavorite = isFavorite,
            onBrowseSources = { onNavigate(RSTVTab.SOURCES) },
            onImportPlaylist = onImportPlaylist,
            modifier = modifier
        )
        RSTVTab.HOME, RSTVTab.LIVE -> LiveContent(
            programmes = programmes,
            onOpenSearch = { onNavigate(RSTVTab.SEARCH) },
            channels = channels,
            selectedChannel = selectedChannel,
            useLibVlcFallback = useLibVlcFallback,
            isFullscreenPlayer = isFullscreenPlayer,
            onExitFullscreen = onExitFullscreen,
            onEnterFullscreen = onEnterFullscreen,
            searchQuery = searchQuery,
            onSearchChange = onSearchChange,
            onPlay = onPlay,
            onToggleFavorite = onToggleFavorite,
            isFavorite = isFavorite,
            player = player,
            status = status,
            skippedUnsafeLinks = skippedUnsafeLinks,
            activePlaybackType = activePlaybackType,
            modifier = modifier
        )
        RSTVTab.SEARCH -> RamiSearchContent(
            channels = channels,
            searchQuery = searchQuery,
            onSearchChange = onSearchChange,
            onPlay = onPlay,
            onToggleFavorite = onToggleFavorite,
            isFavorite = isFavorite,
            modifier = modifier
        )
        RSTVTab.FAVORITES -> ChannelLibraryContent(
            title = "القنوات المفضلة",
            subtitle = "قنواتك المحفوظة على هذا الجهاز",
            channels = channels,
            onPlay = onPlay,
            onToggleFavorite = onToggleFavorite,
            isFavorite = isFavorite,
            modifier = modifier
        )
        RSTVTab.GUIDE -> GuideContent(
            programmes = programmes,
            selectedChannel = selectedChannel,
            onImportGuide = onImportGuide,
            modifier = modifier
        )
        RSTVTab.SETTINGS -> SettingsContent(
            onAdminRequest = onAdminRequest,
            onOpenSources = { onNavigate(RSTVTab.SOURCES) },
            status = status,
            backgroundRes = backgroundRes,
            onSelectBackground = onSelectBackground,
            onImportPlaylist = onImportPlaylist,
            onImportGuide = onImportGuide,
            onClear = onClear,
            keepPlaybackInBackground = keepPlaybackInBackground,
            onToggleBackgroundPlayback = onToggleBackgroundPlayback,
            uiSoundsEnabled = uiSoundsEnabled,
            uiSoundVolume = uiSoundVolume,
            onToggleUiSounds = onToggleUiSounds,
            onUiSoundVolumeChange = onUiSoundVolumeChange,
            modifier = modifier
        )
    }
}

@Composable
private fun HomeContent(
    channelCount: Int,
    recentChannels: List<RSTVChannel>,
    onPlay: (RSTVChannel) -> Unit,
    onNavigate: (RSTVTab) -> Unit,
    onImportPlaylist: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth()
                    .border(1.dp, AccentRed.copy(alpha = 0.34f), RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = PanelRaised),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(62.dp)
                                .background(Color(0xFF302714), RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(R.drawable.sinjar_show_logo),
                                contentDescription = "SINJAR SHOW",
                                modifier = Modifier.size(width = 58.dp, height = 28.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("RS TV", color = AccentRed, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                            Text("عالم الترفيه بين يديك", color = SoftWhite, fontSize = 23.sp, fontWeight = FontWeight.Black)
                            Text("تجربة مشاهدة عالمية بتصميم ملكي", color = MutedText, fontSize = 11.sp)
                        }
                    }
                    Text(
                        "قنوات مباشرة وباقات IPTV حسب الدول والقارات ومكتبة ترفيهية، في واجهة واحدة سهلة الاستخدام.",
                        color = Silver,
                        fontSize = 13.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = { onNavigate(RSTVTab.LIVE) },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentRed, contentColor = ScreenBlack),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(painterResource(R.drawable.royal_play), contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("ابدأ المشاهدة", fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = onImportPlaylist) {
                            Icon(painterResource(R.drawable.royal_playlist), contentDescription = null, tint = AccentRed, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("إضافة قائمة", color = SoftWhite)
                        }
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("القنوات المحمّلة", channelCount.toString(), Modifier.weight(1f))
                StatCard("آخر المشاهدات", recentChannels.size.toString(), Modifier.weight(1f))
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("اكتشف RS TV", color = SoftWhite, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("اختصاراتك", color = AccentRed, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FeatureCard("البث المباشر", "شاهد القنوات المحمّلة", "مشاهدة الآن", R.drawable.royal_smart_tv, Modifier.weight(1f)) {
                    onNavigate(RSTVTab.LIVE)
                }
                FeatureCard("مصادر IPTV", "باقات حسب القارات والدول", "إدارة الباقات", R.drawable.royal_playlist, Modifier.weight(1f)) {
                    onNavigate(RSTVTab.SOURCES)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FeatureCard("الأفلام والمسلسلات", "اكتشف مكتبة الترفيه", "فتح المكتبة", R.drawable.royal_media_video, Modifier.weight(1f)) {
                    onNavigate(RSTVTab.MOVIES)
                }
                FeatureCard("دليل البرامج", "مواعيد وبرامج القنوات", "عرض الدليل", R.drawable.royal_apps_grid, Modifier.weight(1f)) {
                    onNavigate(RSTVTab.GUIDE)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FeatureCard("المفضلة", "قنواتك المحفوظة", "فتح المفضلة", R.drawable.royal_account, Modifier.weight(1f)) {
                    onNavigate(RSTVTab.FAVORITES)
                }
                FeatureCard("الإعدادات", "تخصيص وإدارة التطبيق", "فتح الإعدادات", R.drawable.royal_settings, Modifier.weight(1f)) {
                    onNavigate(RSTVTab.SETTINGS)
                }
            }
        }
        if (recentChannels.isNotEmpty()) {
            item {
                Text("تابع المشاهدة", color = SoftWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            items(recentChannels.take(8), key = { channelLazyItemKey(it) }) { channel ->
                CompactChannelCard(channel = channel, onClick = { onPlay(channel) })
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = PanelBlack),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, color = AccentRed, fontSize = 24.sp, fontWeight = FontWeight.Black)
            Text(label, color = MutedText, fontSize = 12.sp)
        }
    }
}

@Composable
private fun FeatureCard(
    title: String,
    description: String,
    action: String,
    iconRes: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.heightIn(min = 132.dp)
            .border(1.dp, AccentRed.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = PanelBlack),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier.size(42.dp)
                    .background(Color(0xFF302714), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = title,
                    tint = AccentRed,
                    modifier = Modifier.size(27.dp)
                )
            }
            Text(title, color = SoftWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(description, color = MutedText, fontSize = 10.sp, maxLines = 2)
            Text(action, color = AccentRed, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }
    }
}
private val channelCategoryOrder = listOf(
    "القنوات العربية",
    "القنوات التركية",
    "القنوات الإخبارية",
    "القنوات الرياضية",
    "الأفلام والمسلسلات",
    "قنوات الأطفال",
    "القنوات الدينية",
    "قنوات متنوعة"
)

private fun normalizedChannelText(value: String): String =
    value.lowercase(Locale.ROOT)
        .replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .trim()

private fun channelCategory(channel: RSTVChannel): String {
    val group = normalizedChannelText(channel.group.orEmpty())
    val name = normalizedChannelText(channel.name)
    val country = normalizedChannelText(channel.country.orEmpty())
    val metadata = "$group $name"
    fun hasAny(vararg terms: String) = terms.any { normalizedChannelText(it) in metadata }

    return when {
        hasAny("sports", "sport", "رياضة", "رياضي") -> "القنوات الرياضية"
        hasAny("news", "اخبار", "اخباري", "نشرات") -> "القنوات الإخبارية"
        hasAny("movie", "movies", "cinema", "film", "series", "drama", "افلام", "مسلسلات", "سينما", "دراما") ->
            "الأفلام والمسلسلات"
        hasAny("kids", "children", "cartoon", "animation", "اطفال", "كرتون", "رسوم متحركة") ->
            "قنوات الأطفال"
        hasAny("religion", "religious", "islam", "quran", "christian", "ديني", "اسلام", "قران", "مسيحي", "كنيسة") ->
            "القنوات الدينية"
        country in setOf("tr", "tur", "turkey", "turkiye", "تركيا") || "تركيا" in country ->
            "القنوات التركية"
        country in setOf("dz", "bh", "km", "dj", "eg", "iq", "jo", "kw", "lb", "ly", "mr", "ma", "om", "ps", "qa", "sa", "so", "sd", "sy", "tn", "ae", "ye") ||
            listOf("السعود", "سوريا", "مصر", "العراق", "الاردن", "فلسطين", "المغرب", "الجزائر", "تونس", "لبنان", "الامارات", "الكويت", "قطر", "عمان", "اليمن", "البحرين", "ليبيا", "السودان").any { it in country } ||
            hasAny("arabic", "العربية", "عربي") ->
            "القنوات العربية"
        else -> "قنوات متنوعة"
    }
}

private fun orderedChannelGroups(channels: List<RSTVChannel>): List<Pair<String, List<RSTVChannel>>> {
    val grouped = channels.groupBy(::channelCategory)
    return channelCategoryOrder.mapNotNull { category ->
        grouped[category]
            ?.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
            ?.takeIf { it.isNotEmpty() }
            ?.let { category to it }
    }
}

@Composable
// Channel logo loading state is scoped inside LiveContent so the fullscreen player can render it.
private fun LiveContent(
    channels: List<RSTVChannel>,
    selectedChannel: RSTVChannel?,
    useLibVlcFallback: Boolean,
    isFullscreenPlayer: Boolean,
    onExitFullscreen: () -> Unit,
    onEnterFullscreen: () -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onPlay: (RSTVChannel) -> Unit,
    onToggleFavorite: (RSTVChannel) -> Unit,
    isFavorite: (RSTVChannel) -> Boolean,
    player: MediaController?,
    status: String,
    skippedUnsafeLinks: Int,
    activePlaybackType: String,
    programmes: List<GuideProgramme> = emptyList(),
    onOpenSearch: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(selectedChannel?.streamUrl, activePlaybackType, player) {
        val channel = selectedChannel
        val channelId = channel?.tvgId?.removePrefix("rami-cloud-")?.toIntOrNull()?.toString()
        if (channel != null && channelId != null &&
            "rami-cloud-tv" in channel.sourceIds && activePlaybackType == "iptv" && player != null
        ) {
            var currentScheduleKey = withContext(Dispatchers.IO) {
                runCatching { RamiTvCloudCatalog.loadPlayback(channelId) }
                    .getOrNull()?.let {
                        it.scheduleKey.ifBlank { "${it.scheduled}:${it.itemIndex}" }
                    }.orEmpty()
            }
            while (true) {
                delay(30_000L)
                val playback = withContext(Dispatchers.IO) {
                    runCatching { RamiTvCloudCatalog.loadPlayback(channelId) }.getOrNull()
                } ?: continue
                val scheduleKey = playback.scheduleKey.ifBlank {
                    "${playback.scheduled}:${playback.itemIndex}"
                }
                if (scheduleKey != currentScheduleKey) {
                    val urls = if (playback.scheduled) {
                        listOf(playback.videos[playback.itemIndex].url)
                    } else {
                        (playback.videos.drop(playback.itemIndex) +
                            playback.videos.take(playback.itemIndex)).map { it.url }
                    }
                    RamiPlaybackCommands.playIptvPlaylist(
                        player, urls, (playback.offsetSeconds * 1000.0).toLong()
                    )
                    currentScheduleKey = scheduleKey
                }
            }
        }
    }
    val channelLogoBitmap = rememberRamiLogoBitmap(selectedChannel?.logoUrl)
    val channelLogo2Bitmap = rememberRamiLogoBitmap(selectedChannel?.logo2Url)
    var showChannelTable by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("الكل") }
    var showExitChannelConfirmation by remember { mutableStateOf(false) }
    fun requestExitFullscreen() {
        showExitChannelConfirmation = true
    }
    val fullscreenFocusRequester = remember { FocusRequester() }
    var orderedGroups by remember { mutableStateOf(emptyList<Pair<String, List<RSTVChannel>>>()) }
    var numberedChannels by remember { mutableStateOf(emptyList<Pair<Int, RSTVChannel>>()) }
    var numberByStreamUrl by remember { mutableStateOf(emptyMap<String, Int>()) }
    LaunchedEffect(channels.size, channels.firstOrNull()?.streamUrl, channels.lastOrNull()?.streamUrl, showChannelTable) {
        val channelSnapshot = channels.toList()
        val savedOrder = loadChannelOrder(context)
        val result = withContext(Dispatchers.Default) {
            // RAMİ TV channels come first in the live list, then the rest in their groups.
            val isRami = { channel: RSTVChannel -> "rami-cloud-tv" in channel.sourceIds || "rami-ad-scene" in channel.sourceIds }
            val groups = orderedChannelGroups(channelSnapshot.filter(isRami)) +
                orderedChannelGroups(channelSnapshot.filterNot(isRami))
            val numbered = applySavedChannelOrder(groups.flatMap { it.second }.distinctByStreamIdentity(), savedOrder)
                .mapIndexed { index, channel -> (index + 1) to channel }
            Triple(groups, numbered, numbered.associate { it.second.streamUrl to it.first })
        }
        orderedGroups = result.first
        numberedChannels = result.second
        numberByStreamUrl = result.third
    }
    val selectedChannelNumber = numberByStreamUrl[selectedChannel?.streamUrl]
    var showChannelInfo by remember { mutableStateOf(false) }
    // Kept here, outside the fullscreen branch, so the list keeps its scroll position when fullscreen closes.
    val liveListState = rememberLazyListState()
    val isBuffering = player?.let { rememberPlayerIsBuffering(it).value } ?: false

    // CH+ / CH- : switch to the next or previous channel in the numbered order (wraps around).
    fun switchChannelByOffset(offset: Int) {
        val list = numberedChannels.map { it.second }
        if (list.isEmpty()) return
        val current = list.indexOfFirst { it.streamUrl == selectedChannel?.streamUrl }.coerceAtLeast(0)
        val next = (current + offset + list.size) % list.size
        onPlay(list[next])
    }

    // Bumped by a tap or any remote key press to show the 3-second info banner again.
    var osdTrigger by remember { mutableStateOf(0) }
    var lastRemoteKeyAt by remember { mutableStateOf(0L) }
    // Video zoom, mute, audio track, sleep timer, brightness, and the options panel (remote MENU).
    var videoZoom by remember { mutableFloatStateOf(1f) }
    var videoDisplayMode by remember { mutableIntStateOf(0) }
    val fullscreenPlayerView = remember { arrayOfNulls<PlayerView>(1) }
    var isMuted by remember { mutableStateOf(false) }
    var sleepMinutes by remember { mutableIntStateOf(0) }
    var brightness by remember { mutableFloatStateOf(1f) }
    var showOptions by remember { mutableStateOf(false) }
    var audioIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(sleepMinutes) {
        if (sleepMinutes > 0) {
            delay(sleepMinutes * 60_000L)
            player?.pause()
            sleepMinutes = 0
        }
    }
    LaunchedEffect(isMuted, player) {
        player?.volume = if (isMuted) 0f else 1f
    }
    fun handleOptionKey(code: Int): Boolean = when (code) {
        android.view.KeyEvent.KEYCODE_ZOOM_IN -> { videoZoom = (videoZoom + 0.25f).coerceAtMost(2.5f); true }
        android.view.KeyEvent.KEYCODE_ZOOM_OUT -> { videoZoom = (videoZoom - 0.25f).coerceAtLeast(1f); true }
        android.view.KeyEvent.KEYCODE_VOLUME_MUTE -> { isMuted = !isMuted; true }
        android.view.KeyEvent.KEYCODE_MENU -> { showOptions = true; true }
        else -> false
    }

    // Digits typed on the remote; after 1.5 s without a new digit the channel with that number plays.
    var digitBuffer by remember { mutableStateOf("") }
    LaunchedEffect(digitBuffer) {
        if (digitBuffer.isNotEmpty()) {
            delay(1_500L)
            val target = digitBuffer.toIntOrNull()
            digitBuffer = ""
            numberedChannels.firstOrNull { it.first == target }?.second?.let { onPlay(it) }
        }
    }
    // Two remote presses within 500 ms open the channel list; a single press shows the banner.
    fun remoteKeyPressed() {
        val now = System.currentTimeMillis()
        if (now - lastRemoteKeyAt < 500L) {
            lastRemoteKeyAt = 0L
            showChannelTable = true
        } else {
            lastRemoteKeyAt = now
            osdTrigger++
        }
    }

    LaunchedEffect(isFullscreenPlayer, selectedChannel?.streamUrl, osdTrigger) {
        if (isFullscreenPlayer && selectedChannel != null) {
            showChannelInfo = true
            runCatching { fullscreenFocusRequester.requestFocus() }
            delay(3_000L)
            showChannelInfo = false
        } else {
            showChannelInfo = false
        }
    }

    BackHandler(enabled = showChannelTable || (isFullscreenPlayer && selectedChannel != null)) {
        if (showChannelTable) {
            RoyalUiSounds.play(context, RoyalUiSound.NAV_BACK)
            showChannelTable = false
        } else {
            RoyalUiSounds.play(context, RoyalUiSound.MEDIA_FULLSCREEN_EXIT)
            requestExitFullscreen()
        }
    }

    if (isFullscreenPlayer && selectedChannel != null) {
        Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
            // Everything visual is anchored to the video rectangle (16:9), not the full screen.
            BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            // Fullscreen: the video fills the whole screen and the overlay is anchored to its edges.
            Box(modifier = Modifier.fillMaxSize()) {
            if ("rami-ad-scene" in selectedChannel.sourceIds) {
                val adChannelId = selectedChannel.tvgId?.removePrefix("rami-ad-scene-").orEmpty()
                RamiAdSceneRenderer(adChannelId, player, Modifier.fillMaxSize())
            } else {
                // Full-frame mode: the empty sides show a blurred copy of the picture instead of black bars.
                if (videoDisplayMode == 0 && !useLibVlcFallback) VideoBlurBackdrop(player, fullscreenPlayerView)
                if (useLibVlcFallback) {
                    LibVlcFallbackView(selectedChannel.streamUrl, selectedChannel.httpHeaders, Modifier.fillMaxSize())
                } else {
                    AndroidView(
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            scaleX = videoZoom
                            scaleY = videoZoom
                        },
                        factory = { viewContext ->
                            (LayoutInflater.from(viewContext).inflate(R.layout.player_texture_view, null) as PlayerView).apply {
                                fullscreenPlayerView[0] = this
                                this.player = player
                                useController = false
                                resizeMode = videoResizeMode(videoDisplayMode)
                                setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                                keepScreenOn = true
                            }
                        },
                        update = { view ->
                            view.player = player
                            view.useController = false
                            view.resizeMode = videoResizeMode(videoDisplayMode)
                            view.keepScreenOn = true
                        }
                    )
                }
            }
            if (isBuffering) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center).size(54.dp),
                    color = AccentGold,
                    strokeWidth = 4.dp
                )
            }
            // The app's logo overlay is only for RAMİ channels; other channels already show their own logo in the picture.
            if ("rami-cloud-tv" in selectedChannel.sourceIds || "rami-ad-scene" in selectedChannel.sourceIds) {
                RamiOverlayLogos(
                    logo1Bitmap = channelLogoBitmap,
                    logo1Position = selectedChannel.logoPosition,
                    logo1SizeDp = selectedChannel.logoSizeDp,
                    logo1Animation = selectedChannel.logoAnimation,
                    logo2Bitmap = channelLogo2Bitmap,
                    logo2Position = selectedChannel.logo2Position,
                    logo2SizeDp = selectedChannel.logo2SizeDp,
                    logo2Animation = selectedChannel.logo2Animation,
                    modifier = Modifier.fillMaxSize()
                )
                RamiCloudBroadcastOverlay(
                    channel = selectedChannel,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (brightness < 1f) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 1f - brightness)))
            }
            if (showOptions) {
                val audioGroups = player?.currentTracks?.groups?.filter { it.type == C.TRACK_TYPE_AUDIO }.orEmpty()
                val audioLabel = audioGroups.getOrNull(audioIndex)?.getTrackFormat(0)?.language ?: "افتراضي"
                FullscreenOptionsDialog(
                    rows = listOf(
                        "تكبير الفيديو (${(videoZoom * 100).toInt()}%)" to {
                            videoZoom = (videoZoom + 0.25f).coerceAtMost(2.5f)
                        },
                        "تصغير الفيديو" to {
                            videoZoom = (videoZoom - 0.25f).coerceAtLeast(1f)
                        },
                        "شكل الصورة: ${videoDisplayModeLabel(videoDisplayMode)}" to {
                            videoDisplayMode = (videoDisplayMode + 1) % 3
                        },
                        "الصوت: $audioLabel" to {
                            if (audioGroups.isNotEmpty()) {
                                audioIndex = (audioIndex + 1) % audioGroups.size
                                player?.let { p ->
                                    p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                                        .setOverrideForType(TrackSelectionOverride(audioGroups[audioIndex].mediaTrackGroup, 0))
                                        .build()
                                }
                            }
                        },
                        (if (isMuted) "إلغاء الكتم" else "كتم الصوت") to { isMuted = !isMuted },
                        "وضع النوم: ${if (sleepMinutes == 0) "إيقاف" else "$sleepMinutes دقيقة"}" to {
                            sleepMinutes = when (sleepMinutes) { 0 -> 15; 15 -> 30; 30 -> 60; 60 -> 90; else -> 0 }
                        },
                        "السطوع: ${(brightness * 100).toInt()}%" to {
                            brightness = when {
                                brightness >= 1f -> 0.8f
                                brightness >= 0.8f -> 0.6f
                                else -> 1f
                            }
                        }
                    ),
                    onDismiss = { showOptions = false }
                )
            }
            if (digitBuffer.isNotEmpty()) {
                Text(
                    digitBuffer,
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(24.dp)
                        .background(Color(0xFF1E3A8A), RoundedCornerShape(12.dp))
                        .border(2.dp, ShinyGoldBrush, RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
            if (showChannelInfo && !showChannelTable) {
                ReceiverChannelInfoOverlay(
                    number = selectedChannelNumber,
                    channel = selectedChannel,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 34.dp)
                )
            }
            PlayerWatermark(Modifier.align(Alignment.BottomEnd).padding(18.dp))
            }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .focusRequester(fullscreenFocusRequester)
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && handleOptionKey(event.nativeKeyEvent.keyCode)) {
                            true
                        } else if (event.type != KeyEventType.KeyDown) {
                            false
                        } else if (
                            event.key == Key.Back ||
                            event.key == Key.Escape
                        ) {
                            if (showChannelTable) {
                                    RoyalUiSounds.play(context, RoyalUiSound.NAV_BACK)
                                    showChannelTable = false
                                } else {
                                    RoyalUiSounds.play(context, RoyalUiSound.MEDIA_FULLSCREEN_EXIT)
                                    requestExitFullscreen()
                                }
                                true
                        } else when (event.key) {
                            Key.DirectionCenter, Key.Enter -> {
                                showChannelTable = true
                                true
                            }
                            Key.ChannelUp -> {
                                remoteKeyPressed()
                                switchChannelByOffset(1)
                                true
                            }
                            Key.ChannelDown -> {
                                remoteKeyPressed()
                                switchChannelByOffset(-1)
                                true
                            }
                            else -> {
                                val digit = remoteDigitFor(event.key)
                                if (digit != null) {
                                    digitBuffer = (digitBuffer + digit).take(5)
                                    true
                                } else {
                                    remoteKeyPressed()
                                    false
                                }
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { osdTrigger++ }, onDoubleTap = {
                            RoyalUiSounds.play(context, RoyalUiSound.NAV_OPEN_MENU)
                            showChannelTable = true
                        })
                    }
            )
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF07060F), Color(0xFF1A1245), Color(0xFF07060F)))),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF123B2A))
                        .border(1.dp, Color(0xFF2EE59D).copy(alpha = 0.6f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(Color(0xFF2EE59D)))
                    Spacer(Modifier.width(6.dp))
                    Text("مباشر", color = Color(0xFF2EE59D), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "القنوات التلفزيونية",
                    color = AccentGold,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Icon(Icons.Outlined.Tv, contentDescription = null, tint = AccentGold, modifier = Modifier.size(22.dp))
                IconButton(onClick = { onOpenSearch() }) {
                    Icon(Icons.Outlined.Search, contentDescription = "بحث", tint = SoftWhite)
                }
                IconButton(onClick = {
                    RoyalUiSounds.play(context, RoyalUiSound.NAV_OPEN_MENU)
                    showChannelTable = true
                }) {
                    Icon(Icons.Outlined.Menu, contentDescription = "قائمة القنوات", tint = SoftWhite)
                }
            }
            if (selectedChannel != null) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            selectedChannel.name,
                            color = SoftWhite,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1
                        )
                        Text("LIVE", color = AccentRed, fontWeight = FontWeight.Black, fontSize = 11.sp)
                        TextButton(onClick = onEnterFullscreen) {
                            Text("ملء الشاشة", color = Silver, fontSize = 11.sp)
                        }
                    }
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        val playerWidth = minOf(maxWidth, 760.dp)
                        val playerHeight = (playerWidth * 9f / 16f).coerceAtMost(300.dp)
                        val fittedWidth = playerHeight * 16f / 9f
                        Box(
                            modifier = Modifier
                                .width(fittedWidth)
                                .height(playerHeight)
                                .clip(RoundedCornerShape(16.dp))
                                .border(2.dp, AccentGold, RoundedCornerShape(16.dp))
                                .background(Color.Black)
                        ) {
                            if ("rami-ad-scene" in selectedChannel.sourceIds) {
                                val adChannelId = selectedChannel.tvgId?.removePrefix("rami-ad-scene-").orEmpty()
                                RamiAdSceneRenderer(adChannelId, player, Modifier.fillMaxSize())
                            } else {
                                if (useLibVlcFallback) {
                                    LibVlcFallbackView(selectedChannel.streamUrl, selectedChannel.httpHeaders, Modifier.fillMaxSize())
                                } else {
                                    AndroidView(
                                        modifier = Modifier.fillMaxSize(),
                                        factory = { viewContext ->
                                            PlayerView(viewContext).apply {
                                                this.player = player
                                                useController = false
                                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                                setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                                                keepScreenOn = true
                                            }
                                        },
                                        update = { view ->
                                            view.player = player
                                            view.useController = false
                                            view.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                            view.keepScreenOn = true
                                        }
                                    )
                                }
                            }
                            if ("rami-cloud-tv" in selectedChannel.sourceIds || "rami-ad-scene" in selectedChannel.sourceIds) {
                                RamiCloudBroadcastOverlay(
                                    channel = selectedChannel,
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                                RamiOverlayLogos(
                                    logo1Bitmap = channelLogoBitmap,
                                    logo1Position = selectedChannel.logoPosition,
                                    logo1SizeDp = selectedChannel.logoSizeDp,
                                    logo1Animation = selectedChannel.logoAnimation,
                                    logo2Bitmap = channelLogo2Bitmap,
                                    logo2Position = selectedChannel.logo2Position,
                                    logo2SizeDp = selectedChannel.logo2SizeDp,
                                    logo2Animation = selectedChannel.logo2Animation,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            player?.let { activePlayer ->
                                RamiPlayerControls(
                                    player = activePlayer,
                                    programme = currentProgramme(selectedChannel, programmes),
                                    onFullscreen = onEnterFullscreen,
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }
                            Text(
                                "● مباشر",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                                    .background(Color(0xCC1B1B22), RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                            PlayerWatermark(Modifier.align(Alignment.BottomEnd).padding(10.dp))
                        }
                    }
                }
            }
            selectedChannel?.let { channel ->
                val nowMillis = System.currentTimeMillis()
                val nowProgramme = if (channel.tvgId.isNullOrBlank()) null else programmes.firstOrNull {
                    it.channelId == channel.tvgId && it.startMillis <= nowMillis && it.endMillis > nowMillis
                }
                if (nowProgramme != null) {
                    ProgrammeHeroCard(programme = nowProgramme, nowMillis = nowMillis)
                }
            }
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("ابحث عن قناة أو مجموعة") }
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("القنوات المتاحة: ${channels.size}", color = MutedText, fontSize = 12.sp, modifier = Modifier.weight(1f))
                if (skippedUnsafeLinks > 0) {
                    Text("تجاهلنا $skippedUnsafeLinks رابطاً غير متوافق أو غير آمن", color = AccentRed, fontSize = 10.sp)
                }
            }
            if (channels.isEmpty()) {
                if (searchQuery.isBlank()) {
                    EmptyState(
                        title = "لا توجد قنوات بعد",
                        description = "استورد قائمة M3U أو M3U8 من جهازك لعرض قنواتك هنا."
                    )
                } else {
                    EmptyState("لا توجد نتائج", "جرّب اسماً أو تصنيفاً آخر.")
                }
            } else {
                val religionByUrl = remember(channels) {
                    channels.associate { it.streamUrl to RamiReligionCategory.of(it.name, it.group) }
                }
                val religionCategories = remember(religionByUrl) {
                    val present = religionByUrl.values.toSet()
                    RamiReligionCategory.ALL.filter { it in present }
                }
                val programmesByChannel = remember(programmes) { programmes.groupBy { it.channelId } }
                val categories = remember(orderedGroups, religionCategories) {
                    listOf("الكل") + religionCategories + orderedGroups.map { it.first }.take(12)
                }
                val activeCategory = if (selectedCategory in categories) selectedCategory else "الكل"
                val numberByUrl = remember(channels) {
                    channels.withIndex().associate { it.value.streamUrl to it.index + 1 }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { category ->
                        val selected = category == activeCategory
                        Text(
                            category,
                            color = if (selected) AccentGold else MutedText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .border(1.dp, if (selected) AccentGold else Color(0xFF2E2E36), RoundedCornerShape(50))
                                .clickable { selectedCategory = category }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
                val groupedChannels = remember(activeCategory, orderedGroups, channels, religionByUrl) {
                    when {
                        activeCategory == "الكل" -> orderedGroups
                        activeCategory in religionCategories -> listOf(
                            activeCategory to channels.filter { religionByUrl[it.streamUrl] == activeCategory }
                        )
                        else -> orderedGroups.filter { it.first == activeCategory }
                    }
                }
                // Returning to this list (after a tab change or fullscreen) scrolls back to the channel that is playing.
                LaunchedEffect(groupedChannels, selectedChannel?.streamUrl) {
                    val target = selectedChannel?.streamUrl ?: return@LaunchedEffect
                    var itemIndex = 0
                    for ((_, groupChannels) in groupedChannels) {
                        val position = groupChannels.indexOfFirst { it.streamUrl == target }
                        if (position >= 0) {
                            liveListState.scrollToItem(itemIndex + position + 1)
                            return@LaunchedEffect
                        }
                        itemIndex += groupChannels.size + 1
                    }
                }
                LazyColumn(
                    state = liveListState,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    groupedChannels.forEach { (groupName, groupChannels) ->
                        item(key = "group-$groupName") {
                            Text(
                                "$groupName  •  ${groupChannels.size}",
                                color = Silver,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                            )
                        }
                        items(groupChannels, key = { channelLazyItemKey(it) }) { channel ->
                            HomeChannelRow(
                                progress = currentProgrammeProgressFrom(channel, programmesByChannel),
                                number = numberByUrl[channel.streamUrl] ?: 0,
                                channel = channel,
                                active = selectedChannel?.streamUrl == channel.streamUrl,
                                onPlay = { onPlay(channel) },
                                favorite = isFavorite(channel),
                                onToggleFavorite = { onToggleFavorite(channel) }
                            )
                        }
                    }
                }
            }

        }
    }
    if (showChannelTable) {
        FullscreenChannelSelectorDialog(
            channels = channels,
            activeChannel = selectedChannel,
            onDismiss = { showChannelTable = false },
            onPlay = { channel ->
                showChannelTable = false
                onPlay(channel)
            },
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite
        )
    }
    if (showExitChannelConfirmation && isFullscreenPlayer) {
        AlertDialog(
            onDismissRequest = { showExitChannelConfirmation = false },
            title = { Text("الخروج من القناة؟", color = SoftWhite) },
            text = { Text("هل تود الخروج من مشاهدة هذه القناة بملء الشاشة؟", color = MutedText) },
            confirmButton = {
                TextButton(onClick = {
                    showExitChannelConfirmation = false
                    onExitFullscreen()
                }) { Text("نعم، خروج", color = AccentRed) }
            },
            dismissButton = {
                TextButton(onClick = { showExitChannelConfirmation = false }) {
                    Text("البقاء في القناة", color = Silver)
                }
            },
            containerColor = PanelRaised
        )
    }

}


private val channelCountryLabels = mapOf(
    "US" to "الولايات المتحدة الأمريكية", "USA" to "الولايات المتحدة الأمريكية",
    "CA" to "كندا", "CN" to "الصين", "JP" to "اليابان",
    "KR" to "كوريا الجنوبية", "RU" to "روسيا", "BR" to "البرازيل",
    "AR" to "الأرجنتين", "CL" to "تشيلي", "CO" to "كولومبيا",
    "MX" to "المكسيك", "PE" to "بيرو", "UK" to "المملكة المتحدة",
    "GB" to "المملكة المتحدة", "DE" to "ألمانيا", "FR" to "فرنسا",
    "IT" to "إيطاليا", "ES" to "إسبانيا", "PT" to "البرتغال",
    "PL" to "بولندا", "NL" to "هولندا", "SE" to "السويد", "NO" to "النرويج",
    "TR" to "تركيا"
)

private fun channelCountryLabel(channel: RSTVChannel): String {
    val raw = channel.country?.trim().orEmpty()
    if (raw.isNotBlank()) {
        val normalized = raw.uppercase(Locale.ROOT)
        return channelCountryLabels[normalized] ?: raw
    }
    return "غير محددة"
}

@Composable
private fun ReceiverChannelInfoOverlay(
    number: Int?,
    channel: RSTVChannel,
    modifier: Modifier = Modifier
) {
    // Temporary OSD banner shown for 3 seconds on channel change (bottom centre, RTL layout).
    val timeText = remember(channel.streamUrl) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val logo = rememberRamiLogoBitmap(channel.logoUrl)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = modifier
                .fillMaxWidth(0.74f)
                .widthIn(max = 620.dp)
                .height(72.dp)
                .background(Color(0xFF1E3A8A), RoundedCornerShape(36.dp))
                .border(2.dp, ShinyGoldBrush, RoundedCornerShape(36.dp))
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(38.dp).border(2.dp, ShinyGoldBrush, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    number?.let { String.format(Locale.US, "%02d", it) } ?: "—",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(14.dp))
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(Color.White.copy(alpha = 0.14f), CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                    .padding(7.dp),
                contentAlignment = Alignment.Center
            ) {
                if (logo != null) {
                    Image(
                        bitmap = logo.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f).padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(channel.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "الدولة: ${channelCountryLabel(channel)} • التصنيف: ${channel.group?.takeIf(String::isNotBlank) ?: "غير محدد"} • جودة ${fullscreenQualityLabel(channel)}",
                    color = Color.White,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(Modifier.width(1.dp).height(36.dp).background(Color(0x99FFFFFF)))
            Spacer(Modifier.width(14.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .height(22.dp)
                        .background(Color(0xFFD32F2F), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("مباشر", color = Color(0xFFFFD700), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ClockIcon()
                    Text(timeText, color = Color.White, fontSize = 12.sp)
                }
            }
        }
    }
}

private const val CHANNEL_ORDER_KEY = "CHANNEL_ORDER"

/** Stream URLs in the user's saved order (empty = default order). */
private fun loadChannelOrder(context: Context): List<String> =
    context.getSharedPreferences("AppPrefs", Context.MODE_PRIVATE)
        .getString(CHANNEL_ORDER_KEY, "").orEmpty()
        .split("\n")
        .filter { it.isNotBlank() }

private fun saveChannelOrder(context: Context, urls: List<String>) {
    context.getSharedPreferences("AppPrefs", Context.MODE_PRIVATE)
        .edit()
        .putString(CHANNEL_ORDER_KEY, urls.joinToString("\n"))
        .apply()
}

/** Puts channels in the saved order; channels not in the saved list keep their place at the end. */
private fun applySavedChannelOrder(list: List<RSTVChannel>, order: List<String>): List<RSTVChannel> {
    if (order.isEmpty()) return list
    val rank = order.withIndex().associate { it.value to it.index }
    return list.sortedBy { rank[it.streamUrl] ?: Int.MAX_VALUE }
}

/** Digit typed on the remote (top row or keypad), or null for other keys. */
private fun remoteDigitFor(key: Key): Char? = when (key) {
    Key.Zero, Key.NumPad0 -> '0'
    Key.One, Key.NumPad1 -> '1'
    Key.Two, Key.NumPad2 -> '2'
    Key.Three, Key.NumPad3 -> '3'
    Key.Four, Key.NumPad4 -> '4'
    Key.Five, Key.NumPad5 -> '5'
    Key.Six, Key.NumPad6 -> '6'
    Key.Seven, Key.NumPad7 -> '7'
    Key.Eight, Key.NumPad8 -> '8'
    Key.Nine, Key.NumPad9 -> '9'
    else -> null
}

/** Options panel opened with the remote MENU key; each row runs its action. */
/** Samples the picture every 700 ms and draws it blurred behind the video, so the sides are not black. */
@Composable
private fun VideoBlurBackdrop(player: Player?, playerView: Array<PlayerView?>) {
    var frame by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(player) {
        while (true) {
            val surface = playerView[0]?.videoSurfaceView as? TextureView
            surface?.takeIf { it.isAvailable }?.getBitmap(48, 27)?.let { frame = it.asImageBitmap() }
            delay(700)
        }
    }
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        frame?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().blur(28.dp)
            )
        }
        Box(modifier = Modifier.fillMaxSize().background(Color(0x66000000)))
    }
}

/** Picture shape for the fullscreen player: 0 = full frame, 1 = fill and crop, 2 = stretch. */
private fun videoDisplayModeLabel(mode: Int): String = when (mode) {
    0 -> "إطار كامل"
    1 -> "ملء مع قص"
    else -> "تمديد"
}

private fun videoResizeMode(mode: Int): Int = when (mode) {
    0 -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    1 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    else -> AspectRatioFrameLayout.RESIZE_MODE_FILL
}

@Composable
private fun FullscreenOptionsDialog(
    rows: List<Pair<String, () -> Unit>>,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .width(360.dp)
                .background(Color(0xFF1E3A8A), RoundedCornerShape(16.dp))
                .border(2.dp, ShinyGoldBrush, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("الخيارات", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            rows.forEach { (label, action) ->
                TextButton(onClick = action, modifier = Modifier.fillMaxWidth()) {
                    Text(label, color = Color.White, fontSize = 14.sp)
                }
            }
        }
    }
}

/** Shiny gold border brush for the OSD banner and number rings. */
private val ShinyGoldBrush = Brush.linearGradient(
    listOf(Color(0xFFFFF3B0), Color(0xFFFFD700), Color(0xFFB8860B), Color(0xFFFFF3B0))
)

/** Small clock drawn with lines and a ring. */
@Composable
private fun ClockIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier.size(12.dp)) {
        val stroke = size.minDimension * 0.12f
        val c = center
        drawCircle(color = color, radius = size.minDimension / 2f - stroke, style = Stroke(width = stroke))
        drawLine(color, c, Offset(c.x, c.y - size.minDimension * 0.28f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, c, Offset(c.x + size.minDimension * 0.2f, c.y), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

/** Four small gold bars that move while the active channel plays. */
@Composable
private fun PlayingEqualizer(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "equalizer")
    Row(
        modifier = modifier.height(16.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        listOf(420, 560, 380, 610).forEach { duration ->
            val level by transition.animateFloat(
                initialValue = 0.3f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(animation = tween(duration), repeatMode = RepeatMode.Reverse),
                label = "bar"
            )
            Box(Modifier.width(3.dp).fillMaxHeight(level).background(AccentGold, RoundedCornerShape(2.dp)))
        }
    }
}

private enum class FullscreenSortMode(val label: String) {
    NUMBER("حسب الرقم"),
    NAME("أبجدي (أ - ي)"),
    COUNTRY("حسب الدولة"),
    QUALITY("حسب الجودة")
}

/** Rank from the channel name: 4K > FHD/1080 > HD/720 > SD > unknown. */
private fun fullscreenQualityRank(channel: RSTVChannel): Int {
    val n = channel.name.lowercase(Locale.ROOT)
    return when {
        n.contains("4k") || n.contains("2160") || n.contains("uhd") -> 4
        n.contains("1080") || n.contains("fhd") || n.contains("full hd") -> 3
        n.contains("720") || Regex("\\bhd\\b").containsMatchIn(n) -> 2
        n.contains("sd") || n.contains("576") || n.contains("480") -> 1
        else -> 0
    }
}

private fun fullscreenQualityLabel(channel: RSTVChannel): String = when (fullscreenQualityRank(channel)) {
    4 -> "4K"
    3 -> "1080p FHD"
    2 -> "720p HD"
    1 -> "SD"
    else -> "غير محددة"
}

@Composable
private fun FullscreenChannelSelectorDialog(
    channels: List<RSTVChannel>,
    activeChannel: RSTVChannel?,
    onDismiss: () -> Unit,
    onPlay: (RSTVChannel) -> Unit,
    isFavorite: (RSTVChannel) -> Boolean,
    onToggleFavorite: (RSTVChannel) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var showFavoritesOnly by remember { mutableStateOf(false) }
    val context = LocalContext.current
    // URL of the channel being moved with UP/DOWN after a long OK press (null when not reordering).
    var reorderingUrl by remember { mutableStateOf<String?>(null) }
    var sortMode by remember { mutableStateOf(FullscreenSortMode.NUMBER) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var numberedChannels by remember { mutableStateOf(emptyList<Pair<Int, RSTVChannel>>()) }
    var filteredChannels by remember { mutableStateOf(emptyList<Pair<Int, RSTVChannel>>()) }
    fun placeChannel(url: String, targetIndex: Int) {
        val list = numberedChannels.map { it.second }.toMutableList()
        val from = list.indexOfFirst { it.streamUrl == url }
        if (from < 0) return
        val to = targetIndex.coerceIn(0, list.lastIndex)
        if (to == from) return
        val item = list.removeAt(from)
        list.add(to, item)
        saveChannelOrder(context, list.map { it.streamUrl })
        numberedChannels = list.mapIndexed { index, channel -> (index + 1) to channel }
    }
    fun moveChannel(channel: RSTVChannel, delta: Int) {
        val index = numberedChannels.indexOfFirst { it.second.streamUrl == channel.streamUrl }
        if (index >= 0) placeChannel(channel.streamUrl, index + delta)
    }
    // Digits typed while reordering: after 1.5 s without a new digit the channel moves to that position.
    var reorderDigits by remember { mutableStateOf("") }
    LaunchedEffect(reorderDigits) {
        if (reorderDigits.isNotEmpty()) {
            delay(1_500L)
            val target = reorderDigits.toIntOrNull()
            val url = reorderingUrl
            reorderDigits = ""
            if (target != null && url != null) placeChannel(url, target - 1)
        }
    }
    LaunchedEffect(channels.size, channels.firstOrNull()?.streamUrl, channels.lastOrNull()?.streamUrl) {
        val channelSnapshot = channels.toList()
        numberedChannels = withContext(Dispatchers.Default) {
            applySavedChannelOrder(
                orderedChannelGroups(channelSnapshot).flatMap { it.second }.distinctBy { it.streamUrl },
                loadChannelOrder(context)
            ).mapIndexed { index, channel -> (index + 1) to channel }
        }
    }
    LaunchedEffect(numberedChannels, query, sortMode, showFavoritesOnly, isFavorite) {
        val snapshot = numberedChannels
        val currentQuery = query
        val currentSort = sortMode
        val favoritesOnly = showFavoritesOnly
        val favoriteCheck = isFavorite
        filteredChannels = withContext(Dispatchers.Default) {
            val favoriteFiltered = if (favoritesOnly) snapshot.filter { favoriteCheck(it.second) } else snapshot
            val matched = favoriteFiltered.filter { (_, channel) ->
                currentQuery.isBlank() ||
                    channel.name.contains(currentQuery, ignoreCase = true) ||
                    channelCountryLabel(channel).contains(currentQuery, ignoreCase = true) ||
                    channel.group.orEmpty().contains(currentQuery, ignoreCase = true)
            }
            when (currentSort) {
                FullscreenSortMode.NUMBER -> matched.sortedBy { it.first }
                FullscreenSortMode.NAME -> matched.sortedBy { it.second.name.lowercase(Locale.ROOT) }
                FullscreenSortMode.COUNTRY -> matched.sortedWith(
                    compareBy<Pair<Int, RSTVChannel>>({ channelCountryLabel(it.second) }, { it.second.name.lowercase(Locale.ROOT) })
                )
                FullscreenSortMode.QUALITY -> matched.sortedWith(
                    compareByDescending<Pair<Int, RSTVChannel>> { fullscreenQualityRank(it.second) }.thenBy { it.first }
                )
            }
        }
    }
    val info = activeChannel ?: filteredChannels.firstOrNull()?.second

    // Open the list scrolled to the channel that is playing.
    val listState = rememberLazyListState()
    LaunchedEffect(filteredChannels, activeChannel?.streamUrl) {
        val index = filteredChannels.indexOfFirst { it.second.streamUrl == activeChannel?.streamUrl }
        if (index >= 0) listState.scrollToItem(index)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.62f))
                    .clickable(onClick = onDismiss)
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight(0.94f)
                        .width(340.dp)
                        .background(
                            Color(0xE6121417),
                            // RTL: "end" is the left side, so the left corners are rounded (16dp).
                            RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)
                        )
                        .border(1.dp, Color(0x40D4AF37), RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp))
                        .padding(14.dp)
                        .clickable { },
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 1. شريط البحث
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                        singleLine = true,
                        placeholder = { Text("البحث", color = MutedText, fontSize = 14.sp) },
                        leadingIcon = { Icon(Icons.Outlined.Search, null, tint = MutedText) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFF1E3A8A),
                            unfocusedContainerColor = Color(0xFF1E3A8A),
                            focusedBorderColor = AccentGold,
                            unfocusedBorderColor = Color(0x33FFFFFF),
                            focusedTextColor = SoftWhite,
                            unfocusedTextColor = SoftWhite,
                            cursorColor = AccentGold
                        )
                    )

                    // 2. معلومات القناة النشطة + زر الترتيب
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                info?.let { "${it.name} • جودة ${fullscreenQualityLabel(it)}" } ?: "لا توجد قناة",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                info?.let { "الدولة: ${channelCountryLabel(it)} • التصنيف: ${it.group?.takeIf(String::isNotBlank) ?: "غير محدد"}" }.orEmpty(),
                                color = MutedText,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(
                                    if (showFavoritesOnly) Color(0x66D4AF37) else Color(0xFF1E3A8A),
                                    RoundedCornerShape(10.dp)
                                )
                                .border(1.dp, ShinyGoldBrush, RoundedCornerShape(10.dp))
                                .clickable { showFavoritesOnly = !showFavoritesOnly },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (showFavoritesOnly) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "المفضلة",
                                tint = AccentGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Box {
                            Row(
                                modifier = Modifier
                                    .height(34.dp)
                                    .background(Color(0xFF1E3A8A), RoundedCornerShape(10.dp))
                                    .border(1.dp, ShinyGoldBrush, RoundedCornerShape(10.dp))
                                    .clickable { sortMenuOpen = true }
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("ترتيب القنوات", color = SoftWhite, fontSize = 11.sp)
                                Icon(Icons.Filled.FilterList, null, tint = AccentGold, modifier = Modifier.size(16.dp))
                            }
                            DropdownMenu(
                                expanded = sortMenuOpen,
                                onDismissRequest = { sortMenuOpen = false },
                                modifier = Modifier.width(180.dp)
                                    .background(Color(0xF216191D), RoundedCornerShape(12.dp))
                                    .border(1.2.dp, Color(0xFFD4AF37), RoundedCornerShape(12.dp))
                            ) {
                                FullscreenSortMode.entries.forEach { mode ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                mode.label,
                                                color = if (mode == sortMode) AccentGold else SoftWhite,
                                                fontSize = 12.sp
                                            )
                                        },
                                        onClick = {
                                            sortMode = mode
                                            sortMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // 3. فاصل رفيع
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x26FFFFFF)))

                    // 4. قائمة القنوات
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        items(filteredChannels, key = { channelLazyItemKey(it.second) }) { (number, channel) ->
                            FullscreenChannelRow(
                                number = number,
                                channel = channel,
                                isActive = channel.streamUrl == activeChannel?.streamUrl,
                                onClick = { onPlay(channel) },
                                favorite = isFavorite(channel),
                                onToggleFavorite = { onToggleFavorite(channel) },
                                reorderMode = reorderingUrl == channel.streamUrl,
                                onActivate = { onPlay(channel) },
                                onStartReorder = { reorderingUrl = channel.streamUrl },
                                onMove = { delta -> moveChannel(channel, delta) },
                                onEndReorder = { reorderingUrl = null },
                                onDigit = { digit -> reorderDigits = (reorderDigits + digit).take(5) },
                                pendingDigits = if (reorderingUrl == channel.streamUrl) reorderDigits else ""
                            )
                        }
                    }
                }
            }
        }
    }
}

/** One channel row in the fullscreen panel: number, logo, name and details, playing mark, favourite. */
@Composable
private fun FullscreenChannelRow(
    number: Int,
    channel: RSTVChannel,
    isActive: Boolean,
    onClick: () -> Unit,
    favorite: Boolean,
    onToggleFavorite: () -> Unit,
    reorderMode: Boolean = false,
    onActivate: () -> Unit = onClick,
    onStartReorder: () -> Unit = {},
    onMove: (Int) -> Unit = {},
    onEndReorder: () -> Unit = {},
    onDigit: (Char) -> Unit = {},
    pendingDigits: String = ""
) {
    var focused by remember { mutableStateOf(false) }
    var longPressed by remember { mutableStateOf(false) }
    val logo = rememberRamiLogoBitmap(channel.logoUrl)
    val shape = RoundedCornerShape(12.dp)
    val background: Modifier = when {
        reorderMode -> Modifier.background(Color(0xFF8A6D1F), shape)
        isActive -> Modifier.background(Color(0xFF1E3A8A), shape)
        focused -> Modifier.background(Color(0xFF2A4FB8), shape)
        else -> Modifier.background(Color(0xCC1E3A8A), shape)
    }
    val border: Modifier = when {
        focused -> Modifier.border(2.dp, Color(0xFFFFD700), shape)
        isActive -> Modifier.border(2.dp, ShinyGoldBrush, shape)
        else -> Modifier.border(1.dp, ShinyGoldBrush, shape)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .graphicsLayer {
                val s = if (focused) 1.02f else 1f
                scaleX = s
                scaleY = s
            }
            .onFocusChanged { focused = it.isFocused }
            .then(background)
            .then(border)
            .onPreviewKeyEvent { event ->
                val code = event.nativeKeyEvent.keyCode
                val isOk = code == android.view.KeyEvent.KEYCODE_DPAD_CENTER || code == android.view.KeyEvent.KEYCODE_ENTER
                when {
                    // Short OK press plays the channel; a long press (repeated key) starts reordering.
                    event.type == KeyEventType.KeyDown && isOk -> {
                        if (event.nativeKeyEvent.repeatCount > 0 && !longPressed) {
                            longPressed = true
                            onStartReorder()
                        }
                        true
                    }
                    event.type == KeyEventType.KeyUp && isOk -> {
                        if (longPressed) {
                            longPressed = false
                            onEndReorder()
                        } else {
                            onActivate()
                        }
                        true
                    }
                    reorderMode && event.type == KeyEventType.KeyDown && code == android.view.KeyEvent.KEYCODE_DPAD_UP -> {
                        onMove(-1)
                        true
                    }
                    reorderMode && event.type == KeyEventType.KeyDown && code == android.view.KeyEvent.KEYCODE_DPAD_DOWN -> {
                        onMove(1)
                        true
                    }
                    reorderMode && event.type == KeyEventType.KeyDown && remoteDigitFor(event.key) != null -> {
                        onDigit(remoteDigitFor(event.key)!!)
                        true
                    }
                    else -> false
                }
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier.size(34.dp).border(2.dp, ShinyGoldBrush, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (pendingDigits.isNotEmpty()) pendingDigits else String.format(Locale.US, "%02d", number),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(Color.White.copy(alpha = 0.14f), CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            if (logo != null) {
                Image(
                    bitmap = logo.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(channel.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "${channelCountryLabel(channel)} • ${channel.group?.takeIf(String::isNotBlank) ?: "قناة"}",
                    color = Color.White,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isActive) {
                    Box(
                        Modifier
                            .background(Color(0xFFD32F2F), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 1.dp)
                    ) {
                        Text("مباشر", color = Color(0xFFFFD700), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (isActive) {
            PlayingEqualizer()
            Icon(Icons.Outlined.PlayArrow, null, tint = AccentGold, modifier = Modifier.size(20.dp))
        }
        IconButton(onClick = onToggleFavorite, modifier = Modifier.size(32.dp)) {
            Icon(
                if (favorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (favorite) "إزالة من المفضلة" else "إضافة إلى المفضلة",
                tint = if (favorite) AccentRed else MutedText,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun OnlineSourcesContent(
    status: String,
    sourceLibraryStatus: String,
    sourceLibraryCount: Int,
    sourceLibraryChannelCount: Int,
    sources: List<RemotePlaylistSource>,
    onAddToLibrary: (RemotePlaylistPackage) -> Unit,
    onShowLibrary: () -> Unit,
    channels: List<RSTVChannel>,
    onPlay: (RSTVChannel) -> Unit,
    modifier: Modifier = Modifier
) {
    val communitySources = remember(sources) {
        sources.filter { RemotePlaylistSources.isCommunitySource(it.id) }.sortedBy { it.name }
    }
    val communityPackage = remember(communitySources) {
        RemotePlaylistPackage(
            id = "community-iptv-all",
            name = "القنوات المجتمعية",
            description = "حزمة موحدة لجميع قوائم المجتمع المتنوعة. تُدمج القنوات وتُزال روابط البث المتطابقة قبل إضافتها إلى البث المباشر.",
            packageGroup = "إضافة القنوات المجتمعية",
            sources = communitySources
        )
    }
    val communityChannels = remember(channels) {
        channels.filter { channel -> channel.sourceIds.any(RemotePlaylistSources::isCommunitySource) }
            .distinctByStreamIdentity()
            .sortedWith(compareBy<RSTVChannel>({ it.group.orEmpty() }, { it.name.lowercase() }))
    }
    val groupOrder = listOf(
        "نايل سات — 7°W", "عرب سات/بدر — 26°E", "هوت بيرد — 13°E",
        "الدول العربية", "باقات عربية مجمعة", "باقات تركيا", "الدول الأوروبية", "أمريكا الشمالية",
        "أمريكا الجنوبية واللاتينية", "شرق آسيا", "آسيا وبقية العالم",
        "الدول الإفريقية", "أوقيانوسيا", "أوروبا", "أمريكا الجنوبية",
        "قنوات الأفلام", "قنوات المسلسلات", "قنوات الرياضة", "مصادر Free-Codecs المتخصصة", "فهارس IPTV الإضافية"
    )
    val packages = remember(sources) {
        RemotePlaylistSources.displayPackages(sources.filterNot { RemotePlaylistSources.isCommunitySource(it.id) })
    }
    val groupedPackages = remember(packages) {
        packages.groupBy { it.packageGroup }
            .toList()
            .sortedWith(compareBy(
                { groupOrder.indexOf(it.first).let { index -> if (index < 0) Int.MAX_VALUE else index } },
                { it.first }
            ))
    }
    val loadedSourceIds = remember(channels) { channels.flatMapTo(HashSet()) { it.sourceIds } }

    // One scrolling list for the whole screen, so no section can overlap another.
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item(key = "sources-header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Icon(Icons.Outlined.CloudDownload, contentDescription = null, tint = AccentRed, modifier = Modifier.size(25.dp))
                    Text("مصادر IPTV", color = SoftWhite, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    "نزّل قنوات كل دولة في باقتها الخاصة، أو أضف القنوات المجتمعية من قسمها المستقل. القنوات التي تُنزّل تُضاف إلى البث المباشر دون استبدال قائمتك أو مكتبتك.",
                    color = MutedText,
                    fontSize = 11.sp
                )
            }
        }
        item(key = "sources-status") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PanelRaised),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(status, color = SoftWhite, fontSize = 11.sp)
                    Text(sourceLibraryStatus, color = Silver, fontSize = 10.sp)
                    Text(
                        "القنوات المحفوظة: $sourceLibraryChannelCount • المصادر المحفوظة: $sourceLibraryCount",
                        color = SoftWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Text(
                        "المصادر المجتمعية غير رسمية؛ فحص الرابط لا يعني موافقة جهة البث أو ثبوت حقوق إعادة التوزيع. قد تختلف الإتاحة حسب البلد.",
                        color = MutedText,
                        fontSize = 10.sp
                    )
                }
            }
        }

        // Section 1: community channels, kept separate and unchanged.
        item(key = "section-community") { SourcesSectionTitle("القنوات المجتمعية") }
        item(key = "community-install") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PanelBlack),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("مصادر مجتمعية متنوعة", color = SoftWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        "قوائم عامة متنوعة من مصادر مجتمعية متعددة. تُضاف القنوات إلى مكتبتك عند اختيار التحميل فقط.",
                        color = MutedText,
                        fontSize = 10.sp
                    )
                    Text(
                        "المصادر المتاحة: ${communitySources.size} • القنوات المجتمعية المحمّلة: ${communityChannels.size}",
                        color = Silver,
                        fontSize = 11.sp
                    )
                    Button(
                        onClick = { onAddToLibrary(communityPackage) },
                        enabled = communitySources.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("تحميل القنوات المجتمعية", color = ScreenBlack, fontWeight = FontWeight.Bold)
                    }
                    if (communityChannels.isNotEmpty()) {
                        Text("تم تحميل القنوات ويمكن مشاهدتها الآن في البث المباشر.", color = Silver, fontSize = 10.sp)
                        TextButton(onClick = onShowLibrary) {
                            Icon(Icons.Outlined.Tv, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("فتح البث المباشر")
                        }
                    }
                }
            }
        }
        // Section 2: one box per country (Doubo and IPTV-org), grouped by region.
        if (groupedPackages.isNotEmpty()) {
            item(key = "section-countries") {
                SourcesSectionTitle("مصادر الدول والباقات", "كل دولة في مربعها الخاص: نزّل باقتها لتظهر قنواتها في البث المباشر.")
            }
            groupedPackages.forEach { (group, groupEntries) ->
                item(key = "package-group-$group") {
                    Text(group, color = AccentGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                items(groupEntries, key = { it.id }) { playlistPackage ->
                    SourcePackageCard(
                        playlistPackage = playlistPackage,
                        loadedSourceCount = playlistPackage.sources.count { it.id in loadedSourceIds },
                        onDownload = { onAddToLibrary(playlistPackage) },
                        onShowLibrary = onShowLibrary
                    )
                }
            }
        }
    }
}

@Composable
private fun SourcesSectionTitle(title: String, subtitle: String? = null) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(title, color = SoftWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        if (subtitle != null) Text(subtitle, color = MutedText, fontSize = 10.sp)
    }
}

@Composable
private fun SourcePackageCard(
    playlistPackage: RemotePlaylistPackage,
    loadedSourceCount: Int,
    onDownload: () -> Unit,
    onShowLibrary: () -> Unit
) {
    val isLoaded = loadedSourceCount > 0
    val providers = playlistPackage.sources.map { it.provider }.distinct()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = PanelBlack),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    playlistPackage.name,
                    color = SoftWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    if (isLoaded) "محمّلة • ${loadedSourceCount}/${playlistPackage.sources.size}" else "غير محمّلة",
                    color = if (isLoaded) AccentGold else MutedText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(Color(0x33FFFFFF), RoundedCornerShape(50))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
            Text(
                providers.joinToString(" + "),
                color = Silver,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                playlistPackage.description,
                color = MutedText,
                fontSize = 10.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onDownload,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isLoaded) "تحديث الباقة" else "تحميل الباقة", fontWeight = FontWeight.Bold)
                }
                if (isLoaded) {
                    TextButton(onClick = onShowLibrary) {
                        Icon(Icons.Outlined.Tv, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("البث المباشر")
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelLibraryContent(
    title: String,
    subtitle: String,
    channels: List<RSTVChannel>,
    onPlay: (RSTVChannel) -> Unit,
    onToggleFavorite: (RSTVChannel) -> Unit,
    isFavorite: (RSTVChannel) -> Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                if (title.contains("مفضلة")) Icons.Outlined.Favorite else Icons.Outlined.VideoLibrary,
                contentDescription = null,
                tint = AccentRed,
                modifier = Modifier.size(23.dp)
            )
            Text(title, color = SoftWhite, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        }
        Text(subtitle, color = MutedText, fontSize = 12.sp)
        if (channels.isEmpty()) {
            EmptyState("القائمة فارغة", "أضف قنوات إلى المفضلة من صفحة البث المباشر.")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(channels, key = { channelLazyItemKey(it) }) { channel ->
                    ChannelCard(
                        channel = channel,
                        active = false,
                        favorite = isFavorite(channel),
                        onPlay = { onPlay(channel) },
                        onToggleFavorite = { onToggleFavorite(channel) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelCard(
    channel: RSTVChannel,
    active: Boolean,
    favorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var focused by remember(channel.streamUrl) { mutableStateOf(false) }
    val focusScale by animateFloatAsState(
        targetValue = if (focused) 1.035f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "channelCardFocusScale"
    )
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .onFocusChanged { focused = it.isFocused }
            .graphicsLayer {
                scaleX = focusScale
                scaleY = focusScale
            }
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) AccentRed else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
,
        colors = CardDefaults.cardColors(containerColor = if (active || focused) PanelRaised else PanelBlack),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.size(34.dp).background(AccentRed.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Tv, contentDescription = null, tint = AccentRed)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(channel.name, color = SoftWhite, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(channel.group ?: "بدون تصنيف", color = MutedText, fontSize = 10.sp)
                if (channel.sourceNames.isNotEmpty()) {
                    Text(
                        "المصادر: ${channel.sourceNames.joinToString("، ")}",
                        color = Silver,
                        fontSize = 9.sp,
                        maxLines = 2
                    )
                }
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    if (favorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (favorite) "إزالة من المفضلة" else "إضافة إلى المفضلة",
                    tint = if (favorite) AccentRed else MutedText
                )
            }
            TextButton(onClick = onPlay) {
                Icon(
                    if (active) Icons.Outlined.Equalizer else Icons.Outlined.PlayArrow,
                    contentDescription = null,
                    tint = AccentRed,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(if (active) "يعمل" else "تشغيل", color = AccentRed, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CompactChannelCard(channel: RSTVChannel, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = PanelBlack),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Tv, contentDescription = null, tint = AccentRed)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(channel.name, color = SoftWhite, fontWeight = FontWeight.SemiBold)
                Text(channel.group ?: "قناة", color = MutedText, fontSize = 10.sp)
                val sourceLabel = when {
                    channel.sourceIds.any(RemotePlaylistSources::isCommunitySource) -> "مجتمعي • غير رسمي"
                    "nexonic-official-verified" in channel.sourceIds -> "رسمي • مجاني"
                    else -> "مصدر IPTV • راجع المصدر"
                }
                Text(
                    sourceLabel,
                    color = when {
                        channel.sourceIds.any(RemotePlaylistSources::isCommunitySource) -> Color(0xFFFFC36A)
                        "nexonic-official-verified" in channel.sourceIds -> Color(0xFF75D6A5)
                        else -> Silver
                    },
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = AccentRed, modifier = Modifier.size(17.dp))
                Text("متابعة", color = AccentRed, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun GuideContent(
    programmes: List<GuideProgramme>,
    selectedChannel: RSTVChannel?,
    onImportGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val matching = if (selectedChannel?.tvgId.isNullOrBlank()) {
        programmes
    } else {
        programmes.filter { it.channelId == selectedChannel?.tvgId }
    }
    val currentAndUpcoming = matching.filter { it.endMillis > System.currentTimeMillis() }
    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = AccentRed, modifier = Modifier.size(23.dp))
                    Text("دليل البرامج", color = SoftWhite, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                }
                Text("XMLTV • الآن وما سيأتي لاحقاً", color = MutedText, fontSize = 11.sp)
            }
            Button(
                onClick = onImportGuide,
                colors = ButtonDefaults.buttonColors(containerColor = AccentRed)
            ) {
                Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("استيراد XMLTV")
            }
        }
        if (programmes.isEmpty()) {
            EmptyState("لا يوجد دليل برامج بعد", "استورد ملف XMLTV من مزودك. اربط البرامج بالقنوات باستخدام tvg-id.")
        } else if (matching.isEmpty()) {
            EmptyState(
                "لا توجد برامج مرتبطة بهذه القناة",
                "تأكد من تطابق tvg-id في قائمة M3U مع channel id في ملف XMLTV."
            )
        } else if (currentAndUpcoming.isEmpty()) {
            EmptyState("لا توجد برامج حالية أو قادمة", "ملف XMLTV المحمّل لا يحتوي جدولاً مستقبلياً لهذه القناة.")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(currentAndUpcoming.distinctBy { listOf(it.channelId, it.startMillis, it.endMillis, it.title) }, key = { listOf(it.channelId, it.startMillis, it.endMillis, it.title) }) { programme ->
                    ProgrammeCard(programme)
                }
            }
        }
    }
}

@Composable
private fun ProgrammeCard(programme: GuideProgramme) {
    val formatter = remember { SimpleDateFormat("dd/MM  HH:mm", Locale.getDefault()) }
    val start = formatter.format(Date(programme.startMillis))
    val end = formatter.format(Date(programme.endMillis))
    val now = System.currentTimeMillis()
    val programmeState = when {
        now in programme.startMillis until programme.endMillis -> "يعرض الآن"
        programme.startMillis > now -> "لاحقاً"
        else -> "انتهى"
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = PanelBlack),
        shape = RoundedCornerShape(13.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(programme.title, color = SoftWhite, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Icon(
                    when (programmeState) {
                        "يعرض الآن" -> Icons.Outlined.PlayCircle
                        "لاحقاً" -> Icons.Outlined.Schedule
                        else -> Icons.Outlined.CheckCircle
                    },
                    contentDescription = programmeState,
                    tint = if (programmeState == "يعرض الآن") AccentRed else Silver,
                    modifier = Modifier.size(16.dp)
                )
                Text(programmeState, color = if (programmeState == "يعرض الآن") AccentRed else Silver, fontSize = 10.sp)
            }
            Text("$start  —  $end  •  ${programme.channelId}", color = MutedText, fontSize = 11.sp)
            programme.description?.let {
                Text(it, color = MutedText, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun SettingsContent(
    onAdminRequest: () -> Unit,
    onOpenSources: () -> Unit,
    status: String,
    backgroundRes: Int,
    onSelectBackground: (Int) -> Unit,
    onImportPlaylist: () -> Unit,
    onImportGuide: () -> Unit,
    onClear: (ClearAction) -> Unit,
    keepPlaybackInBackground: Boolean,
    onToggleBackgroundPlayback: () -> Unit,
    uiSoundsEnabled: Boolean,
    uiSoundVolume: Float,
    onToggleUiSounds: () -> Unit,
    onUiSoundVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            var titleTaps by remember { mutableIntStateOf(0) }
            var lastTitleTapMs by remember { mutableLongStateOf(0L) }
            Text(
                "الإعدادات",
                color = AccentGold,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                // Hidden entry: seven taps on the title within a few seconds (owner only).
                modifier = Modifier.clickable {
                    val now = System.currentTimeMillis()
                    titleTaps = if (now - lastTitleTapMs > 3_000L) 1 else titleTaps + 1
                    lastTitleTapMs = now
                    if (titleTaps >= 7) {
                        titleTaps = 0
                        onAdminRequest()
                    }
                }
            )
            Text("إدارة مكتبتك المحلية وتجربة التشغيل", color = MutedText, fontSize = 12.sp)
        }
        item {
            OutlinedButton(
                onClick = onOpenSources,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, AccentGold),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold)
            ) {
                Icon(Icons.Outlined.CloudDownload, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("مصادر IPTV", fontWeight = FontWeight.Bold)
            }
        }
        item {
            SettingsAction(
                "تشغيل القنوات في الخلفية",
                if (keepPlaybackInBackground) "مفعّل: يستمر البث عند إغلاق التطبيق من قائمة التطبيقات الأخيرة." else "متوقف: يتوقف البث عند إغلاق التطبيق نهائياً. الانتقال إلى تطبيق آخر لا يوقفه.",
                onToggleBackgroundPlayback
            )
        }
        item {
            SettingsAction(
                "المؤثرات الصوتية للواجهة",
                if (uiSoundsEnabled) "مفعّلة • مستوى الصوت ${(uiSoundVolume * 100).toInt()}٪" else "متوقفة افتراضياً • يمكنك تفعيل أصوات الاختيار والتنبيهات من هنا",
                onToggleUiSounds
            )
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PanelBlack),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("مستوى صوت المؤثرات", color = SoftWhite, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text("${(uiSoundVolume * 100).toInt()}٪", color = AccentGold, fontSize = 12.sp)
                    }
                    Slider(
                        value = uiSoundVolume,
                        onValueChange = onUiSoundVolumeChange,
                        valueRange = 0f..1f,
                        enabled = uiSoundsEnabled
                    )
                    Text("هذا الخيار يتحكم بأصوات الواجهة فقط، ولا يغيّر مستوى صوت القنوات أو الفيديو.", color = MutedText, fontSize = 11.sp)
                }
            }
        }
        item {
            Text("خلفية التطبيق", color = SoftWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text("اختر الخلفية التي تظهر خلف القوائم. يتم حفظ اختيارك على الجهاز.", color = MutedText, fontSize = 11.sp)
        }
        item {
            SettingsAction("الموجات الملكية الزرقاء والذهبية", if (backgroundRes == R.drawable.sinjar_bg_royal_waves) "الخلفية الحالية" else "تطبيق الخلفية", { onSelectBackground(R.drawable.sinjar_bg_royal_waves) })
        }
        item {
            SettingsAction("المدينة السينمائية الليلية", if (backgroundRes == R.drawable.sinjar_bg_night_city) "الخلفية الحالية" else "تطبيق الخلفية", { onSelectBackground(R.drawable.sinjar_bg_night_city) })
        }
        item {
            SettingsAction("الجبال والبحيرة", if (backgroundRes == R.drawable.sinjar_bg_mountain_lake) "الخلفية الحالية" else "تطبيق الخلفية", { onSelectBackground(R.drawable.sinjar_bg_mountain_lake) })
        }
        item {
            SettingsAction("الطبيعة الذهبية السينمائية", if (backgroundRes == R.drawable.sinjar_bg_golden_nature) "الخلفية الحالية" else "تطبيق الخلفية", { onSelectBackground(R.drawable.sinjar_bg_golden_nature) })
        }
        item {
            Text("أدوات القائمة والبيانات", color = SoftWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsTile("استيراد / استبدال قائمة M3U", "حفظ القائمة داخل مساحة التطبيق", Icons.Outlined.CloudDownload, onImportPlaylist, Modifier.weight(1f))
                    SettingsTile("استيراد دليل XMLTV", "ربط جدول البرامج بمعرّفات القنوات", Icons.Outlined.CalendarToday, onImportGuide, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsTile("حذف القائمة المحفوظة", "لا يؤثر على ملفاتك الأصلية", Icons.Outlined.Delete, { onClear(ClearAction.PLAYLIST) }, Modifier.weight(1f))
                    SettingsTile("مسح المفضلة", "إزالة القنوات المحفوظة كمفضلة", Icons.Outlined.Favorite, { onClear(ClearAction.FAVORITES) }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsTile("مسح سجل المشاهدة", "حذف سجل آخر القنوات التي شغّلتها", Icons.Outlined.History, { onClear(ClearAction.HISTORY) }, Modifier.weight(1f))
                }
            }
        }
        item {
            SettingsAction("مسح مكتبة مصادر IPTV", "حذف النسخ المجمّعة فقط مع إبقاء قائمة المستخدم والمفضلة", { onClear(ClearAction.SOURCE_LIBRARY) })
        }
        item {
            var aboutOpen by remember { mutableStateOf(false) }
            Card(
                modifier = Modifier.fillMaxWidth().clickable { aboutOpen = !aboutOpen },
                colors = CardDefaults.cardColors(containerColor = PanelBlack),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Info, null, tint = AccentGold, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("نبذة عن التطبيق", color = SoftWhite, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Icon(
                            if (aboutOpen) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            null,
                            tint = Silver.copy(alpha = 0.75f)
                        )
                    }
                    if (aboutOpen) {
                        Text(
                            "RS TV (Sinjar TV Show) تطبيق لمشاهدة القنوات المباشرة من قوائم IPTV وأدلة البرامج (XMLTV). يحتوي على مكتبة قنوات مرتبة حسب الدول والتصنيفات، وقائمة مفضلة، وسجل مشاهدة، وبحث سريع، ودليل برامج، وخلفيات قابلة للتغيير. يعمل محلياً على جهازك، ويفحص روابط البث للتأكد من عملها. المصادر المجتمعية غير رسمية، ولا يعني فحص الرابط موافقة جهة البث أو ثبوت حقوق إعادة التوزيع.",
                            color = MutedText,
                            fontSize = 11.sp
                        )
                        Text("المطوّر: رامي الأحمد", color = AccentGold, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PanelBlack),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("حالة التطبيق", color = SoftWhite, fontWeight = FontWeight.Bold)
                    Text(status, color = MutedText, fontSize = 11.sp)
                    Text("أمان الروابط: HTTPS فقط", color = Silver, fontSize = 11.sp)
                    Text("التخزين: محلي على هذا الجهاز", color = Silver, fontSize = 11.sp)
                }
            }
        }
        item {
            Text("RS TV • Sinjar TV Show", color = MutedText, fontSize = 11.sp)
        }
    }
}

/** Square tile used in the two-column settings grid. Same action as [SettingsAction]. */
@Composable
private fun SettingsTile(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .border(1.dp, AccentGold.copy(alpha = 0.22f), RoundedCornerShape(15.dp))
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = PanelBlack),
        shape = RoundedCornerShape(15.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.End
        ) {
            Box(
                modifier = Modifier.size(38.dp).background(PanelRaised, RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = AccentGold, modifier = Modifier.size(21.dp))
            }
            Text(title, color = SoftWhite, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(description, color = MutedText, fontSize = 10.sp)
        }
    }
}


@Composable
private fun SettingsAction(title: String, description: String, onClick: () -> Unit) {
    val actionIcon = when {
        title.contains("تشغيل") -> Icons.Outlined.Tv
        title.contains("خلفية") || title.contains("الموجات") || title.contains("المدينة") ||
            title.contains("الجبال") || title.contains("الطبيعة") -> Icons.Outlined.Image
        title.contains("قائمة") || title.contains("مصادر") -> Icons.Outlined.CloudDownload
        title.contains("دليل") -> Icons.Outlined.CalendarToday
        title.contains("مفضلة") -> Icons.Outlined.Favorite
        title.contains("سجل") -> Icons.Outlined.History
        title.contains("حذف") || title.contains("مسح") -> Icons.Outlined.Delete
        title.contains("فيلم") || title.contains("فيديو") -> Icons.Outlined.VideoLibrary
        else -> Icons.Outlined.Settings
    }
    Card(
        modifier = Modifier.fillMaxWidth()
            .border(1.dp, Silver.copy(alpha = 0.10f), RoundedCornerShape(15.dp))
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = PanelBlack),
        shape = RoundedCornerShape(15.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(42.dp)
                    .background(PanelRaised, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(actionIcon, contentDescription = null, tint = AccentRed, modifier = Modifier.size(23.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = SoftWhite, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(description, color = MutedText, fontSize = 10.sp)
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = "فتح الإعداد", tint = Silver.copy(alpha = 0.75f), modifier = Modifier.size(19.dp))
        }
    }
}

@Composable
private fun EmptyState(title: String, description: String) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Outlined.Tv, contentDescription = null, tint = AccentRed, modifier = Modifier.size(38.dp))
            Text(title, color = SoftWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(description, color = MutedText, fontSize = 12.sp)
        }
    }
}

private fun readBoundedDocument(context: Context, uri: Uri): String {
    val maxBytes = 15 * 1024 * 1024
    val output = ByteArrayOutputStream()
    val input = context.contentResolver.openInputStream(uri)
        ?: throw IllegalStateException("تعذر فتح الملف المحدد")
    input.use { stream ->
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val count = stream.read(buffer)
            if (count < 0) break
            total += count
            require(total <= maxBytes) { "حجم الملف أكبر من 15 ميغابايت" }
            output.write(buffer, 0, count)
        }
    }
    return output.toByteArray().toString(Charsets.UTF_8)
}


private val AdminCardColor = Color(0xFF161B26)
private val AdminAccent = Color(0xFF22C5E6)
private val AdminOn = Color(0xFF2BC48A)

@Composable
private fun RamiCloudAdminContent(
    adminSessionToken: String,
    onClose: () -> Unit,
    onCloudCatalogChanged: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val channels = remember { mutableStateListOf<RamiTvAdminChannel>() }
    var selected by remember { mutableStateOf<RamiTvAdminChannel?>(null) }
    var section by remember { mutableStateOf("overview") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("جارٍ تحميل القنوات…") }
    var newName by remember { mutableStateOf("") }
    var channelName by remember { mutableStateOf("") }
    var logoUrl by remember { mutableStateOf("") }
    var logoSize by remember { mutableIntStateOf(96) }
    var logoPosition by remember { mutableStateOf("top_right") }
    var logoAnimation by remember { mutableStateOf("none") }
    var tickerBackground by remember { mutableStateOf("black") }
    var tickerShape by remember { mutableStateOf("rounded") }
    var tickerText by remember { mutableStateOf("") }
    var tickerSize by remember { mutableIntStateOf(14) }
    var tickerEnabled by remember { mutableStateOf(true) }
    var liveTagEnabled by remember { mutableStateOf(true) }
    var liveTagMode by remember { mutableStateOf("live") }
    var clockEnabled by remember { mutableStateOf(true) }
    var clockBackground by remember { mutableStateOf("black") }
    var clockTextColor by remember { mutableStateOf("white") }
    var clockShape by remember { mutableStateOf("rounded") }
    var clockTextSize by remember { mutableIntStateOf(13) }
    var mediaUrl by remember { mutableStateOf("") }
    var mediaDuration by remember { mutableStateOf("21600") }
    var scheduleTime by remember { mutableStateOf("10:00") }
    var scheduleVideo by remember { mutableStateOf("0") }
    var scheduleDays by remember { mutableStateOf("0,1,2,3,4,5,6") }
    var scheduleMenuExpanded by remember { mutableStateOf(false) }
    var videos by remember { mutableStateOf<List<RamiTvCloudVideo>>(emptyList()) }
    var editingVideoIndex by remember { mutableIntStateOf(-1) }
    var editingVideoUrl by remember { mutableStateOf("") }
    var editingVideoDuration by remember { mutableStateOf("") }

    suspend fun refreshChannels() {
        runCatching { withContext(Dispatchers.IO) { RamiTvCloudCatalog.loadAdminChannels(adminSessionToken) } }
            .onSuccess { loaded ->
                channels.clear()
                channels.addAll(loaded)
                selected = selected?.let { old -> loaded.firstOrNull { it.channel == old.channel } }
                status = "تم تحميل ${loaded.size} قناة من الخادم."
            }.onFailure { status = it.message ?: "تعذر تحميل القنوات" }
    }

    fun openChannel(channel: RamiTvAdminChannel) {
        selected = channel
        section = "overview"
        channelName = channel.name
        logoUrl = channel.logoUrl.orEmpty()
        logoSize = channel.logoSizeDp
        logoPosition = channel.logoPosition
        logoAnimation = channel.logoAnimation
        tickerBackground = channel.tickerBackground
        tickerShape = channel.tickerShape
        tickerText = channel.tickerText
        tickerSize = channel.tickerTextSizeSp
        tickerEnabled = channel.tickerEnabled
        liveTagEnabled = channel.liveTagEnabled
        liveTagMode = channel.liveTagMode
        clockEnabled = channel.clockEnabled
        clockBackground = channel.clockBackground
        clockTextColor = channel.clockTextColor
        clockShape = channel.clockShape
        clockTextSize = channel.clockTextSizeSp
        scheduleTime = channel.schedule.firstOrNull()?.startTime ?: "10:00"
        scheduleVideo = (channel.schedule.firstOrNull()?.videoIndex ?: 0).toString()
        scheduleDays = channel.schedule.firstOrNull()?.weekdays?.joinToString(",") ?: "0,1,2,3,4,5,6"
        videos = emptyList()
        editingVideoIndex = -1
        if (channel.channelType == "video") {
            busy = true
            scope.launch {
                runCatching { withContext(Dispatchers.IO) { RamiTvCloudCatalog.loadAdminVideos(adminSessionToken, channel.channel) } }
                    .onSuccess { videos = it }
                    .onFailure { status = it.message ?: "تعذر تحميل فيديوهات القناة" }
                busy = false
            }
        }
    }

    val cloudLogoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val channelId = selected?.channel
            if (channelId == null) {
                status = "اختر قناة أولاً لرفع شعارها."
            } else {
                busy = true
                scope.launch {
                    runCatching {
                        withContext(Dispatchers.IO) {
                            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                            require(bounds.outWidth > 0 && bounds.outHeight > 0) { "ملف الصورة غير صالح" }
                            var sample = 1
                            while (maxOf(bounds.outWidth / sample, bounds.outHeight / sample) > 1024) sample *= 2
                            val source = context.contentResolver.openInputStream(uri)?.use {
                                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
                            } ?: throw IllegalStateException("تعذر قراءة الصورة")
                            val scale = minOf(1f, 512f / maxOf(source.width, source.height).toFloat())
                            val bitmap = if (scale < 1f) android.graphics.Bitmap.createScaledBitmap(
                                source, (source.width * scale).toInt().coerceAtLeast(1),
                                (source.height * scale).toInt().coerceAtLeast(1), true
                            ) else source
                            val bytes = try {
                                ByteArrayOutputStream().use { out ->
                                    bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, out)
                                    out.toByteArray()
                                }
                            } finally {
                                if (bitmap !== source) bitmap.recycle()
                                source.recycle()
                            }
                            require(bytes.size <= 350 * 1024) { "حجم الشعار بعد الضغط أكبر من 350KB" }
                            RamiTvCloudCatalog.uploadChannelLogo(
                                adminSessionToken, channelId, "image/jpeg",
                                Base64.encodeToString(bytes, Base64.NO_WRAP)
                            )
                        }
                    }.onSuccess {
                        logoUrl = "https://ramitv.taimd359.workers.dev/logo/$channelId"
                        status = "تم رفع شعار القناة $channelId."
                        refreshChannels()
                        onCloudCatalogChanged()
                    }.onFailure { status = it.message ?: "تعذر رفع الشعار" }
                    busy = false
                }
            }
        }
    }

    LaunchedEffect(adminSessionToken) { refreshChannels() }

    Column(Modifier.fillMaxSize().background(ScreenBlack).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(Modifier.fillMaxWidth().border(1.dp, AccentRed.copy(alpha = .4f), RoundedCornerShape(18.dp)),
            colors = CardDefaults.cardColors(containerColor = AdminCardColor)) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Tv, null, tint = AccentRed, modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("مركز إدارة RAMI TV", color = SoftWhite, fontSize = 19.sp, fontWeight = FontWeight.Black)
                    Text("كل قناة في صفحة مستقلة وإعداداتها محفوظة منفردة", color = MutedText, fontSize = 10.sp)
                }
                IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, "إغلاق", tint = AccentRed) }
            }
        }
        if (selected == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(newName, { newName = it.take(80) }, label = { Text("اسم القناة") }, modifier = Modifier.weight(1f), singleLine = true)
                Button(enabled = !busy, onClick = {
                    busy = true
                    scope.launch {
                        runCatching { withContext(Dispatchers.IO) { RamiTvCloudCatalog.createChannel(adminSessionToken, newName.ifBlank { null }, "video") } }
                            .onSuccess { id -> status = "تم إنشاء القناة $id وهي مخفية حتى النشر."; newName = ""; refreshChannels() }
                            .onFailure { status = it.message ?: "تعذر إنشاء القناة" }
                        busy = false
                    }
                }) { Icon(Icons.Outlined.Add, null); Text("إنشاء") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = !busy, onClick = {
                    busy = true
                    scope.launch {
                        runCatching { withContext(Dispatchers.IO) { RamiTvCloudCatalog.createChannel(adminSessionToken, "قناة المشاهد الإعلانية", "ad_scene") } }
                            .onSuccess { status = "تم إنشاء قناة المشاهد الإعلانية $it."; refreshChannels() }
                            .onFailure { status = it.message ?: "تعذر إنشاء قناة الإعلانات" }
                        busy = false
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = PanelRaised)) {
                    Icon(Icons.Outlined.Image, null); Text("إنشاء قناة إعلانية")
                }
                TextButton(enabled = !busy, onClick = {
                    busy = true
                    scope.launch { refreshChannels(); busy = false }
                }) { Icon(Icons.Outlined.CloudDownload, null); Text("تحديث") }
            }
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(channels.distinctBy { it.channel }, key = { it.channel }) { item ->
                    Card(Modifier.fillMaxWidth().clickable { openChannel(item) }, colors = CardDefaults.cardColors(containerColor = AdminCardColor)) {
                        Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(34.dp).background(AdminAccent.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${item.channel}", color = AdminAccent, fontWeight = FontWeight.Black, fontSize = 13.sp)
                            }
                            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                Text(item.name.ifBlank { "RAMI TV ${item.channel}" }, color = SoftWhite, fontWeight = FontWeight.Bold)
                                Text("قناة ${item.channel} • ${if (item.channelType == "ad_scene") "${item.sceneCount} مشهد" else "${item.videoCount} فيديو"}", color = MutedText, fontSize = 10.sp)
                            }
                            Text(
                                if (item.enabled) "منشورة" else "مخفية",
                                color = if (item.enabled) AdminOn else MutedText,
                                fontSize = 10.sp,
                                modifier = Modifier
                                    .background((if (item.enabled) AdminOn else MutedText).copy(alpha = 0.14f), RoundedCornerShape(50))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                            Icon(Icons.Outlined.ChevronRight, null, tint = AdminAccent)
                        }
                    }
                }
            }
        } else {
            val channel = selected!!
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = {
                    selected = null
                    busy = true
                    scope.launch { refreshChannels(); busy = false }
                }) { Icon(Icons.Outlined.ChevronRight, null); Text("القنوات") }
                Column(Modifier.weight(1f)) {
                    Text(channel.name, color = SoftWhite, fontWeight = FontWeight.Bold)
                    Text("القناة ${channel.channel}", color = MutedText, fontSize = 10.sp)
                }
                Text(if (channel.enabled) "منشورة" else "مخفية", color = if (channel.enabled) Color(0xFF80CFA0) else MutedText, fontSize = 10.sp)
            }
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("أقسام إعدادات القناة", color = Silver, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        val sectionRows = listOf(
                            listOf("overview" to "نظرة عامة", "publish" to "التفعيل والنشر"),
                            listOf("videos" to "الفيديوهات", "scenes" to "المشاهد الإعلانية"),
                            listOf("identity" to "الهوية والشعار", "ticker" to "الشريط الإخباري"),
                            listOf("clock" to "الساعة والمعاينة"),
                            listOf("schedule" to "جدول البرامج")
                        )
                        sectionRows.forEach { rowSections ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                rowSections.forEach { (key, title) ->
                                    Button(
                                        onClick = { section = key },
                                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (section == key) AdminAccent else AdminCardColor,
                                            contentColor = if (section == key) ScreenBlack else SoftWhite
                                        )
                                    ) {
                                        Text(title, fontSize = 11.sp, fontWeight = if (section == key) FontWeight.Bold else FontWeight.Medium)
                                    }
                                }
                                if (rowSections.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
                item {
                    when (section) {
                        "overview" -> Card(colors = CardDefaults.cardColors(containerColor = AdminCardColor)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text("ملخص القناة", color = SoftWhite, fontWeight = FontWeight.Bold)
                                Text("عدد الفيديوهات: ${channel.videoCount} • عدد المشاهد: ${channel.sceneCount}", color = MutedText)
                                Text("كل عملية حفظ أدناه تخص هذه القناة فقط. القناة لا تظهر قبل النشر اليدوي.", color = Silver, fontSize = 11.sp)
                            }
                        }
                        "videos" -> Card(colors = CardDefaults.cardColors(containerColor = AdminCardColor)) {
                            Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("الفيديوهات والبث", color = SoftWhite, fontWeight = FontWeight.Bold)
                                OutlinedTextField(mediaUrl, { mediaUrl = it.take(2048) }, label = { Text("رابط HTTPS للفيديو") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                OutlinedTextField(mediaDuration, { mediaDuration = it.filter { c -> c.isDigit() || c == '.' }.take(10) }, label = { Text("المدة بالثواني") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                Button(enabled = !busy && channel.channelType == "video" && mediaUrl.startsWith("https://") && (mediaDuration.toDoubleOrNull() ?: 0.0) > 0, onClick = {
                                    busy = true
                                    scope.launch {
                                        runCatching { withContext(Dispatchers.IO) { RamiTvCloudCatalog.appendVideo(adminSessionToken, channel.channel, mediaUrl.trim(), mediaDuration.toDouble()) } }
                                            .onSuccess { status = it; mediaUrl = ""; videos = withContext(Dispatchers.IO) { RamiTvCloudCatalog.loadAdminVideos(adminSessionToken, channel.channel) }; refreshChannels() }
                                            .onFailure { status = it.message ?: "تعذرت إضافة الفيديو" }
                                        busy = false
                                    }
                                }) { Icon(Icons.Outlined.Add, null); Text("إضافة الفيديو") }
                                if (editingVideoIndex >= 0) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("تعديل الفيديو ${editingVideoIndex + 1}", color = Silver, fontWeight = FontWeight.Bold)
                                        OutlinedTextField(editingVideoUrl, { editingVideoUrl = it.take(2048) }, label = { Text("رابط الفيديو HTTPS") }, modifier = Modifier.fillMaxWidth())
                                        OutlinedTextField(editingVideoDuration, { editingVideoDuration = it.filter { c -> c.isDigit() || c == '.' }.take(10) }, label = { Text("المدة بالثواني") }, modifier = Modifier.fillMaxWidth())
                                        Row {
                                            Button(enabled = !busy && editingVideoIndex in videos.indices && editingVideoUrl.startsWith("https://") && (editingVideoDuration.toDoubleOrNull() ?: 0.0) > 0, onClick = {
                                                busy = true
                                                scope.launch {
                                                    runCatching { withContext(Dispatchers.IO) {
                                                        RamiTvCloudCatalog.updateAdminVideo(adminSessionToken, channel.channel, editingVideoIndex, editingVideoUrl.trim(), editingVideoDuration.toDouble())
                                                    } }.onSuccess {
                                                        videos = withContext(Dispatchers.IO) { RamiTvCloudCatalog.loadAdminVideos(adminSessionToken, channel.channel) }
                                                        status = it
                                                        editingVideoIndex = -1
                                                    }.onFailure { status = it.message ?: "تعذر تعديل الفيديو" }
                                                    busy = false
                                                }
                                            }) { Icon(Icons.Outlined.Save, null); Text("حفظ التعديل") }
                                            TextButton(onClick = { editingVideoIndex = -1 }) { Text("إلغاء") }
                                        }
                                    }
                                }
                                videos.forEachIndexed { index, video ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.PlayCircle, null, tint = AccentRed)
                                        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                                            Text(video.title.ifBlank { "فيديو ${index + 1}" }, color = SoftWhite, fontSize = 11.sp)
                                            Text("${video.durationSeconds.toLong()} ثانية • ${video.type}", color = MutedText, fontSize = 10.sp)
                                        }
                                        TextButton(enabled = !busy && index > 0, onClick = {
                                            busy = true
                                            scope.launch {
                                                runCatching { withContext(Dispatchers.IO) {
                                                    val order = videos.indices.toMutableList().apply { add(index - 1, removeAt(index)) }
                                                    RamiTvCloudCatalog.reorderAdminVideos(adminSessionToken, channel.channel, order)
                                                } }.onSuccess {
                                                    videos = withContext(Dispatchers.IO) { RamiTvCloudCatalog.loadAdminVideos(adminSessionToken, channel.channel) }
                                                    status = "تم تقديم الفيديو في ترتيب القناة."
                                                    refreshChannels()
                                                }.onFailure { status = it.message ?: "تعذر تغيير الترتيب" }
                                                busy = false
                                            }
                                        }) { Text("↑") }
                                        TextButton(enabled = !busy && index < videos.lastIndex, onClick = {
                                            busy = true
                                            scope.launch {
                                                runCatching { withContext(Dispatchers.IO) {
                                                    val order = videos.indices.toMutableList().apply { add(index + 1, removeAt(index)) }
                                                    RamiTvCloudCatalog.reorderAdminVideos(adminSessionToken, channel.channel, order)
                                                } }.onSuccess {
                                                    videos = withContext(Dispatchers.IO) { RamiTvCloudCatalog.loadAdminVideos(adminSessionToken, channel.channel) }
                                                    status = "تم تأخير الفيديو في ترتيب القناة."
                                                    refreshChannels()
                                                }.onFailure { status = it.message ?: "تعذر تغيير الترتيب" }
                                                busy = false
                                            }
                                        }) { Text("↓") }
                                        IconButton(enabled = !busy, onClick = {
                                            editingVideoIndex = index
                                            editingVideoUrl = video.url
                                            editingVideoDuration = video.durationSeconds.toString()
                                        }) { Icon(Icons.Outlined.Edit, "تعديل الفيديو", tint = Silver) }
                                        IconButton(enabled = !busy, onClick = {
                                            busy = true
                                            scope.launch {
                                                runCatching { withContext(Dispatchers.IO) { RamiTvCloudCatalog.removeAdminVideo(adminSessionToken, channel.channel, index) } }
                                                    .onSuccess { status = it; videos = withContext(Dispatchers.IO) { RamiTvCloudCatalog.loadAdminVideos(adminSessionToken, channel.channel) }; refreshChannels() }
                                                    .onFailure { status = it.message ?: "تعذر حذف الفيديو" }
                                                busy = false
                                            }
                                        }) { Icon(Icons.Outlined.Delete, "حذف", tint = AccentRed) }
                                    }
                                }
                            }
                        }
                        "identity" -> Card(colors = CardDefaults.cardColors(containerColor = AdminCardColor)) {
                            Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("١. اسم القناة والشعار", color = SoftWhite, fontWeight = FontWeight.Bold)
                                OutlinedTextField(channelName, { channelName = it.take(80) }, label = { Text("اسم القناة") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(logoUrl, { logoUrl = it.take(2048) }, label = { Text("رابط الشعار HTTPS") }, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(enabled = !busy, onClick = { cloudLogoPicker.launch(arrayOf("image/*")) }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Outlined.UploadFile, null); Text("رفع شعار")
                                    }
                                    TextButton(enabled = !busy && logoUrl.isNotBlank(), onClick = {
                                        busy = true
                                        scope.launch {
                                            runCatching { withContext(Dispatchers.IO) { RamiTvCloudCatalog.removeChannelLogo(adminSessionToken, channel.channel) } }
                                                .onSuccess { logoUrl = ""; status = it; refreshChannels(); onCloudCatalogChanged() }
                                                .onFailure { status = it.message ?: "تعذر إزالة الشعار" }
                                            busy = false
                                        }
                                    }) { Icon(Icons.Outlined.Delete, null); Text("إزالة") }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (liveTagEnabled) "شارة مباشر ظاهرة" else "شارة مباشر مخفية", color = if (liveTagEnabled) Color(0xFF80CFA0) else MutedText, modifier = Modifier.weight(1f))
                                    Button(onClick = { liveTagEnabled = !liveTagEnabled }, colors = ButtonDefaults.buttonColors(containerColor = if (liveTagEnabled) AccentRed else PanelRaised)) { Text(if (liveTagEnabled) "إخفاء" else "إظهار") }
                                    TextButton(onClick = { liveTagMode = if (liveTagMode == "rerun") "live" else "rerun" }) { Text(if (liveTagMode == "rerun") "النص: إعادة" else "النص: مباشر", color = Silver) }
                                }
                                Text("٢. معاينة الشعار والحركة", color = SoftWhite, fontWeight = FontWeight.Bold)
                                val previewPhase = rememberLogoMotionPhase(normalizeLogoMotion(logoAnimation))
                                Box(
                                    Modifier.fillMaxWidth().height(132.dp)
                                        .background(ScreenBlack, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (logoUrl.isNotBlank()) {
                                        AndroidView(
                                            factory = { viewContext -> ImageView(viewContext).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
                                            update = { imageView ->
                                                if (imageView.tag != logoUrl) {
                                                    imageView.tag = logoUrl
                                                    if (logoUrl.isBlank()) {
                                                        Glide.with(context).clear(imageView)
                                                        imageView.setImageDrawable(null)
                                                    } else {
                                                        loadRamiLogoInto(context, logoUrl, imageView)
                                                    }
                                                }
                                            },
                                            modifier = Modifier.size((logoSize * 0.52f).dp.coerceIn(48.dp, 96.dp))
                                                .channelLogoMotion(normalizeLogoMotion(logoAnimation), previewPhase)
                                        )
                                    } else {
                                        Column(
                                            Modifier.channelLogoMotion(normalizeLogoMotion(logoAnimation), previewPhase),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(Icons.Outlined.Tv, null, tint = AccentRed, modifier = Modifier.size(42.dp))
                                            Text("شعار القناة", color = Silver, fontSize = 11.sp)
                                        }
                                    }
                                }
                                Text(
                                    "الحركة المختارة: " + (RAMI_LOGO_MOTION_LABELS[normalizeLogoMotion(logoAnimation)] ?: "بدون"),
                                    color = MutedText, fontSize = 11.sp
                                )
                                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    RAMI_LOGO_MOTION_LABELS.forEach { (value, label) ->
                                        TextButton(onClick = { logoAnimation = value }) {
                                            Text(if (logoAnimation == value) "● $label" else label, color = if (logoAnimation == value) AccentRed else Silver)
                                        }
                                    }
                                }
                                Text("٣. حجم الشعار: ${(logoSize * 100 / 180).coerceIn(25, 100)}%  •  ${logoSize}dp", color = SoftWhite, fontWeight = FontWeight.SemiBold)
                                Slider(
                                    value = logoSize.toFloat(),
                                    onValueChange = { logoSize = it.toInt().coerceIn(48, if (logoPosition == "above_clock") 72 else 180) },
                                    valueRange = 48f..(if (logoPosition == "above_clock") 72f else 180f),
                                    enabled = !busy
                                )
                                Text("٤. موضع ظهور الشعار", color = SoftWhite, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    listOf("top_right" to "أعلى اليمين", "top_left" to "أعلى اليسار", "above_clock" to "فوق الساعة").forEach { (value, label) ->
                                        Button(
                                            onClick = {
                                                logoPosition = value
                                                if (value == "above_clock") logoSize = logoSize.coerceAtMost(72)
                                            },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (logoPosition == value) AccentRed else PanelRaised,
                                                contentColor = if (logoPosition == value) ScreenBlack else SoftWhite
                                            )
                                        ) { Text(label, fontSize = 9.sp) }
                                    }
                                }
                                Button(enabled = !busy, onClick = {
                                    busy = true
                                    scope.launch {
                                        runCatching { withContext(Dispatchers.IO) {
                                            RamiTvCloudCatalog.saveChannelName(adminSessionToken, channel.channel, channelName)
                                            RamiTvCloudCatalog.saveLogoSettings(
                                                adminSessionToken, channel.channel,
                                                logoUrl.takeIf { it.isNotBlank() }, logoSize, logoPosition, logoAnimation
                                            )
                                        } }.onSuccess {
                                            status = "تم حفظ اسم القناة والشعار والحجم والموضع والحركة."
                                            refreshChannels()
                                            onCloudCatalogChanged()
                                        }.onFailure { status = it.message ?: "تعذر حفظ الهوية" }
                                        busy = false
                                    }
                                }, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Outlined.Save, null); Spacer(Modifier.width(6.dp)); Text("حفظ إعدادات الهوية")
                                }
                            }
                        }
                        "ticker" -> Card(colors = CardDefaults.cardColors(containerColor = AdminCardColor)) {
                            Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                Text("١. حالة الشريط الإخباري", color = SoftWhite, fontWeight = FontWeight.Bold)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (tickerEnabled) "الشريط يعمل" else "الشريط متوقف", color = if (tickerEnabled) Color(0xFF80CFA0) else MutedText, modifier = Modifier.weight(1f))
                                    Button(onClick = { tickerEnabled = !tickerEnabled }, colors = ButtonDefaults.buttonColors(containerColor = if (tickerEnabled) AccentRed else PanelRaised)) {
                                        Text(if (tickerEnabled) "إيقاف الشريط" else "تشغيل الشريط")
                                    }
                                }
                                Text("٢. نص الشريط", color = SoftWhite, fontWeight = FontWeight.Bold)
                                OutlinedTextField(tickerText, { tickerText = it.take(1000) }, label = { Text("اكتب الخبر أو الرسالة") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                                Text("٣. معاينة الشكل النهائي", color = SoftWhite, fontWeight = FontWeight.Bold)
                                RamiBroadcastTicker(
                                    text = if (tickerEnabled) tickerText.ifBlank { "معاينة الشريط الإخباري" } else "الشريط متوقف حالياً",
                                    background = tickerBackground,
                                    shape = tickerShape,
                                    textSizeSp = tickerSize,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                                )
                                Text("٤. لون الشريط", color = SoftWhite, fontWeight = FontWeight.Bold)
                                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    listOf("black" to "أسود", "red" to "أحمر", "blue" to "أزرق", "green" to "أخضر", "gold" to "ذهبي", "purple" to "بنفسجي").forEach { (value, label) ->
                                        TextButton(onClick = { tickerBackground = value }) {
                                            Text(if (tickerBackground == value) "● $label" else label, color = if (tickerBackground == value) AccentRed else Silver, fontSize = 10.sp)
                                        }
                                    }
                                }
                                Text("٥. شكل الشريط", color = SoftWhite, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("square" to "مستطيل", "rounded" to "حواف دائرية", "pill" to "كبسولة").forEach { (value, label) ->
                                        TextButton(onClick = { tickerShape = value }) {
                                            Text(if (tickerShape == value) "● $label" else label, color = if (tickerShape == value) AccentRed else Silver, fontSize = 10.sp)
                                        }
                                    }
                                }
                                Text("٦. حجم الخط: ${tickerSize}sp", color = SoftWhite, fontWeight = FontWeight.Bold)
                                Slider(value = tickerSize.toFloat(), onValueChange = { tickerSize = it.toInt().coerceIn(10, 28) }, valueRange = 10f..28f, enabled = !busy)
                                Button(enabled = !busy, onClick = {
                                    busy = true
                                    scope.launch {
                                        runCatching { withContext(Dispatchers.IO) {
                                            RamiTvCloudCatalog.saveBroadcastSettings(adminSessionToken, channel.channel, channel.schedule, logoAnimation, tickerBackground, tickerShape, tickerText, tickerSize, tickerEnabled, liveTagEnabled, liveTagMode)
                                        } }.onSuccess {
                                            status = "تم حفظ الشريط ولونه وشكله وحجم خطه."
                                            refreshChannels()
                                            onCloudCatalogChanged()
                                        }.onFailure { status = it.message ?: "تعذر حفظ الشريط" }
                                        busy = false
                                    }
                                }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Save, null); Spacer(Modifier.width(6.dp)); Text("حفظ إعدادات الشريط") }
                            }
                        }
                        "clock" -> Card(colors = CardDefaults.cardColors(containerColor = AdminCardColor)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("ساعة دمشق على شاشة البث", color = SoftWhite, fontWeight = FontWeight.Bold)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (clockEnabled) "الساعة ظاهرة للمشاهدين" else "الساعة مخفية", color = if (clockEnabled) Color(0xFF80CFA0) else MutedText, modifier = Modifier.weight(1f))
                                    Button(onClick = { clockEnabled = !clockEnabled }, enabled = !busy,
                                        colors = ButtonDefaults.buttonColors(containerColor = if (clockEnabled) AccentRed else PanelRaised)) {
                                        Text(if (clockEnabled) "إخفاء الساعة" else "إظهار الساعة")
                                    }
                                }
                                Text("خلفية الساعة", color = SoftWhite, fontWeight = FontWeight.Bold)
                                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf("black" to "أسود", "gold" to "ذهبي", "blue" to "أزرق", "green" to "أخضر", "red" to "أحمر", "purple" to "بنفسجي").forEach { (value, label) ->
                                        TextButton(onClick = { clockBackground = value }, enabled = !busy) {
                                            Text(if (clockBackground == value) "● $label" else label, color = if (clockBackground == value) AccentRed else Silver, fontSize = 10.sp)
                                        }
                                    }
                                }
                                Text("لون أرقام الساعة", color = SoftWhite, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("white" to "أبيض", "gold" to "ذهبي").forEach { (value, label) ->
                                        TextButton(onClick = { clockTextColor = value }, enabled = !busy) {
                                            Text(if (clockTextColor == value) "● $label" else label, color = if (clockTextColor == value) AccentRed else Silver)
                                        }
                                    }
                                }
                                Text("شكل الساعة", color = SoftWhite, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("square" to "مستطيل", "rounded" to "دائري الحواف", "pill" to "كبسولة").forEach { (value, label) ->
                                        TextButton(onClick = { clockShape = value }, enabled = !busy) {
                                            Text(if (clockShape == value) "● $label" else label, color = if (clockShape == value) AccentRed else Silver, fontSize = 10.sp)
                                        }
                                    }
                                }
                                Text("حجم خط الساعة: ${clockTextSize}sp", color = SoftWhite, fontWeight = FontWeight.Bold)
                                Slider(value = clockTextSize.toFloat(), onValueChange = { clockTextSize = it.toInt().coerceIn(9, 22) }, valueRange = 9f..22f, enabled = !busy)
                                Text("معاينة حية متكاملة لشاشة البث", color = SoftWhite, fontWeight = FontWeight.Bold)
                                RamiAdminBroadcastStagePreview(
                                    channelName = channelName.ifBlank { channel.name },
                                    logoUrl = logoUrl,
                                    logoSizeDp = logoSize,
                                    logoPosition = logoPosition,
                                    logoAnimation = logoAnimation,
                                    tickerEnabled = tickerEnabled,
                                    liveTagEnabled = liveTagEnabled,
                                    liveTagMode = liveTagMode,
                                    tickerText = tickerText,
                                    tickerBackground = tickerBackground,
                                    tickerShape = tickerShape,
                                    tickerTextSizeSp = tickerSize,
                                    clockEnabled = clockEnabled,
                                    clockBackground = clockBackground,
                                    clockTextColor = clockTextColor,
                                    clockShape = clockShape,
                                    clockTextSizeSp = clockTextSize
                                )
                                Text("تظهر المعاينة الشعار والساعة والشريط معاً بنفس مكونات شاشة البث.", color = MutedText, fontSize = 10.sp)
                                Button(enabled = !busy, onClick = {
                                    busy = true
                                    scope.launch {
                                        runCatching { withContext(Dispatchers.IO) {
                                            RamiTvCloudCatalog.saveClockSettings(
                                                adminSessionToken, channel.channel, clockEnabled,
                                                clockBackground, clockTextColor, clockShape, clockTextSize
                                            )
                                        } }.onSuccess {
                                            status = it
                                            refreshChannels()
                                            onCloudCatalogChanged()
                                        }.onFailure { status = it.message ?: "تعذر حفظ إعدادات الساعة" }
                                        busy = false
                                    }
                                }, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Outlined.Save, null); Spacer(Modifier.width(6.dp)); Text("حفظ إعدادات الساعة والمعاينة")
                                }
                            }
                        }
                        "schedule" -> Card(colors = CardDefaults.cardColors(containerColor = AdminCardColor)) {
                            Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("جدول البرامج بتوقيت دمشق", color = SoftWhite, fontWeight = FontWeight.Bold)
                                OutlinedTextField(scheduleTime, { scheduleTime = it.take(5) }, label = { Text("وقت البداية HH:mm") }, modifier = Modifier.fillMaxWidth())
                                Box {
                                    TextButton(enabled = videos.isNotEmpty(), onClick = { scheduleMenuExpanded = true }) {
                                        Text(videos.getOrNull(scheduleVideo.toIntOrNull() ?: -1)?.let { it.title.ifBlank { "فيديو" } } ?: "اختر فيديو")
                                    }
                                    DropdownMenu(expanded = scheduleMenuExpanded, onDismissRequest = { scheduleMenuExpanded = false }) {
                                        videos.forEachIndexed { index, video ->
                                            DropdownMenuItem(text = { Text(video.title.ifBlank { "فيديو ${index + 1}" }) }, onClick = {
                                                scheduleVideo = index.toString(); scheduleMenuExpanded = false
                                            })
                                        }
                                    }
                                }
                                OutlinedTextField(scheduleDays, { scheduleDays = it.filter { c -> c.isDigit() || c == ',' }.take(20) }, label = { Text("الأيام 0-6 مفصولة بفاصلة") }, modifier = Modifier.fillMaxWidth())
                                Button(enabled = !busy && videos.isNotEmpty() && scheduleTime.matches(Regex("(?:[01]\\d|2[0-3]):[0-5]\\d")) && (scheduleVideo.toIntOrNull() ?: -1) in videos.indices, onClick = {
                                    val videoIndex = scheduleVideo.toIntOrNull() ?: -1
                                    val rawDays = scheduleDays.split(",").map { it.trim() }
                                    val days = rawDays.mapNotNull { it.toIntOrNull() }.distinct()
                                    val validDays = scheduleDays.isBlank() || (rawDays.isNotEmpty() && rawDays.all { value -> value.toIntOrNull()?.let { day -> day in 0..6 } == true } && days.isNotEmpty())
                                    if (videoIndex !in videos.indices) {
                                        status = "اختر فيديو موجوداً في هذه القناة أولاً."
                                    } else if (!validDays) {
                                        status = "أدخل أياماً صحيحة من 0 إلى 6، أو اترك الحقل فارغاً لكل الأيام."
                                    } else {
                                        busy = true
                                        scope.launch {
                                            runCatching { withContext(Dispatchers.IO) {
                                                val next = channel.schedule.filterNot { it.startTime == scheduleTime } + RamiTvProgrammeSlot(videoIndex, scheduleTime, days.ifEmpty { (0..6).toList() })
                                                RamiTvCloudCatalog.saveBroadcastSettings(adminSessionToken, channel.channel, next, logoAnimation, tickerBackground, tickerShape, tickerText, tickerSize, tickerEnabled, liveTagEnabled, liveTagMode)
                                            } }.onSuccess { status = "تم حفظ الجدولة فقط."; refreshChannels(); onCloudCatalogChanged() }
                                                .onFailure { status = it.message ?: "تعذر حفظ الجدولة" }
                                            busy = false
                                        }
                                    }
                                }) { Icon(Icons.Outlined.Save, null); Text("حفظ الموعد") }
                                channel.schedule.forEach { slot ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("${slot.startTime} • فيديو ${slot.videoIndex + 1} • الأيام ${slot.weekdays.joinToString()}", color = MutedText, fontSize = 10.sp, modifier = Modifier.weight(1f))
                                        IconButton(enabled = !busy, onClick = {
                                            busy = true
                                            scope.launch {
                                                runCatching { withContext(Dispatchers.IO) {
                                                    val next = channel.schedule.filterNot { it.startTime == slot.startTime && it.videoIndex == slot.videoIndex && it.weekdays == slot.weekdays }
                                                    RamiTvCloudCatalog.saveBroadcastSettings(adminSessionToken, channel.channel, next, logoAnimation, tickerBackground, tickerShape, tickerText, tickerSize, tickerEnabled, liveTagEnabled, liveTagMode)
                                                } }.onSuccess { status = "تم حذف خانة الجدولة."; refreshChannels(); onCloudCatalogChanged() }
                                                    .onFailure { status = it.message ?: "تعذر حذف خانة الجدولة" }
                                                busy = false
                                            }
                                        }) { Icon(Icons.Outlined.Delete, "حذف موعد", tint = AccentRed) }
                                    }
                                }
                            }
                        }
                        "scenes" -> Card(colors = CardDefaults.cardColors(containerColor = AdminCardColor)) {
                            Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("المشاهد الإعلانية", color = SoftWhite, fontWeight = FontWeight.Bold)
                                if (channel.channelType == "ad_scene") {
                                    RamiAdSceneAdminPanel(sessionToken = adminSessionToken, channelId = channel.channel, onSaved = {
                                        onCloudCatalogChanged()
                                        scope.launch { refreshChannels() }
                                    })
                                } else Text("هذه قناة فيديو. أنشئ قناة إعلانية مستقلة لإدارة مشاهد الصور والفيديو والنصوص والجداول.", color = MutedText, fontSize = 11.sp)
                            }
                        }
                        "publish" -> Card(colors = CardDefaults.cardColors(containerColor = AdminCardColor)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("حالة القناة والنشر", color = SoftWhite, fontWeight = FontWeight.Bold)
                                Text(if (channel.enabled) "القناة منشورة وتظهر للمشاهدين." else "القناة مخفية ولا تظهر للمشاهدين.", color = if (channel.enabled) Color(0xFF80CFA0) else MutedText)
                                if (channel.activationRequired && !channel.enabled) {
                                    Text("كان لهذه القناة تفعيل محفوظ بالنظام السابق. بعد تحديث الحماية يلزم تأكيد التفعيل مرة واحدة من هذا الزر؛ لن تظهر قبل التأكيد.", color = Color(0xFFFFD27A), fontSize = 11.sp)
                                }
                                Text("الفيديوهات: ${channel.videoCount} • المشاهد الإعلانية: ${channel.sceneCount}", color = Silver, fontSize = 11.sp)
                                val canPublish = channel.videoCount > 0 || channel.sceneCount > 0
                                Button(enabled = !busy && (canPublish || channel.enabled), onClick = {
                                    busy = true
                                    scope.launch {
                                        runCatching { withContext(Dispatchers.IO) { RamiTvCloudCatalog.toggleChannelEnabled(adminSessionToken, channel.channel) } }
                                            .onSuccess {
                                                status = it
                                                refreshChannels()
                                                onCloudCatalogChanged()
                                            }
                                            .onFailure { status = it.message ?: "تعذر تغيير حالة القناة" }
                                        busy = false
                                    }
                                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = if (channel.enabled) PanelRaised else AccentRed)) {
                                    Text(if (channel.enabled) "إخفاء القناة" else if (channel.activationRequired) "تأكيد التفعيل والنشر" else "تفعيل ونشر القناة")
                                }
                                if (!canPublish && !channel.enabled) {
                                    Text("لا يمكن نشر قناة فارغة. أضف فيديو واحداً على الأقل، أو أضف مشهداً إذا كانت قناة إعلانية، ثم ارجع إلى هنا للتفعيل.", color = Color(0xFFFFD27A), fontSize = 11.sp)
                                    Button(onClick = { section = if (channel.channelType == "ad_scene") "scenes" else "videos" }, modifier = Modifier.fillMaxWidth()) {
                                        Text(if (channel.channelType == "ad_scene") "الانتقال لإضافة المشاهد" else "الانتقال لإضافة فيديو")
                                    }
                                }
                                Text("يمكنك إخفاء القناة لاحقاً دون حذف الفيديوهات أو إعداداتها.", color = MutedText, fontSize = 10.sp)
                            }
                        }
                    }
                }
                item { Text(status, color = Silver, fontSize = 11.sp, modifier = Modifier.fillMaxWidth().padding(5.dp)) }
            }
        }
        if (busy) Text("جارٍ تنفيذ العملية…", color = MutedText, fontSize = 10.sp)
    }
}

@Composable
private fun RamiCloudAdminContentLegacy(
    adminSessionToken: String,
    onClose: () -> Unit,
    onCloudCatalogChanged: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cloudChannelNumber by remember { mutableStateOf("1") }
    var cloudChannelName by remember { mutableStateOf("") }
    var cloudMediaUrl by remember { mutableStateOf("") }
    var cloudDuration by remember { mutableStateOf("21600") }
    var cloudLogoUrl by remember { mutableStateOf("") }
    var cloudLogoSize by remember { mutableIntStateOf(96) }
    var cloudLogoPosition by remember { mutableStateOf("top_right") }
    val cloudLogoMinSize = if (cloudLogoPosition == "above_clock") 40 else 48
    val cloudLogoMaxSize = if (cloudLogoPosition == "above_clock") 72 else 180
    var cloudAdminStatus by remember { mutableStateOf("تم التحقق من جلسة الإدارة؛ يمكنك إدارة القنوات المشتركة.") }
    var cloudAdminBusy by remember { mutableStateOf(false) }
    val cloudAdminChannels = remember { mutableStateListOf<RamiTvAdminChannel>() }
    var cloudAdminVideos by remember { mutableStateOf<List<RamiTvCloudVideo>>(emptyList()) }
    var cloudEditingVideoIndex by remember { mutableIntStateOf(-1) }
    val cloudAdminListState = rememberLazyListState()
    val parsedMediaUri = remember(cloudMediaUrl) {
        runCatching { java.net.URI(cloudMediaUrl.trim()) }.getOrNull()
    }
    val mediaHost = parsedMediaUri?.host?.lowercase().orEmpty()
    val supportedMediaUrl = parsedMediaUri?.let { uri ->
        val archiveUrl = mediaHost == "archive.org" || mediaHost.endsWith(".archive.org")
        val stableVcdnUrl = mediaHost == "ramitv.taimd359.workers.dev" &&
            Regex("^/vcdn/play/[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$", RegexOption.IGNORE_CASE)
                .matches(uri.path.orEmpty()) &&
            uri.rawQuery == null && uri.rawFragment == null && (uri.port == -1 || uri.port == 443)
        uri.scheme.equals("https", ignoreCase = true) &&
            uri.userInfo == null && (uri.port == -1 || uri.port == 443) &&
            (archiveUrl || stableVcdnUrl)
    } == true
    val validCloudChannelNumber = cloudChannelNumber.matches(Regex("[1-9][0-9]{0,5}"))
    val validCloudDuration = cloudDuration.toDoubleOrNull()?.let { it.isFinite() && it in 1.0..604800.0 } == true
    val canAppendVideo = !cloudAdminBusy && adminSessionToken.length >= 32 &&
        validCloudChannelNumber && validCloudDuration && supportedMediaUrl
    val addVideoDisabledReason = when {
        cloudAdminBusy -> "جارٍ تنفيذ طلب آخر؛ انتظر حتى ينتهي."
        adminSessionToken.length < 32 -> "جلسة الإدارة غير صالحة؛ أغلق اللوحة وسجّل الدخول مجدداً."
        !validCloudChannelNumber -> "أدخل رقم قناة صحيحاً بين 1 و999999."
        !validCloudDuration -> "حدد مدة من ثانية واحدة حتى 7 أيام."
        !supportedMediaUrl -> "أدخل رابط HTTPS من Archive.org أو رابط VCDN الثابت المعتمد."
        else -> "البيانات مكتملة؛ زر إضافة الفيديو جاهز."
    }
    val cloudLogoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            cloudAdminBusy = true
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        // Read image bounds first so very large gallery photos are never decoded at full resolution.
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        context.contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it, null, bounds)
                        }
                        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "ملف الصورة غير صالح" }
                        var sampleSize = 1
                        while (maxOf(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > 1024) {
                            sampleSize *= 2
                        }
                        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                        val source = context.contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it, null, decodeOptions)
                        } ?: throw IllegalStateException("تعذر قراءة الصورة")
                        val scale = minOf(1f, 512f / maxOf(source.width, source.height).toFloat())
                        val bitmap = if (scale < 1f) {
                            android.graphics.Bitmap.createScaledBitmap(
                                source,
                                (source.width * scale).toInt().coerceAtLeast(1),
                                (source.height * scale).toInt().coerceAtLeast(1),
                                true
                            )
                        } else source
                        val bytes = try {
                            ByteArrayOutputStream().use { out ->
                                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, out)
                                out.toByteArray()
                            }
                        } finally {
                            if (bitmap !== source) bitmap.recycle()
                            source.recycle()
                        }
                        require(bytes.size <= 350 * 1024) { "حجم الشعار بعد الضغط أكبر من 350KB" }
                        RamiTvCloudCatalog.uploadChannelLogo(adminSessionToken, cloudChannelNumber, "image/jpeg", Base64.encodeToString(bytes, Base64.NO_WRAP))
                    }
                }.onSuccess { cloudLogoUrl = "https://ramitv.taimd359.workers.dev/logo/$cloudChannelNumber"; cloudAdminStatus = it; onCloudCatalogChanged() }
                    .onFailure { cloudAdminStatus = it.message ?: "تعذر رفع الشعار" }
                cloudAdminBusy = false
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().border(1.dp, AccentRed.copy(alpha = 0.38f), RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = AdminCardColor)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(46.dp).background(AccentRed.copy(alpha = 0.14f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Tv, contentDescription = null, tint = AccentRed, modifier = Modifier.size(27.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("إدارة قنوات RAMİ TV", color = SoftWhite, fontSize = 19.sp, fontWeight = FontWeight.Black)
                    Text("لوحة سحابية • تحكم بالقنوات والفيديوهات والبث", color = MutedText, fontSize = 10.sp)
                    Text("الإعدادات تُحفظ على الخادم وتظهر للمشاهدين بعد التفعيل", color = Silver, fontSize = 9.sp)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = "إغلاق لوحة الإدارة", tint = AccentRed)
                }
            }
        }
        LazyColumn(
            state = cloudAdminListState,
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            item {
                RamiAdSceneAdminPanel(
                    sessionToken = adminSessionToken,
                    channelId = cloudChannelNumber,
                    onSaved = onCloudCatalogChanged
                )
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = PanelBlack)) {
                    Column(
                        Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.CloudDownload, contentDescription = null, tint = Silver, modifier = Modifier.size(24.dp))
                            Text("الفيديوهات المشتركة", color = Silver, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "يقبل MP4 وM3U8 (HLS) من Archive.org، وكذلك رابط VCDN الثابت. تتم الإضافة إلى الكتالوج المركزي دون حذف الفيديوهات السابقة.",
                            color = MutedText,
                            fontSize = 10.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = cloudChannelNumber,
                                onValueChange = { cloudChannelNumber = it.filter(Char::isDigit).take(6) },
                                label = { Text("رقم القناة") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = cloudDuration,
                                onValueChange = { cloudDuration = it.filter { ch -> ch.isDigit() || ch == '.' }.take(10) },
                                label = { Text("مدة الفيديو بالثواني") },
                                placeholder = { Text("21600 = 6 ساعات") },
                                supportingText = { Text("المدة الافتراضية 6 ساعات، ويمكن تغييرها من الاختصارات أدناه", fontSize = 9.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text("اختيار سريع لمدة الفيديو", color = MutedText, fontSize = 10.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("30د" to "1800", "1س" to "3600", "3س" to "10800").forEach { (label, seconds) ->
                                TextButton(onClick = { cloudDuration = seconds }, modifier = Modifier.weight(1f)) {
                                    Text(label, color = Silver)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("6س" to "21600", "12س" to "43200", "24س" to "86400").forEach { (label, seconds) ->
                                TextButton(onClick = { cloudDuration = seconds }, modifier = Modifier.weight(1f)) {
                                    Text(label, color = Silver)
                                }
                            }
                        }
                        OutlinedTextField(
                            value = cloudChannelName,
                            onValueChange = { cloudChannelName = it.take(80) },
                            label = { Text("اسم القناة") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(enabled = !cloudAdminBusy && adminSessionToken.length >= 32, onClick = {
                                cloudAdminBusy = true
                                scope.launch {
                                    runCatching { withContext(Dispatchers.IO) {
                                        val createdId = RamiTvCloudCatalog.createChannel(adminSessionToken, cloudChannelName)
                                        createdId to RamiTvCloudCatalog.loadAdminChannels(adminSessionToken)
                                    } }.onSuccess { (createdId, loadedChannels) ->
                                        cloudChannelNumber = createdId
                                        // Never carry the previous channel's logo or media URL into a new slot.
                                        cloudLogoUrl = ""
                                        cloudLogoSize = 96
                                        cloudLogoPosition = "top_right"
                                        cloudMediaUrl = ""
                                        cloudDuration = "21600"
                                        cloudAdminVideos = emptyList()
                                        cloudEditingVideoIndex = -1
                                        cloudAdminStatus = "تم إنشاء RAMİ TV $createdId. أضف الفيديو ثم فعّل القناة."
                                        cloudAdminChannels.clear()
                                        cloudAdminChannels.addAll(loadedChannels)
                                    }.onFailure { cloudAdminStatus = it.message ?: "تعذر إنشاء القناة" }
                                    cloudAdminBusy = false
                                }
                            }, modifier = Modifier.weight(1f)) { Text("إنشاء قناة جديدة") }
                            Button(enabled = !cloudAdminBusy && adminSessionToken.length >= 32 &&
                                validCloudChannelNumber, onClick = {
                                cloudAdminBusy = true
                                scope.launch {
                                    runCatching { withContext(Dispatchers.IO) {
                                        val nameMessage = if (cloudChannelName.isNotBlank()) {
                                            RamiTvCloudCatalog.saveChannelName(
                                                adminSessionToken, cloudChannelNumber, cloudChannelName
                                            )
                                        } else {
                                            "تم الإبقاء على اسم القناة دون تغيير"
                                        }
                                        RamiTvCloudCatalog.saveLogoSettings(
                                            adminSessionToken, cloudChannelNumber,
                                            cloudLogoUrl.trim().takeIf { it.isNotBlank() },
                                            cloudLogoSize, cloudLogoPosition
                                        )
                                        val loaded = RamiTvCloudCatalog.loadAdminChannels(adminSessionToken)
                                        nameMessage to loaded
                                    } }.onSuccess { (message, loadedChannels) ->
                                        cloudAdminStatus = "$message — تم حفظ إعدادات الشعار والمكان والحجم."
                                        cloudAdminChannels.clear()
                                        cloudAdminChannels.addAll(loadedChannels)
                                        onCloudCatalogChanged()
                                    }.onFailure { cloudAdminStatus = it.message ?: "تعذر حفظ إعدادات القناة" }
                                    cloudAdminBusy = false
                                }
                            }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("حفظ إعدادات القسم")
                            }
                        }
                        OutlinedTextField(
                            value = cloudMediaUrl,
                            onValueChange = { cloudMediaUrl = it.take(2048) },
                            label = { Text("رابط الفيديو: MP4 أو M3U8 أو VCDN") },
                            placeholder = { Text("Archive.org أو ramitv.taimd359.workers.dev/vcdn/play/...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "لإضافة الفيديو: أدخل الرابط واختر مدة التشغيل. المدة المضبوطة حالياً: ${cloudDuration.ifBlank { "غير محددة" }} ثانية.",
                            color = MutedText,
                            fontSize = 10.sp
                        )
                        Button(
                            enabled = canAppendVideo,
                            onClick = {
                                val channelId = cloudChannelNumber.trim()
                                val duration = cloudDuration.toDoubleOrNull() ?: 0.0
                                cloudAdminBusy = true
                                cloudAdminStatus = "جارٍ نشر الفيديو..."
                                scope.launch {
                                    runCatching {
                                        withContext(Dispatchers.IO) {
                                            val message = if (cloudEditingVideoIndex >= 0) {
                                                RamiTvCloudCatalog.updateAdminVideo(
                                                    adminSessionToken, channelId, cloudEditingVideoIndex,
                                                    cloudMediaUrl.trim(), duration
                                                )
                                            } else {
                                                RamiTvCloudCatalog.appendVideo(
                                                    adminSessionToken, channelId, cloudMediaUrl.trim(), duration
                                                )
                                            }
                                            message to RamiTvCloudCatalog.loadAdminVideos(adminSessionToken, channelId)
                                        }
                                    }.onSuccess { (message, updatedVideos) ->
                                        cloudAdminVideos = updatedVideos
                                        val channelIndex = cloudAdminChannels.indexOfFirst { it.channel == channelId }
                                        if (channelIndex >= 0) {
                                            cloudAdminChannels[channelIndex] = cloudAdminChannels[channelIndex].copy(videoCount = updatedVideos.size)
                                        }
                                        cloudEditingVideoIndex = -1
                                        cloudAdminStatus = message
                                        cloudMediaUrl = ""
                                        cloudDuration = "21600"
                                        onCloudCatalogChanged()
                                    }.onFailure { error ->
                                        cloudAdminStatus = error.message ?: "تعذر نشر الفيديو"
                                    }
                                    cloudAdminBusy = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentRed,
                                contentColor = ScreenBlack
                            )
                        ) {
                            Text(
                                when {
                                    cloudAdminBusy -> "جارٍ الحفظ..."
                                    cloudEditingVideoIndex >= 0 -> "حفظ تعديل الفيديو"
                                    else -> "إضافة الفيديو إلى القناة المشتركة"
                                }
                            )
                        }
                        Text(addVideoDisabledReason, color = if (canAppendVideo) Silver else MutedText, fontSize = 10.sp)
                        if (cloudAdminVideos.isNotEmpty()) {
                            Text("فيديوهات القناة المختارة", color = Silver, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            cloudAdminVideos.forEachIndexed { videoIndex, video ->
                                Row(
                                    Modifier.fillMaxWidth().background(PanelRaised, RoundedCornerShape(8.dp)).padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(video.title.ifBlank { "فيديو ${videoIndex + 1}" }, color = SoftWhite, fontSize = 11.sp, maxLines = 1)
                                        Text(video.url, color = MutedText, fontSize = 9.sp, maxLines = 1)
                                        Text("${video.type.uppercase(Locale.ROOT)} • ${video.durationSeconds.toLong()} ثانية", color = MutedText, fontSize = 9.sp)
                                    }
                                    TextButton(
                                        enabled = !cloudAdminBusy,
                                        onClick = {
                                            cloudEditingVideoIndex = videoIndex
                                            cloudMediaUrl = video.url
                                            cloudDuration = video.durationSeconds.toLong().toString()
                                            cloudAdminStatus = "عدّل الرابط أو المدة ثم اضغط حفظ تعديل الفيديو."
                                            scope.launch { cloudAdminListState.animateScrollToItem(1) }
                                        }
                                    ) { Text("تعديل", color = Silver) }
                                    TextButton(
                                        enabled = !cloudAdminBusy,
                                        onClick = {
                                            cloudAdminBusy = true
                                            scope.launch {
                                                runCatching {
                                                    withContext(Dispatchers.IO) {
                                                        RamiTvCloudCatalog.removeAdminVideo(adminSessionToken, cloudChannelNumber, videoIndex)
                                                        RamiTvCloudCatalog.loadAdminVideos(adminSessionToken, cloudChannelNumber)
                                                    }
                                                }.onSuccess { updated ->
                                                    cloudAdminVideos = updated
                                                    val channelIndex = cloudAdminChannels.indexOfFirst { it.channel == cloudChannelNumber }
                                                    if (channelIndex >= 0) {
                                                        cloudAdminChannels[channelIndex] = cloudAdminChannels[channelIndex].copy(videoCount = updated.size)
                                                    }
                                                    cloudEditingVideoIndex = -1
                                                    cloudMediaUrl = ""
                                                    cloudDuration = "21600"
                                                    cloudAdminStatus = "تم حذف الفيديو وتحديث قائمة القناة."
                                                    onCloudCatalogChanged()
                                                }.onFailure { error ->
                                                    cloudAdminStatus = error.message ?: "تعذر حذف الفيديو"
                                                }
                                                cloudAdminBusy = false
                                            }
                                        }
                                    ) { Text("حذف", color = AccentRed) }
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Image, contentDescription = null, tint = Silver, modifier = Modifier.size(22.dp))
                            Text("الشعار ومكان ظهوره", color = Silver, fontWeight = FontWeight.Bold)
                        }
                        OutlinedTextField(
                            value = cloudLogoUrl,
                            onValueChange = { cloudLogoUrl = it.take(2048) },
                            label = { Text("رابط صورة HTTPS عام (اختياري)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            enabled = !cloudAdminBusy && adminSessionToken.length >= 32 &&
                                validCloudChannelNumber,
                            onClick = { cloudLogoPicker.launch(arrayOf("image/*")) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("اختيار شعار من الجهاز")
                        }
                        Text("حجم الشعار: $cloudLogoSize dp", color = MutedText, fontSize = 11.sp)
                        if (cloudLogoPosition == "above_clock") {
                            Text("تم تحديد حد أقصى 72dp عند وضعه فوق الساعة لمنع التداخل.", color = MutedText, fontSize = 9.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                enabled = cloudLogoSize > cloudLogoMinSize && !cloudAdminBusy,
                                onClick = { cloudLogoSize = (cloudLogoSize - 8).coerceAtLeast(cloudLogoMinSize) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = PanelRaised)
                            ) { Text("تصغير الشعار") }
                            Button(
                                enabled = cloudLogoSize < cloudLogoMaxSize && !cloudAdminBusy,
                                onClick = { cloudLogoSize = (cloudLogoSize + 8).coerceAtMost(cloudLogoMaxSize) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("تكبير الشعار")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = {
                                    cloudLogoPosition = "top_right"
                                    cloudLogoSize = cloudLogoSize.coerceIn(48, 180)
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = if (cloudLogoPosition == "top_right") AccentRed else PanelRaised)
                            ) { Text("أعلى اليمين") }
                            Button(
                                onClick = {
                                    cloudLogoPosition = "top_left"
                                    cloudLogoSize = cloudLogoSize.coerceIn(48, 180)
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = if (cloudLogoPosition == "top_left") AccentRed else PanelRaised)
                            ) { Text("أعلى اليسار") }
                        }
                        Button(
                            onClick = {
                                cloudLogoPosition = "above_clock"
                                cloudLogoSize = cloudLogoSize.coerceIn(40, 72)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = if (cloudLogoPosition == "above_clock") AccentRed else PanelRaised)
                        ) { Text("فوق مستطيل الساعة") }
                        Text(cloudAdminStatus, color = MutedText, fontSize = 11.sp)
                        Text(
                            "القناة لا تظهر لأي مشاهد إلا بعد تفعيلها من هنا، حتى لو كان رابط البث يعمل.",
                            color = MutedText,
                            fontSize = 10.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Tv, contentDescription = null, tint = Silver, modifier = Modifier.size(22.dp))
                            Text("إدارة القنوات وحالة ظهورها", color = Silver, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            enabled = !cloudAdminBusy && adminSessionToken.length >= 32,
                            onClick = {
                                cloudAdminBusy = true
                                scope.launch {
                                    runCatching {
                                        withContext(Dispatchers.IO) {
                                            RamiTvCloudCatalog.initializeAdminCatalog(adminSessionToken)
                                            RamiTvCloudCatalog.loadAdminChannels(adminSessionToken)
                                        }
                                    }.onSuccess { loaded ->
                                        cloudAdminChannels.clear()
                                        cloudAdminChannels.addAll(loaded)
                                        cloudAdminStatus = "تم تحميل حالة ${loaded.size} قناة."
                                    }.onFailure { error ->
                                        cloudAdminStatus = error.message ?: "تعذر تحميل القنوات"
                                    }
                                    cloudAdminBusy = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("تحميل القنوات وحالة التفعيل") }
                        cloudAdminChannels.forEach { channel ->
                            var programmeTime by remember(channel.channel) { mutableStateOf("18:00") }
                            var programmeVideo by remember(channel.channel) { mutableStateOf("0") }
                            var logoMotion by remember(channel.channel, channel.logoAnimation) { mutableStateOf(channel.logoAnimation) }
                            var tickerColor by remember(channel.channel, channel.tickerBackground) { mutableStateOf(channel.tickerBackground) }
                            var tickerShape by remember(channel.channel, channel.tickerShape) { mutableStateOf(channel.tickerShape) }
                            var tickerText by remember(channel.channel, channel.tickerText) { mutableStateOf(channel.tickerText) }
                            var tickerTextSize by remember(channel.channel, channel.tickerTextSizeSp) { mutableIntStateOf(channel.tickerTextSizeSp) }
                            var tickerEnabled by remember(channel.channel, channel.tickerEnabled) { mutableStateOf(channel.tickerEnabled) }
                            var liveTagEnabled by remember(channel.channel, channel.liveTagEnabled) { mutableStateOf(channel.liveTagEnabled) }
                    var liveTagMode by remember(channel.channel, channel.liveTagMode) { mutableStateOf(channel.liveTagMode) }
                            Card(
                                modifier = Modifier.fillMaxWidth().border(1.dp, AccentRed.copy(alpha = 0.18f), RoundedCornerShape(16.dp)),
                                colors = CardDefaults.cardColors(containerColor = PanelRaised),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(
                                    Modifier.fillMaxWidth().padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(channel.name.ifBlank { "RAMİ TV ${channel.channel}" }, color = SoftWhite, fontWeight = FontWeight.Bold)
                                            Text("قناة سحابية • رقم ${channel.channel} • ${channel.videoCount} فيديو", color = MutedText, fontSize = 10.sp)
                                            Text(if (channel.enabled) "ظاهرة للمشاهدين" else "مخفية", color = MutedText, fontSize = 10.sp)
                                        }
                                        Button(
                                            enabled = !cloudAdminBusy,
                                            onClick = {
                                                cloudChannelNumber = channel.channel
                                                cloudChannelName = channel.name
                                                cloudLogoUrl = channel.logoUrl.orEmpty()
                                                cloudLogoSize = channel.logoSizeDp
                                                cloudLogoPosition = channel.logoPosition
                                                cloudMediaUrl = ""
                                                cloudDuration = "21600"
                                                cloudAdminStatus = "تم تحميل إعدادات القناة ${channel.channel}."
                                                cloudAdminVideos = emptyList()
                                                cloudEditingVideoIndex = -1
                                                scope.launch {
                                                    cloudAdminListState.animateScrollToItem(1)
                                                    runCatching {
                                                        withContext(Dispatchers.IO) {
                                                            RamiTvCloudCatalog.loadAdminVideos(adminSessionToken, channel.channel)
                                                        }
                                                    }.onSuccess { cloudAdminVideos = it }
                                                        .onFailure { cloudAdminStatus = it.message ?: "تعذر تحميل فيديوهات القناة" }
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = ScreenBlack)
                                        ) { Text("إعدادات القناة") }
                                        Button(
                                            enabled = !cloudAdminBusy,
                                            onClick = {
                                                cloudAdminBusy = true
                                                scope.launch {
                                                    runCatching {
                                                        withContext(Dispatchers.IO) {
                                                            RamiTvCloudCatalog.toggleChannelEnabled(
                                                                adminSessionToken, channel.channel
                                                            )
                                                        }
                                                    }.onSuccess { message ->
                                                        // Replace the list with the server's state instead of
                                                        // guessing the new state from the stale UI copy.
                                                        runCatching {
                                                            withContext(Dispatchers.IO) { RamiTvCloudCatalog.loadAdminChannels(adminSessionToken) }
                                                        }.onSuccess { fresh ->
                                                            cloudAdminChannels.clear()
                                                            cloudAdminChannels.addAll(fresh)
                                                        }
                                                        cloudAdminStatus = message
                                                        onCloudCatalogChanged()
                                                    }.onFailure { error ->
                                                        cloudAdminStatus = error.message ?: "تعذر تغيير حالة القناة"
                                                    }
                                                    cloudAdminBusy = false
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (channel.enabled) AccentRed else ScreenBlack,
                                                contentColor = SoftWhite
                                            )
                                        ) { Text(if (channel.enabled) "إخفاء" else "تفعيل") }
                                    }
                                    Text("الشريط الإخباري • النص والحجم واللون والشكل", color = SoftWhite, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                    OutlinedTextField(
                                        value = tickerText,
                                        onValueChange = { tickerText = it.take(1000) },
                                        label = { Text("نص الشريط الإخباري") },
                                        placeholder = { Text("اكتب الأخبار أو الرسالة التي تظهر للمشاهدين") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("حجم النص: ${tickerTextSize}sp", color = MutedText, fontSize = 10.sp, modifier = Modifier.weight(1f))
                                        TextButton(onClick = { tickerTextSize = (tickerTextSize - 1).coerceAtLeast(10) }) { Text("تصغير", color = Silver) }
                                        TextButton(onClick = { tickerTextSize = (tickerTextSize + 1).coerceAtMost(28) }) { Text("تكبير", color = Silver) }
                                        TextButton(onClick = { liveTagEnabled = !liveTagEnabled }) { Text(if (liveTagEnabled) "إخفاء مباشر" else "إظهار مباشر", color = if (liveTagEnabled) AccentRed else Silver, fontSize = 10.sp) }
                                        TextButton(onClick = { liveTagMode = if (liveTagMode == "rerun") "live" else "rerun" }) { Text(if (liveTagMode == "rerun") "نص: إعادة" else "نص: مباشر", color = Silver, fontSize = 10.sp) }
                                        TextButton(onClick = { tickerEnabled = !tickerEnabled }) {
                                            Text(if (tickerEnabled) "إيقاف الشريط" else "تشغيل الشريط", color = if (tickerEnabled) AccentRed else Silver)
                                        }
                                    }
                                    Text("جدول البرامج • توقيت سوريا • 24 ساعة", color = SoftWhite, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                    channel.schedule.forEach { slot ->
                                        Text(
                                            "${slot.startTime}  ←  فيديو ${slot.videoIndex + 1}  •  أيام الأسبوع: ${slot.weekdays.joinToString()}",
                                            color = MutedText,
                                            fontSize = 10.sp
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(
                                            value = programmeTime,
                                            onValueChange = { programmeTime = it.filter { ch -> ch.isDigit() || ch == ':' }.take(5) },
                                            label = { Text("الساعة HH:mm") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = programmeVideo,
                                            onValueChange = { programmeVideo = it.filter(Char::isDigit).take(3) },
                                            label = { Text("رقم الفيديو") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(onClick = {
                                            logoMotion = RAMI_LOGO_MOTIONS[(RAMI_LOGO_MOTIONS.indexOf(logoMotion) + 1) % RAMI_LOGO_MOTIONS.size]
                                        }) { Text("حركة الشعار: ${logoMotion}", color = Silver, fontSize = 10.sp) }
                                        TextButton(onClick = {
                                            tickerColor = when (tickerColor) {
                                                "black" -> "red"; "red" -> "blue"; "blue" -> "green"; "green" -> "gold"; "gold" -> "purple"; else -> "black"
                                            }
                                        }) { Text("لون الشريط: ${tickerColor}", color = Silver, fontSize = 10.sp) }
                                        TextButton(onClick = {
                                            tickerShape = when (tickerShape) {
                                                "square" -> "rounded"; "rounded" -> "pill"; else -> "square"
                                            }
                                        }) { Text("شكل الشريط: ${tickerShape}", color = Silver, fontSize = 10.sp) }
                                    }
                                    Button(
                                        enabled = !cloudAdminBusy && channel.videoCount > 0 &&
                                            programmeTime.matches(Regex("(?:[01][0-9]|2[0-3]):[0-5][0-9]")) &&
                                            (programmeVideo.toIntOrNull() ?: 0) in 1..channel.videoCount,
                                        onClick = {
                                            val nextSchedule = channel.schedule + RamiTvProgrammeSlot(
                                                videoIndex = (programmeVideo.toIntOrNull() ?: 1) - 1,
                                                startTime = programmeTime,
                                                weekdays = (0..6).toList()
                                            )
                                            cloudAdminBusy = true
                                            scope.launch {
                                                runCatching {
                                                    withContext(Dispatchers.IO) {
                                                        RamiTvCloudCatalog.saveBroadcastSettings(
                                                            adminSessionToken, channel.channel, nextSchedule,
                                                            logoMotion, tickerColor, tickerShape,
                                                            tickerText, tickerTextSize, tickerEnabled, liveTagEnabled, liveTagMode
                                                        )
                                                    }
                                                }.onSuccess { message ->
                                                    val index = cloudAdminChannels.indexOfFirst { it.channel == channel.channel }
                                                    if (index >= 0) cloudAdminChannels[index] = channel.copy(
                                                        schedule = nextSchedule,
                                                        logoAnimation = logoMotion,
                                                        tickerBackground = tickerColor,
                                                        tickerShape = tickerShape,
                                                        tickerText = tickerText,
                                                        tickerTextSizeSp = tickerTextSize,
                                                        tickerEnabled = tickerEnabled,
                                                        liveTagEnabled = liveTagEnabled,
                                                        liveTagMode = liveTagMode
                                                    )
                                                    cloudAdminStatus = message
                                                }.onFailure { error ->
                                                    cloudAdminStatus = error.message ?: "تعذر حفظ إعدادات القناة"
                                                }
                                                cloudAdminBusy = false
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = AccentRed, contentColor = ScreenBlack)
                                    ) { Text("حفظ جدول البرامج ومظهر القناة") }
                                }
                            }
                        }

                    }
                }
            }
            // Legacy device-local channel controls are intentionally removed from
            // the shared administration screen. RAMI viewer state is controlled by Worker.
        }
    }
}


@Composable
private fun RamiCloudBroadcastOverlay(
    channel: RSTVChannel,
    modifier: Modifier = Modifier
) {
    var clockText by remember(channel.streamUrl) { mutableStateOf("00:00") }
    LaunchedEffect(channel.streamUrl, channel.serverTimeOffsetMs) {
        val formatter = SimpleDateFormat("HH:mm", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Damascus")
            isLenient = false
        }
        while (true) {
            clockText = formatter.format(Date(System.currentTimeMillis() + channel.serverTimeOffsetMs))
            delay(1000L)
        }
    }
    Box(modifier = modifier) {
        RamiBroadcastBar(
            serverTimeOffsetMs = channel.serverTimeOffsetMs,
            clockEnabled = channel.clockEnabled,
            clockTextColor = channel.clockTextColor,
            tickerEnabled = channel.tickerEnabled,
            liveTagEnabled = channel.liveTagEnabled,
            liveTagMode = channel.liveTagMode,
            clockTransparent = channel.clockTransparent,
            liveTransparent = channel.liveTransparent,
            tickerText = channel.tickerText,
            tickerLogoUrl = channel.logoUrl,
            tickerTextSizeSp = channel.tickerTextSizeSp,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun RamiBroadcastClock(
    time: String,
    background: String,
    textColor: String,
    shape: String,
    textSizeSp: Int,
    modifier: Modifier = Modifier
) {
    val bg = when (background) {
        "red" -> Color(0xFF9E1B24)
        "blue" -> Color(0xFF123F78)
        "green" -> Color(0xFF17633E)
        "gold" -> Color(0xFF8A6818)
        "purple" -> Color(0xFF553078)
        else -> Color(0xDD101010)
    }
    val fg = if (textColor == "gold") Color(0xFFFFD66B) else Color.White
    val cardShape = when (shape) {
        "square" -> RoundedCornerShape(0.dp)
        "pill" -> RoundedCornerShape(50)
        else -> RoundedCornerShape(8.dp)
    }
    Column(
        modifier = modifier
            .background(bg, cardShape)
            .heightIn(min = 34.dp)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(time, color = fg, fontSize = textSizeSp.coerceIn(9, 22).sp, fontWeight = FontWeight.Bold)
        Text("سوريا", color = fg.copy(alpha = 0.88f), fontSize = 7.sp, fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RamiBroadcastTicker(
    text: String,
    background: String,
    shape: String,
    textSizeSp: Int,
    modifier: Modifier = Modifier
) {
    val bg = when (background) {
        "red" -> Color(0xFF9E1B24)
        "blue" -> Color(0xFF123F78)
        "green" -> Color(0xFF17633E)
        "gold" -> Color(0xFF8A6818)
        "purple" -> Color(0xFF553078)
        else -> Color(0xDD101010)
    }
    val cardShape = when (shape) {
        "square" -> RoundedCornerShape(0.dp)
        "pill" -> RoundedCornerShape(50)
        else -> RoundedCornerShape(9.dp)
    }
    Box(
        modifier = modifier.heightIn(min = 38.dp)
            .background(bg, cardShape).padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text.ifBlank { "معاينة الشريط الإخباري" },
            color = Color.White,
            fontSize = textSizeSp.coerceIn(10, 28).sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.fillMaxWidth().basicMarquee(
                iterations = Int.MAX_VALUE,
                initialDelayMillis = 10_000,
                velocity = 34.dp
            )
        )
    }
}

@Composable
internal fun RamiAdminBroadcastStagePreview(
    channelName: String,
    logoUrl: String,
    logoSizeDp: Int,
    logoPosition: String,
    logoAnimation: String,
    tickerEnabled: Boolean,
    liveTagEnabled: Boolean,
    liveTagMode: String,
    tickerText: String,
    tickerBackground: String,
    tickerShape: String,
    tickerTextSizeSp: Int,
    clockEnabled: Boolean,
    clockBackground: String,
    clockTextColor: String,
    clockShape: String,
    clockTextSizeSp: Int,
    logo2Url: String = "",
    logo2SizeDp: Int = 80,
    logo2Position: String = "top_left",
    logo2Animation: String = "none",
    clockTransparent: Boolean = false,
    liveTransparent: Boolean = false
) {
    val context = LocalContext.current
    var time by remember { mutableStateOf("12:45") }
    LaunchedEffect(Unit) {
        val formatter = SimpleDateFormat("HH:mm", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Damascus")
        }
        while (true) {
            time = formatter.format(Date())
            delay(1000L)
        }
    }
    val logoBitmap = rememberRamiLogoBitmap(logoUrl)
    val logo2Bitmap = rememberRamiLogoBitmap(logo2Url.takeIf { it.isNotBlank() })
    Box(
        Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp)).background(Color(0xFF08090C))
    ) {
        // Illustrative picture behind the preview so the overlay reads as it does on air.
        Image(
            painter = painterResource(R.drawable.rami_preview_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Text("RAMI TV • ${channelName.ifBlank { "بث مباشر" }}",
            color = Color.White.copy(alpha = 0.72f), fontSize = 9.sp,
            modifier = Modifier.align(Alignment.TopStart).padding(9.dp))
        if (logoBitmap == null) {
            Icon(Icons.Outlined.Tv, null, tint = AccentRed, modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp).size(26.dp))
        }
        RamiOverlayLogos(
            logo1Bitmap = logoBitmap,
            logo1Position = logoPosition,
            logo1SizeDp = logoSizeDp,
            logo1Animation = logoAnimation,
            logo2Bitmap = logo2Bitmap,
            logo2Position = logo2Position,
            logo2SizeDp = logo2SizeDp,
            logo2Animation = logo2Animation,
            modifier = Modifier.fillMaxSize()
        )
        RamiBroadcastBar(
            clockEnabled = clockEnabled,
            clockTextColor = clockTextColor,
            tickerEnabled = tickerEnabled,
            liveTagEnabled = liveTagEnabled,
            liveTagMode = liveTagMode,
            tickerText = tickerText,
            tickerTextSizeSp = tickerTextSizeSp,
            clockTransparent = clockTransparent,
            liveTransparent = liveTransparent,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun MoviesLibraryContent(
    channels: List<RSTVChannel>,
    selectedChannel: RSTVChannel?,
    onPlay: (RSTVChannel) -> Unit,
    onToggleFavorite: (RSTVChannel) -> Unit,
    isFavorite: (RSTVChannel) -> Boolean,
    onBrowseSources: () -> Unit,
    onImportPlaylist: () -> Unit,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("all") }
    val allItems = remember(channels) {
        channels.filter { channelCategory(it) == "الأفلام والمسلسلات" }
            .distinctBy(::channelLazyItemKey)
            .sortedBy { it.name.lowercase(Locale.ROOT) }
    }
    fun isSeries(item: RSTVChannel): Boolean {
        val value = normalizedChannelText("${item.name} ${item.group.orEmpty()}")
        return listOf("series", "tv series", "episode", "مسلسل", "مسلسلات", "حلقات", "دراما")
            .any { normalizedChannelText(it) in value }
    }
    val visible = allItems.filter { item ->
        val matchesCategory = when (category) {
            "movies" -> !isSeries(item)
            "series" -> isSeries(item)
            else -> true
        }
        matchesCategory && (
            search.isBlank() ||
                item.name.contains(search.trim(), ignoreCase = true) ||
                item.group.orEmpty().contains(search.trim(), ignoreCase = true)
        )
    }
    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Icon(Icons.Outlined.VideoLibrary, contentDescription = null, tint = AccentRed, modifier = Modifier.size(25.dp))
            Column(Modifier.weight(1f)) {
                Text("الأفلام والمسلسلات", color = SoftWhite, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("محتوى التشغيل المستورد من قوائمك", color = MutedText, fontSize = 10.sp)
            }
            Text("${allItems.size} عنصر", color = Silver, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
        OutlinedTextField(
            value = search,
            onValueChange = { search = it.take(120) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("ابحث عن فيلم أو مسلسل") }
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("all" to "الكل", "movies" to "أفلام", "series" to "مسلسلات").forEach { (key, title) ->
                Button(
                    onClick = { category = key },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (category == key) AccentRed else PanelBlack,
                        contentColor = if (category == key) ScreenBlack else SoftWhite
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) { Text(title, fontSize = 11.sp) }
            }
        }
        if (visible.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                EmptyState(
                    if (allItems.isEmpty()) "مكتبة الأفلام فارغة حالياً" else "لا توجد نتائج مطابقة",
                    if (allItems.isEmpty())
                        "أضف باقة أفلام أو مسلسلات من مصادر IPTV، أو استورد قائمة M3U تحتوي روابط مشاهدة مباشرة."
                    else
                        "جرّب كلمة بحث أخرى أو اختر تصنيف الكل."
                )
                if (allItems.isEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onBrowseSources, colors = ButtonDefaults.buttonColors(containerColor = AccentRed)) {
                            Text("مصادر IPTV")
                        }
                        TextButton(onClick = onImportPlaylist) { Text("استيراد قائمة", color = Silver) }
                    }
                }
            }
        } else {
            Text(
                "المتاح للتشغيل: ${visible.size} • ${if (selectedChannel != null && visible.any { it.streamUrl == selectedChannel.streamUrl }) "هناك عنصر قيد التشغيل" else "اختر عنصراً للبدء"}",
                color = MutedText, fontSize = 10.sp
            )
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(visible, key = { channelLazyItemKey(it) }) { item ->
                    ChannelCard(
                        channel = item,
                        active = selectedChannel?.streamUrl == item.streamUrl,
                        favorite = isFavorite(item),
                        onPlay = { onPlay(item) },
                        onToggleFavorite = { onToggleFavorite(item) }
                    )
                }
            }
        }
    }
}
