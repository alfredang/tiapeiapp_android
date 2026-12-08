package com.tertiaryinfotech.tiapei

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (BuildConfig.DEBUG) {
            // Emulator checks and store screenshots: adb extras base_url, token and role (debug builds only).
            intent?.getStringExtra("base_url")?.let { Site.baseUrl = it.trimEnd('/') }
            intent?.getStringExtra("token")?.let { vm.debugSignIn(it, intent?.getStringExtra("role")) }
            if (intent?.getBooleanExtra("signed_out", false) == true) vm.signOut()
            vm.debugTab = intent?.getStringExtra("tab")
            vm.debugClassTab = intent?.getIntExtra("class_tab", 0) ?: 0
            intent?.getIntExtra("class", 0)?.takeIf { it > 0 }?.let { vm.openClassId = it }
        }
        vm.start()
        setContent {
            AppTheme {
                val dark = P.dark
                val signedIn = vm.user != null
                // Sign-in and launch are navy, so their status bar icons are light.
                LaunchedEffect(dark, signedIn) {
                    enableEdgeToEdge(
                        statusBarStyle = if (dark || !signedIn) SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                        else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
                    )
                }
                when {
                    vm.checking -> Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(NavyTop, NavyBottom))), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color.White)
                    }
                    !signedIn -> SignInScreen(vm)
                    else -> key(vm.epoch) { MainScreen(vm) }
                }
            }
        }
    }
}

private data class Tab(val key: String, val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScreen(vm: AppViewModel) {
    val tabs = buildList {
        add(Tab("home", "Home", Icons.Filled.Home))
        add(Tab("calendar", "Calendar", Icons.Filled.CalendarMonth))
        if (vm.role == "student") add(Tab("certificates", "Certificates", Icons.Filled.WorkspacePremium))
        add(Tab("account", "Account", Icons.Filled.AccountCircle))
    }
    var current by rememberSaveable { mutableStateOf(vm.debugTab ?: "home") }
    val classId = vm.openClassId
    var classTitle by remember(classId) { mutableStateOf("Class") }
    BackHandler(enabled = classId != null || current != "home") {
        if (classId != null) vm.openClassId = null else current = "home"
    }

    Scaffold(
        containerColor = P.page,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (classId != null) classTitle else when (current) {
                            "calendar" -> "My Calendar"; "certificates" -> "Certificates"; "account" -> "Account"; else -> Site.appName
                        },
                        fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    if (classId != null) IconButton(onClick = { vm.openClassId = null }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = P.surface, titleContentColor = P.ink, navigationIconContentColor = P.ink),
            )
        },
        bottomBar = {
            if (classId == null) NavigationBar(containerColor = P.surface) {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = current == tab.key, onClick = { current = tab.key },
                        icon = { Icon(tab.icon, null) }, label = { Text(tab.label, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = P.action, selectedTextColor = P.action,
                            indicatorColor = P.action.copy(alpha = 0.12f), unselectedIconColor = P.muted, unselectedTextColor = P.muted),
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (classId != null) ClassScreen(vm, classId) { classTitle = it }
            else when (current) {
                "calendar" -> CalendarScreen(vm)
                "certificates" -> if (vm.role == "student") CertificatesScreen(vm) else HomeScreen(vm)
                "account" -> AccountScreen(vm)
                else -> HomeScreen(vm)
            }
        }
    }
}
