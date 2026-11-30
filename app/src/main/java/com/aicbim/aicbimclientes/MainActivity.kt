package com.aicbim.aicbimclientes

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aicbim.aicbimclientes.data.SupabaseClient
import com.aicbim.aicbimclientes.di.AppContainer
import com.aicbim.aicbimclientes.domain.model.PortalResult
import com.aicbim.aicbimclientes.domain.model.Project
import com.aicbim.aicbimclientes.presentation.components.AicBrandGradient
import com.aicbim.aicbimclientes.presentation.components.BimViewerScreen
import com.aicbim.aicbimclientes.presentation.components.ProjectCard
import com.aicbim.aicbimclientes.presentation.components.aicFieldColors
import com.aicbim.aicbimclientes.presentation.navigation.BottomNavItem
import com.aicbim.aicbimclientes.presentation.screens.auth.forgot.ForgotPasswordScreen
import com.aicbim.aicbimclientes.presentation.screens.auth.login.LoginScreen
import com.aicbim.aicbimclientes.presentation.screens.auth.register.RegisterScreen
import com.aicbim.aicbimclientes.presentation.screens.profile.ProfileScreen
import com.aicbim.aicbimclientes.presentation.screens.quotes.QuotesScreen
import com.aicbim.aicbimclientes.ui.theme.AICBIMClientesTheme
import com.aicbim.aicbimclientes.ui.theme.AicBackground
import com.aicbim.aicbimclientes.ui.theme.AicBorder
import com.aicbim.aicbimclientes.ui.theme.AicCritical
import com.aicbim.aicbimclientes.ui.theme.AicNavy
import com.aicbim.aicbimclientes.ui.theme.AicSurface
import com.aicbim.aicbimclientes.ui.theme.AicSurfaceSubtle
import com.aicbim.aicbimclientes.ui.theme.AicTeal
import com.aicbim.aicbimclientes.ui.theme.AicTealDeep
import com.aicbim.aicbimclientes.ui.theme.AicTealLight
import com.aicbim.aicbimclientes.ui.theme.AicTealSoft
import com.aicbim.aicbimclientes.ui.theme.AicTextDark
import com.aicbim.aicbimclientes.ui.theme.AicTextLight
import com.aicbim.aicbimclientes.ui.theme.AicTextMuted
import com.aicbim.aicbimclientes.ui.theme.AicWhatsApp
import com.aicbim.aicbimclientes.ui.theme.AicWhatsAppBg
import com.aicbim.aicbimclientes.ui.theme.AicWhatsAppBorder
import com.aicbim.aicbimclientes.ui.theme.AicWhatsAppText
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val deepLinkState = mutableStateOf<String?>(null)

    private fun publicacionIdFrom(intent: Intent?): String? = intent?.data?.let { uri ->
        when {
            uri.scheme.equals("aicbim", ignoreCase = true) &&
                uri.host.equals("publicaciones", ignoreCase = true) -> uri.lastPathSegment
            uri.path?.contains("/publicaciones/") == true -> uri.lastPathSegment
            else -> null
        }
    }?.takeIf { it.isNotBlank() }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val id = publicacionIdFrom(intent)
        if (id != null) {
            setIntent(intent)
            this.intent.data = null
            deepLinkState.value = id
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        deepLinkState.value = publicacionIdFrom(intent)
        intent.data = null

        setContent {
            val deepLinkPublicacionId by deepLinkState
            AICBIMClientesTheme {
                var currentScreen by remember { mutableStateOf("session_check") }

                LaunchedEffect(Unit) {
                    val authenticated = withContext(Dispatchers.IO) {
                        SupabaseClient.client.auth.awaitInitialization()
                        SupabaseClient.client.auth.currentSessionOrNull() != null
                    }
                    currentScreen = if (authenticated) "home" else "login"
                }

                var activeViewerTitle by remember { mutableStateOf("") }
                var activeViewerUrl by remember { mutableStateOf("") }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        when (currentScreen) {
                            "session_check" -> Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.horizontalGradient(AicBrandGradient)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = AicTealLight, strokeWidth = 2.5.dp)
                            }
                            "login" -> LoginScreen(
                                onNavigateToRegister = { currentScreen = "register" },
                                onNavigateToForgotPassword = { currentScreen = "forgot_password" },
                                onLoginSuccess = { currentScreen = "home" }
                            )
                            "register" -> RegisterScreen(
                                onNavigateToLogin = { currentScreen = "login" }
                            )
                            "forgot_password" -> ForgotPasswordScreen(
                                onBackToLogin = { currentScreen = "login" }
                            )
                            "home" -> HomeShell(
                                onLogout = { currentScreen = "login" },
                                initialPublicacionId = deepLinkPublicacionId,
                                onDeepLinkConsumed = { deepLinkState.value = null },
                                onOpenViewer = { title, url ->
                                    activeViewerTitle = title
                                    activeViewerUrl = url
                                    currentScreen = "viewer"
                                }
                            )
                            "viewer" -> BimViewerScreen(
                                projectTitle = activeViewerTitle,
                                viewerUrl = activeViewerUrl,
                                onBack = { currentScreen = "home" }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun downloadBimPdfReport(context: Context, url: String, fileName: String) {
    try {
        val request = DownloadManager.Request(Uri.parse(url)).apply {
            setTitle("Descargando $fileName")
            setDescription("Informe técnico AIC BIM...")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "$fileName.pdf")
            setAllowedOverMetered(true)
            setAllowedOverRoaming(true)
        }

        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        manager.enqueue(request)
        Toast.makeText(context, "Iniciando descarga del reporte técnico", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Log.e("AIC_BIM", "Error descargando archivo", e)
        Toast.makeText(context, "No se pudo iniciar la descarga del PDF", Toast.LENGTH_SHORT).show()
    }
}

// ==========================================
// CONTENEDOR CON BOTTOM NAV (Proyectos / Cotizaciones / Perfil)
// ==========================================
@Composable
fun HomeShell(
    onLogout: () -> Unit,
    onOpenViewer: (title: String, url: String) -> Unit,
    initialPublicacionId: String? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    var selectedTab by remember {
        mutableStateOf(if (initialPublicacionId.isNullOrBlank()) BottomNavItem.PROYECTOS else BottomNavItem.COTIZACIONES)
    }
    var publicacionDeepLink by remember { mutableStateOf(initialPublicacionId) }

    LaunchedEffect(initialPublicacionId) {
        if (!initialPublicacionId.isNullOrBlank()) {
            publicacionDeepLink = initialPublicacionId
            selectedTab = BottomNavItem.COTIZACIONES
        }
    }

    Scaffold(
        containerColor = AicSurface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar(containerColor = AicSurface) {
                BottomNavItem.values().forEach { item ->
                    NavigationBarItem(
                        selected = selectedTab == item,
                        onClick = { selectedTab = item },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AicNavy,
                            selectedTextColor = AicNavy,
                            indicatorColor = AicTealSoft,
                            unselectedIconColor = AicTextLight,
                            unselectedTextColor = AicTextLight
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (selectedTab) {
                BottomNavItem.PROYECTOS -> HomeScreen(onOpenViewer = onOpenViewer)
                BottomNavItem.COTIZACIONES -> QuotesScreen(
                    initialPublicacionId = publicacionDeepLink,
                    onDeepLinkConsumed = {
                        publicacionDeepLink = null
                        onDeepLinkConsumed()
                    }
                )
                BottomNavItem.PERFIL -> ProfileScreen(
                    onLogout = onLogout,
                    onOpenPublicacion = {
                        publicacionDeepLink = it
                        selectedTab = BottomNavItem.COTIZACIONES
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenViewer: (title: String, url: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val detailSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val projects = remember { mutableStateListOf<Project>() }
    var isLoading by remember { mutableStateOf(true) }
    var selectedProject by remember { mutableStateOf<Project?>(null) }
    var selectedFilter by remember { mutableStateOf("Todos") }

    fun loadProjects() {
        scope.launch(Dispatchers.IO) {
            try {
                val list = when (val result = AppContainer.clientPortalRepository.getProjects()) {
                    is PortalResult.Success -> result.value.filterNot {
                        it.status.equals("En revisión", ignoreCase = true)
                    }
                    is PortalResult.Error -> {
                        Log.e("AIC_BIM", "Error cargando proyectos: ${result.message}")
                        emptyList()
                    }
                }

                withContext(Dispatchers.Main) {
                    projects.clear()
                    projects.addAll(list)
                    isLoading = false
                }
            } catch (e: Exception) {
                Log.e("AIC_BIM", "Error cargando proyectos", e)
                withContext(Dispatchers.Main) {
                    isLoading = false
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        loadProjects()
    }

    val filteredProjects by remember(projects, selectedFilter) {
        derivedStateOf {
            projects.filter {
                when (selectedFilter) {
                    "En progreso" -> it.status.equals("En progreso", ignoreCase = true)
                    "Completados" -> it.status.equals("Completado", ignoreCase = true) || it.status.equals("Aprobado", ignoreCase = true)
                    else -> true
                }
            }
        }
    }

    val currentUser = SupabaseClient.client.auth.currentUserOrNull()
    val clientCompanyName = remember(currentUser) {
        val meta = currentUser?.userMetadata
        val clientType = meta?.get("client_type")?.toString()?.replace("\"", "")?.trim()
        val fullNameVal = meta?.get("full_name")?.toString()?.replace("\"", "")?.trim()
        val companyVal = meta?.get("company")?.toString()?.replace("\"", "")?.trim()

        when {
            clientType == "natural" && !fullNameVal.isNullOrBlank() && fullNameVal != "null" -> fullNameVal
            !companyVal.isNullOrBlank() && companyVal != "null" -> companyVal
            !fullNameVal.isNullOrBlank() && fullNameVal != "null" -> fullNameVal
            else -> "Cliente AIC BIM"
        }
    }

    Scaffold(
        containerColor = AicNavy,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(AicBrandGradient))
                .padding(padding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(bottom = 16.dp, top = 8.dp, start = 20.dp, end = 20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(AicTealLight)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "INGENIERÍA • ARQUITECTURA • CONSTRUCCIÓN",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AicTealLight,
                            letterSpacing = 0.8.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = clientCompanyName,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .background(AicBackground)
                        .padding(top = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Todos", "En progreso", "Completados").forEach { filter ->
                            val isSelected = selectedFilter == filter
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) AicNavy else AicSurface,
                                border = BorderStroke(1.dp, if (isSelected) AicNavy else AicBorder),
                                modifier = Modifier.clickable { selectedFilter = filter }
                            ) {
                                Text(
                                    text = filter,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) Color.White else AicTextMuted,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (isLoading) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = AicTeal, strokeWidth = 2.5.dp)
                        }
                    } else if (filteredProjects.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No hay proyectos en esta categoría.", color = AicTextLight, fontSize = 13.5.sp)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp)
                        ) {
                            items(
                                items = filteredProjects,
                                key = { it.id ?: it.projectCode }
                            ) { item ->
                                ProjectCard(
                                    projectCode = item.projectCode,
                                    title = item.title,
                                    discipline = item.discipline,
                                    status = item.status,
                                    progress = item.progress,
                                    deliveryDate = item.deliveryDate,
                                    clientName = clientCompanyName,
                                    onClick = { selectedProject = item }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ==========================================
    // MODAL DETALLE DE PROYECTO & PERSISTENCIA SUPABASE
    // ==========================================
    selectedProject?.let { project ->
        var feedbackText by remember(project.id) { mutableStateOf(project.clientFeedback ?: "") }
        var selectedIssueType by remember(project.id) { mutableStateOf(project.feedbackType ?: "Consulta General") }
        var locationText by remember(project.id) { mutableStateOf(project.feedbackLocation ?: "") }
        var selectedPriority by remember(project.id) { mutableStateOf(project.feedbackPriority ?: "Media") }
        var isSavingFeedback by remember { mutableStateOf(false) }

        val viewerUrl = project.viewerUrl.orEmpty()
        val reportUrl = project.reportUrl.orEmpty()
        val lodSteps = listOf("LOD 200", "LOD 300", "LOD 350", "LOD 400")

        var currentLodIndex by remember(project.id) {
            val initial = when {
                project.progress >= 0.9f -> 3f
                project.progress >= 0.6f -> 2f
                project.progress >= 0.3f -> 1f
                else -> 0f
            }
            mutableFloatStateOf(initial)
        }

        ModalBottomSheet(
            onDismissRequest = { selectedProject = null },
            sheetState = detailSheetState,
            containerColor = AicSurface,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 32.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = AicBackground,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = project.projectCode,
                                color = AicNavy,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = project.currentVersion ?: "Rev. C (Vigente)",
                            color = AicTextMuted,
                            fontSize = 11.sp
                        )
                    }

                    Surface(
                        color = AicTealSoft,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = project.status,
                            color = AicTealDeep,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = project.title,
                    fontSize = 18.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AicNavy,
                    lineHeight = 24.sp
                )
                Text(
                    text = project.discipline,
                    fontSize = 12.5.sp,
                    color = AicTealDeep,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 2.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    color = AicSurfaceSubtle,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AicBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Empresa Titular", fontSize = 10.sp, color = AicTextLight)
                            Text(clientCompanyName, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Contrato", fontSize = 10.sp, color = AicTextLight)
                            Text(project.contractNumber ?: "CTR-BIM-2026-01", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = AicTextMuted)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // TARJETA WHATSAPP
                Surface(
                    color = AicWhatsAppBg,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AicWhatsAppBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = CircleShape,
                                color = AicWhatsApp,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("💬", fontSize = 18.sp)
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = "Coordinación Directa",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AicWhatsAppText
                                )
                                Text(
                                    text = project.coordinatorName ?: "Ing. Analí Quispe Rodríguez",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AicTextDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Abrir chat de WhatsApp",
                                    fontSize = 10.5.sp,
                                    color = AicWhatsAppText
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Button(
                            onClick = {
                                val phone = project.coordinatorPhone ?: "+51987654321"
                                val url = "https://api.whatsapp.com/send?phone=${phone.replace("+", "").trim()}&text=Hola,%20consulta%20técnica%20sobre%20el%20proyecto%20${project.projectCode}"
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                context.startActivity(intent)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AicWhatsApp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text("WhatsApp", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    color = AicSurfaceSubtle,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AicBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Entrega", fontSize = 10.sp, color = AicTextLight)
                            Text(project.deliveryDate, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
                        }
                        Box(modifier = Modifier.height(20.dp).width(1.dp).background(AicBorder))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Avance", fontSize = 10.sp, color = AicTextLight)
                            Text("${(project.progress * 100).toInt()}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AicTealDeep)
                        }
                        Box(modifier = Modifier.height(20.dp).width(1.dp).background(AicBorder))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Formato", fontSize = 10.sp, color = AicTextLight)
                            Text("IFC / RVT", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text("Avance del Modelo (Nivel LOD)", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
                Text("Definido por el equipo técnico según el avance real.", fontSize = 10.sp, color = AicTextLight)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    lodSteps.forEachIndexed { index, label ->
                        val isActive = index <= currentLodIndex.toInt()
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isActive) AicTealSoft else AicSurfaceSubtle,
                            border = BorderStroke(1.dp, if (isActive) AicTeal else AicBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isActive) AicTealDeep else AicTextLight,
                                modifier = Modifier.padding(vertical = 7.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        if (viewerUrl.isBlank()) {
                            Toast.makeText(context, "El visor de este proyecto aún no fue publicado.", Toast.LENGTH_SHORT).show()
                        } else {
                            val pTitle = project.title
                            selectedProject = null
                            onOpenViewer(pTitle, viewerUrl)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AicNavy),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text("Abrir Visor 3D y Planos en la App", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AicBorder),
                        color = AicSurface,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clickable {
                                if (reportUrl.isBlank()) {
                                    Toast.makeText(context, "El reporte de este proyecto aún no fue publicado.", Toast.LENGTH_SHORT).show()
                                } else {
                                    val embeddedUrl = "https://docs.google.com/viewer?embedded=true&url=" + Uri.encode(reportUrl)
                                    val pTitle = "Reporte - ${project.projectCode}"
                                    selectedProject = null
                                    onOpenViewer(pTitle, embeddedUrl)
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Ver Reporte PDF", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = AicTextMuted)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AicTeal.copy(alpha = 0.35f)),
                        color = AicTealSoft,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clickable {
                                if (reportUrl.isBlank()) {
                                    Toast.makeText(context, "El reporte de este proyecto aún no fue publicado.", Toast.LENGTH_SHORT).show()
                                } else {
                                    val safeCode = project.projectCode.replace("[^a-zA-Z0-9.-]".toRegex(), "_")
                                    downloadBimPdfReport(context, reportUrl, "Reporte_BIM_${safeCode}")
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Descargar PDF", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = AicTealDeep)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = AicBackground, thickness = 1.dp)
                Spacer(modifier = Modifier.height(14.dp))

                Text("¿Tienes una consulta sobre tu proyecto?", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AicNavy)
                Text("Escríbela aquí y el equipo de ingeniería la revisará.", fontSize = 10.5.sp, color = AicTextLight)

                Spacer(modifier = Modifier.height(8.dp))

                val issueTypes = listOf("Consulta General", "Reportar un Problema", "Solicitar Cambio", "Duda sobre Medidas")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    issueTypes.forEach { type ->
                        val isSelected = selectedIssueType == type
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isSelected) AicBackground else AicSurface,
                            border = BorderStroke(1.dp, if (isSelected) AicNavy else AicBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedIssueType = type }
                        ) {
                            Text(
                                text = type,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) AicNavy else AicTextMuted,
                                modifier = Modifier.padding(vertical = 5.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = locationText,
                    onValueChange = { locationText = it },
                    placeholder = { Text("Ubicación: Ej. Nivel 3 - Eje C-2", fontSize = 11.5.sp, color = AicTextLight) },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = aicFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = feedbackText,
                    onValueChange = { feedbackText = it },
                    placeholder = { Text("Detalle de la observación...", fontSize = 11.5.sp, color = AicTextLight) },
                    maxLines = 2,
                    shape = RoundedCornerShape(8.dp),
                    colors = aicFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                // PERSISTENCIA REAL DE OBSERVACIONES TÉCNICAS EN SUPABASE
                Button(
                    onClick = {
                        isSavingFeedback = true
                        scope.launch(Dispatchers.IO) {
                            try {
                                project.id?.let { pId ->
                                    SupabaseClient.client.postgrest["projects"].update(
                                        {
                                            set("client_feedback", feedbackText)
                                            set("feedback_type", selectedIssueType)
                                            set("feedback_location", locationText)
                                            set("feedback_priority", selectedPriority)
                                        }
                                    ) {
                                        filter { eq("id", pId) }
                                    }
                                }
                                loadProjects()
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, "Observación guardada y sincronizada en Supabase", Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: Exception) {
                                Log.e("AIC_BIM", "Error al guardar feedback en Supabase", e)
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, "Error al sincronizar con Supabase", Toast.LENGTH_SHORT).show()
                                }
                            } finally {
                                withContext(Dispatchers.Main) {
                                    isSavingFeedback = false
                                }
                            }
                        }
                    },
                    enabled = !isSavingFeedback,
                    colors = ButtonDefaults.buttonColors(containerColor = AicTealDeep),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().height(40.dp)
                ) {
                    Text(
                        text = if (isSavingFeedback) "Sincronizando..." else "Registrar Observación Técnica",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                TextButton(
                    onClick = { selectedProject = null },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cerrar Detalle", color = AicTextLight, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}