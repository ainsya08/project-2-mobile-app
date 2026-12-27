package com.example.a210042_nurainsyafiyah_drnorizal_project2

import android.Manifest
import android.app.Application
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.a210042_nurainsyafiyah_drnorizal_project2.api.LibraryApiClient
import com.example.a210042_nurainsyafiyah_drnorizal_project2.api.QuoteApiClient
import com.example.a210042_nurainsyafiyah_drnorizal_project2.firebase.CommunityRepository
import com.example.a210042_nurainsyafiyah_drnorizal_project2.firebase.CommunityTask
import com.example.a210042_nurainsyafiyah_drnorizal_project2.sensor.LocationHelper
import com.example.a210042_nurainsyafiyah_drnorizal_project2.ui.theme.*
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import java.text.SimpleDateFormat
import java.util.*

// ================== DATA ==================

data class MiniPlaylist(
    val id: String = "",
    val title: String,
    val tasks: String,
    val emoji: String
)

data class DueWorkCard(
    val title: String,
    val subtitle: String,
    val emoji: String,
    val gradient: List<Color>,
    val isUrgent: Boolean,
    val isFinished: Boolean,
    val categoryId: String
)

val defaultMiniPlaylists = listOf(
    MiniPlaylist("1", "Assignments", "", "📝"),
    MiniPlaylist("2", "FYP Work", "", "📊"),
    MiniPlaylist("3", "Hackathon", "", "💻"),
    MiniPlaylist("4", "Notes", "", "📒"),
    MiniPlaylist("5", "Reading", "", "📚"),
    MiniPlaylist("6", "Revision", "", "✏️"),
    MiniPlaylist("7", "Lab Report", "", "🔬"),
    MiniPlaylist("8", "Group Project", "", "👥")
)

fun taskCountLabel(tasks: List<TaskEntity>, categoryId: String): String {
    if (categoryId.isBlank()) return "0 tasks"

    val count = tasks.count { it.categoryId == categoryId }

    return if (count == 0) "No tasks" else "$count tasks"
}

// Buka lokasi dalam aplikasi peta
fun openMap(context: Context, uri: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
    }
}

// ================== VIEWMODEL ==================

class TaskViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TaskRepository

    val allTasks: StateFlow<List<TaskEntity>>
    val allCategories: StateFlow<List<CategoryEntity>>

    var isDarkMode by mutableStateOf(true)
        private set

    var categories by mutableStateOf(defaultMiniPlaylists)
        private set

    private val quoteApi = QuoteApiClient.service
    private val communityRepo = CommunityRepository()
    private val locationHelper = LocationHelper(application)

    var currentQuote by mutableStateOf("Loading...")
        private set

    var communityTasks by mutableStateOf<List<CommunityTask>>(emptyList())
        private set

    var currentLocation by mutableStateOf<String?>(null)
        private set

    var nearbyLibraries by mutableStateOf<List<String>>(emptyList())
        private set

    var isLoadingLibraries by mutableStateOf(false)
        private set

    init {
        val database = AppDatabase.getDatabase(application)

        repository = TaskRepository(
            database.taskDao(),
            database.categoryDao()
        )

        allTasks = repository.allTasks.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allCategories = repository.allCategories.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        viewModelScope.launch {
            repository.seedCategoriesIfEmpty(defaultMiniPlaylists)
        }

        viewModelScope.launch {
            repository.allCategories.collect { dbCats ->
                if (dbCats.isNotEmpty()) {
                    categories = dbCats.map {
                        MiniPlaylist(it.id, it.title, "", it.emoji)
                    }
                }
            }
        }
    }

    fun toggleTheme() {
        isDarkMode = !isDarkMode
    }

    fun addTask(
        title: String,
        dueDate: String,
        dueTime: String,
        categoryId: String
    ) {
        viewModelScope.launch {
            repository.insert(
                TaskEntity(
                    title = title,
                    dueDate = dueDate,
                    dueTime = dueTime,
                    categoryId = categoryId
                )
            )
        }
    }

    fun toggleDone(task: TaskEntity) {
        viewModelScope.launch {
            repository.update(task.copy(isDone = !task.isDone))
        }
    }

    fun editTask(
        task: TaskEntity,
        newTitle: String,
        newDueDate: String,
        newDueTime: String
    ) {
        if (newTitle.isBlank()) return

        viewModelScope.launch {
            repository.update(
                task.copy(
                    title = newTitle,
                    dueDate = newDueDate,
                    dueTime = newDueTime
                )
            )
        }
    }

    fun updateCategory(
        id: String,
        newTitle: String,
        newEmoji: String
    ) {
        viewModelScope.launch {
            repository.updateCategory(
                CategoryEntity(id, newTitle, newEmoji)
            )
        }
    }

    fun getEmojiForCategory(categoryId: String): String =
        categories.find { it.id == categoryId }?.emoji ?: "📝"

    fun fetchQuote() {
        viewModelScope.launch {
            try {
                val q = quoteApi.getRandomQuote()
                currentQuote = "\"${q.q}\" — ${q.a}"
            } catch (e: Exception) {
                currentQuote = "Quote unavailable"
            }
        }
    }

    fun shareToCommunity(task: TaskEntity) {
        viewModelScope.launch {
            communityRepo.shareTask(
                CommunityTask(
                    title = task.title,
                    category = getEmojiForCategory(task.categoryId),
                    sharedBy = "Nurain",
                    timestamp = System.currentTimeMillis()
                )
            )

            loadCommunity()
        }
    }

    fun loadCommunity() {
        viewModelScope.launch {
            communityTasks = communityRepo.getCommunityTasks()
        }
    }

    fun fetchLocation() {
        viewModelScope.launch {
            val loc = locationHelper.getLocation()

            currentLocation = if (loc != null) {
                "Lat: ${"%.4f".format(loc.latitude)}, Lng: ${"%.4f".format(loc.longitude)}"
            } else {
                "Location unavailable"
            }
        }
    }

    // ================== NEARBY LIBRARIES ==================

    fun searchNearbyLibraries() {
        if (isLoadingLibraries) return

        isLoadingLibraries = true

        viewModelScope.launch {
            try {
                val loc = locationHelper.getLocation()

                if (loc == null) {
                    nearbyLibraries = listOf(
                        "Location unavailable. Please tap 'Get' first and allow location permission."
                    )
                    return@launch
                }

                val result = LibraryApiClient.searchLibraries(
                    loc.latitude,
                    loc.longitude
                )

                val libraries = result.elements.mapNotNull { element ->

                    val tags = element.tags

                    val name = tags?.get("name")
                        ?: tags?.get("name:en")

                    val lat = element.bestLat
                    val lon = element.bestLon

                    // Paparkan lokasi yang mempunyai nama dan koordinat.
                    if (name.isNullOrBlank() || lat == null || lon == null) {
                        return@mapNotNull null
                    }

                    // FIX: Gunakan safe call kerana tags boleh bernilai null.
                    val address = tags?.get("addr:full")
                        ?: listOfNotNull(
                            tags?.get("addr:housenumber"),
                            tags?.get("addr:street"),
                            tags?.get("addr:city")
                        ).joinToString(", ").ifBlank {
                            null
                        }

                    val addressText = address?.let {
                        " — $it"
                    } ?: ""

                    "$name$addressText (${
                        "%.5f".format(Locale.US, lat)
                    }, ${
                        "%.5f".format(Locale.US, lon)
                    })"

                }.distinct().take(15)

                nearbyLibraries = libraries.ifEmpty {
                    listOf(
                        "No named libraries found in OpenStreetMap data within 5km."
                    )
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                nearbyLibraries = listOf(
                    "Unable to contact the library servers. Last error: ${
                        e.message ?: e.javaClass.simpleName
                    }"
                )

            } finally {
                isLoadingLibraries = false
            }
        }
    }
}

