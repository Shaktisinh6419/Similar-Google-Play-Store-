package com.example.ui.home

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppEntity
import com.example.ui.AppStoreViewModel
import com.example.ui.components.AppRatingBar
import com.example.ui.components.ProceduralAppBanner
import com.example.ui.components.ProceduralAppIcon
import com.example.ui.components.toColor
import com.example.Screen

@Composable
fun HomeScreen(
    viewModel: AppStoreViewModel,
    onAppSelected: (AppEntity) -> Unit,
    onNavigateToScreen: (Screen) -> Unit,
    modifier: Modifier = Modifier
) {
    val apps by viewModel.filteredApps.collectAsState()
    val featuredApps by viewModel.featuredApps.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    var showJarvisDialog by remember { mutableStateOf(false) }

    val categories = listOf(
        "All" to "All",
        "Games" to "GAMES",
        "Music" to "MUSIC",
        "Productivity" to "PRODUCTIVITY",
        "Utilities" to "UTILITIES",
        "Creativity" to "CREATIVITY"
    )

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFFAFAFA))
                .testTag("home_screen"),
            contentPadding = PaddingValues(bottom = 80.dp), // Extra padding to avoid floating button overlap
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Search Bar Header
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = Color.Gray,
                            modifier = Modifier.size(24.dp)
                        )
                        TextField(
                            value = searchQuery,
                            onValueChange = { viewModel.searchQuery.value = it },
                            placeholder = { Text("Search apps & games...", color = Color.Gray, fontSize = 15.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("search_input"),
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            )
                        )
                        IconButton(onClick = { showJarvisDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Voice search",
                                tint = Color(0xFF00E5FF) // Hologram blue color for Jarvis mic
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF00E5FF)), // Blue theme
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "A",
                                color = Color.Black,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }

        // 2. Horizontal Category Chips Row
        item {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { (displayName, internalVal) ->
                    val isSelected = selectedCategory == internalVal
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.selectedCategory.value = internalVal },
                        label = { Text(displayName, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF01875F),
                            selectedLabelColor = Color.White,
                            containerColor = Color.White,
                            labelColor = Color.DarkGray
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = Color.LightGray.copy(alpha = 0.5f),
                            selectedBorderColor = Color.Transparent
                        ),
                        shape = RoundedCornerShape(18.dp)
                    )
                }
            }
        }

        // 3. Featured Carousels (Only show when search query is empty)
        if (searchQuery.isBlank() && featuredApps.isNotEmpty()) {
            item {
                Column {
                    Text(
                        text = "Featured Applications",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        modifier = Modifier.padding(start = 16.dp, bottom = 10.dp)
                    )

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(featuredApps) { app ->
                            FeaturedAppCard(app = app, onClick = { onAppSelected(app) })
                        }
                    }
                }
            }
        }

        // 4. Main Body: Grid List or Top Charts
        val recommendedApps = apps.filter { !it.isFeatured }
        val finalAppsList = if (searchQuery.isNotBlank() || selectedCategory != "All") apps else recommendedApps

        if (finalAppsList.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 60.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No Apps Found",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Gray
                        )
                        Text(
                            text = "Try refining your search terms or category filters.",
                            fontSize = 14.sp,
                            color = Color.LightGray
                        )
                    }
                }
            }
        } else {
            // Horizontal scroll recommended apps first
            if (searchQuery.isBlank() && selectedCategory == "All") {
                item {
                    Column {
                        Text(
                            text = "Recommended for You",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            modifier = Modifier.padding(start = 16.dp, bottom = 10.dp)
                        )
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(recommendedApps) { app ->
                                RecommendedAppCard(app = app, onClick = { onAppSelected(app) })
                            }
                        }
                    }
                }
            }

            // Ranked / Search results lists
            item {
                Text(
                    text = if (searchQuery.isNotBlank()) "Search Results" else "Top Free & Premium Charts",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    modifier = Modifier.padding(start = 16.dp, bottom = 4.dp)
                )
            }

            items(finalAppsList.size) { index ->
                val app = finalAppsList[index]
                RankedAppRow(
                    rank = index + 1,
                    app = app,
                    onClick = { onAppSelected(app) }
                )
            }
        }
    }

    // Floating JARVIS activation core (Looks like a mini ARC reactor)
    FloatingActionButton(
        onClick = { showJarvisDialog = true },
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(16.dp)
            .testTag("jarvis_floating_button"),
        containerColor = Color(0xFF020914),
        contentColor = Color(0xFF00E5FF),
        shape = CircleShape
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .border(1.5.dp, Color(0xFF00E5FF).copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            // Pulse circle inside the button to look active and high-tech
            val infiniteTransition = rememberInfiniteTransition(label = "jarvis_fab")
            val scale by infiniteTransition.animateFloat(
                initialValue = 0.8f,
                targetValue = 1.15f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1200, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "fab_pulse"
            )
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .drawBehind {
                        drawCircle(
                            color = Color(0xFF00E5FF).copy(alpha = 0.25f),
                            radius = size.minDimension / 2f * scale
                        )
                    }
            )
            Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = "Activate JARVIS",
                tint = Color(0xFF00E5FF)
            )
        }
    }

    if (showJarvisDialog) {
        com.example.ui.jarvis.JarvisOverlay(
            storeViewModel = viewModel,
            onNavigateToScreen = { screen ->
                showJarvisDialog = false
                onNavigateToScreen(screen)
            },
            onDismiss = { showJarvisDialog = false }
        )
    }
}
}

