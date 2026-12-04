package com.metrolist.shared.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons

const val AVATAR_PRESET_PREFIX = "preset:"

enum class CartoonAvatarPreset(
    val id: String,
    val bgStart: Color,
    val bgEnd: Color,
    val headColor: Color,
    val accentColor: Color,
) {
    CAT(
        id = "cat",
        bgStart = Color(0xFFFF8A80),
        bgEnd = Color(0xFFFF5252),
        headColor = Color(0xFFFFF3E0),
        accentColor = Color(0xFFFFB74D),
    ),
    BEAR(
        id = "bear",
        bgStart = Color(0xFFFFD54F),
        bgEnd = Color(0xFFF59E0B),
        headColor = Color(0xFF8D5524),
        accentColor = Color(0xFFFFE0B2),
    ),
    BOT(
        id = "bot",
        bgStart = Color(0xFF38BDF8),
        bgEnd = Color(0xFF6366F1),
        headColor = Color(0xFFE2E8F0),
        accentColor = Color(0xFF22D3EE),
    ),
    FOX(
        id = "fox",
        bgStart = Color(0xFFFB923C),
        bgEnd = Color(0xFFEA580C),
        headColor = Color(0xFFFF6D00),
        accentColor = Color(0xFFFFF8E1),
    ),
    OWL(
        id = "owl",
        bgStart = Color(0xFFA855F7),
        bgEnd = Color(0xFF6D28D9),
        headColor = Color(0xFFEDE9FE),
        accentColor = Color(0xFFFBBF24),
    ),
    BUNNY(
        id = "bunny",
        bgStart = Color(0xFF34D399),
        bgEnd = Color(0xFF059669),
        headColor = Color(0xFFFFFFFF),
        accentColor = Color(0xFFF472B6),
    ),
    ;

    val uri: String get() = "$AVATAR_PRESET_PREFIX$id"

    companion object {
        fun fromUri(uri: String?): CartoonAvatarPreset? {
            if (uri.isNullOrBlank() || !uri.startsWith(AVATAR_PRESET_PREFIX)) return null
            val key = uri.removePrefix(AVATAR_PRESET_PREFIX)
            return entries.firstOrNull { it.id == key }
        }
    }
}

@Composable
fun LocalProfileAvatar(
    avatarUri: String?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    fallbackIconSize: Dp = 24.dp,
) {
    val preset = CartoonAvatarPreset.fromUri(avatarUri)
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier =
            modifier
                .clip(CircleShape)
                .background(colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        when {
            preset != null -> {
                CartoonAvatar(preset = preset, modifier = Modifier.fillMaxSize())
            }

            !avatarUri.isNullOrBlank() -> {
                AsyncImage(
                    url = avatarUri,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                    shape = CircleShape,
                )
            }

            else -> {
                Icon(
                    imageVector = MetrolistIcons.Outlined.Person,
                    contentDescription = contentDescription,
                    tint = colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(fallbackIconSize),
                )
            }
        }
    }
}

@Composable
fun CartoonAvatar(
    preset: CartoonAvatarPreset,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.clip(CircleShape)) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.54f
        val ink = Color(0xFF1E293B)

        drawRect(
            brush = Brush.linearGradient(listOf(preset.bgStart, preset.bgEnd)),
            size = size,
        )

        when (preset) {
            CartoonAvatarPreset.CAT -> drawCat(cx, cy, w, preset, ink)
            CartoonAvatarPreset.BEAR -> drawBear(cx, cy, w, preset, ink)
            CartoonAvatarPreset.BOT -> drawBot(cx, cy, w, preset, ink)
            CartoonAvatarPreset.FOX -> drawFox(cx, cy, w, preset, ink)
            CartoonAvatarPreset.OWL -> drawOwl(cx, cy, w, preset, ink)
            CartoonAvatarPreset.BUNNY -> drawBunny(cx, cy, w, preset, ink)
        }
    }
}

private fun DrawScope.drawHeadphones(
    cx: Float,
    cy: Float,
    w: Float,
    bandColor: Color,
) {
    val radius = w * 0.34f
    drawArc(
        color = bandColor,
        startAngle = 195f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(cx - radius, cy - radius * 1.05f),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = w * 0.065f, cap = StrokeCap.Round),
    )
    drawRoundRect(
        color = bandColor,
        topLeft = Offset(cx - w * 0.39f, cy - w * 0.09f),
        size = Size(w * 0.11f, w * 0.22f),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
    )
    drawRoundRect(
        color = bandColor,
        topLeft = Offset(cx + w * 0.28f, cy - w * 0.09f),
        size = Size(w * 0.11f, w * 0.22f),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
    )
}

