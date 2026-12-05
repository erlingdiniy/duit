package com.diniy.duit.feature.cards

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.diniy.duit.DuitApplication
import com.diniy.duit.R
import com.diniy.duit.core.ui.components.PrismaticButton
import com.diniy.duit.core.ui.components.PrismaticButtonVariant
import com.diniy.duit.core.ui.components.SpatialGlassBottomSheetSurface
import com.diniy.duit.core.ui.components.SpatialGlassCard
import com.diniy.duit.core.ui.components.SpatialGlassPill
import com.diniy.duit.core.ui.components.SpatialGlassTier
import com.diniy.duit.core.ui.components.candyPressable
import com.diniy.duit.core.ui.motion.DuitExpandableVisibility
import com.diniy.duit.core.ui.theme.SpatialTheme
import com.diniy.duit.data.cards.PreparedCardArtwork
import com.diniy.duit.data.local.entity.CardEntity
import com.diniy.duit.data.local.entity.CardEntryEntity
import com.diniy.duit.domain.cards.CardAppearanceSpec
import com.diniy.duit.domain.cards.CardAppearanceStyle
import com.diniy.duit.domain.cards.CardTextTone
import com.diniy.duit.domain.model.Wallet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val AppearanceSwatches = listOf(
    0xFF202022,
    0xFF780E1A,
    0xFF9C1B30,
    0xFF0A4D7C,
    0xFF173D7A,
    0xFF3F2378,
    0xFF0B58B8,
    0xFF0F5132,
    0xFF414D2D,
    0xFFB8860B
)