// ================== MAIN ==================

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContent {
            MainAppNavigation()
        }
    }
}

@Composable
fun MainAppNavigation() {

    val navController = rememberNavController()
    val viewModel: TaskViewModel = viewModel()
    val tasks by viewModel.allTasks.collectAsState()

    AppTheme(darkTheme = viewModel.isDarkMode) {

        NavHost(
            navController = navController,
            startDestination = "home"
        ) {

            composable("home") {
                MainAppScaffold(
                    navController,
                    viewModel,
                    tasks,
                    viewModel.isDarkMode
                ) {
                    viewModel.toggleTheme()
                }
            }

            composable("detail/{categoryId}/{title}/{emoji}") { backStackEntry ->

                DetailScreen(
                    backStackEntry.arguments?.getString("categoryId") ?: "",
                    backStackEntry.arguments?.getString("title") ?: "",
                    backStackEntry.arguments?.getString("emoji") ?: "",
                    navController,
                    viewModel,
                    tasks
                )
            }

            composable("add_task/{categoryId}") { backStackEntry ->

                AddTaskScreen(
                    backStackEntry.arguments?.getString("categoryId") ?: "",
                    navController,
                    viewModel
                )
            }
        }
    }
}

// ================== MAIN SCAFFOLD ==================

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MainAppScaffold(
    navController: NavController,
    viewModel: TaskViewModel,
    tasks: List<TaskEntity>,
    isDarkMode: Boolean,
    onToggleTheme: () -> Unit
) {

    val colors = LocalAppColors.current

    var selectedTab by remember { mutableStateOf(0) }

    val tabs = listOf(
        "Home",
        "Search",
        "Summary",
        "Community",
        "About"
    )

    val drawerState = rememberDrawerState(
        initialValue = DrawerValue.Closed
    )

    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ProfileDrawerContent(
                isDarkMode,
                onToggleTheme,
                onClose = {
                    scope.launch {
                        drawerState.close()
                    }
                }
            )
        }
    ) {

        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                BottomNavBar(
                    tabs,
                    selectedTab,
                    onSelect = {
                        selectedTab = it
                    }
                )
            }
        ) { innerPadding ->

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(colors.bgTop, colors.bgTop)
                        )
                    )
            ) {

                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        (
                                slideInVertically(initialOffsetY = { it / 2 }) + fadeIn()
                                ) togetherWith (
                                slideOutVertically(targetOffsetY = { -it / 2 }) + fadeOut()
                                )
                    },
                    label = "screenTransition"
                ) { tab ->

                    when (tab) {

                        0 -> HomeContent(
                            Modifier.padding(innerPadding),
                            navController,
                            viewModel,
                            tasks,
                            onOpenProfile = {
                                scope.launch {
                                    drawerState.open()
                                }
                            }
                        )

                        1 -> SearchScreen(
                            Modifier.padding(innerPadding),
                            tasks
                        )

                        2 -> SummaryScreen(
                            Modifier.padding(innerPadding),
                            tasks
                        )

                        3 -> CommunityScreen(
                            viewModel,
                            Modifier.padding(innerPadding)
                        )

                        4 -> AboutScreen(
                            Modifier.padding(innerPadding)
                        )
                    }
                }
            }
        }
    }
}

