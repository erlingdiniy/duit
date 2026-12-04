package com.diniy.duit.feature.cards

import android.graphics.Bitmap
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.diniy.duit.DuitApplication
import com.diniy.duit.R
import com.diniy.duit.core.ui.components.candyPressable
import com.diniy.duit.core.ui.components.rememberReducedMotionEnabled
import com.diniy.duit.core.ui.motion.DuitAnimatedCounterText
import com.diniy.duit.core.ui.motion.DuitMotion
import com.diniy.duit.core.ui.state.LocalPrivacySettings
import com.diniy.duit.core.ui.state.PrivacyMask
import com.diniy.duit.core.ui.theme.LocalVisualTheme
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.core.ui.theme.VerdePalette
import com.diniy.duit.data.local.entity.CardEntity
import com.diniy.duit.data.local.entity.CardEntryEntity
import com.diniy.duit.domain.cards.CardAppearanceSpec
import com.diniy.duit.domain.cards.CardAppearanceStyle
import com.diniy.duit.domain.cards.CardKind
import com.diniy.duit.domain.cards.CardLedger
import com.diniy.duit.domain.model.VisualTheme
import com.diniy.duit.domain.model.Wallet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Unified Malaysian digital banking card surface (ISO 1.586:1 proportion), shared identically by
 * Home Carousel, Wallets & Cards, Smart Cards manager, Card Details, and the live Appearance Editor.
 */
