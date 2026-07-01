package com.example.ui.myapps

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppEntity
import com.example.ui.AppStoreViewModel
import com.example.ui.components.ProceduralAppIcon

@Composable
fun MyAppsScreen(
    viewModel: AppStoreViewModel,
    onLaunchApp: (AppEntity) -> Unit,
    onAppSelected: (AppEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val apps by viewModel.filteredApps.collectAsState()
    val installedApps = remember(apps) { apps.filter { it.isInstalled } }

    val totalInstalledSize = remember(installedApps) {
        installedApps.sumOf { it.sizeMb.toDouble() }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFFAFAFA))
            .testTag("my_apps_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Dashboard Statistics
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Device & Apps Status",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "All systems secure • Play Protect active",
                        fontSize = 12.sp,
                        color = Color(0xFF01875F),
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Installed Apps", fontSize = 12.sp, color = Color.Gray)
                            Text("${installedApps.size} apps", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.Black)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Storage occupied", fontSize = 12.sp, color = Color.Gray)
                            Text("${String.format("%.1f", totalInstalledSize)} MB", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.Black)
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Progress storage indicator
                    LinearProgressIndicator(
                        progress = (installedApps.size.toFloat() / 5f).coerceIn(0f, 1f),
                        color = Color(0xFF01875F),
                        trackColor = Color.LightGray.copy(alpha = 0.3f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                }
            }
        }

        // 2. Installed Apps Header
        item {
            Text(
                text = "Installed on this Device",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
        }

        if (installedApps.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.CloudDownload,
                            contentDescription = "No downloads",
                            tint = Color.LightGray,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "No apps installed yet!",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Gray
                        )
                        Text(
                            text = "Head to the Market tab to browse and install.",
                            fontSize = 13.sp,
                            color = Color.LightGray,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        } else {
            items(installedApps, key = { it.packageName }) { app ->
                InstalledAppRow(
                    app = app,
                    onLaunch = { onLaunchApp(app) },
                    onUninstall = { viewModel.uninstallApp(app.packageName) },
                    onRowClick = { onAppSelected(app) }
                )
            }
        }
    }
}

@Composable
fun InstalledAppRow(
    app: AppEntity,
    onLaunch: () -> Unit,
    onUninstall: () -> Unit,
    onRowClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRowClick)
            .testTag("installed_row_${app.packageName}"),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProceduralAppIcon(
                miniAppType = app.miniAppType,
                accentColorHex = app.accentColorHex,
                secondaryColorHex = app.secondaryColorHex,
                modifier = Modifier.size(50.dp)
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${app.sizeMb} MB • Version ${app.version}",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            Spacer(Modifier.width(8.dp))

            // Action Buttons (Launch / Uninstall)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(
                    onClick = onLaunch,
                    modifier = Modifier.background(Color(0xFFE8F5E9), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Launch,
                        contentDescription = "Open App",
                        tint = Color(0xFF2E7D32),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onUninstall,
                    modifier = Modifier.background(Color(0xFFFFEBEE), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Uninstall App",
                        tint = Color.Red,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
