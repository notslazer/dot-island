package com.nothing.island.ui.calibration

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.nothing.island.data.CalibrationSettings
import com.nothing.island.data.SettingsRepository
import com.nothing.island.service.IslandAccessibilityService
import com.nothing.island.ui.theme.LocalNothingTypography
import com.nothing.island.ui.theme.NothingBlack
import com.nothing.island.ui.theme.NothingBorder
import com.nothing.island.ui.theme.NothingNeutral
import com.nothing.island.ui.theme.NothingOnSurfaceVariant
import com.nothing.island.ui.theme.NothingRed
import com.nothing.island.ui.theme.NothingSurfaceContainer
import com.nothing.island.ui.theme.NothingSurfaceContainerHigh
import com.nothing.island.ui.theme.NothingSurfaceContainerHighest
import com.nothing.island.ui.theme.NothingSurfaceContainerLow
import com.nothing.island.ui.theme.NothingWhite
import kotlin.math.roundToInt

@Composable
fun CalibrationScreen(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val settingsRepo = remember { SettingsRepository(context) }
    val settings by settingsRepo.settingsFlow.collectAsState(initial = settingsRepo.currentSettings())

    var hasAccessibilityOverlay by remember { mutableStateOf(checkAccessibilityServiceEnabled(context)) }
    var hasNotificationPermission by remember { mutableStateOf(checkNotificationListenerPermission(context)) }

    // Re-check permissions whenever user returns from system Settings
    LifecycleResumeEffect(Unit) {
        hasAccessibilityOverlay = checkAccessibilityServiceEnabled(context)
        hasNotificationPermission = checkNotificationListenerPermission(context)
        onPauseOrDispose { }
    }

    val typo = LocalNothingTypography.current
    val grantedCount = (if (hasAccessibilityOverlay) 1 else 0) + (if (hasNotificationPermission) 1 else 0)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NothingBlack)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Top Header: DOT ISLAND + pulsing red dot + V2.4.0 badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "DOT ISLAND",
                    style = typo.displayLgMobile,
                    color = NothingWhite,
                )
                PulsingStatusDot(active = settings.serviceEnabled)
            }

            Surface(
                shape = CircleShape,
                color = NothingSurfaceContainer,
                border = BorderStroke(1.dp, NothingBorder),
            ) {
                Text(
                    text = "V1.0.0",
                    style = typo.labelSm,
                    color = NothingOnSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        // Live Preview Card
        LivePreviewCard(
            settings = settings,
        )

        // Master Toggle Row
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = NothingSurfaceContainerLow,
            border = BorderStroke(1.dp, NothingBorder),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "ENABLE OVERLAY SERVICE",
                        style = typo.headlineSm,
                        color = NothingWhite,
                    )
                    Text(
                        text = "SYSTEM-WIDE DYNAMIC PILL",
                        style = typo.labelSm,
                        color = NothingOnSurfaceVariant,
                    )
                }

                NothingToggleSwitch(
                    checked = settings.serviceEnabled,
                    onCheckedChange = { enabled ->
                        settingsRepo.setServiceEnabled(enabled)
                    },
                )
            }
        }

        // Permissions Section
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "PERMISSIONS",
                    style = typo.labelMd,
                    color = NothingOnSurfaceVariant,
                )
                Text(
                    text = "$grantedCount OF 2 GRANTED",
                    style = typo.labelSm,
                    color = if (grantedCount == 2) NothingWhite else NothingOnSurfaceVariant,
                )
            }

            PermissionCard(
                icon = Icons.Filled.Layers,
                title = "ACCESSIBILITY OVERLAY",
                subtitle = "Display above status bar & lock screen",
                granted = hasAccessibilityOverlay,
                onClick = {
                    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    context.startActivity(intent)
                },
            )

            PermissionCard(
                icon = Icons.Filled.MusicNote,
                title = "MEDIA SESSION ACCESS",
                subtitle = "Notification listener",
                granted = hasNotificationPermission,
                onClick = {
                    val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                    context.startActivity(intent)
                },
            )
        }

        // Calibration Section
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = NothingSurfaceContainerLow,
            border = BorderStroke(1.dp, NothingBorder),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "CALIBRATION",
                        style = typo.labelMd,
                        color = NothingOnSurfaceVariant,
                    )
                    Text(
                        text = "RESET",
                        style = typo.labelSm,
                        color = NothingWhite,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { settingsRepo.resetCalibration() }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }

                CalibrationSlider(
                    label = "VERTICAL OFFSET",
                    valueText = "${if (settings.verticalOffsetDp >= 0) "+" else ""}${settings.verticalOffsetDp} DP",
                    value = settings.verticalOffsetDp,
                    minValue = CalibrationSettings.MIN_VERTICAL_OFFSET_DP,
                    maxValue = CalibrationSettings.MAX_VERTICAL_OFFSET_DP,
                    onValueChange = { settingsRepo.setVerticalOffsetDp(it) },
                )

                CalibrationSlider(
                    label = "CAMERA CUTOUT PADDING",
                    valueText = "${settings.cutoutPaddingPx} PX",
                    value = settings.cutoutPaddingPx,
                    minValue = CalibrationSettings.MIN_CUTOUT_PADDING_PX,
                    maxValue = CalibrationSettings.MAX_CUTOUT_PADDING_PX,
                    onValueChange = { settingsRepo.setCutoutPaddingPx(it) },
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun PulsingStatusDot(active: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "statusDotPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dotAlpha",
    )

    Box(
        modifier = Modifier
            .size(10.dp)
            .alpha(if (active) pulseAlpha else 1f)
            .clip(CircleShape)
            .background(if (active) NothingRed else NothingNeutral),
    )
}

