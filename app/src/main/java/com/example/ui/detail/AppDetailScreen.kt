package com.example.ui.detail

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppEntity
import com.example.data.ReviewEntity
import com.example.ui.AppStoreViewModel
import com.example.ui.components.AppRatingBar
import com.example.ui.components.DownloadButton
import com.example.ui.components.ProceduralAppIcon
import com.example.ui.components.toColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailScreen(
    packageName: String,
    viewModel: AppStoreViewModel,
    onBack: () -> Unit,
    onLaunchApp: (AppEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val appState by viewModel.getAppByPackage(packageName).collectAsState(initial = null)
    val reviews by viewModel.getReviewsForApp(packageName).collectAsState(initial = emptyList())
    val activeDownloads by viewModel.activeDownloads.collectAsState()

    // Form states
    var reviewerName by remember { mutableStateOf("") }
    var ratingInput by remember { mutableStateOf(5) }
    var commentInput by remember { mutableStateOf("") }

    val app = appState ?: return

    val isDownloading = activeDownloads.containsKey(packageName)
    val downloadProgress = activeDownloads[packageName] ?: 0f
    val isInstalled = app.isInstalled

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Details", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        modifier = modifier.testTag("app_detail_screen")
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFFAFAFA))
                .padding(padding),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. App Primary Metadata Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProceduralAppIcon(
                        miniAppType = app.miniAppType,
                        accentColorHex = app.accentColorHex,
                        secondaryColorHex = app.secondaryColorHex,
                        modifier = Modifier.size(84.dp)
                    )

                    Spacer(Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.name,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        Text(
                            text = app.developer,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF01875F) // Clean Play Store green
                        )
                        Text(
                            text = "Contains Ads • In-app purchases",
                            fontSize = 11.sp,
                            color = Color.Gray,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }

            // 2. Play Store Info Statistics Row (Rating, Size, Downloads)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = app.rating.toString(), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.Black)
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(14.dp))
                        }
                        Text(text = "${app.ratingCount} reviews", fontSize = 11.sp, color = Color.Gray)
                    }

                    Box(modifier = Modifier.width(1.dp).height(30.dp).background(Color.LightGray))

                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Save, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                        Text(text = "${app.sizeMb} MB", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.Black)
                        Text(text = "Space required", fontSize = 11.sp, color = Color.Gray)
                    }

                    Box(modifier = Modifier.width(1.dp).height(30.dp).background(Color.LightGray))

                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text(text = app.downloads, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.Black)
                        Text(text = "Downloads", fontSize = 11.sp, color = Color.Gray)
                    }
                }
            }

            // 3. Action Install / Open Button
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    DownloadButton(
                        isInstalled = isInstalled,
                        progress = if (isDownloading) downloadProgress else 0f,
                        accentColor = app.accentColorHex.toColor(),
                        onClick = {
                            if (isInstalled) {
                                onLaunchApp(app)
                            } else {
                                viewModel.startInstall(app.packageName)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 4. Horizontal Scrolling Custom Screenshots (Procedural Graphic Mockups)
            item {
                Column {
                    Text(
                        text = "Screenshots",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                    )

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(3) { index ->
                            ScreenshotMockupCard(app = app, index = index)
                        }
                    }
                }
            }

            // 5. Expandable "About this app" description card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "About this app",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                            Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color.Gray)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = app.description,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.DarkGray
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = app.longDescription,
                            fontSize = 13.sp,
                            color = Color.Gray,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            // 6. Interactive Write a Review form
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Rate this app",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        Text(
                            text = "Tell us what you think. Your review will help improve the product.",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )

                        // Editable Clickable Rating Stars
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            for (i in 1..5) {
                                val isSelected = i <= ratingInput
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "Rate $i stars",
                                    tint = if (isSelected) Color(0xFFFFB300) else Color.LightGray,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clickable { ratingInput = i }
                                )
                            }
                        }

                        // Username input
                        OutlinedTextField(
                            value = reviewerName,
                            onValueChange = { reviewerName = it },
                            label = { Text("Your Name") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF01875F),
                                focusedLabelColor = Color(0xFF01875F)
                            )
                        )

                        // Comments description
                        OutlinedTextField(
                            value = commentInput,
                            onValueChange = { commentInput = it },
                            label = { Text("Write a response comment...") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF01875F),
                                focusedLabelColor = Color(0xFF01875F)
                            )
                        )

                        Button(
                            onClick = {
                                viewModel.postReview(
                                    packageName = app.packageName,
                                    userName = reviewerName,
                                    rating = ratingInput,
                                    comment = commentInput
                                )
                                reviewerName = ""
                                commentInput = ""
                                ratingInput = 5
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF01875F)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("submit_review_button")
                        ) {
                            Text("Post Review", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 7. Ratings and reviews section lists
            item {
                Text(
                    text = "Ratings & Reviews",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            if (reviews.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No reviews yet. Be the first to rate!",
                            color = Color.Gray,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                items(reviews) { review ->
                    ReviewRow(review = review)
                }
            }
        }
    }
}

@Composable
fun ScreenshotMockupCard(app: AppEntity, index: Int) {
    val accent = app.accentColorHex.toColor()
    val secondary = app.secondaryColorHex.toColor()

    Card(
        modifier = Modifier
            .width(140.dp)
            .height(240.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = androidx.compose.ui.graphics.Brush.linearGradient(
                        colors = listOf(accent.copy(alpha = 0.9f), secondary.copy(alpha = 0.7f))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            // Draw dummy phone layout details
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Drawing phone status bar
                drawRect(
                    color = Color.White.copy(alpha = 0.2f),
                    topLeft = Offset(0f, 0f),
                    size = Size(w, 24f)
                )

                // Phone home screen indicators / mockup app cards
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.25f),
                    topLeft = Offset(12f, 40f),
                    size = Size(w - 24f, 40f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
                )

                drawRoundRect(
                    color = Color.White.copy(alpha = 0.15f),
                    topLeft = Offset(12f, 92f),
                    size = Size(w - 24f, h - 110f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(12.dp)
            ) {
                Icon(
                    imageVector = when (index) {
                        0 -> Icons.Default.PhoneAndroid
                        1 -> Icons.Default.Bolt
                        else -> Icons.Default.WorkspacePremium
                    },
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = when (index) {
                        0 -> "Modern UI"
                        1 -> "Hyper Fast"
                        else -> "100% Secure"
                    },
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun ReviewRow(review: ReviewEntity) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(review.avatarColorHex.toColor()),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = review.userName.take(1).uppercase(),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = review.userName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }

                val formattedDate = remember(review.timestamp) {
                    val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                    sdf.format(Date(review.timestamp))
                }

                Text(
                    text = formattedDate,
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }

            Spacer(Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                AppRatingBar(rating = review.rating.toFloat(), starSize = 11.dp)
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = review.comment,
                fontSize = 13.sp,
                color = Color.DarkGray,
                lineHeight = 17.sp
            )
        }
    }
}
