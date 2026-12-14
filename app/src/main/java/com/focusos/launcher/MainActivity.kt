package com.focusos.launcher

import android.app.AlarmClock
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import android.webkit.WebView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import java.io.File
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Focus OS launcher, Build 7.
 *
 * Standing rule: Focus OS bans no app. It bans the feed on the home screen.
 * Google Maps, Gmail, and YouTube stay reachable and downloadable through
 * the Focus App Store front door. Phase 1 keeps Play Store and Play
 * Services underneath. We host and copy no Google apps ourselves.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent { FocusOsHome() }
    }
}

private sealed interface Sheet {
    data object None : Sheet
    data object Apps : Sheet
    data object Store : Sheet
    data object BuildNote : Sheet
    data class YouTubeConfirm(val query: String) : Sheet
    data class AlarmConfirm(val hour: Int, val minute: Int) : Sheet
    data class CallConfirm(val name: String) : Sheet
    data class NotFound(val raw: String) : Sheet
    data object CreateApp : Sheet
    data class RunMiniApp(val app: MiniApp) : Sheet
}

private data class Palette(
    val night: Boolean,
    val ink: Color,
    val softInk: Color,
    val glass: Color,
    val glassBorder: Color,
    val wallpaper: List<Color>,
    val blobs: List<Color>
)

