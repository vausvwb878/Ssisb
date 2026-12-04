package com.onemusic.app.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.BottomNavigation
import androidx.compose.material3.BottomNavigationItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.onemusic.app.ui.home.HomeScreen
import com.onemusic.app.ui.search.SearchScreen
import com.onemusic.app.ui.library.LibraryScreen
import com.onemusic.app.ui.settings.SettingsScreen

@Composable
fun MainScreen(modifier: Modifier = Modifier, padding: androidx.compose.foundation.layout.PaddingValues) {
    var selectedIndex by remember { mutableStateOf(0) }

    BottomNavigation(
        modifier = Modifier.fillMaxWidth(),
        selectedItemIndex = selectedIndex,
        onItemSelected = { selectedIndex = it }
    ) {
        BottomNavigationItem(
            icon = { androidx.compose.material.icons.filled.Home },
            label = { Text("Beranda") },
            selected = selectedIndex == 0,
            onClick = { selectedIndex = 0 }
        )
        BottomNavigationItem(
            icon = { androidx.compose.material.icons.filled.Search },
            label = { Text("Cari") },
            selected = selectedIndex == 1,
            onClick = { selectedIndex = 1 }
        )
        BottomNavigationItem(
            icon = { androidx.compose.material.icons.filled.LibraryMusic },
            label = { Text("Library") },
            selected = selectedIndex == 2,
            onClick = { selectedIndex = 2 }
        )
        BottomNavigationItem(
            icon = { androidx.compose.material.icons.filled.Settings },
            label = { Text("Pengaturan") },
            selected = selectedIndex == 3,
            onClick = { selectedIndex = 3 }
        )
    }

    when (selectedIndex) {
        0 -> HomeScreen(modifier = modifier.fillMaxSize())
        1 -> SearchScreen(modifier = modifier.fillMaxSize())
        2 -> LibraryScreen(modifier = modifier.fillMaxSize())
        else -> SettingsScreen(modifier = modifier.fillMaxSize())
    }
}
