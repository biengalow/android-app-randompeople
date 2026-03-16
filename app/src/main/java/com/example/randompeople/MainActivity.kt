package com.example.randompeople

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.rememberAsyncImagePainter
import com.example.randompeople.data.User
import com.example.randompeople.ui.MainViewModel
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.graphics.Color

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel: MainViewModel = viewModel()
            val state by viewModel.state.collectAsState()

            MaterialTheme(
                colorScheme = if (state.isDarkTheme) darkColorScheme() else lightColorScheme()
            ) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppContent(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun AppContent(viewModel: MainViewModel) {
    val state by viewModel.state.collectAsState()
    val listState = rememberLazyListState()
    val context = LocalContext.current

    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo }
            .collect { layoutInfo ->
                val totalItemsNumber = layoutInfo.totalItemsCount
                val lastVisibleItemIndex = (layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1) + 1

                if (lastVisibleItemIndex >= totalItemsNumber - 1 &&
                    !state.isLoadingMore &&
                    !state.isLoading &&
                    state.error == null) {
                    viewModel.loadMoreUsers()
                }
            }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopBar(
            searchQuery = state.searchQuery,
            onSearchChange = { viewModel.search(it) },
            isDarkTheme = state.isDarkTheme,
            onThemeToggle = { viewModel.toggleTheme() },
            showFavoritesOnly = state.showFavoritesOnly,
            onFavoritesToggle = { viewModel.toggleFavoritesFilter() }
        )

        FiltersBar(
            countries = state.availableCountries,
            selectedCountry = state.selectedCountry,
            onCountryChange = { viewModel.setCountry(it) },
            genders = state.availableGenders,
            selectedGender = state.selectedGender,
            onGenderChange = { viewModel.setGender(it) },
            minAge = state.minAge,
            maxAge = state.maxAge,
            onAgeChange = { min, max -> viewModel.setAgeRange(min, max) }
        )

        when {
            state.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            state.error != null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = state.error!!, color = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.loadUsers() }) {
                            Text("Попробовать снова")
                        }
                    }
                }
            }
            else -> {
                UserList(
                    users = state.users,
                    isLoadingMore = state.isLoadingMore,
                    listState = listState,
                    favorites = state.favorites,
                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                    onShare = { user -> shareContact(user, context) }
                )
            }
        }
    }
}

