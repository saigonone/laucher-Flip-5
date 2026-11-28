package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ClockSnapshot
import com.example.model.EssentialAppTileState
import com.example.model.EssentialSlot
import com.example.ui.components.AppIconArtwork
import com.example.ui.theme.AccentBatteryCharging
import com.example.ui.theme.AccentBatteryLow
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IceMint
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CoverHomeScreen(
    clock: ClockSnapshot,
    showSeconds: Boolean,
    essentialTiles: List<EssentialAppTileState>,
    onTileClick: (EssentialAppTileState) -> Unit,
    onTileLongClick: (EssentialSlot) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    var verticalDragAccumulated by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .pointerInput(onOpenDrawer) {
                detectVerticalDragGestures(
                    onDragStart = { verticalDragAccumulated = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        verticalDragAccumulated += dragAmount
                    },
                    onDragEnd = {
                        if (verticalDragAccumulated < -72f) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenDrawer()
                        }
                        verticalDragAccumulated = 0f
                    },
                    onDragCancel = { verticalDragAccumulated = 0f },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        val isCompactCover = maxHeight < 460.dp
        val horizontalPadding = if (isCompactCover) 14.dp else 20.dp
        val verticalPadding = if (isCompactCover) 10.dp else 20.dp
        val clockFontSize = when {
            maxHeight < 360.dp -> 48.sp
            isCompactCover -> 58.sp
            else -> 76.sp
        }

        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Status Row: Date Pill + Battery Pill + Settings Gear
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, HairlineBorder),
                ) {
                    Text(
                        text = clock.dateLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("home_date_text"),
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    BatteryStatusPill(
                        percent = clock.batteryPercent,
                        isCharging = clock.isCharging,
                    )

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.cd_open_settings),
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Large Minimalist Clock Centerpiece
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = if (isCompactCover) 4.dp else 14.dp)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    IceMint.copy(alpha = 0.14f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.5f),
                                radius = size.minDimension * 0.9f,
                            ),
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = clock.hourMinute,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = clockFontSize,
                        lineHeight = clockFontSize,
                        letterSpacing = (-2).sp,
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.testTag("home_clock_text"),
                    )

                    AnimatedVisibility(
                        visible = showSeconds || clock.amPm.isNotEmpty(),
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        Column(
                            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            if (showSeconds) {
                                Text(
                                    text = ":${clock.seconds}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = SpaceGroteskFontFamily,
                                    color = Color.White,
                                )
                            }
                            if (clock.amPm.isNotEmpty()) {
                                Text(
                                    text = clock.amPm,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }

            // 2x2 Essential Apps Grid (Phone, Messages, Zalo, Chrome)
            val rowSpacing = if (isCompactCover) 10.dp else 14.dp
            val firstRow = essentialTiles.take(2)
            val secondRow = essentialTiles.drop(2).take(2)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(rowSpacing),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(rowSpacing),
                ) {
                    firstRow.forEach { tile ->
                        EssentialAppCard(
                            tile = tile,
                            isCompact = isCompactCover,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTileClick(tile)
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onTileLongClick(tile.slot)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(rowSpacing),
                ) {
                    secondRow.forEach { tile ->
                        EssentialAppCard(
                            tile = tile,
                            isCompact = isCompactCover,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTileClick(tile)
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onTileLongClick(tile.slot)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isCompactCover) 6.dp else 12.dp))

            // Bottom Swipe / Tap Trigger for App Drawer
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenDrawer()
                        }
                        .testTag("open_drawer_button"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = stringResource(R.string.cd_open_drawer),
                            tint = IceMint,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.swipe_hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BatteryStatusPill(
    percent: Int,
    isCharging: Boolean,
) {
    val tint = when {
        isCharging -> AccentBatteryCharging
        percent <= 20 -> AccentBatteryLow
        else -> IceMint
    }
    val batteryCd = stringResource(R.string.cd_battery_status, percent)

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.semantics { contentDescription = batteryCd },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Icon(
                imageVector = if (isCharging) {
                    Icons.Rounded.BatteryChargingFull
                } else {
                    Icons.Rounded.BatteryStd
                },
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EssentialAppCard(
    tile: EssentialAppTileState,
    isCompact: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = tile.slot.accentColor
    val cornerRadius = if (isCompact) 20.dp else 24.dp
    val iconSize = if (isCompact) 42.dp else 54.dp

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = ObsidianCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(cornerRadius))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .testTag("essential_tile_${tile.slot.key}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianCardElevated.copy(alpha = 0.65f),
                            ObsidianCard,
                        ),
                    ),
                )
                .padding(horizontal = 12.dp, vertical = if (isCompact) 10.dp else 14.dp),
        ) {
            // Subtle accent indicator dot in top-right corner
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (tile.isInstalled) accent else TextMuted.copy(alpha = 0.4f)),
            )

            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                AppIconArtwork(
                    iconBitmap = tile.iconBitmap,
                    fallbackSlot = tile.slot,
                    contentDescription = tile.displayLabel,
                    size = iconSize,
                )
                Spacer(modifier = Modifier.height(if (isCompact) 6.dp else 10.dp))
                Text(
                    text = tile.displayLabel,
                    style = if (isCompact) {
                        MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
