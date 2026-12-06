package com.example.callfilter.adapter.input.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.callfilter.adapter.input.ui.component.AdBannerView
import com.example.callfilter.adapter.input.ui.viewmodel.MonetizationViewModel

@Composable
fun MainScreen(monetizationViewModel: MonetizationViewModel = hiltViewModel()) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isPremium by monetizationViewModel.isPremium.collectAsState()
    val isAdEnabled by monetizationViewModel.isAdEnabled.collectAsState()

    val showAds = !isPremium && isAdEnabled

    Scaffold(
        topBar = {
            if (showAds) {
                AdBannerView(modifier = Modifier.statusBarsPadding())
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Config") },
                    label = { Text("Config") },
                    selected = currentRoute == "settings",
                    onClick = { navController.navigate("settings") }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Phone, contentDescription = "Histórico") },
                    label = { Text("Histórico") },
                    selected = currentRoute == "history",
                    onClick = { navController.navigate("history") }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Warning, contentDescription = "Bloqueados") },
                    label = { Text("Bloqueados") },
                    selected = currentRoute == "blocked",
                    onClick = { navController.navigate("blocked") }
                )
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = "settings",
            modifier = Modifier
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
        ) {
            composable("settings") { SettingsScreen() }
            composable("history") { HistoryScreen() }
            composable("blocked") { BlockedContactsScreen() }
        }
    }
}