@Composable
fun PremiumBankCardFace(
    card: CardEntity,
    cardEntries: List<CardEntryEntity>,
    linkedWallet: Wallet?,
    isDefault: Boolean,
    modifier: Modifier = Modifier,
    overrideSpec: CardAppearanceSpec? = null,
    overridePrimaryArgb: Long? = null,
    previewBitmap: Bitmap? = null,
    parallaxFraction: Float = 0f,
    onClick: (() -> Unit)? = null,
    onCropGesture: ((deltaXFraction: Float, deltaYFraction: Float, zoomFactor: Float) -> Unit)? = null
) {
    val context = LocalContext.current
    val app = context.applicationContext as? DuitApplication
    val artworkStorage = remember(app) { app?.container?.cardArtworkStorage }
    val visualTheme = LocalVisualTheme.current
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography
    val privacy = LocalPrivacySettings.current
    val reducedMotion = rememberReducedMotionEnabled()

    val spec = remember(card.appearanceJson, overrideSpec) {
        overrideSpec ?: CardAppearanceSpec.fromJsonOrNull(card.appearanceJson) ?: CardAppearanceSpec()
    }
    val effectiveColorArgb = overridePrimaryArgb ?: spec.primaryArgb ?: card.colorArgb
    val preset = remember(card.bank) {
        MalaysianBankPresets.firstOrNull { card.bank.contains(it.bank, ignoreCase = true) }
    }

    var diskBitmap by remember(spec.imageFileName, spec.style) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(spec.imageFileName, spec.style, previewBitmap) {
        if (previewBitmap == null && spec.style == CardAppearanceStyle.CUSTOM_IMAGE && !spec.imageFileName.isNullOrBlank()) {
            diskBitmap = withContext(Dispatchers.IO) {
                artworkStorage?.loadBitmap(spec.imageFileName)
            }
        } else if (spec.style != CardAppearanceStyle.CUSTOM_IMAGE || spec.imageFileName.isNullOrBlank()) {
            diskBitmap = null
        }
    }
    val activeBitmap = previewBitmap ?: diskBitmap
    val hasCustomPhoto = spec.style == CardAppearanceStyle.CUSTOM_IMAGE && activeBitmap != null && !activeBitmap.isRecycled

    val (surfacePrimary, surfaceSecondary) = resolveCardPaletteColors(
        spec = spec,
        fallbackArgb = effectiveColorArgb,
        preset = preset,
        visualTheme = visualTheme,
        colors = colors
    )
    val baseLum = remember(spec.computedLuminance, hasCustomPhoto, surfacePrimary, surfaceSecondary) {
        if (hasCustomPhoto) {
            spec.computedLuminance ?: 0.45f
        } else {
            ((surfacePrimary.luminance() + surfaceSecondary.luminance()) / 2f).coerceIn(0f, 1f)
        }
    }
    val useLightInk = remember(baseLum, spec.textTone, spec.overlayStrength, hasCustomPhoto) {
        CardAppearanceSpec.shouldUseLightForeground(
            surfaceLuminance = baseLum,
            textTone = spec.textTone,
            overlayStrength = spec.overlayStrength,
            hasCustomImage = hasCustomPhoto
        )
    }

    val fgPrimary = if (useLightInk) Color.White else Color(0xFF151C11)
    val fgSecondary = if (useLightInk) Color.White.copy(alpha = 0.78f) else Color(0xFF151C11).copy(alpha = 0.72f)
    val chipContainerColor = if (useLightInk) Color.White.copy(alpha = 0.16f) else Color(0xFF151C11).copy(alpha = 0.10f)
    val rimColor = if (useLightInk) Color.White.copy(alpha = 0.22f) else Color(0xFF151C11).copy(alpha = 0.14f)

    val isCredit = card.kind == CardKind.CREDIT
    val primaryLabel: String
    val primaryAmount: String
    val secondaryCaption: String

    if (isCredit) {
        val owed = CardLedger.outstandingSen(cardEntries)
        val available = CardLedger.availableCreditSen(card, cardEntries)
        primaryLabel = stringResource(R.string.card_outstanding)
        primaryAmount = PrivacyMask.formatBalance(owed, privacy)
        secondaryCaption = available?.let {
            "${stringResource(R.string.card_available_credit)}: ${PrivacyMask.formatBalance(it, privacy)}"
        } ?: ""
    } else {
        primaryLabel = linkedWallet?.name ?: stringResource(R.string.card_recorded_label)
        primaryAmount = linkedWallet?.let { PrivacyMask.formatBalance(it.balanceSen, privacy) } ?: "—"
        val spentThisMonth = CardLedger.spendingSen(cardEntries, LocalDate.now().withDayOfMonth(1), LocalDate.now())
        secondaryCaption = if (spentThisMonth > 0L) "Month: ${PrivacyMask.formatBalance(spentThisMonth, privacy)}" else ""
    }

    val expiry = if (card.expiryMonth != null && card.expiryYear != null) {
        "%02d/%02d".format(card.expiryMonth, card.expiryYear % 100)
    } else ""

    val shape = RoundedCornerShape(22.dp)
    val angleRad = (spec.gradientAngleDeg * PI / 180.0).toFloat()
    val blurPx = with(LocalDensity.current) { spec.blurDp.dp.toPx() }

    val latestOnCropGesture by rememberUpdatedState(onCropGesture)
    val baseModifier = modifier
        .fillMaxWidth()
        .aspectRatio(1.586f)
        .clip(shape)
        .then(
            if (onCropGesture != null && hasCustomPhoto) {
                Modifier.pointerInput(hasCustomPhoto) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val dx = if (size.width > 0) pan.x / size.width else 0f
                        val dy = if (size.height > 0) pan.y / size.height else 0f
                        latestOnCropGesture?.invoke(dx, dy, zoom)
                    }
                }
            } else Modifier
        )
        .then(
            if (onClick != null) {
                Modifier.candyPressable(
                    onClick = onClick,
                    onClickLabel = stringResource(R.string.ui_open_x, card.name)
                )
            } else Modifier
        )
        .clearAndSetSemantics {
            contentDescription = buildString {
                append("${card.bank.ifBlank { card.name }} ${card.name}, ${card.kind.lowercase()} card ending ${card.last4}")
                if (isDefault) append(", default")
                append(". $primaryLabel: $primaryAmount")
                if (secondaryCaption.isNotEmpty()) append(". $secondaryCaption")
            }
        }

    Box(modifier = baseModifier) {
        // Layer 1: Background finish or custom cropped artwork with artwork-change crossfade
        val visualKey = "${spec.style.name}|${spec.imageFileName}|${surfacePrimary.value}|${surfaceSecondary.value}|${hasCustomPhoto}"
        Crossfade(
            targetState = visualKey,
            animationSpec = DuitMotion.cardSpring(),
            label = "card_surface_xfade",
            modifier = Modifier.fillMaxSize()
        ) { _ ->
            Box(Modifier.fillMaxSize()) {
                val customBitmap = activeBitmap?.takeIf { hasCustomPhoto }
                if (customBitmap != null) {
                    val imageMod = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val requestedZoom = spec.zoomScale.coerceIn(1f, 3f)
                            val minCoverZoom = 1f + maxOf(
                                abs(spec.cropOffsetX).coerceIn(0f, 1f),
                                abs(spec.cropOffsetY).coerceIn(0f, 1f)
                            ) * 0.90f
                            val effectiveZoom = maxOf(requestedZoom, minCoverZoom)
                            val maxShiftX = size.width * (effectiveZoom - 1f) * 0.5f
                            val maxShiftY = size.height * (effectiveZoom - 1f) * 0.5f
                            scaleX = effectiveZoom
                            scaleY = effectiveZoom
                            translationX = (spec.cropOffsetX * size.width * 0.45f).coerceIn(-maxShiftX, maxShiftX)
                            translationY = (spec.cropOffsetY * size.height * 0.45f).coerceIn(-maxShiftY, maxShiftY)
                            if (blurPx > 0.5f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                renderEffect = RenderEffect
                                    .createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
                                    .asComposeRenderEffect()
                            }
                        }
                    Image(
                        bitmap = customBitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = imageMod
                    )
                    // Graceful frosted scrim fallback on API 29-30 when blur is requested
                    if (blurPx > 0.5f && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background((if (useLightInk) Color.Black else Color.White).copy(alpha = (spec.blurDp / 40f).coerceIn(0f, 0.30f)))
                        )
                    }
                    // Adaptive contrast protection gradient scrim
                    val scrimAlpha = spec.overlayStrength.coerceIn(0f, 0.85f)
                    val scrimColor = if (useLightInk) Color.Black else Color.White
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to scrimColor.copy(alpha = scrimAlpha * 0.85f),
                                    0.48f to scrimColor.copy(alpha = scrimAlpha * 0.45f),
                                    1f to scrimColor.copy(alpha = scrimAlpha * 0.96f)
                                )
                            )
                    )
                } else {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .drawBehind {
                                val dx = cos(angleRad) * size.width * 0.5f
                                val dy = sin(angleRad) * size.height * 0.5f
                                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(surfacePrimary, surfaceSecondary),
                                        start = Offset(center.x - dx, center.y - dy),
                                        end = Offset(center.x + dx, center.y + dy)
                                    )
                                )
                                if (spec.style != CardAppearanceStyle.SOLID) {
                                    // Subtle draw-phase geometric curves + specular sheen (zero allocations per frame)
                                    val px = if (reducedMotion) 0f else parallaxFraction * size.width * 0.06f
                                    drawCircle(
                                        color = fgPrimary.copy(alpha = 0.07f),
                                        radius = size.width * 0.48f,
                                        center = Offset(size.width * 0.90f - px, size.height * 0.10f)
                                    )
                                    drawCircle(
                                        color = fgPrimary.copy(alpha = 0.045f),
                                        radius = size.width * 0.34f,
                                        center = Offset(size.width * 0.12f + px * 0.7f, size.height * 0.96f)
                                    )
                                    if (spec.style == CardAppearanceStyle.BANK_INSPIRED) {
                                        drawCircle(
                                            color = fgPrimary.copy(alpha = 0.06f),
                                            radius = size.width * 0.42f,
                                            center = Offset(size.width * 0.88f - px, size.height * 0.14f),
                                            style = Stroke(width = 1.dp.toPx())
                                        )
                                    }
                                }
                            }
                    )
                }
            }
        }

        // Layer 2: Specular hairline rim
        Box(
            Modifier
                .fillMaxSize()
                .border(BorderStroke(1.dp, rimColor), shape)
        )

        // Layer 3: Clean minimal banking card face content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top: Bank name + Card nickname | Default badge + Debit/Credit/Prepaid pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = card.bank.ifBlank { card.name },
                        style = typography.cardTitle.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                        color = fgPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (card.bank.isNotBlank() && card.name != card.bank) {
                        Text(
                            text = card.name,
                            style = typography.caption.copy(fontSize = 12.sp),
                            color = fgSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isDefault) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(chipContainerColor)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = fgPrimary, modifier = Modifier.size(11.dp))
                                Text(
                                    text = stringResource(R.string.card_default_badge),
                                    style = typography.caption.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                    color = fgPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(chipContainerColor)
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = card.kind.lowercase().replaceFirstChar { it.uppercase() },
                            style = typography.caption.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                            color = fgPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            // Middle: EMV chip + contactless arcs | Recorded wallet / credit balance
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EmvChipAndContactless(fgColor = fgPrimary)
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = primaryLabel,
                        style = typography.caption.copy(fontSize = 11.sp),
                        color = fgSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    DuitAnimatedCounterText(
                        text = primaryAmount,
                        style = typography.cardBalance.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                        color = fgPrimary
                    )
                    if (secondaryCaption.isNotEmpty()) {
                        Text(
                            text = secondaryCaption,
                            style = typography.caption.copy(fontSize = 11.sp),
                            color = fgSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bottom: Last 4 + Expiry | Styled payment network badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "•••• ${card.last4}",
                        style = typography.transactionAmount.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.2.sp
                        ),
                        color = fgPrimary
                    )
                    if (expiry.isNotEmpty()) {
                        Text(
                            text = expiry,
                            style = typography.caption.copy(fontSize = 12.sp),
                            color = fgSecondary
                        )
                    }
                }

                CardNetworkMark(network = card.network, tint = fgPrimary, typography = typography)
            }
        }
    }
}