private fun paletteFor(hour: Int): Palette {
    val night = hour < 7 || hour >= 19
    return if (night) Palette(
        night = true,
        ink = Color(0xFFF4F6FB),
        softInk = Color(0xFFC3CADB),
        glass = Color.White.copy(alpha = 0.14f),
        glassBorder = Color.White.copy(alpha = 0.28f),
        wallpaper = listOf(Color(0xFF2A3350), Color(0xFF1D2742), Color(0xFF16203A), Color(0xFF10182E)),
        blobs = listOf(Color(0xFF4A5FA5), Color(0xFF2E6E73), Color(0xFF5B4A8A))
    ) else Palette(
        night = false,
        ink = Color(0xFF1C2433),
        softInk = Color(0xFF5A6577),
        glass = Color.White.copy(alpha = 0.42f),
        glassBorder = Color.White.copy(alpha = 0.65f),
        wallpaper = listOf(Color(0xFFF6F1E9), Color(0xFFE9EEF5), Color(0xFFDCE7F2), Color(0xFFCFDDF0)),
        blobs = listOf(Color(0xFFF3D9C8), Color(0xFFBFD4EE), Color(0xFFD8E8DC))
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FocusOsHome() {
    val context = LocalContext.current
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(20_000)
        }
    }
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val palette = paletteFor(hour)
    var query by remember { mutableStateOf("") }
    var sheet by remember { mutableStateOf<Sheet>(Sheet.None) }
    var miniApps by remember { mutableStateOf(MiniAppStore.load(context)) }

    val apkPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) installApk(context, uri)
    }
    val focusAppPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = try {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
            } catch (e: Exception) { null }
            val app = text?.let { MiniApp.fromJson(it) }
            if (app != null) {
                miniApps = MiniAppStore.add(context, app)
                toast(context, "Added ${app.name}")
            } else {
                toast(context, "That file is not a Focus mini-app")
            }
        }
    }

    fun submit() {
        when (val intent = IntentParser.parse(query)) {
            FocusIntent.Empty -> Unit
            is FocusIntent.YouTubeSearch -> sheet = Sheet.YouTubeConfirm(intent.query)
            is FocusIntent.SetAlarm -> sheet = Sheet.AlarmConfirm(intent.hour, intent.minute)
            is FocusIntent.Call -> sheet = Sheet.CallConfirm(intent.name)
            FocusIntent.AppsList -> sheet = Sheet.Apps
            FocusIntent.OpenStore -> sheet = Sheet.Store
            FocusIntent.BuildNote -> sheet = Sheet.BuildNote
            is FocusIntent.InstallApp -> openPlayListing(context, intent.packageName)
            is FocusIntent.LaunchApp -> launchOrPlay(context, intent.name, intent.packageName)
            is FocusIntent.StoreSearch -> openPlaySearch(context, intent.query)
            is FocusIntent.Directions -> openDirections(context, intent.destination)
            FocusIntent.InstallApk -> apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*"))
            FocusIntent.CreateApp -> sheet = Sheet.CreateApp
            is FocusIntent.Unknown -> sheet = Sheet.NotFound(intent.raw)
        }
        query = ""
    }

    Box(Modifier.fillMaxSize()) {
        Wallpaper(palette)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(56.dp))
            Text(
                text = SimpleDateFormat("h:mm", Locale.getDefault()).format(now),
                color = palette.ink,
                fontSize = 76.sp,
                fontWeight = FontWeight.Light
            )
            Text(
                text = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(now),
                color = palette.softInk,
                fontSize = 17.sp
            )
            Spacer(Modifier.height(44.dp))
            IntentBar(
                value = query,
                onValueChange = { query = it },
                onSubmit = { submit() },
                palette = palette
            )
            Spacer(Modifier.weight(1f))
            FloatingDock(palette) { app ->
                when (app) {
                    DockApp.Phone -> startSafely(context, Intent(Intent.ACTION_DIAL))
                    DockApp.Messaging -> startSafely(
                        context,
                        Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))
                    )
                    DockApp.Camera -> startSafely(
                        context,
                        Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                    )
                    DockApp.Alarm -> startSafely(
                        context,
                        Intent(AlarmClock.ACTION_SHOW_ALARMS)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .size(width = 134.dp, height = 5.dp)
                    .clip(CircleShape)
                    .background(palette.ink.copy(alpha = 0.55f))
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    if (sheet != Sheet.None) {
        ModalBottomSheet(
            onDismissRequest = { sheet = Sheet.None },
            containerColor = if (palette.night) Color(0xFF1E2740) else Color(0xFFF7F9FC)
        ) {
            Box(Modifier.padding(horizontal = 24.dp).padding(bottom = 36.dp)) {
                when (val current = sheet) {
                    Sheet.None -> Unit
                    Sheet.Apps -> AppsSheet(
                        palette = palette,
                        miniApps = miniApps,
                        onRunMiniApp = { sheet = Sheet.RunMiniApp(it) },
                        onDone = { sheet = Sheet.None }
                    )
                    Sheet.Store -> StoreSheet(
                        palette = palette,
                        miniApps = miniApps,
                        onInstallApk = {
                            apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*"))
                        },
                        onCreateApp = { sheet = Sheet.CreateApp },
                        onImportMiniApp = { focusAppPicker.launch(arrayOf("*/*")) },
                        onRunMiniApp = { sheet = Sheet.RunMiniApp(it) }
                    )
                    Sheet.CreateApp -> CreateAppSheet(palette) { app ->
                        miniApps = MiniAppStore.add(context, app)
                        sheet = Sheet.RunMiniApp(app)
                    }
                    is Sheet.RunMiniApp -> Unit
                    Sheet.BuildNote -> BuildNoteSheet(palette)
                    is Sheet.YouTubeConfirm -> ConfirmSheet(
                        palette = palette,
                        title = "Watch on YouTube",
                        body = current.query,
                        action = "Open search results",
                        onAction = {
                            openYouTubeSearch(context, current.query)
                            sheet = Sheet.None
                        }
                    )
                    is Sheet.AlarmConfirm -> ConfirmSheet(
                        palette = palette,
                        title = "Set alarm",
                        body = formatTime(current.hour, current.minute),
                        action = "Set alarm",
                        onAction = {
                            setAlarm(context, current.hour, current.minute)
                            sheet = Sheet.None
                        }
                    )
                    is Sheet.CallConfirm -> ConfirmSheet(
                        palette = palette,
                        title = "Call",
                        body = current.name,
                        action = "Open dialer",
                        onAction = {
                            startSafely(context, Intent(Intent.ACTION_DIAL))
                            sheet = Sheet.None
                        }
                    )
                    is Sheet.NotFound -> ConfirmSheet(
                        palette = palette,
                        title = "Not on this phone yet",
                        body = current.raw,
                        action = "Open Focus App Store",
                        onAction = { sheet = Sheet.Store }
                    )
                }
            }
        }
    }

    (sheet as? Sheet.RunMiniApp)?.let { run ->
        Dialog(
            onDismissRequest = { sheet = Sheet.None },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(Modifier.fillMaxSize().background(Color.White)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        run.app.name,
                        color = Color(0xFF1C2433),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "Share",
                        color = Color(0xFF1C2433),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { shareMiniApp(context, run.app) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                    Text(
                        "Close",
                        color = Color(0xFF1C2433),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { sheet = Sheet.None }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.blockNetworkLoads = true
                            loadDataWithBaseURL(null, run.app.html, "text/html", "UTF-8", null)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun Wallpaper(palette: Palette) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(palette.wallpaper))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val centers = listOf(
                Offset(size.width * 0.18f, size.height * 0.16f),
                Offset(size.width * 0.88f, size.height * 0.38f),
                Offset(size.width * 0.30f, size.height * 0.82f)
            )
            centers.forEachIndexed { index, center ->
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.blobs[index].copy(alpha = 0.55f),
                            palette.blobs[index].copy(alpha = 0f)
                        ),
                        center = center,
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = center
                )
            }
        }
    }
}