@Composable
private fun LivePreviewCard(settings: CalibrationSettings) {
    val typo = LocalNothingTypography.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = NothingSurfaceContainerLow,
        border = BorderStroke(1.dp, NothingBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "LIVE PREVIEW",
                    style = typo.labelMd,
                    color = NothingOnSurfaceVariant,
                )
                Text(
                    text = if (settings.serviceEnabled) "ACTIVE • 120HZ" else "STANDBY",
                    style = typo.labelSm,
                    color = NothingWhite,
                )
            }

            // Simulated Phone Bezel & Camera Cutout Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(NothingBlack)
                    .border(1.dp, NothingBorder, RoundedCornerShape(12.dp))
                    .padding(16.dp)
                    .alpha(if (settings.serviceEnabled) 1f else 0.4f),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Compact Pill Preview with live verticalOffset & cutoutPadding
                    val topSpacerDp = settings.verticalOffsetDp.coerceAtLeast(0).dp
                    val gapDp = (settings.cutoutPaddingPx * 0.6f).dp

                    Box(modifier = Modifier.padding(top = topSpacerDp)) {
                        Surface(
                            shape = CircleShape,
                            color = NothingSurfaceContainerHigh,
                            border = BorderStroke(1.dp, NothingBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(gapDp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(NothingRed),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.GraphicEq,
                                            contentDescription = null,
                                            tint = NothingWhite,
                                            modifier = Modifier.size(12.dp),
                                        )
                                    }
                                    Text(
                                        text = "PLAYING",
                                        style = typo.labelSm,
                                        color = NothingWhite,
                                    )
                                }

                                // Simulated punch-hole camera cutout
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(NothingBlack),
                                )

                                // Mini waveform preview
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(10.dp)
                                            .clip(CircleShape)
                                            .background(NothingWhite),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(14.dp)
                                            .clip(CircleShape)
                                            .background(NothingRed),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(8.dp)
                                            .clip(CircleShape)
                                            .background(NothingWhite),
                                    )
                                }
                            }
                        }
                    }

                    // Expanded Music Card Preview
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = NothingSurfaceContainer,
                        border = BorderStroke(1.dp, NothingBorder),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(NothingSurfaceContainerHigh),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MusicNote,
                                        contentDescription = null,
                                        tint = NothingWhite,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "MIDNIGHT TELEMETRY",
                                        style = typo.headlineSm,
                                        color = NothingWhite,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = "Klangwerk • Analog Dreams",
                                        style = typo.bodySm,
                                        color = NothingOnSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("01:42", style = typo.labelSm, color = NothingOnSurfaceVariant)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(NothingSurfaceContainerHighest),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.65f)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(NothingWhite),
                                    )
                                }
                                Text("03:18", style = typo.labelSm, color = NothingOnSurfaceVariant)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SkipPrevious,
                                    contentDescription = null,
                                    tint = NothingWhite,
                                    modifier = Modifier.size(22.dp),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(NothingWhite),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Pause,
                                        contentDescription = null,
                                        tint = NothingBlack,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.SkipNext,
                                    contentDescription = null,
                                    tint = NothingWhite,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NothingToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 480f),
        label = "switchThumb",
    )

    Box(
        modifier = Modifier
            .width(56.dp)
            .height(32.dp)
            .clip(CircleShape)
            .background(if (checked) NothingRed else NothingSurfaceContainerHighest)
            .clickable { onCheckedChange(!checked) }
            .padding(4.dp),
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .clip(CircleShape)
                .background(NothingWhite),
        )
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit,
) {
    val typo = LocalNothingTypography.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = NothingSurfaceContainerLow,
        border = BorderStroke(1.dp, NothingBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(NothingSurfaceContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = NothingWhite,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = typo.headlineSm,
                        color = NothingWhite,
                    )
                    Text(
                        text = subtitle,
                        style = typo.bodySm,
                        color = NothingOnSurfaceVariant,
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = if (granted) NothingWhite else NothingRed,
            ) {
                Text(
                    text = if (granted) "GRANTED" else "REQUIRED",
                    style = typo.labelSm,
                    color = if (granted) NothingBlack else NothingWhite,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun CalibrationSlider(
    label: String,
    valueText: String,
    value: Int,
    minValue: Int,
    maxValue: Int,
    onValueChange: (Int) -> Unit,
) {
    val typo = LocalNothingTypography.current
    val range = (maxValue - minValue).coerceAtLeast(1)
    val fraction = ((value - minValue).toFloat() / range.toFloat()).coerceIn(0f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = typo.labelMd,
                color = NothingWhite,
            )
            Text(
                text = valueText,
                style = typo.labelMd,
                color = NothingOnSurfaceVariant,
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .pointerInput(minValue, maxValue) {
                    detectTapGestures { offset ->
                        val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onValueChange((minValue + ratio * range).roundToInt())
                    }
                }
                .pointerInput(minValue, maxValue) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val ratio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onValueChange((minValue + ratio * range).roundToInt())
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            val trackWidth = maxWidth - 20.dp

            // Track with 5 dot markers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(NothingSurfaceContainerHighest)
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(5) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(NothingOnSurfaceVariant),
                    )
                }
            }

            // White circular thumb
            Box(
                modifier = Modifier
                    .offset(x = trackWidth * fraction)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(NothingWhite),
            )
        }
    }
}

private fun checkAccessibilityServiceEnabled(context: Context): Boolean {
    val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        ?: return IslandAccessibilityService.isConnected.value
    val expectedId = ComponentName(context, IslandAccessibilityService::class.java).flattenToString()
    val expectedShortId = ComponentName(context, IslandAccessibilityService::class.java).flattenToShortString()
    val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
    return enabledServices.any { info ->
        info.id == expectedId ||
            info.id == expectedShortId ||
            info.resolveInfo?.serviceInfo?.name == IslandAccessibilityService::class.java.name
    } || IslandAccessibilityService.isConnected.value
}

private fun checkNotificationListenerPermission(context: Context): Boolean {
    return NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
}