private fun DrawScope.drawEyesAndSmile(
    cx: Float,
    cy: Float,
    w: Float,
    ink: Color,
) {
    drawCircle(color = ink, radius = w * 0.042f, center = Offset(cx - w * 0.11f, cy - w * 0.02f))
    drawCircle(color = ink, radius = w * 0.042f, center = Offset(cx + w * 0.11f, cy - w * 0.02f))
    drawArc(
        color = ink,
        startAngle = 20f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(cx - w * 0.09f, cy + w * 0.03f),
        size = Size(w * 0.18f, w * 0.11f),
        style = Stroke(width = w * 0.032f, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawCat(
    cx: Float,
    cy: Float,
    w: Float,
    preset: CartoonAvatarPreset,
    ink: Color,
) {
    val leftEar =
        Path().apply {
            moveTo(cx - w * 0.24f, cy - w * 0.10f)
            lineTo(cx - w * 0.26f, cy - w * 0.34f)
            lineTo(cx - w * 0.06f, cy - w * 0.22f)
            close()
        }
    val rightEar =
        Path().apply {
            moveTo(cx + w * 0.24f, cy - w * 0.10f)
            lineTo(cx + w * 0.26f, cy - w * 0.34f)
            lineTo(cx + w * 0.06f, cy - w * 0.22f)
            close()
        }
    drawPath(leftEar, preset.headColor)
    drawPath(rightEar, preset.headColor)
    drawCircle(color = preset.headColor, radius = w * 0.28f, center = Offset(cx, cy))
    drawCircle(color = preset.accentColor.copy(alpha = 0.55f), radius = w * 0.055f, center = Offset(cx - w * 0.18f, cy + w * 0.06f))
    drawCircle(color = preset.accentColor.copy(alpha = 0.55f), radius = w * 0.055f, center = Offset(cx + w * 0.18f, cy + w * 0.06f))
    drawEyesAndSmile(cx, cy, w, ink)
    drawHeadphones(cx, cy, w, ink)
}

private fun DrawScope.drawBear(
    cx: Float,
    cy: Float,
    w: Float,
    preset: CartoonAvatarPreset,
    ink: Color,
) {
    drawCircle(color = preset.headColor, radius = w * 0.11f, center = Offset(cx - w * 0.22f, cy - w * 0.22f))
    drawCircle(color = preset.headColor, radius = w * 0.11f, center = Offset(cx + w * 0.22f, cy - w * 0.22f))
    drawCircle(color = preset.accentColor, radius = w * 0.055f, center = Offset(cx - w * 0.22f, cy - w * 0.22f))
    drawCircle(color = preset.accentColor, radius = w * 0.055f, center = Offset(cx + w * 0.22f, cy - w * 0.22f))
    drawCircle(color = preset.headColor, radius = w * 0.28f, center = Offset(cx, cy))
    drawOval(
        color = preset.accentColor,
        topLeft = Offset(cx - w * 0.13f, cy + w * 0.01f),
        size = Size(w * 0.26f, w * 0.18f),
    )
    drawCircle(color = ink, radius = w * 0.042f, center = Offset(cx - w * 0.11f, cy - w * 0.05f))
    drawCircle(color = ink, radius = w * 0.042f, center = Offset(cx + w * 0.11f, cy - w * 0.05f))
    drawCircle(color = ink, radius = w * 0.036f, center = Offset(cx, cy + w * 0.05f))
    drawHeadphones(cx, cy, w, ink)
}

private fun DrawScope.drawBot(
    cx: Float,
    cy: Float,
    w: Float,
    preset: CartoonAvatarPreset,
    ink: Color,
) {
    drawLine(
        color = ink,
        start = Offset(cx, cy - w * 0.24f),
        end = Offset(cx, cy - w * 0.37f),
        strokeWidth = w * 0.04f,
        cap = StrokeCap.Round,
    )
    drawCircle(color = preset.accentColor, radius = w * 0.055f, center = Offset(cx, cy - w * 0.39f))
    drawRoundRect(
        color = preset.headColor,
        topLeft = Offset(cx - w * 0.28f, cy - w * 0.24f),
        size = Size(w * 0.56f, w * 0.48f),
        cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
    )
    drawRoundRect(
        color = ink,
        topLeft = Offset(cx - w * 0.21f, cy - w * 0.12f),
        size = Size(w * 0.42f, w * 0.19f),
        cornerRadius = CornerRadius(w * 0.07f, w * 0.07f),
    )
    drawCircle(color = preset.accentColor, radius = w * 0.045f, center = Offset(cx - w * 0.09f, cy - w * 0.025f))
    drawCircle(color = preset.accentColor, radius = w * 0.045f, center = Offset(cx + w * 0.09f, cy - w * 0.025f))
    drawLine(
        color = ink,
        start = Offset(cx - w * 0.10f, cy + w * 0.14f),
        end = Offset(cx + w * 0.10f, cy + w * 0.14f),
        strokeWidth = w * 0.036f,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawFox(
    cx: Float,
    cy: Float,
    w: Float,
    preset: CartoonAvatarPreset,
    ink: Color,
) {
    val leftEar =
        Path().apply {
            moveTo(cx - w * 0.25f, cy - w * 0.08f)
            lineTo(cx - w * 0.28f, cy - w * 0.36f)
            lineTo(cx - w * 0.05f, cy - w * 0.22f)
            close()
        }
    val rightEar =
        Path().apply {
            moveTo(cx + w * 0.25f, cy - w * 0.08f)
            lineTo(cx + w * 0.28f, cy - w * 0.36f)
            lineTo(cx + w * 0.05f, cy - w * 0.22f)
            close()
        }
    drawPath(leftEar, preset.headColor)
    drawPath(rightEar, preset.headColor)
    drawCircle(color = preset.headColor, radius = w * 0.28f, center = Offset(cx, cy))
    drawCircle(color = preset.accentColor, radius = w * 0.14f, center = Offset(cx - w * 0.13f, cy + w * 0.11f))
    drawCircle(color = preset.accentColor, radius = w * 0.14f, center = Offset(cx + w * 0.13f, cy + w * 0.11f))
    drawCircle(color = ink, radius = w * 0.04f, center = Offset(cx - w * 0.11f, cy - w * 0.02f))
    drawCircle(color = ink, radius = w * 0.04f, center = Offset(cx + w * 0.11f, cy - w * 0.02f))
    drawCircle(color = ink, radius = w * 0.038f, center = Offset(cx, cy + w * 0.08f))
    drawHeadphones(cx, cy, w, ink)
}

private fun DrawScope.drawOwl(
    cx: Float,
    cy: Float,
    w: Float,
    preset: CartoonAvatarPreset,
    ink: Color,
) {
    drawCircle(color = preset.headColor, radius = w * 0.29f, center = Offset(cx, cy))
    drawCircle(color = Color.White, radius = w * 0.11f, center = Offset(cx - w * 0.11f, cy - w * 0.03f))
    drawCircle(color = Color.White, radius = w * 0.11f, center = Offset(cx + w * 0.11f, cy - w * 0.03f))
    drawCircle(color = ink, radius = w * 0.055f, center = Offset(cx - w * 0.11f, cy - w * 0.03f))
    drawCircle(color = ink, radius = w * 0.055f, center = Offset(cx + w * 0.11f, cy - w * 0.03f))
    val beak =
        Path().apply {
            moveTo(cx - w * 0.05f, cy + w * 0.05f)
            lineTo(cx + w * 0.05f, cy + w * 0.05f)
            lineTo(cx, cy + w * 0.14f)
            close()
        }
    drawPath(beak, preset.accentColor)
    drawHeadphones(cx, cy, w, ink)
}

private fun DrawScope.drawBunny(
    cx: Float,
    cy: Float,
    w: Float,
    preset: CartoonAvatarPreset,
    ink: Color,
) {
    drawOval(
        color = preset.headColor,
        topLeft = Offset(cx - w * 0.22f, cy - w * 0.44f),
        size = Size(w * 0.14f, w * 0.34f),
    )
    drawOval(
        color = preset.headColor,
        topLeft = Offset(cx + w * 0.08f, cy - w * 0.44f),
        size = Size(w * 0.14f, w * 0.34f),
    )
    drawOval(
        color = preset.accentColor.copy(alpha = 0.55f),
        topLeft = Offset(cx - w * 0.19f, cy - w * 0.39f),
        size = Size(w * 0.08f, w * 0.24f),
    )
    drawOval(
        color = preset.accentColor.copy(alpha = 0.55f),
        topLeft = Offset(cx + w * 0.11f, cy - w * 0.39f),
        size = Size(w * 0.08f, w * 0.24f),
    )
    drawCircle(color = preset.headColor, radius = w * 0.27f, center = Offset(cx, cy + w * 0.04f))
    drawCircle(color = preset.accentColor.copy(alpha = 0.45f), radius = w * 0.05f, center = Offset(cx - w * 0.16f, cy + w * 0.10f))
    drawCircle(color = preset.accentColor.copy(alpha = 0.45f), radius = w * 0.05f, center = Offset(cx + w * 0.16f, cy + w * 0.10f))
    drawEyesAndSmile(cx, cy + w * 0.04f, w, ink)
}