@Composable
fun TopBar(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    isDarkTheme: Boolean,
    onThemeToggle: () -> Unit,
    showFavoritesOnly: Boolean,
    onFavoritesToggle: () -> Unit
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Случайные Люди",
                style = MaterialTheme.typography.headlineMedium
            )

            Row {
                IconButton(onClick = onFavoritesToggle) {
                    Icon(
                        imageVector = if (showFavoritesOnly) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Избранное",
                        tint = if (showFavoritesOnly) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = onThemeToggle) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                        contentDescription = "Переключить тему"
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Поиск по имени...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Поиск") },
            singleLine = true
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun FiltersBar(
    countries: List<String>,
    selectedCountry: String,
    onCountryChange: (String) -> Unit,
    genders: List<String>,
    selectedGender: String,
    onGenderChange: (String) -> Unit,
    minAge: Int,
    maxAge: Int,
    onAgeChange: (Int, Int) -> Unit
) {
    var ageSliderVisible by remember { mutableStateOf(false) }
    var showCountryList by remember { mutableStateOf(false) }
    var showGenderList by remember { mutableStateOf(false) }

    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        // Фильтры в одну строку
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Страна
            // Страна
            Box {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = selectedCountry != "Все",
                        onClick = { showCountryList = true },
                        label = {
                            Text(
                                if (selectedCountry == "Все") "Страна" else selectedCountry,
                                maxLines = 1
                            )
                        }
                    )

                    // Кнопка сброса фильтра (показывается только если страна выбрана)
                    if (selectedCountry != "Все") {
                        IconButton(
                            onClick = { onCountryChange("Все") },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Сбросить фильтр",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Выпадающий список для стран
                if (showCountryList) {
                    Surface(
                        modifier = Modifier
                            .width(200.dp)
                            .align(Alignment.TopStart)
                            .padding(top = 40.dp),
                        shadowElevation = 8.dp,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(8.dp)
                        ) {
                            // "Все" всегда первым и выделенным
                            Text(
                                text = "✓ Все страны",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onCountryChange("Все")
                                        showCountryList = false
                                    }
                                    .padding(12.dp)
                                    .background(
                                        if (selectedCountry == "Все")
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                        else Color.Transparent  // ← Правильный Compose Color
                                    ),
                                color = if (selectedCountry == "Все")
                                    MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium
                            )

                            Divider(modifier = Modifier.padding(vertical = 4.dp))

                            // Остальные страны
                            countries.filter { it != "Все" }.take(15).forEach { country ->
                                Text(
                                    text = country,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onCountryChange(country)
                                            showCountryList = false
                                        }
                                        .padding(12.dp),
                                    color = if (country == selectedCountry)
                                        MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Пол
            Box {
                FilterChip(
                    selected = selectedGender != "Все",
                    onClick = { showGenderList = true },
                    label = {
                        Text(
                            if (selectedGender == "Все") "Пол" else
                                if (selectedGender == "male") "Муж" else "Жен",
                            maxLines = 1
                        )
                    }
                )

                // Простой выпадающий список для пола
                if (showGenderList) {
                    Surface(
                        modifier = Modifier
                            .width(150.dp)
                            .align(Alignment.TopStart)
                            .padding(top = 40.dp),
                        shadowElevation = 8.dp,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            genders.forEach { gender ->
                                Text(
                                    text = if (gender == "Все") "Все" else
                                        if (gender == "male") "Муж" else "Жен",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onGenderChange(gender)
                                            showGenderList = false
                                        }
                                        .padding(12.dp),
                                    color = if (gender == selectedGender)
                                        MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Фильтр по возрасту
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { ageSliderVisible = !ageSliderVisible },
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Возраст: $minAge - $maxAge лет", style = MaterialTheme.typography.bodyMedium)
                    Icon(
                        imageVector = if (ageSliderVisible) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Возраст"
                    )
                }

                if (ageSliderVisible) {
                    Spacer(modifier = Modifier.height(8.dp))
                    RangeSlider(
                        value = minAge.toFloat()..maxAge.toFloat(),
                        onValueChange = { range ->
                            onAgeChange(range.start.toInt(), range.endInclusive.toInt())
                        },
                        valueRange = 0f..100f,
                        steps = 100
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun UserList(
    users: List<com.example.randompeople.data.User>,
    isLoadingMore: Boolean,
    listState: LazyListState,
    favorites: List<com.example.randompeople.data.User>,
    onToggleFavorite: (com.example.randompeople.data.User) -> Unit,
    onShare: (User) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        state = listState,
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        items(users) { user ->
            UserCard(
                user = user,
                isFavorite = favorites.any { it.email == user.email },
                onToggleFavorite = { onToggleFavorite(user) },
                onShare = { onShare(user) }
            )
        }

        if (isLoadingMore) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(40.dp))
                }
            }
        }
    }
}

@Composable
fun UserCard(
    user: com.example.randompeople.data.User,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Card(
        modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = rememberAsyncImagePainter(user.picture.large),
                    contentDescription = "Avatar",
                    modifier = Modifier.size(60.dp).clip(CircleShape),
                    contentScale = ContentScale.Crop
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${user.name.first} ${user.name.last}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable {
                            copyToClipboard(context, user.email, "Email скопирован!")
                        }
                    )
                }

                Row {
                    IconButton(onClick = onShare) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Поделиться",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Избранное",
                            tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (expanded) "Свернуть" else "Развернуть"
                        )
                    }
                }
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(12.dp))
                Divider()
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "📞 ${user.phone}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.clickable {
                                copyToClipboard(context, user.phone, "Телефон скопирован!")
                            }
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "📍 ${user.location.city}, ${user.location.country}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "👤 ${if (user.gender == "male") "Муж" else "Жен"} (${user.dob.age} лет)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

// Копирование в буфер обмена
fun copyToClipboard(context: Context, text: String, message: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("label", text)
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}

// Поделиться контактом
fun shareContact(user: com.example.randompeople.data.User, context: Context) {
    val shareText = """
        👤 ${user.name.first} ${user.name.last}
        📞 ${user.phone}
        ✉️ ${user.email}
        📍 ${user.location.city}, ${user.location.country}
        👤 ${user.dob.age} лет
    """.trimIndent()

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareText)
    }

    context.startActivity(Intent.createChooser(intent, "Поделиться контактом"))
}