// ================== DRAWER ==================

@Composable
fun ProfileDrawerContent(
    isDarkMode: Boolean,
    onToggleTheme: () -> Unit,
    onClose: () -> Unit
) {

    val colors = LocalAppColors.current

    ModalDrawerSheet(
        modifier = Modifier.width(300.dp),
        drawerContainerColor = colors.bgCard,
        drawerShape = RoundedCornerShape(
            topEnd = 20.dp,
            bottomEnd = 20.dp
        )
    ) {

        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(16.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(colors.gradientStart, colors.gradientEnd)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "N",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    )
                }

                Spacer(Modifier.weight(1f))

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.bgCardHi)
                        .clickable {
                            onToggleTheme()
                        },
                    contentAlignment = Alignment.Center
                ) {

                    Icon(
                        imageVector = if (isDarkMode) {
                            Icons.Filled.LightMode
                        } else {
                            Icons.Filled.DarkMode
                        },
                        contentDescription = "Toggle theme",
                        tint = if (isDarkMode) {
                            Color(0xFFFCD34D)
                        } else {
                            colors.gradientStart
                        }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                "Nurain Syafiyah",
                color = colors.textMain,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "A210042",
                color = colors.textMuted,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(4.dp))

            Text(
                "View profile",
                color = colors.gradientStart,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(24.dp))

            HorizontalDivider(
                color = colors.textMuted.copy(alpha = 0.15f)
            )

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { }
                    .padding(
                        vertical = 14.dp,
                        horizontal = 8.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Icon(
                    Icons.Filled.Settings,
                    contentDescription = null,
                    tint = colors.textMain
                )

                Spacer(Modifier.width(16.dp))

                Text(
                    "Settings and privacy",
                    color = colors.textMain,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.weight(1f))

            TextButton(
                onClick = onClose,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Close",
                    color = colors.textMuted
                )
            }
        }
    }
}

// ================== HOME ==================

@Composable
fun HomeContent(
    modifier: Modifier = Modifier,
    navController: NavController,
    viewModel: TaskViewModel,
    tasks: List<TaskEntity>,
    onOpenProfile: () -> Unit
) {

    val colors = LocalAppColors.current

    val dueWorkCards = tasks.map { task ->

        DueWorkCard(
            title = task.title,
            subtitle = "Due: ${task.dueDate} • ${task.dueTime}",
            emoji = viewModel.getEmojiForCategory(task.categoryId),
            gradient = listOf(
                colors.gradientStart,
                colors.gradientEnd
            ),
            isUrgent = false,
            isFinished = task.isDone,
            categoryId = task.categoryId
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = 24.dp
        )
    ) {

        item {
            TopGreeting(onProfileClick = onOpenProfile)
        }

        item {
            MiniPlaylistGrid(
                viewModel,
                tasks,
                onCardClick = {
                    navController.navigate(
                        "detail/${it.id}/${it.title}/${it.emoji}"
                    )
                }
            )
        }

        item {
            Spacer(Modifier.height(6.dp))
        }

        if (dueWorkCards.isNotEmpty()) {

            item {
                SectionTitle("Due Work")
            }

            item {
                DueWorkRow(
                    items = dueWorkCards,
                    onCardClick = {
                        navController.navigate(
                            "detail/${it.categoryId}/${it.title}/${it.emoji}"
                        )
                    }
                )
            }
        }
    }
}