@Composable
private fun IntentBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    palette: Palette
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(18.dp, RoundedCornerShape(28.dp), clip = false)
            .clip(RoundedCornerShape(28.dp))
            .background(palette.glass)
            .border(1.dp, palette.glassBorder, RoundedCornerShape(28.dp))
            .padding(horizontal = 22.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text("What to open today?", color = palette.softInk, fontSize = 19.sp)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = palette.ink, fontSize = 19.sp),
                cursorBrush = SolidColor(palette.ink),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onSubmit() }),
                modifier = Modifier.fillMaxWidth()
            )
        }
        Text(
            text = "Go",
            color = palette.ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(CircleShape)
                .clickable { onSubmit() }
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun FloatingDock(palette: Palette, onApp: (DockApp) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(24.dp, RoundedCornerShape(36.dp), clip = false)
            .clip(RoundedCornerShape(36.dp))
            .background(palette.glass)
            .border(1.dp, palette.glassBorder, RoundedCornerShape(36.dp))
            .padding(horizontal = 26.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlossyDockIcon(DockApp.Phone, "Phone", { onApp(DockApp.Phone) })
        GlossyDockIcon(DockApp.Messaging, "Messaging", { onApp(DockApp.Messaging) })
        GlossyDockIcon(DockApp.Camera, "Camera", { onApp(DockApp.Camera) })
        GlossyDockIcon(DockApp.Alarm, "Alarm", { onApp(DockApp.Alarm) })
    }
}

@Composable
private fun SheetTitle(palette: Palette, title: String, subtitle: String? = null) {
    Column {
        Text(title, color = palette.ink, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        if (subtitle != null) {
            Spacer(Modifier.height(6.dp))
            Text(subtitle, color = palette.softInk, fontSize = 15.sp)
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun ConfirmSheet(
    palette: Palette,
    title: String,
    body: String,
    action: String,
    onAction: () -> Unit
) {
    Column {
        SheetTitle(palette, title, body)
        PrimaryButton(palette, action, onAction)
    }
}

@Composable
private fun PrimaryButton(palette: Palette, label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (palette.night) Color(0xFF3D5AFE) else Color(0xFF1C2433))
            .clickable { onClick() }
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AppsSheet(
    palette: Palette,
    miniApps: List<MiniApp>,
    onRunMiniApp: (MiniApp) -> Unit,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf("") }
    val apps = remember { launchableApps(context) }
    val shown = apps.filter { it.first.contains(filter, ignoreCase = true) }
    Column {
        SheetTitle(palette, "Apps", "Plain list. No icons, no badges, no feed.")
        SearchField(palette, filter, { filter = it }, "Search apps")
        Spacer(Modifier.height(12.dp))
        LazyColumn(Modifier.heightIn(max = 420.dp)) {
            if (miniApps.isNotEmpty()) {
                item {
                    Text(
                        "My apps",
                        color = palette.softInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                items(miniApps.filter { it.name.contains(filter, ignoreCase = true) }) { app ->
                    Text(
                        text = app.name,
                        color = palette.ink,
                        fontSize = 18.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onRunMiniApp(app) }
                            .padding(vertical = 13.dp)
                    )
                }
                item {
                    Text(
                        "Installed apps",
                        color = palette.softInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
            items(shown) { (label, packageName) ->
                Text(
                    text = label,
                    color = palette.ink,
                    fontSize = 18.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            launchPackage(context, packageName)
                            onDone()
                        }
                        .padding(vertical = 13.dp)
                )
            }
        }
    }
}

@Composable
private fun SearchField(
    palette: Palette,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.glass)
            .border(1.dp, palette.glassBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        if (value.isEmpty()) Text(placeholder, color = palette.softInk, fontSize = 17.sp)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = palette.ink, fontSize = 17.sp),
            cursorBrush = SolidColor(palette.ink),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private data class Essential(val name: String, val packageName: String, val line: String)

private val essentials = listOf(
    Essential("Google Maps", KnownApps.MAPS_PACKAGE, "Directions and places"),
    Essential("Gmail", KnownApps.GMAIL_PACKAGE, "Mail"),
    Essential("YouTube", KnownApps.YOUTUBE_PACKAGE, "Video, opened by search")
)

private val demoMiniApps = listOf(
    "Plain Reader" to "Read one article, nothing else",
    "Breath Timer" to "One calm timer",
    "Market List" to "A list that stays a list"
)

@Composable
private fun StoreSheet(
    palette: Palette,
    miniApps: List<MiniApp>,
    onInstallApk: () -> Unit,
    onCreateApp: () -> Unit,
    onImportMiniApp: () -> Unit,
    onRunMiniApp: (MiniApp) -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var installedDemo by remember { mutableStateOf(setOf<String>()) }
    Column {
        SheetTitle(
            palette,
            "Focus App Store",
            "One search box. No trending, no recommendations, no ads."
        )
        SearchField(palette, search, { search = it }, "Search for an app")
        Spacer(Modifier.height(12.dp))
        PrimaryButton(palette, "Search on Google Play") {
            if (search.isNotBlank()) openPlaySearch(context, search)
        }
        Spacer(Modifier.height(14.dp))
        StoreRow(
            palette = palette,
            title = "Install an APK file",
            line = "Full Android apps. Android will ask once to allow installs from Focus OS.",
            action = "Choose file",
            onClick = onInstallApk
        )
        Spacer(Modifier.height(10.dp))
        StoreRow(
            palette = palette,
            title = "Create my app",
            line = "Name, template, run. No account, no signing, no review, no fee.",
            action = "Create",
            onClick = onCreateApp
        )
        Spacer(Modifier.height(10.dp))
        StoreRow(
            palette = palette,
            title = "Import a mini-app",
            line = "Open a .focusapp file someone shared with you.",
            action = "Choose file",
            onClick = onImportMiniApp
        )
        if (miniApps.isNotEmpty()) {
            Spacer(Modifier.height(22.dp))
            Text("My apps", color = palette.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            miniApps.forEach { app ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(app.name, color = palette.ink, fontSize = 18.sp)
                        Text(app.template, color = palette.softInk, fontSize = 14.sp)
                    }
                    Text(
                        text = "Run",
                        color = palette.ink,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.glass)
                            .border(1.dp, palette.glassBorder, CircleShape)
                            .clickable { onRunMiniApp(app) }
                            .padding(horizontal = 18.dp, vertical = 9.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        Text("Essentials", color = palette.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        essentials.forEach { app ->
            val installed = isInstalled(context, app.packageName)
            Row(
                Modifier.fillMaxWidth().padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(app.name, color = palette.ink, fontSize = 18.sp)
                    Text(
                        "${app.line} · via Google Play",
                        color = palette.softInk,
                        fontSize = 14.sp
                    )
                }
                Text(
                    text = if (installed) "Open" else "Get",
                    color = palette.ink,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.glass)
                        .border(1.dp, palette.glassBorder, CircleShape)
                        .clickable {
                            if (installed) launchPackage(context, app.packageName)
                            else openPlayListing(context, app.packageName)
                        }
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.glass)
                .border(1.dp, palette.glassBorder, RoundedCornerShape(18.dp))
                .clickable { openUrl(context, "https://f-droid.org") }
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Open-source apps via F-Droid", color = palette.ink, fontSize = 17.sp)
                Text("Free and open-source catalogue", color = palette.softInk, fontSize = 14.sp)
            }
            Text("Open", color = palette.ink, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(22.dp))
        Text(
            "Developer mini-apps (demo)",
            color = palette.ink,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            "Demo for now. Our own catalogue comes later.",
            color = palette.softInk,
            fontSize = 14.sp
        )
        Spacer(Modifier.height(8.dp))
        demoMiniApps.forEach { (name, line) ->
            val done = name in installedDemo
            Row(
                Modifier.fillMaxWidth().padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(name, color = palette.ink, fontSize = 18.sp)
                    Text(line, color = palette.softInk, fontSize = 14.sp)
                }
                Text(
                    text = if (done) "Installed" else "Install",
                    color = palette.ink,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.glass)
                        .border(1.dp, palette.glassBorder, CircleShape)
                        .clickable { installedDemo = installedDemo + name }
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                )
            }
        }
    }
}

@Composable
private fun StoreRow(
    palette: Palette,
    title: String,
    line: String,
    action: String,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.glass)
            .border(1.dp, palette.glassBorder, RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = palette.ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(line, color = palette.softInk, fontSize = 14.sp)
        }
        Text(action, color = palette.ink, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun CreateAppSheet(palette: Palette, onRun: (MiniApp) -> Unit) {
    var name by remember { mutableStateOf("") }
    var template by remember { mutableStateOf(MiniAppTemplates.names.first()) }
    var html by remember { mutableStateOf("") }
    var edited by remember { mutableStateOf(false) }
    Column {
        SheetTitle(
            palette,
            "Create my app",
            "Name, template, run. No account, no signing, no review, no fee."
        )
        SearchField(palette, name, { name = it }, "App name")
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MiniAppTemplates.names.forEach { option ->
                val selected = option == template
                Text(
                    text = option,
                    color = if (selected) Color.White else palette.ink,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (selected) Color(0xFF1C2433) else palette.glass
                        )
                        .border(1.dp, palette.glassBorder, CircleShape)
                        .clickable {
                            template = option
                            if (!edited) html = ""
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "Page text (optional). Leave empty to use the template as it is.",
            color = palette.softInk,
            fontSize = 14.sp
        )
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 110.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(palette.glass)
                .border(1.dp, palette.glassBorder, RoundedCornerShape(18.dp))
                .padding(16.dp)
        ) {
            if (html.isEmpty()) {
                Text("Simple HTML for your page", color = palette.softInk, fontSize = 16.sp)
            }
            BasicTextField(
                value = html,
                onValueChange = { html = it; edited = true },
                textStyle = TextStyle(color = palette.ink, fontSize = 15.sp),
                cursorBrush = SolidColor(palette.ink),
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(18.dp))
        PrimaryButton(palette, "Save and run") {
            val appName = name.trim().ifEmpty { "My app" }
            val page = if (html.isBlank()) MiniAppTemplates.htmlFor(template, appName) else html
            onRun(MiniApp(appName, template, page))
        }
    }
}

@Composable
private fun BuildNoteSheet(palette: Palette) {
    Column {
        SheetTitle(palette, "Build 7: what changed")
        val lines = listOf(
            "Real Kotlin launcher for Fairphone Gen 6. The web icons were mockups.",
            "Dock icons are now custom drawn: shiny, glossy, sharp, roomy.",
            "Focus OS bans no app. It bans the feed on the home screen.",
            "Maps, Gmail, and YouTube are reachable through the Focus App Store front door.",
            "Knocked off: web mockup icons, Notes, Recents, helper lines, app grid, feed.",
            "Two app paths: APK files for full Android apps, mini-apps you make yourself.",
            "Create my app: name, template, run. No account, no signing, no review, no fee.",
            "Kept: one intent bar, four dock apps, plain apps list, calm glass."
        )
        lines.forEach { line ->
            Text(line, color = palette.ink, fontSize = 16.sp, modifier = Modifier.padding(vertical = 6.dp))
        }
    }
}

// ---- Android actions ----

private fun toast(context: Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}

private fun startSafely(context: Context, intent: Intent): Boolean {
    return try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        toast(context, "That app is not on this phone yet")
        false
    }
}

private fun openUrl(context: Context, url: String) {
    startSafely(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}

private fun openYouTubeSearch(context: Context, query: String) {
    val encoded = URLEncoder.encode(query, "UTF-8")
    openUrl(context, "https://www.youtube.com/results?search_query=$encoded")
}

private fun setAlarm(context: Context, hour: Int, minute: Int) {
    val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
        putExtra(AlarmClock.EXTRA_HOUR, hour)
        putExtra(AlarmClock.EXTRA_MINUTES, minute)
        putExtra(AlarmClock.EXTRA_SKIP_UI, false)
    }
    startSafely(context, intent)
}

private fun isInstalled(context: Context, packageName: String): Boolean {
    return try {
        context.packageManager.getPackageInfo(packageName, 0)
        true
    } catch (e: Exception) {
        false
    }
}

private fun launchPackage(context: Context, packageName: String): Boolean {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
    return startSafely(context, intent)
}

private fun launchOrPlay(context: Context, name: String, packageName: String) {
    if (!launchPackage(context, packageName)) {
        toast(context, "$name is not installed yet")
        openPlayListing(context, packageName)
    }
}

private fun openPlayListing(context: Context, packageName: String) {
    val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
    if (!startSafely(context, market)) {
        openUrl(context, "https://play.google.com/store/apps/details?id=$packageName")
    }
}

private fun openPlaySearch(context: Context, query: String) {
    val encoded = URLEncoder.encode(query, "UTF-8")
    val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=$encoded"))
    if (!startSafely(context, market)) {
        openUrl(context, "https://play.google.com/store/search?q=$encoded")
    }
}

private fun openDirections(context: Context, destination: String) {
    val encoded = URLEncoder.encode(destination, "UTF-8")
    val nav = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$encoded"))
    nav.setPackage(KnownApps.MAPS_PACKAGE)
    if (!startSafely(context, nav)) {
        openUrl(context, "geo:0,0?q=$encoded")
    }
}

private fun installApk(context: Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    startSafely(context, intent)
}

private fun shareMiniApp(context: Context, app: MiniApp) {
    try {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val safeName = app.name.replace(Regex("[^A-Za-z0-9 _-]"), "").trim()
            .ifEmpty { "mini-app" }
        val file = File(dir, "$safeName.focusapp")
        file.writeText(app.toJson())
        val uri = FileProvider.getUriForFile(
            context,
            context.packageName + ".fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startSafely(context, Intent.createChooser(intent, "Share ${app.name}"))
    } catch (e: Exception) {
        toast(context, "Could not share this app")
    }
}

private fun launchableApps(context: Context): List<Pair<String, String>> {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return context.packageManager
        .queryIntentActivities(intent, 0)
        .map { it.loadLabel(context.packageManager).toString() to it.activityInfo.packageName }
        .distinctBy { it.second }
        .sortedBy { it.first.lowercase(Locale.getDefault()) }
}

private fun formatTime(hour: Int, minute: Int): String {
    val meridiem = if (hour < 12) "AM" else "PM"
    val h = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    return String.format(Locale.US, "%d:%02d %s", h, minute, meridiem)
}