@Composable
fun FeaturedAppCard(app: AppEntity, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .width(280.dp)
            .clickable(onClick = onClick)
            .testTag("featured_app_${app.packageName}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            ProceduralAppBanner(
                miniAppType = app.miniAppType,
                accentColorHex = app.accentColorHex,
                secondaryColorHex = app.secondaryColorHex,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            )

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
                    modifier = Modifier.size(44.dp)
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
                        text = app.developer,
                        fontSize = 12.sp,
                        color = Color.Gray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Text(
                            text = "${app.rating} ★",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Gray
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = app.downloads,
                            fontSize = 11.sp,
                            color = Color.LightGray
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RecommendedAppCard(app: AppEntity, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(100.dp)
            .clickable(onClick = onClick)
            .testTag("recommended_app_${app.packageName}")
    ) {
        ProceduralAppIcon(
            miniAppType = app.miniAppType,
            accentColorHex = app.accentColorHex,
            secondaryColorHex = app.secondaryColorHex,
            modifier = Modifier
                .size(80.dp)
                .align(Alignment.CenterHorizontally)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = app.name,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = Color.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "${app.rating}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Gray
            )
            Spacer(Modifier.width(3.dp))
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = Color(0xFFFFB300),
                modifier = Modifier.size(10.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = app.downloads,
                fontSize = 10.sp,
                color = Color.LightGray,
                maxLines = 1
            )
        }
    }
}

@Composable
fun RankedAppRow(rank: Int, app: AppEntity, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("ranked_row_${app.packageName}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Rank indicator
        Text(
            text = rank.toString(),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Color.DarkGray,
            modifier = Modifier.width(28.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        ProceduralAppIcon(
            miniAppType = app.miniAppType,
            accentColorHex = app.accentColorHex,
            secondaryColorHex = app.secondaryColorHex,
            modifier = Modifier.size(54.dp)
        )

        Spacer(Modifier.width(16.dp))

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
                text = "${app.category} • ${app.developer}",
                fontSize = 12.sp,
                color = Color.Gray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Text(
                    text = "${app.rating}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.DarkGray
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = Color(0xFFFFB300),
                    modifier = Modifier.size(11.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${app.sizeMb} MB • ${app.downloads}",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }
        }

        // Mini status / Price indicator
        Text(
            text = if (app.price > 0.0) "$${String.format("%.2f", app.price)}" else "Free",
            color = if (app.isInstalled) Color(0xFF1E88E5) else Color(0xFF01875F),
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}