/**
 * Interactive non-destructive Card Appearance & Custom Artwork editor.
 * Draft changes live strictly in compose state until the user explicitly taps Save.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CardAppearanceEditorSheet(
    card: CardEntity,
    cardEntries: List<CardEntryEntity>,
    linkedWallet: Wallet?,
    isDefault: Boolean,
    onDismiss: () -> Unit,
    onSaved: () -> Unit = {}
) {
    val context = LocalContext.current
    val app = context.applicationContext as DuitApplication
    val artworkStorage = remember(app) { app.container.cardArtworkStorage }
    val cardRepository = remember(app) { app.container.cardRepository }
    val scope = rememberCoroutineScope()
    val colors = SpatialTheme.colors
    val typography = SpatialTheme.typography

    val preset = remember(card.bank) {
        MalaysianBankPresets.firstOrNull { card.bank.contains(it.bank, ignoreCase = true) }
    }
    val initialSpec = remember(card.id, card.appearanceJson) {
        CardAppearanceSpec.fromJsonOrNull(card.appearanceJson) ?: CardAppearanceSpec(
            style = CardAppearanceStyle.BANK_INSPIRED,
            primaryArgb = card.colorArgb,
            secondaryArgb = preset?.secondaryArgb
        )
    }

    var draftSpec by remember(card.id) { mutableStateOf(initialSpec) }
    var draftPrimaryArgb by remember(card.id) { mutableStateOf(initialSpec.primaryArgb ?: card.colorArgb) }
    var preparedArtwork by remember(card.id) { mutableStateOf<PreparedCardArtwork?>(null) }
    var showAdvanced by remember(card.id) { mutableStateOf(false) }
    var busy by remember(card.id) { mutableStateOf(false) }
    var errorMessage by remember(card.id) { mutableStateOf<String?>(null) }

    fun handlePickedUri(uri: Uri?) {
        if (uri == null || busy) return
        busy = true
        errorMessage = null
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) { artworkStorage.prepareFromUri(context, uri) }
            }.onSuccess { prepared ->
                preparedArtwork = prepared
                draftSpec = draftSpec.copy(
                    style = CardAppearanceStyle.CUSTOM_IMAGE,
                    computedLuminance = prepared.computedLuminance,
                    cropOffsetX = 0f,
                    cropOffsetY = 0f,
                    zoomScale = 1f
                )
            }.onFailure { err ->
                errorMessage = err.message ?: "Could not load selected image."
            }
            busy = false
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = ::handlePickedUri
    )

    fun styleLabelRes(style: CardAppearanceStyle): Int = when (style) {
        CardAppearanceStyle.BANK_INSPIRED -> R.string.card_style_bank
        CardAppearanceStyle.DEFAULT_THEME -> R.string.card_style_theme
        CardAppearanceStyle.SOLID -> R.string.card_style_solid
        CardAppearanceStyle.GRADIENT -> R.string.card_style_gradient
        CardAppearanceStyle.CUSTOM_IMAGE -> R.string.card_style_custom_image
    }

    SpatialGlassBottomSheetSurface(
        title = stringResource(R.string.card_appearance_title),
        subtitle = stringResource(R.string.card_appearance_subtitle),
        onDismissRequest = { if (!busy) onDismiss() }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Interactive Preview
            PremiumBankCardFace(
                card = card,
                cardEntries = cardEntries,
                linkedWallet = linkedWallet,
                isDefault = isDefault,
                overrideSpec = draftSpec,
                overridePrimaryArgb = draftPrimaryArgb,
                previewBitmap = preparedArtwork?.previewBitmap,
                onCropGesture = { dx, dy, zoom ->
                    if (draftSpec.style == CardAppearanceStyle.CUSTOM_IMAGE) {
                        val nextZoom = (draftSpec.zoomScale * zoom).coerceIn(1f, 3f)
                        draftSpec = draftSpec.copy(
                            zoomScale = nextZoom,
                            cropOffsetX = (draftSpec.cropOffsetX + dx).coerceIn(-1f, 1f),
                            cropOffsetY = (draftSpec.cropOffsetY + dy).coerceIn(-1f, 1f)
                        )
                    }
                }
            )

            // Style Pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CardAppearanceStyle.entries.forEach { st ->
                    SpatialGlassPill(
                        label = stringResource(styleLabelRes(st)),
                        selected = draftSpec.style == st,
                        onClick = {
                            errorMessage = null
                            draftSpec = draftSpec.copy(style = st)
                        }
                    )
                }
            }

            // Palette Swatches for Bank / Minimal / Gradient styles
            if (draftSpec.style in setOf(CardAppearanceStyle.BANK_INSPIRED, CardAppearanceStyle.SOLID, CardAppearanceStyle.GRADIENT)) {
                Text(stringResource(R.string.card_primary_color), style = typography.caption, color = colors.secondaryText)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    AppearanceSwatches.forEach { argb ->
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .candyPressable(
                                    onClick = {
                                        draftPrimaryArgb = argb
                                        draftSpec = draftSpec.copy(primaryArgb = argb)
                                    },
                                    onClickLabel = "Select color"
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        BorderStroke(
                                            width = if (draftPrimaryArgb == argb) 3.dp else 1.dp,
                                            color = if (draftPrimaryArgb == argb) colors.primaryText else colors.divider
                                        ),
                                        CircleShape
                                    )
                            )
                        }
                    }
                }
            }

            if (draftSpec.style == CardAppearanceStyle.GRADIENT) {
                Text(stringResource(R.string.card_secondary_color), style = typography.caption, color = colors.secondaryText)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    AppearanceSwatches.forEach { argb ->
                        val activeSec = draftSpec.secondaryArgb == argb
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .candyPressable(
                                    onClick = { draftSpec = draftSpec.copy(secondaryArgb = argb) },
                                    onClickLabel = "Select accent color"
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        BorderStroke(
                                            width = if (activeSec) 3.dp else 1.dp,
                                            color = if (activeSec) colors.primaryText else colors.divider
                                        ),
                                        CircleShape
                                    )
                            )
                        }
                    }
                }
            }

            // Custom Photo Picker & Crop Controls
            if (draftSpec.style == CardAppearanceStyle.CUSTOM_IMAGE) {
                val hasAnyImage = preparedArtwork != null || !draftSpec.imageFileName.isNullOrBlank()
                SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrismaticButton(
                                text = stringResource(if (hasAnyImage) R.string.card_replace_photo else R.string.card_pick_photo),
                                leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                enabled = !busy,
                                isLoading = busy,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            )
                            if (hasAnyImage) {
                                TextButton(
                                    enabled = !busy,
                                    onClick = {
                                        preparedArtwork = null
                                        draftSpec = draftSpec.copy(
                                            style = CardAppearanceStyle.BANK_INSPIRED,
                                            imageFileName = null,
                                            cropOffsetX = 0f,
                                            cropOffsetY = 0f,
                                            zoomScale = 1f,
                                            computedLuminance = null
                                        )
                                    }
                                ) {
                                    Text(stringResource(R.string.card_remove_photo), color = colors.expense)
                                }
                            }
                        }

                        if (hasAnyImage) {
                            Text(
                                text = stringResource(R.string.card_drag_zoom_hint),
                                style = typography.caption,
                                color = colors.secondaryText
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.card_zoom_level, String.format(Locale.US, "%.1fx", draftSpec.zoomScale)),
                                    style = typography.caption.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.primaryText
                                )
                                TextButton(onClick = {
                                    draftSpec = draftSpec.copy(cropOffsetX = 0f, cropOffsetY = 0f, zoomScale = 1f)
                                }) {
                                    Text(stringResource(R.string.card_center_crop), style = typography.caption)
                                }
                            }
                            Slider(
                                value = draftSpec.zoomScale,
                                onValueChange = { draftSpec = draftSpec.copy(zoomScale = it.coerceIn(1f, 3f)) },
                                valueRange = 1f..3f
                            )
                        }
                    }
                }
            }

            // Collapsible Advanced Adjustments (overlay scrim, blur, contrast override)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .candyPressable(onClick = { showAdvanced = !showAdvanced }, onClickLabel = stringResource(R.string.card_advanced_adjustments))
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.card_advanced_adjustments), style = typography.cardTitle, color = colors.primaryText)
                Icon(
                    imageVector = if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = colors.secondaryText
                )
            }

            DuitExpandableVisibility(visible = showAdvanced) {
                SpatialGlassCard(modifier = Modifier.fillMaxWidth(), tier = SpatialGlassTier.Standard) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (draftSpec.style == CardAppearanceStyle.CUSTOM_IMAGE) {
                            Text(
                                text = stringResource(R.string.card_overlay_strength, (draftSpec.overlayStrength * 100).toInt()),
                                style = typography.caption,
                                color = colors.primaryText
                            )
                            Slider(
                                value = draftSpec.overlayStrength,
                                onValueChange = { draftSpec = draftSpec.copy(overlayStrength = it.coerceIn(0f, 0.85f)) },
                                valueRange = 0f..0.85f
                            )
                            Text(
                                text = stringResource(R.string.card_blur_amount, draftSpec.blurDp.toInt()),
                                style = typography.caption,
                                color = colors.primaryText
                            )
                            Slider(
                                value = draftSpec.blurDp,
                                onValueChange = { draftSpec = draftSpec.copy(blurDp = it.coerceIn(0f, 12f)) },
                                valueRange = 0f..12f
                            )
                        }
                        Text(stringResource(R.string.card_text_tone), style = typography.caption, color = colors.primaryText)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CardTextTone.entries.forEach { tone ->
                                val toneLabel = when (tone) {
                                    CardTextTone.AUTO -> stringResource(R.string.card_text_tone_auto)
                                    CardTextTone.LIGHT -> stringResource(R.string.card_text_tone_light)
                                    CardTextTone.DARK -> stringResource(R.string.card_text_tone_dark)
                                }
                                SpatialGlassPill(
                                    label = toneLabel,
                                    selected = draftSpec.textTone == tone,
                                    onClick = { draftSpec = draftSpec.copy(textTone = tone) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            errorMessage?.let { msg ->
                Text(msg, style = typography.caption, color = colors.expense)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        preparedArtwork = null
                        val resetPrimary = preset?.primaryArgb ?: AppearanceSwatches.first()
                        draftPrimaryArgb = resetPrimary
                        draftSpec = CardAppearanceSpec(
                            style = CardAppearanceStyle.BANK_INSPIRED,
                            primaryArgb = resetPrimary,
                            secondaryArgb = preset?.secondaryArgb
                        )
                    }
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(stringResource(R.string.card_reset_appearance))
                }
                Spacer(Modifier.weight(1f))
                PrismaticButton(
                    text = stringResource(R.string.common_cancel),
                    variant = PrismaticButtonVariant.Ghost,
                    enabled = !busy,
                    onClick = onDismiss
                )
                PrismaticButton(
                    text = stringResource(R.string.t_save),
                    variant = PrismaticButtonVariant.Primary,
                    enabled = !busy,
                    isLoading = busy,
                    onClick = {
                        busy = true
                        errorMessage = null
                        scope.launch {
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    val committedName = preparedArtwork?.let {
                                        artworkStorage.commitPreparedArtwork(it)
                                    } ?: if (draftSpec.style == CardAppearanceStyle.CUSTOM_IMAGE) draftSpec.imageFileName else null
                                    val finalSpec = draftSpec.copy(
                                        primaryArgb = draftPrimaryArgb,
                                        imageFileName = committedName
                                    ).normalized()
                                    cardRepository.updateAppearance(
                                        cardId = card.id,
                                        colorArgb = draftPrimaryArgb,
                                        appearanceJson = finalSpec.toJsonString()
                                    )
                                    val referenced = cardRepository.referencedArtworkFileNames()
                                    artworkStorage.removeOrphanFiles(referenced)
                                }
                            }.onSuccess {
                                onSaved()
                                onDismiss()
                            }.onFailure { err ->
                                errorMessage = err.message ?: "Could not save card appearance."
                            }
                            busy = false
                        }
                    }
                )
            }
        }
    }
}
