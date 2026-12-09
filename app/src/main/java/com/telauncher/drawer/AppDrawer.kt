package com.telauncher.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.telauncher.components.AppMenuActions
import com.telauncher.components.AppRow
import com.telauncher.components.AppTile
import com.telauncher.components.glass
import com.telauncher.data.AppCategory
import com.telauncher.data.AppInfo
import com.telauncher.data.LauncherSettings
import com.telauncher.data.SortMode
import kotlinx.coroutines.delay
import com.telauncher.themes.LocalGlass

private const val FILTER_ALL = "ALL"
private const val FILTER_FAV = "FAV"
private const val FILTER_RECENT = "RECENT"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDrawer(
    apps: List<AppInfo>,
    settings: LauncherSettings,
    focusSearch: Boolean,
    actions: AppMenuActions,
    onLaunch: (AppInfo) -> Unit,
    onWebSearch: (String) -> Unit,
    onSetSort: (SortMode) -> Unit,
    onSetGrid: (Boolean) -> Unit,
    onClose: () -> Unit,
) {
    val glass = LocalGlass.current
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(FILTER_ALL) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(focusSearch) {
        if (focusSearch) {
            delay(120)
            runCatching { focusRequester.requestFocus() }
            keyboard?.show()
        }
    }

    val visible = remember(apps, settings.hidden) { apps.filter { it.key !in settings.hidden } }
    val categories = remember(visible) { visible.map { it.category }.distinct().sortedBy { it.ordinal } }
    val shown = remember(visible, query, filter, settings.sortMode, settings.usage, settings.favorites, settings.recent) {
        filterApps(visible, query, filter, settings)
    }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = glass.content,
        unfocusedTextColor = glass.content,
        focusedContainerColor = glass.fill,
        unfocusedContainerColor = glass.fill,
        focusedBorderColor = glass.content.copy(alpha = 0.5f),
        unfocusedBorderColor = glass.border,
        cursorColor = glass.content,
        focusedLeadingIconColor = glass.contentSecondary,
        unfocusedLeadingIconColor = glass.contentSecondary,
        focusedTrailingIconColor = glass.contentSecondary,
        unfocusedTrailingIconColor = glass.contentSecondary,
        focusedPlaceholderColor = glass.contentSecondary,
        unfocusedPlaceholderColor = glass.contentSecondary,
    )

    Column(
        Modifier
            .fillMaxSize()
            .background(glass.scrim)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Cari aplikasi…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, contentDescription = "Hapus") }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                colors = textFieldColors,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    val first = shown.firstOrNull()
                    if (first != null) onLaunch(first) else if (query.isNotBlank()) onWebSearch(query)
                }),
                modifier = Modifier.weight(1f).focusRequester(focusRequester),
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = glass.content)
            }
        }

        // Filter kategori otomatis
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { DrawerChip("Semua", filter == FILTER_ALL) { filter = FILTER_ALL } }
            item { DrawerChip("Favorit", filter == FILTER_FAV) { filter = FILTER_FAV } }
            item { DrawerChip("Terbaru", filter == FILTER_RECENT) { filter = FILTER_RECENT } }
            items(categories, key = { it.name }) { cat ->
                DrawerChip(cat.label, filter == cat.name) { filter = cat.name }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${shown.size} aplikasi", color = glass.contentSecondary, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text(
                "Urut: ${settings.sortMode.label}",
                color = glass.content,
                fontSize = 12.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSetSort(if (settings.sortMode == SortMode.NAME) SortMode.USAGE else SortMode.NAME) }
                    .padding(8.dp),
            )
            Text(
                if (settings.drawerGrid) "Tampilan: Grid" else "Tampilan: Daftar",
                color = glass.content,
                fontSize = 12.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSetGrid(!settings.drawerGrid) }
                    .padding(8.dp),
            )
        }

        if (query.isNotBlank()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .glass(glass, RoundedCornerShape(20.dp))
                    .clickable { onWebSearch(query) }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = glass.contentSecondary)
                Spacer(Modifier.width(10.dp))
                Text("Cari \"$query\" di web", color = glass.content, maxLines = 1)
            }
        }

        if (shown.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                Text("Tidak ada aplikasi", color = glass.contentSecondary)
            }
        } else if (settings.drawerGrid) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(settings.columns),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(shown, key = { it.key }) { app ->
                    AppTile(
                        app = app,
                        settings = settings,
                        labelColor = glass.content,
                        onWallpaper = false,
                        onClick = { onLaunch(app) },
                        actions = actions,
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(shown, key = { it.key }) { app ->
                    AppRow(
                        app = app,
                        settings = settings,
                        textColor = glass.content,
                        secondaryColor = glass.contentSecondary,
                        onClick = { onLaunch(app) },
                        actions = actions,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DrawerChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val glass = LocalGlass.current
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = glass.fill,
            labelColor = glass.content,
        ),
    )
}

internal fun filterApps(apps: List<AppInfo>, query: String, filter: String, settings: LauncherSettings): List<AppInfo> {
    val q = query.trim().lowercase()
    var list = when (filter) {
        FILTER_ALL -> apps
        FILTER_FAV -> {
            val fav = settings.favorites.toSet()
            apps.filter { it.key in fav }
        }
        FILTER_RECENT -> {
            val order = settings.recent.withIndex().associate { (i, k) -> k to i }
            return apps.filter { it.key in order }.sortedBy { order[it.key] }.filterQuery(q)
        }
        else -> {
            val cat = runCatching { AppCategory.valueOf(filter) }.getOrNull()
            if (cat == null) apps else apps.filter { it.category == cat }
        }
    }
    list = list.filterQuery(q)
    return when (settings.sortMode) {
        SortMode.NAME -> list // sudah terurut nama dari repository
        SortMode.USAGE -> list.sortedWith(
            compareByDescending<AppInfo> { settings.usage[it.key] ?: 0 }.thenBy { it.label.lowercase() }
        )
    }
}

/** Pencarian: kecocokan di awal nama diprioritaskan, lalu yang mengandung kata kunci. */
private fun List<AppInfo>.filterQuery(q: String): List<AppInfo> {
    if (q.isEmpty()) return this
    val matches = filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
    return matches.sortedBy { if (it.label.lowercase().startsWith(q)) 0 else 1 }
}