@Composable
private fun EmvChipAndContactless(fgColor: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Canvas(modifier = Modifier.size(width = 36.dp, height = 25.dp)) {
            drawRoundRect(
                brush = Brush.linearGradient(
                    listOf(Color(0xFFF0D475), Color(0xFFB88B28))
                ),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            )
            val line = Color(0xFF6B4F0E).copy(alpha = 0.45f)
            val sw = 0.85.dp.toPx()
            drawLine(line, Offset(size.width * 0.34f, 2f), Offset(size.width * 0.34f, size.height - 2f), strokeWidth = sw)
            drawLine(line, Offset(size.width * 0.66f, 2f), Offset(size.width * 0.66f, size.height - 2f), strokeWidth = sw)
            drawLine(line, Offset(2f, size.height * 0.5f), Offset(size.width - 2f, size.height * 0.5f), strokeWidth = sw)
        }
        Canvas(modifier = Modifier.size(16.dp)) {
            val arcColor = fgColor.copy(alpha = 0.65f)
            val sw = 1.5.dp.toPx()
            listOf(0.45f, 0.72f, 1.0f).forEach { frac ->
                val r = size.minDimension * 0.48f * frac
                drawArc(
                    color = arcColor,
                    startAngle = -42f,
                    sweepAngle = 84f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.15f - r * 0.25f, size.height / 2f - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = sw, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                )
            }
        }
    }
}

