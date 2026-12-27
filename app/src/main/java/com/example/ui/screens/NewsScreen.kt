package com.example.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.FamilyNews
import com.example.data.FamilyTree
import com.example.data.NewsCategory
import com.example.ui.components.ArabicFormatting
import com.example.ui.components.GoldDotBadge
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.FemaleRingRose
import com.example.ui.theme.MaleRingEmerald
import com.example.ui.theme.NightNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SandStone

@Composable
fun NewsScreen(
    activeTree: FamilyTree?,
    newsList: List<FamilyNews>,
    currentUserId: String,
    canPost: Boolean = true,
    isOwner: Boolean = false,
    onAddNews: () -> Unit,
    onDeleteNews: (String) -> Unit,
) {
    var selectedCategory by remember { mutableStateOf<NewsCategory?>(null) }
    val filtered = remember(newsList, selectedCategory) {
        if (selectedCategory == null) newsList else newsList.filter { it.categoryEnum == selectedCategory }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 116.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "أخبار العائلة",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = activeTree?.let { "آخر أخبار ${it.name}" } ?: "آخر أخبار عائلتك",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (activeTree != null && newsList.isNotEmpty() && canPost) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(AntiqueGold)
                                    .clickable { onAddNews() }
                                    .testTag("news_add_header_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "نشر خبر", tint = PureWhite)
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Filter chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NewsChip(
                            label = "الكل",
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                        )
                        if (activeTree != null) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = SandStone,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(PureWhite),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = activeTree.name.removePrefix("آل ").trim().take(1).ifBlank { "ش" },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = NightNavy,
                                        )
                                    }
                                    Text(
                                        text = activeTree.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NightNavy,
                                    )
                                }
                            }
                        }
                        NewsCategory.entries.forEach { cat ->
                            NewsChip(
                                label = cat.shortLabel,
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 460.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp, vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier.size(164.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(152.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-22).dp, y = 16.dp),
                            ) {
                                GoldDotBadge(color = AntiqueGold, size = 10.dp)
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = 10.dp,
                                modifier = Modifier.size(92.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Campaign,
                                        contentDescription = null,
                                        tint = NightNavy,
                                        modifier = Modifier.size(36.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(22.dp))
                        Text(
                            text = if (activeTree == null) "أنشئ شجرة أولاً" else "لا أخبار حتى الآن",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "ستظهر هنا أخبار العائلة، مثل خبر وفاة أو زواج أو مولود أو تخرج.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        if (activeTree != null && canPost) {
                            Spacer(Modifier.height(22.dp))
                            Button(
                                onClick = onAddNews,
                                modifier = Modifier
                                    .height(52.dp)
                                    .shadow(8.dp, RoundedCornerShape(18.dp), ambientColor = AntiqueGold.copy(alpha = 0.25f))
                                    .testTag("post_first_news_button"),
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                contentPadding = PaddingValues(horizontal = 26.dp),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = PureWhite, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "انشر أول خبر",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = PureWhite,
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "يصل الخبر إلى جميع أعضاء الشجرة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else if (activeTree != null) {
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "صلاحيتك «مشاهد» — يمكن للمالك والمشرفين نشر الأخبار.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { news ->
                    NewsPostCard(
                        news = news,
                        canDelete = news.authorId == currentUserId || isOwner || activeTree?.ownerId == currentUserId,
                        onDelete = { onDeleteNews(news.id) },
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NewsChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else SandStone.copy(alpha = 0.7f),
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = Modifier
            .height(40.dp)
            .clickable { onClick() },
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NewsPostCard(
    news: FamilyNews,
    canDelete: Boolean,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val (icon, tint) = when (news.categoryEnum) {
        NewsCategory.BIRTH -> Icons.Filled.ChildCare to MaleRingEmerald
        NewsCategory.MARRIAGE -> Icons.Filled.Favorite to FemaleRingRose
        NewsCategory.PASSING -> Icons.Filled.VolunteerActivism to Color(0xFF5A626A)
        NewsCategory.GRADUATION -> Icons.Filled.School to AntiqueGold
        NewsCategory.EVENT -> Icons.Filled.Celebration to AntiqueGoldLight
        NewsCategory.GENERAL -> Icons.Filled.Campaign to NightNavy
    }

    val decodedBitmap = remember(news.photoBase64) {
        if (news.photoBase64.isBlank()) null
        else runCatching {
            val bytes = Base64.decode(news.photoBase64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(tint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = news.categoryEnum.arabicLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = tint,
                        )
                        if (news.audience == "contributors") {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SandStone,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = NightNavy,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Text(
                                        text = "المشرفون والمالك",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NightNavy,
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "${news.authorName} • ${ArabicFormatting.formatRelativeTime(news.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "حذف الخبر",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Text(
                text = news.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (news.body.isNotBlank()) {
                Text(
                    text = news.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (decodedBitmap != null) {
                Image(
                    bitmap = decodedBitmap.asImageBitmap(),
                    contentDescription = news.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(16.dp)),
                )
            }

            val hasLocation = news.locationUrl.isNotBlank()
            if (news.memberName.isNotBlank() || news.eventDate.isNotBlank() || hasLocation) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (news.memberName.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = news.memberName,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                    if (news.eventDate.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = news.eventDate,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                    if (hasLocation) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AntiqueGold.copy(alpha = 0.14f),
                            modifier = Modifier
                                .clickable {
                                    val url = news.locationUrl.trim()
                                    val safeUri = if (
                                        url.startsWith("https://", ignoreCase = true) ||
                                        url.startsWith("http://", ignoreCase = true) ||
                                        url.startsWith("geo:", ignoreCase = true)
                                    ) {
                                        Uri.parse(url)
                                    } else null
                                    if (safeUri != null) {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, safeUri))
                                        }
                                    }
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = "فتح الموقع",
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "عرض الموقع",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AntiqueGold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
