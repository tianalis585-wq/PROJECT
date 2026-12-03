package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActivityHistoryItem
import com.example.data.AppConfig
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldGranted
import com.example.ui.theme.LiquidGlassBadge
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.RoseBlocked
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletVivid
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val HISTORY_FILTERS = listOf(
    "all" to "Semua",
    "download" to "Download",
    "launch" to "Launch",
    "module" to "Module",
    "feature" to "Fitur",
    "update" to "Update"
)

@Composable
fun HistoryTabScreen(
    appConfig: AppConfig,
    history: List<ActivityHistoryItem>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    var selectedFilter by rememberSaveable { mutableStateOf("all") }

    val filtered = remember(history, selectedFilter) {
        if (selectedFilter == "all") history
        else history.filter { it.actionType.equals(selectedFilter, ignoreCase = true) }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "history_header") {
                LiquidGlassCard(
                    shape = RoundedCornerShape(20.dp),
                    accentGlow = accentColor
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accentColor.copy(alpha = 0.16f))
                                .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = appConfig.navHistoryLabel.ifBlank { "History" },
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${history.size} aktivitas tercatat real-time",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            item(key = "history_filter_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HISTORY_FILTERS.forEach { (key, label) ->
                        val selected = selectedFilter == key
                        FilterChip(
                            selected = selected,
                            onClick = { selectedFilter = key },
                            label = {
                                Text(
                                    text = label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor.copy(alpha = 0.22f),
                                selectedLabelColor = accentColor
                            )
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "history_empty") {
                    LiquidGlassCard(accentGlow = VioletVivid) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = VioletVivid, modifier = Modifier.size(34.dp))
                            Text(
                                text = "Belum Ada Riwayat Aktivitas",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Semua unduhan package, pemasangan module, pengaturan fitur, dan launch aplikasi tercatat lengkap di sini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id.ifBlank { "${it.timestampMs}_${it.title}" } }) { item ->
                    HistoryActivityRow(item = item, defaultAccent = accentColor)
                }
            }
        }
    }
}

@Composable
private fun HistoryActivityRow(
    item: ActivityHistoryItem,
    defaultAccent: Color
) {
    val actionIcon = when (item.actionType.lowercase()) {
        "download" -> Icons.Rounded.Download
        "launch" -> Icons.Rounded.RocketLaunch
        "module" -> Icons.Rounded.Inventory2
        "update" -> Icons.Rounded.SystemUpdate
        "tweak" -> Icons.Rounded.Tune
        else -> Icons.Rounded.Extension
    }
    val statusColor = when (item.status.lowercase()) {
        "error" -> RoseBlocked
        "warning" -> AmberPending
        else -> EmeraldGranted
    }
    val formattedDate = remember(item.timestampMs) {
        val ms = if (item.timestampMs > 0L) item.timestampMs else item.createdAt?.toDate()?.time ?: System.currentTimeMillis()
        SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.forLanguageTag("id-ID")).format(Date(ms))
    }

    LiquidGlassCard(
        shape = RoundedCornerShape(18.dp),
        accentGlow = statusColor.copy(alpha = 0.6f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(defaultAccent.copy(alpha = 0.16f))
                    .border(1.dp, defaultAccent.copy(alpha = 0.42f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(actionIcon, contentDescription = null, tint = defaultAccent, modifier = Modifier.size(20.dp))
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.title.ifBlank { "Aktivitas" },
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassBadge(borderColor = statusColor.copy(alpha = 0.55f)) {
                        Text(
                            text = when (item.status.lowercase()) {
                                "error" -> "GAGAL"
                                "warning" -> "PERINGATAN"
                                else -> "SUKSES"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (item.detail.isNotBlank()) {
                    Text(
                        text = item.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanElectric
                    )
                    if (item.sizeBytes > 0L) {
                        Text(
                            text = formatClientByteSize(item.sizeBytes),
                            style = MaterialTheme.typography.labelSmall,
                            color = VioletVivid,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