@Composable
private fun CardNetworkMark(
    network: String,
    tint: Color,
    typography: com.diniy.duit.core.ui.theme.SpatialTypographyTokens
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        if (network.equals("MASTERCARD", ignoreCase = true)) {
            Canvas(Modifier.size(width = 24.dp, height = 14.dp)) {
                val r = size.height / 2f
                drawCircle(Color(0xFFEB001B).copy(alpha = 0.90f), radius = r, center = Offset(r, r))
                drawCircle(Color(0xFFF79E1B).copy(alpha = 0.90f), radius = r, center = Offset(size.width - r, r))
            }
        }
        Text(
            text = network,
            style = typography.buttonLabel.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp
            ),
            color = tint,
            maxLines = 1
        )
    }
}

private fun resolveCardPaletteColors(
    spec: CardAppearanceSpec,
    fallbackArgb: Long,
    preset: BankPreset?,
    visualTheme: VisualTheme,
    colors: com.diniy.duit.core.ui.theme.SpatialColorTokens
): Pair<Color, Color> {
    return when (spec.style) {
        CardAppearanceStyle.DEFAULT_THEME -> when (visualTheme) {
            VisualTheme.VERDE -> VerdePalette.DeepOlive to Color(0xFF334423)
            VisualTheme.LIQUID_GLASS -> Color(0xFF16375E) to Color(0xFF0A1D36)
            else -> Color(0xFF22424C) to Color(0xFF162C33)
        }
        CardAppearanceStyle.SOLID -> {
            val base = Color(fallbackArgb)
            base to base
        }
        CardAppearanceStyle.GRADIENT -> {
            val p = Color(fallbackArgb)
            val s = spec.secondaryArgb?.let { Color(it) }
                ?: Color(p.red * 0.52f, p.green * 0.52f, p.blue * 0.52f, 1f)
            p to s
        }
        CardAppearanceStyle.BANK_INSPIRED, CardAppearanceStyle.CUSTOM_IMAGE -> {
            val p = Color(fallbackArgb)
            val s = spec.secondaryArgb?.let { Color(it) }
                ?: preset?.let { Color(it.secondaryArgb) }
                ?: Color(p.red * 0.54f, p.green * 0.54f, p.blue * 0.54f, 1f)
            p to s
        }
    }.also {
        @Suppress("UNUSED_VARIABLE") val unused = colors
    }
}
