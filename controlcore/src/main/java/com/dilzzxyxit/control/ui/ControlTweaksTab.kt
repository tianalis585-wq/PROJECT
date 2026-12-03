package com.dilzzxyxit.control.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dilzzxyxit.control.data.SystemTweakConfig
import com.dilzzxyxit.control.ui.theme.CyanElectric
import com.dilzzxyxit.control.ui.theme.EmeraldLive
import com.dilzzxyxit.control.ui.theme.LiquidGlassActionButton
import com.dilzzxyxit.control.ui.theme.LiquidGlassBadge
import com.dilzzxyxit.control.ui.theme.ObsidianSurfaceElevated
import com.dilzzxyxit.control.ui.theme.ObsidianVoid
import com.dilzzxyxit.control.ui.theme.RoseBlocked
import com.dilzzxyxit.control.ui.theme.TextPrimary
import com.dilzzxyxit.control.ui.theme.TextSecondary
import com.dilzzxyxit.control.ui.theme.VioletVivid
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TweaksSectionContent(
    tweakConfig: SystemTweakConfig,
    isApplying: Boolean,
    onApplyTweaks: (SystemTweakConfig, applyViaShizukuNow: Boolean) -> Unit,
    onResetViaShizuku: () -> Unit
) {
    var dpiEnabled by remember(tweakConfig.dpiEnabled) { mutableStateOf(tweakConfig.dpiEnabled) }
    var dpiValue by remember(tweakConfig.dpiValue) { mutableIntStateOf(tweakConfig.dpiValue) }
    var animationScale by remember(tweakConfig.animationScale) { mutableFloatStateOf(tweakConfig.animationScale) }
    var gestureSensitivity by remember(tweakConfig.gestureSensitivity) { mutableStateOf(tweakConfig.gestureSensitivity) }
    var pointerSpeed by remember(tweakConfig.pointerSpeed) { mutableIntStateOf(tweakConfig.pointerSpeed) }
    var refreshRateHz by remember(tweakConfig.refreshRateHz) { mutableIntStateOf(tweakConfig.refreshRateHz) }
    var touchGlidePreset by remember(tweakConfig.touchGlidePreset) { mutableStateOf(tweakConfig.touchGlidePreset) }
    var disableTouchDelay by remember(tweakConfig.disableTouchDelay) { mutableStateOf(tweakConfig.disableTouchDelay) }
    var gpuRenderBoost by remember(tweakConfig.gpuRenderBoost) { mutableStateOf(tweakConfig.gpuRenderBoost) }

    fun currentSnapshot(): SystemTweakConfig = SystemTweakConfig(
        dpiEnabled = dpiEnabled,
        dpiValue = dpiValue,
        animationScale = animationScale,
        gestureSensitivity = gestureSensitivity,
        pointerSpeed = pointerSpeed,
        refreshRateHz = refreshRateHz,
        touchGlidePreset = touchGlidePreset,
        disableTouchDelay = disableTouchDelay,
        gpuRenderBoost = gpuRenderBoost
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Custom DPI
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Custom DPI Layar (wm density)", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                Text("Atur kerapatan DPI presisi via Shizuku", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassBadge(borderColor = CyanElectric.copy(0.55f)) {
                    Text("${dpiValue}dp", style = MaterialTheme.typography.labelSmall, color = CyanElectric, fontWeight = FontWeight.Bold)
                }
                Switch(
                    checked = dpiEnabled,
                    onCheckedChange = { dpiEnabled = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = ObsidianVoid, checkedTrackColor = CyanElectric)
                )
            }
        }
        if (dpiEnabled) {
            Slider(
                value = dpiValue.toFloat(),
                onValueChange = { dpiValue = it.toInt() },
                valueRange = 280f..720f,
                colors = SliderDefaults.colors(thumbColor = CyanElectric, activeTrackColor = CyanElectric)
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(360, 411, 480, 560, 640).forEach { preset ->
                    FilterChip(
                        selected = dpiValue == preset,
                        onClick = { dpiValue = preset },
                        label = { Text("${preset}dp") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanElectric.copy(0.22f),
                            selectedLabelColor = CyanElectric
                        )
                    )
                }
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

        // Gesture & Animation Speed
        Text(
            text = "Kecepatan Gestur & Animasi (${String.format(Locale.US, "%.2fx", animationScale)})",
            style = MaterialTheme.typography.labelLarge,
            color = CyanElectric
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0.0f to "0x", 0.25f to "0.25x", 0.5f to "0.5x", 1.0f to "1.0x").forEach { (scale, label) ->
                FilterChip(
                    selected = kotlin.math.abs(animationScale - scale) < 0.05f,
                    onClick = { animationScale = scale },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VioletVivid.copy(0.24f),
                        selectedLabelColor = TextPrimary
                    )
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("low" to "Presisi", "balanced" to "Seimbang", "fast" to "Cepat", "instant" to "Instan").forEach { (key, label) ->
                FilterChip(
                    selected = gestureSensitivity == key,
                    onClick = { gestureSensitivity = key },
                    label = { Text(label) }
                )
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

        // Touch & FPS
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Licin Layar / Pointer Speed", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            LiquidGlassBadge(borderColor = EmeraldLive.copy(0.55f)) {
                Text(
                    text = if (pointerSpeed >= 0) "+$pointerSpeed" else "$pointerSpeed",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldLive,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Slider(
            value = pointerSpeed.toFloat(),
            onValueChange = { pointerSpeed = it.toInt() },
            valueRange = -7f..7f,
            steps = 13,
            colors = SliderDefaults.colors(thumbColor = EmeraldLive, activeTrackColor = EmeraldLive)
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(60, 90, 120, 144).forEach { hz ->
                FilterChip(
                    selected = refreshRateHz == hz,
                    onClick = { refreshRateHz = hz },
                    label = { Text("$hz Hz") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldLive.copy(0.22f),
                        selectedLabelColor = EmeraldLive
                    )
                )
            }
            listOf("standard" to "Standard", "high_glide" to "High Glide", "ultra_smooth" to "Ultra Smooth").forEach { (key, label) ->
                FilterChip(
                    selected = touchGlidePreset == key,
                    onClick = { touchGlidePreset = key },
                    label = { Text(label) }
                )
            }
        }

        ToggleSettingRow(
            title = "Kurangi Delay Sentuhan (Tap Timeout)",
            checked = disableTouchDelay,
            onCheckedChange = { disableTouchDelay = it }
        )
        ToggleSettingRow(
            title = "Hardware GPU Rendering Boost",
            checked = gpuRenderBoost,
            onCheckedChange = { gpuRenderBoost = it }
        )

        LiquidGlassActionButton(
            onClick = { onApplyTweaks(currentSnapshot(), true) },
            enabled = !isApplying,
            modifier = Modifier.testTag("control_apply_tweaks_shizuku")
        ) {
            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = ObsidianVoid)
            Text(
                text = if (isApplying) "Menerapkan..." else "Terapkan Shizuku + Simpan Server",
                style = MaterialTheme.typography.labelLarge,
                color = ObsidianVoid,
                fontWeight = FontWeight.Bold
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalButton(
                onClick = { onApplyTweaks(currentSnapshot(), false) },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = CyanElectric.copy(0.16f),
                    contentColor = CyanElectric
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text("Simpan Server", maxLines = 1)
            }

            OutlinedButton(
                onClick = onResetViaShizuku,
                enabled = !isApplying,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseBlocked),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text("Reset", maxLines = 1)
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianSurfaceElevated.copy(alpha = 0.55f))
            .border(1.dp, Color.White.copy(0.08f), RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianVoid,
                checkedTrackColor = EmeraldLive
            )
        )
    }
}