@Composable
fun TopGreeting(onProfileClick: () -> Unit) {

    val colors = LocalAppColors.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.weight(1f)
        ) {

            Text(
                "Good evening,",
                color = colors.textMuted,
                fontSize = 12.sp
            )

            Text(
                "Nurain (A210042) 👋",
                color = colors.textMain,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Box(
            modifier = Modifier
                .size(42.dp)
                .shadow(
                    10.dp,
                    CircleShape,
                    ambientColor = colors.gradientStart,
                    spotColor = colors.gradientEnd
                )
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(colors.gradientStart, colors.gradientEnd)
                    )
                )
                .border(
                    1.5.dp,
                    Color.White.copy(alpha = 0.25f),
                    CircleShape
                )
                .clickable {
                    onProfileClick()
                },
            contentAlignment = Alignment.Center
        ) {

            Text(
                "N",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
fun MiniPlaylistGrid(
    viewModel: TaskViewModel,
    tasks: List<TaskEntity>,
    onCardClick: (MiniPlaylist) -> Unit
) {

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        viewModel.categories.chunked(2).forEach { rowItems ->

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                rowItems.forEach { item ->

                    val updatedItem = item.copy(
                        tasks = taskCountLabel(tasks, item.id)
                    )

                    MiniPlaylistCard(
                        updatedItem,
                        Modifier.weight(1f)
                    ) {
                        onCardClick(updatedItem)
                    }
                }

                if (rowItems.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun MiniPlaylistCard(
    item: MiniPlaylist,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {

    val colors = LocalAppColors.current

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(colors.bgCard)
            .clickable {
                onClick()
            }
            .height(58.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Box(
            modifier = Modifier
                .size(58.dp)
                .background(colors.bgCardHi),
            contentAlignment = Alignment.Center
        ) {
            Text(
                item.emoji,
                fontSize = 24.sp
            )
        }

        Spacer(Modifier.width(10.dp))

        Column(
            Modifier.padding(end = 6.dp)
        ) {

            Text(
                item.title,
                color = colors.textMain,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                item.tasks,
                color = colors.textMuted,
                fontSize = 9.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SectionTitle(title: String) {

    Text(
        title,
        color = LocalAppColors.current.textMain,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold
    )
}

@Composable
fun DueWorkRow(
    items: List<DueWorkCard>,
    onCardClick: (DueWorkCard) -> Unit
) {

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        items(items) { card ->

            DueWorkCardItem(card) {
                onCardClick(card)
            }
        }
    }
}

@Composable
fun DueWorkCardItem(
    card: DueWorkCard,
    onClick: () -> Unit
) {

    val colors = LocalAppColors.current

    Column(
        Modifier.width(170.dp)
    ) {

        Box(
            modifier = Modifier
                .size(170.dp)
                .shadow(
                    12.dp,
                    RoundedCornerShape(14.dp),
                    ambientColor = card.gradient.first(),
                    spotColor = card.gradient.first()
                )
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(card.gradient)
                )
                .clickable {
                    onClick()
                }
        ) {

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.25f))
                    .padding(
                        horizontal = 7.dp,
                        vertical = 3.dp
                    )
            ) {

                Text(
                    if (card.isFinished) "DONE" else "TASK",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {

                Text(
                    card.emoji,
                    fontSize = 48.sp
                )
            }

            Text(
                card.title,
                color = Color.Black,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(8.dp))

        Text(
            card.subtitle,
            color = colors.textMuted,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ================== SEARCH ==================

@Composable
fun SearchScreen(
    modifier: Modifier = Modifier,
    tasks: List<TaskEntity>
) {

    val colors = LocalAppColors.current

    var searchQuery by remember {
        mutableStateOf("")
    }

    var searchTriggered by remember {
        mutableStateOf(false)
    }

    val searchResults =
        if (searchTriggered && searchQuery.isNotBlank()) {
            tasks.filter {
                it.title.contains(searchQuery, ignoreCase = true)
            }
        } else {
            emptyList()
        }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.bgCardHi),
                contentAlignment = Alignment.Center
            ) {

                Text(
                    "👤",
                    fontSize = 20.sp
                )
            }

            Spacer(Modifier.width(16.dp))

            Text(
                "Search",
                color = colors.textMain,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = {
                searchQuery = it
                searchTriggered = false
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            placeholder = {
                Text(
                    "Which task are you looking for?",
                    color = colors.textMuted,
                    fontSize = 14.sp
                )
            },
            trailingIcon = {
                IconButton(
                    onClick = {
                        searchTriggered = searchQuery.isNotBlank()
                    }
                ) {

                    Icon(
                        Icons.Filled.Search,
                        contentDescription = "Search",
                        tint = colors.gradientStart
                    )
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.bgCardHi,
                unfocusedContainerColor = colors.bgCardHi,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedTextColor = colors.textMain,
                unfocusedTextColor = colors.textMain
            ),
            shape = RoundedCornerShape(8.dp)
        )

        Spacer(Modifier.height(24.dp))

        if (searchTriggered) {

            Text(
                "Results for \"$searchQuery\"",
                color = colors.textMain,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )

            Spacer(Modifier.height(12.dp))

            if (searchResults.isEmpty()) {

                Text(
                    "No tasks found.",
                    color = colors.textMuted,
                    fontSize = 14.sp
                )

            } else {

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    items(searchResults) { item ->

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.bgCard)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            Icon(
                                Icons.Outlined.Description,
                                contentDescription = null,
                                tint = colors.gradientStart
                            )

                            Spacer(Modifier.width(12.dp))

                            Column {

                                Text(
                                    item.title,
                                    color = colors.textMain,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Text(
                                    "${item.dueDate}, ${item.dueTime}",
                                    color = colors.textMuted,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ================== DETAIL ==================

@Composable
fun DetailScreen(
    categoryId: String,
    title: String,
    emoji: String,
    navController: NavController,
    viewModel: TaskViewModel,
    allTasks: List<TaskEntity>
) {

    val colors = LocalAppColors.current

    val taskList = allTasks.filter {
        it.categoryId == categoryId
    }

    val category = viewModel.categories.find {
        it.id == categoryId
    }

    val currentTitle = category?.title ?: title
    val currentEmoji = category?.emoji ?: emoji

    var isPressed by remember {
        mutableStateOf(false)
    }

    val buttonScale by animateFloatAsState(
        targetValue = if (isPressed) 0.8f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioHighBouncy,
            stiffness = Spring.StiffnessLow
        ),
        finishedListener = {
            isPressed = false
        },
        label = "bounce"
    )

    var showEditDialog by remember {
        mutableStateOf(false)
    }

    var editTitle by remember {
        mutableStateOf(currentTitle)
    }

    var editEmoji by remember {
        mutableStateOf(currentEmoji)
    }

    if (showEditDialog) {

        AlertDialog(
            onDismissRequest = {
                showEditDialog = false
            },
            title = {
                Text(
                    "Edit Category",
                    color = colors.textMain
                )
            },
            text = {

                Column {

                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = {
                            editTitle = it
                        },
                        label = {
                            Text("Category Name")
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = colors.textMain,
                            unfocusedTextColor = colors.textMain,
                            focusedContainerColor = colors.bgCardHi,
                            unfocusedContainerColor = colors.bgCardHi
                        )
                    )

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = editEmoji,
                        onValueChange = {
                            editEmoji = it
                        },
                        label = {
                            Text("Emoji")
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = colors.textMain,
                            unfocusedTextColor = colors.textMain,
                            focusedContainerColor = colors.bgCardHi,
                            unfocusedContainerColor = colors.bgCardHi
                        )
                    )
                }
            },
            confirmButton = {

                Button(
                    onClick = {

                        if (editTitle.isNotBlank() && editEmoji.isNotBlank()) {

                            viewModel.updateCategory(
                                categoryId,
                                editTitle.trim(),
                                editEmoji.trim()
                            )

                            showEditDialog = false
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {

                TextButton(
                    onClick = {
                        showEditDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            },
            containerColor = colors.bgCard
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgTop)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(
            top = 8.dp,
            bottom = 24.dp
        )
    ) {

        item {

            IconButton(
                onClick = {
                    navController.popBackStack()
                }
            ) {

                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.textMain
                )
            }
        }

        item {

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.bgCard),
                contentAlignment = Alignment.Center
            ) {

                Text(
                    currentEmoji,
                    fontSize = 80.sp
                )
            }
        }

        item {
            Spacer(Modifier.height(24.dp))
        }

        item {

            Text(
                currentTitle,
                color = colors.textMain,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Spacer(Modifier.height(8.dp))
        }

        item {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Icon(
                    Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(20.dp)
                )

                Spacer(Modifier.width(8.dp))

                Text(
                    "${taskList.size} tasks",
                    color = colors.textMuted,
                    fontSize = 13.sp
                )
            }
        }

        item {
            Spacer(Modifier.height(20.dp))
        }

        item {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Box(
                    modifier = Modifier
                        .scale(buttonScale)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.accentGreen)
                        .clickable(
                            interactionSource = remember {
                                MutableInteractionSource()
                            },
                            indication = null
                        ) {

                            isPressed = true
                            navController.navigate("add_task/$categoryId")
                        },
                    contentAlignment = Alignment.Center
                ) {

                    Icon(
                        Icons.Filled.Add,
                        contentDescription = "Add",
                        tint = Color.White
                    )
                }

                Spacer(Modifier.width(16.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    SmallActionButton(
                        "Edit",
                        Icons.Filled.Edit
                    ) {

                        editTitle = currentTitle
                        editEmoji = currentEmoji
                        showEditDialog = true
                    }

                    SmallActionButton(
                        "Sort",
                        Icons.AutoMirrored.Filled.Sort
                    ) { }
                }
            }
        }

        item {
            Spacer(Modifier.height(24.dp))
        }

        if (taskList.isEmpty()) {

            item {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {

                    Text(
                        "No tasks in this category yet.",
                        color = colors.textMuted,
                        fontSize = 13.sp
                    )
                }
            }

        } else {

            items(taskList) { item ->

                ExpandableTaskCard(
                    item = item,
                    onToggleDone = {
                        viewModel.toggleDone(item)
                    },
                    onEditTask = { newTitle, newDate, newTime ->
                        viewModel.editTask(
                            item,
                            newTitle,
                            newDate,
                            newTime
                        )
                    },
                    onShare = {
                        viewModel.shareToCommunity(item)
                    }
                )
            }
        }
    }
}

// ================== EXPANDABLE TASK CARD ==================

@Composable
fun ExpandableTaskCard(
    item: TaskEntity,
    onToggleDone: () -> Unit,
    onEditTask: (String, String, String) -> Unit,
    onShare: () -> Unit
) {

    val colors = LocalAppColors.current
    val context = LocalContext.current

    var isExpanded by remember {
        mutableStateOf(false)
    }

    var showEditDialog by remember {
        mutableStateOf(false)
    }

    var editedTitle by remember(item.id) {
        mutableStateOf(item.title)
    }

    var editedDate by remember(item.id) {
        mutableStateOf(item.dueDate)
    }

    var editedTime by remember(item.id) {
        mutableStateOf(item.dueTime)
    }

    if (showEditDialog) {

        AlertDialog(
            onDismissRequest = {
                showEditDialog = false
            },
            title = {
                Text(
                    "Edit Task",
                    color = colors.textMain
                )
            },
            text = {

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    OutlinedTextField(
                        value = editedTitle,
                        onValueChange = {
                            editedTitle = it
                        },
                        label = {
                            Text("Task Name")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = colors.textMain,
                            unfocusedTextColor = colors.textMain,
                            focusedContainerColor = colors.bgCardHi,
                            unfocusedContainerColor = colors.bgCardHi
                        )
                    )

                    OutlinedButton(
                        onClick = {

                            val calendar = Calendar.getInstance()

                            try {

                                val parts = editedDate.split("/")

                                calendar.set(
                                    Calendar.DAY_OF_MONTH,
                                    parts[0].toInt()
                                )

                                calendar.set(
                                    Calendar.MONTH,
                                    parts[1].toInt() - 1
                                )

                            } catch (_: Exception) {
                            }

                            DatePickerDialog(
                                context,
                                { _, _, month, day ->

                                    editedDate = String.format(
                                        Locale.getDefault(),
                                        "%02d/%02d",
                                        day,
                                        month + 1
                                    )

                                },
                                calendar.get(Calendar.YEAR),
                                calendar.get(Calendar.MONTH),
                                calendar.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        Icon(
                            Icons.Filled.CalendarMonth,
                            contentDescription = null
                        )

                        Spacer(Modifier.width(8.dp))

                        Text("Date: $editedDate")
                    }

                    OutlinedButton(
                        onClick = {

                            val calendar = Calendar.getInstance()

                            var hour = calendar.get(Calendar.HOUR_OF_DAY)
                            var minute = calendar.get(Calendar.MINUTE)

                            try {

                                val normalized = editedTime
                                    .replace("a.m", "AM", true)
                                    .replace("p.m", "PM", true)

                                val parts = normalized.split(" ")
                                val clock = parts[0].split(":")

                                hour = clock[0].toInt() % 12
                                minute = clock[1].toInt()

                                if (
                                    parts.size > 1 &&
                                    parts[1].equals("PM", true)
                                ) {
                                    hour += 12
                                }

                            } catch (_: Exception) {
                            }

                            TimePickerDialog(
                                context,
                                { _, selectedHour, selectedMinute ->

                                    val displayHour = when {
                                        selectedHour == 0 -> 12
                                        selectedHour > 12 -> selectedHour - 12
                                        else -> selectedHour
                                    }

                                    val period = if (selectedHour >= 12) {
                                        "p.m"
                                    } else {
                                        "a.m"
                                    }

                                    editedTime = String.format(
                                        Locale.getDefault(),
                                        "%02d:%02d %s",
                                        displayHour,
                                        selectedMinute,
                                        period
                                    )

                                },
                                hour,
                                minute,
                                false
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        Icon(
                            Icons.Filled.AccessTime,
                            contentDescription = null
                        )

                        Spacer(Modifier.width(8.dp))

                        Text("Time: $editedTime")
                    }
                }
            },
            confirmButton = {

                TextButton(
                    onClick = {

                        if (
                            editedTitle.isNotBlank() &&
                            editedDate.isNotBlank() &&
                            editedTime.isNotBlank()
                        ) {

                            onEditTask(
                                editedTitle.trim(),
                                editedDate,
                                editedTime
                            )

                            showEditDialog = false
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {

                TextButton(
                    onClick = {

                        editedTitle = item.title
                        editedDate = item.dueDate
                        editedTime = item.dueTime

                        showEditDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            },
            containerColor = colors.bgCard
        )
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = colors.bgCard
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
    ) {

        Column(
            modifier = Modifier.padding(16.dp)
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.bgCardHi),
                    contentAlignment = Alignment.Center
                ) {

                    Icon(
                        Icons.Outlined.Description,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    Text(
                        item.title,
                        color = if (item.isDone) {
                            colors.textMuted
                        } else {
                            colors.textMain
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (item.isDone) {
                            TextDecoration.LineThrough
                        } else {
                            TextDecoration.None
                        }
                    )

                    Text(
                        "${item.dueDate}, ${item.dueTime}",
                        color = colors.textMuted,
                        fontSize = 13.sp
                    )
                }

                IconButton(
                    onClick = {

                        editedTitle = item.title
                        editedDate = item.dueDate
                        editedTime = item.dueTime

                        showEditDialog = true
                    }
                ) {

                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = "Edit Task",
                        tint = colors.gradientStart
                    )
                }

                IconButton(
                    onClick = {
                        isExpanded = !isExpanded
                    }
                ) {

                    Icon(
                        if (isExpanded) {
                            Icons.Filled.KeyboardArrowUp
                        } else {
                            Icons.Filled.KeyboardArrowDown
                        },
                        contentDescription = "Expand",
                        tint = colors.gradientStart
                    )
                }
            }

            if (isExpanded) {

                Spacer(Modifier.height(16.dp))

                HorizontalDivider(
                    color = colors.textMuted.copy(alpha = 0.2f)
                )

                Spacer(Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (item.isDone) {
                                colors.accentGreen.copy(alpha = 0.2f)
                            } else {
                                colors.bgCardHi
                            }
                        )
                        .clickable {
                            onToggleDone()
                        }
                        .padding(12.dp)
                ) {

                    Icon(
                        if (item.isDone) {
                            Icons.Filled.CheckCircle
                        } else {
                            Icons.Outlined.RadioButtonUnchecked
                        },
                        contentDescription = "Toggle Done",
                        tint = if (item.isDone) {
                            colors.accentGreen
                        } else {
                            colors.textMuted
                        }
                    )

                    Spacer(Modifier.width(12.dp))

                    Text(
                        if (item.isDone) {
                            "Completed"
                        } else {
                            "Mark as Done"
                        },
                        color = if (item.isDone) {
                            colors.accentGreen
                        } else {
                            colors.textMain
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            colors.gradientStart.copy(alpha = 0.15f)
                        )
                        .clickable {
                            onShare()
                        }
                        .padding(12.dp)
                ) {

                    Icon(
                        Icons.Filled.Share,
                        contentDescription = "Share",
                        tint = colors.gradientStart
                    )

                    Spacer(Modifier.width(12.dp))

                    Text(
                        "Share to Community",
                        color = colors.gradientStart,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

// ================== ADD TASK ==================

@Composable
fun AddTaskScreen(
    categoryId: String,
    navController: NavController,
    viewModel: TaskViewModel
) {

    val colors = LocalAppColors.current

    var newTaskTitle by remember {
        mutableStateOf("")
    }

    var selectedDate by remember {
        mutableStateOf("")
    }

    var selectedHour by remember {
        mutableIntStateOf(14)
    }

    var selectedMinute by remember {
        mutableIntStateOf(44)
    }

    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgTop)
            .padding(16.dp)
    ) {

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {

            IconButton(
                onClick = {
                    navController.popBackStack()
                }
            ) {

                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.textMain
                )
            }

            Spacer(Modifier.width(8.dp))

            Text(
                "Add New Task",
                color = colors.textMain,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(32.dp))

        OutlinedTextField(
            value = newTaskTitle,
            onValueChange = {
                newTaskTitle = it
            },
            label = {
                Text(
                    "Task Name",
                    color = colors.textMuted
                )
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.gradientStart,
                unfocusedBorderColor = colors.bgCardHi,
                focusedTextColor = colors.textMain,
                unfocusedTextColor = colors.textMain,
                focusedContainerColor = colors.bgCard,
                unfocusedContainerColor = colors.bgCard
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = {

                val calendar = Calendar.getInstance()

                DatePickerDialog(
                    context,
                    { _, year, month, day ->

                        calendar.set(year, month, day)

                        selectedDate = SimpleDateFormat(
                            "dd/MM",
                            Locale.getDefault()
                        ).format(calendar.time)

                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
                ).show()
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.bgCardHi
            ),
            modifier = Modifier.fillMaxWidth()
        ) {

            Text(
                if (selectedDate.isEmpty()) {
                    "Pick Date"
                } else {
                    "Date: $selectedDate"
                },
                color = colors.textMain
            )
        }

        Spacer(Modifier.height(24.dp))

        Text(
            "Due Time (HH:MM)",
            color = colors.textMuted,
            fontSize = 12.sp
        )

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.bgCardHi),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {

            WheelPicker(
                24,
                selectedHour,
                {
                    selectedHour = it
                },
                Modifier.weight(1f)
            )

            Text(
                ":",
                color = colors.textMain,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            WheelPicker(
                60,
                selectedMinute,
                {
                    selectedMinute = it
                },
                Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(32.dp))

        Button(
            onClick = {

                if (
                    newTaskTitle.isNotBlank() &&
                    selectedDate.isNotBlank()
                ) {

                    val displayHour =
                        if (selectedHour % 12 == 0) {
                            12
                        } else {
                            selectedHour % 12
                        }

                    val timeStr = String.format(
                        "%02d:%02d %s",
                        displayHour,
                        selectedMinute,
                        if (selectedHour >= 12) "p.m" else "a.m"
                    )

                    viewModel.addTask(
                        newTaskTitle,
                        selectedDate,
                        timeStr,
                        categoryId
                    )

                    navController.popBackStack()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accentGreen
            ),
            shape = RoundedCornerShape(12.dp)
        ) {

            Text(
                "Save Task",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun WheelPicker(
    count: Int,
    initialItem: Int,
    onItemSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {

    val colors = LocalAppColors.current

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialItem
    )

    LaunchedEffect(listState.isScrollInProgress) {

        if (!listState.isScrollInProgress) {

            val centerIndex =
                listState.firstVisibleItemIndex +
                        if (listState.firstVisibleItemScrollOffset > 50) 1 else 0

            onItemSelected(
                centerIndex.coerceIn(0, count - 1)
            )
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        items(count) { index ->

            val isSelected =
                index == (
                        listState.firstVisibleItemIndex +
                                if (listState.firstVisibleItemScrollOffset > 50) 1 else 0
                        )

            Text(
                String.format("%02d", index),
                color = if (isSelected) {
                    colors.gradientStart
                } else {
                    colors.textMuted.copy(alpha = 0.5f)
                },
                fontSize = if (isSelected) 28.sp else 20.sp,
                fontWeight = if (isSelected) {
                    FontWeight.Bold
                } else {
                    FontWeight.Normal
                },
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
    }
}

@Composable
fun SmallActionButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {

    val colors = LocalAppColors.current

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(colors.bgCard)
            .clickable {
                onClick()
            }
            .padding(
                horizontal = 12.dp,
                vertical = 8.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Icon(
            icon,
            contentDescription = null,
            tint = colors.textMain,
            modifier = Modifier.size(16.dp)
        )

        Spacer(Modifier.width(4.dp))

        Text(
            text,
            color = colors.textMain,
            fontSize = 13.sp
        )
    }
}

// ================== SUMMARY ==================

@Composable
fun SummaryScreen(
    modifier: Modifier = Modifier,
    tasks: List<TaskEntity>
) {

    val colors = LocalAppColors.current

    val totalTasks = tasks.size
    val doneTasks = tasks.count { it.isDone }

    val progress =
        if (totalTasks == 0) {
            0f
        } else {
            doneTasks.toFloat() / totalTasks
        }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Text(
            "Progress Summary",
            color = colors.textMain,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.bgCard)
                .padding(20.dp)
        ) {

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {

                Box(
                    modifier = Modifier.size(120.dp),
                    contentAlignment = Alignment.Center
                ) {

                    CircularProgressIndicator(
                        progress = {
                            progress
                        },
                        modifier = Modifier.fillMaxSize(),
                        color = colors.accentGreen,
                        trackColor = colors.bgCardHi,
                        strokeWidth = 10.dp
                    )

                    Text(
                        "${(progress * 100).toInt()}%",
                        color = colors.textMain,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    "Overall Completion",
                    color = colors.textMuted,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Text(
            "Statistics",
            color = colors.textMain,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            StatCard(
                "Total",
                totalTasks.toString(),
                colors.gradientStart,
                Modifier.weight(1f)
            )

            StatCard(
                "Done",
                doneTasks.toString(),
                colors.accentGreen,
                Modifier.weight(1f)
            )

            StatCard(
                "Pending",
                (totalTasks - doneTasks).toString(),
                Color(0xFFF59E0B),
                Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun StatCard(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {

    val colors = LocalAppColors.current

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.bgCard)
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            value,
            color = color,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            label,
            color = colors.textMuted,
            fontSize = 11.sp
        )
    }
}

// ================== COMMUNITY ==================

@Composable
fun CommunityScreen(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier
) {

    val colors = LocalAppColors.current
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->

        if (granted) {
            viewModel.fetchLocation()
            viewModel.searchNearbyLibraries()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.fetchQuote()
        viewModel.loadCommunity()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {

        Text(
            "Community",
            color = colors.textMain,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(16.dp))

        // LOCATION AND NEARBY LIBRARIES

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = colors.bgCard
            )
        ) {

            Column(
                Modifier.padding(16.dp)
            ) {

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Icon(
                        Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = colors.gradientStart
                    )

                    Spacer(Modifier.width(12.dp))

                    Column(
                        Modifier.weight(1f)
                    ) {

                        Text(
                            "Your Location (Sensor)",
                            color = colors.textMuted,
                            fontSize = 11.sp
                        )

                        Text(
                            viewModel.currentLocation ?: "Tap to fetch",
                            color = colors.textMain,
                            fontSize = 13.sp
                        )
                    }

                    TextButton(
                        onClick = {
                            permissionLauncher.launch(
                                Manifest.permission.ACCESS_FINE_LOCATION
                            )
                        }
                    ) {

                        Text(
                            "Get",
                            color = colors.gradientStart
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                TextButton(
                    onClick = {
                        viewModel.searchNearbyLibraries()
                    },
                    enabled = !viewModel.isLoadingLibraries
                ) {

                    Text(
                        if (viewModel.isLoadingLibraries) {
                            "Searching..."
                        } else {
                            "Find Nearby Libraries (5km)"
                        },
                        color = colors.gradientStart
                    )
                }

                viewModel.nearbyLibraries.forEach { lib ->

                    Text(
                        "• $lib",
                        color = colors.textMain,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {

                                val coords = lib
                                    .substringAfterLast("(")
                                    .removeSuffix(")")
                                    .replace(" ", "")

                                if (coords.firstOrNull()?.isDigit() == true) {

                                    openMap(
                                        context,
                                        "geo:0,0?q=$coords"
                                    )
                                }
                            }
                            .padding(vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // COMMUNITY TASKS

        Text(
            "Shared by Community (Firestore)",
            color = colors.textMain,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        if (viewModel.communityTasks.isEmpty()) {

            Text(
                "No shared tasks yet.",
                color = colors.textMuted,
                fontSize = 13.sp
            )

        } else {

            viewModel.communityTasks.forEach { task ->

                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.bgCard)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text(
                        task.category,
                        fontSize = 20.sp
                    )

                    Spacer(Modifier.width(12.dp))

                    Column {

                        Text(
                            task.title,
                            color = colors.textMain,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            "by ${task.sharedBy}",
                            color = colors.textMuted,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

// ================== ABOUT ==================

@Composable
fun AboutScreen(
    modifier: Modifier = Modifier
) {

    val colors = LocalAppColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {

        Text(
            "About This App",
            color = colors.textMain,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        listOf(colors.gradientStart, colors.gradientEnd)
                    )
                )
                .padding(20.dp)
        ) {

            Column {

                Text(
                    "PROJECT 2",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    "A210042_NurainSyafiyah_DrNorizal_Project2",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    "Room + Firebase + Retrofit + Sensor",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Text(
            "The Problem (SDG 4: Quality Education)",
            color = colors.textMain,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "University students struggle to track multiple assignments, FYP work, and deadlines. Without a simple tool, tasks get forgotten, deadlines are missed, and academic performance drops.",
            color = colors.textMuted,
            fontSize = 13.sp,
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(20.dp))

        Text(
            "The Solution",
            color = colors.textMain,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "A simple academic task tracker that lets students log tasks by category, set due dates, and mark them as done. Tasks are stored with Room (local persistence), shared to Firebase Firestore (cloud), enriched with live quotes from ZenQuotes API (Retrofit), and tagged with your current location (GPS sensor).",
            color = colors.textMuted,
            fontSize = 13.sp,
            lineHeight = 20.sp
        )
    }
}

// ================== BOTTOM NAV ==================

@Composable
fun BottomNavBar(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {

    val colors = LocalAppColors.current

    val icons = listOf(
        Icons.Filled.Home,
        Icons.Filled.Search,
        Icons.Filled.Assessment,
        Icons.Filled.Public,
        Icons.Filled.Info
    )

    Column {

        HorizontalDivider(
            color = colors.textMuted.copy(alpha = 0.1f)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.bgCard)
                .navigationBarsPadding()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {

            tabs.forEachIndexed { index, label ->

                val selected = index == selectedIndex

                val color by animateColorAsState(
                    targetValue = if (selected) {
                        colors.textMain
                    } else {
                        colors.textMuted
                    },
                    animationSpec = tween(200),
                    label = "navcolor"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            onSelect(index)
                        }
                        .padding(vertical = 4.dp)
                ) {

                    Box(
                        modifier = Modifier
                            .size(if (selected) 32.dp else 28.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) {
                                    colors.gradientStart.copy(alpha = 0.12f)
                                } else {
                                    Color.Transparent
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {

                        Icon(
                            icons[index],
                            contentDescription = label,
                            tint = color,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(Modifier.height(3.dp))

                    Text(
                        label,
                        color = color,
                        fontSize = 10.sp,
                        fontWeight = if (selected) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Medium
                        }
                    )
                }
            }
        }
    }
}