package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.EssentialSlot
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IceMint
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.TextSecondary

@Composable
fun AppIconArtwork(
    iconBitmap: ImageBitmap?,
    fallbackSlot: EssentialSlot?,
    contentDescription: String,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val cornerRadius = (size * 0.28f)
    if (iconBitmap != null) {
        Image(
            bitmap = iconBitmap,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius)),
        )
    } else {
        val accent = fallbackSlot?.accentColor ?: IceMint
        val vector: ImageVector = when (fallbackSlot) {
            EssentialSlot.PHONE -> Icons.Rounded.Call
            EssentialSlot.MESSAGES -> Icons.AutoMirrored.Rounded.Chat
            EssentialSlot.ZALO -> Icons.Rounded.Forum
            EssentialSlot.CHROME -> Icons.Rounded.Public
            null -> Icons.Rounded.Smartphone
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
                .background(accent.copy(alpha = 0.16f))
                .border(
                    width = 1.dp,
                    color = accent.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(cornerRadius),
                ),
        ) {
            Icon(
                imageVector = vector,
                contentDescription = contentDescription,
                tint = accent,
                modifier = Modifier.size(size * 0.56f),
            )
        }
    }
}

/**
 * Wraps the launcher UI inside an authentic Galaxy Z Flip 5 720x748 Flex Window bezel
 * when preview mode is enabled on a taller phone/emulator screen.
 * On actual compact cover screens, renders full-bleed automatically.
 */
@Composable
fun CoverScreenViewport(
    coverPreviewEnabled: Boolean,
    onExitPreview: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack),
        contentAlignment = Alignment.Center,
    ) {
        val isHardwareCoverSize = maxHeight < 500.dp || (maxWidth / maxHeight) in 0.85f..1.18f
        if (!coverPreviewEnabled || isHardwareCoverSize) {
            content()
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onExitPreview)
                        .testTag("exit_cover_preview_pill"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(IceMint),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Z Flip 5 Flex Window · 720×748 · Nhấn để thoát",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Authentic 720:748 cover window container with sleek dark bezel
                Box(
                    modifier = Modifier
                        .widthIn(max = 380.dp)
                        .fillMaxWidth()
                        .aspectRatio(720f / 748f)
                        .clip(RoundedCornerShape(30.dp))
                        .background(ObsidianBase)
                        .border(
                            width = 2.dp,
                            color = Color(0xFF2E3748),
                            shape = RoundedCornerShape(30.dp),
                        )
                        .padding(3.dp)
                        .clip(RoundedCornerShape(27.dp))
                        .background(AmoledBlack),
                ) {
                    content()

                    // Subtle visual indicator of Z Flip 5 bottom-right dual camera cutout notch
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 10.dp, bottom = 6.dp)
                            .semantics {
                                contentDescription = "Vùng khuyết camera Z Flip 5"
                            }
                            .size(width = 36.dp, height = 10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF141820).copy(alpha = 0.7f)),
                    )
                }
            }
        }
    }
}
