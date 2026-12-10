package com.luctify.android.utils

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

enum class StoryTarget {
    INSTAGRAM,
    FACEBOOK,
}

object LuctifyStorySharer {
    private const val STORY_WIDTH = 1080
    private const val STORY_HEIGHT = 1920
    private val shareScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    fun shareTrackToStoryAsync(
        context: Context,
        title: String,
        artist: String,
        thumbnailUrl: String?,
        target: StoryTarget,
    ) {
        val appContext = context.applicationContext
        shareScope.launch {
            shareTrackToStory(
                context = appContext,
                title = title,
                artist = artist,
                thumbnailUrl = thumbnailUrl,
                target = target,
            )
        }
    }

    suspend fun shareTrackToStory(
        context: Context,
        title: String,
        artist: String,
        thumbnailUrl: String?,
        target: StoryTarget,
    ) {
        val uri =
            withContext(Dispatchers.IO) {
                runCatching {
                    val artwork = loadArtworkBitmap(context, thumbnailUrl)
                    val storyBitmap = renderStoryCardBitmap(title = title, artist = artist, artwork = artwork)
                    val outDir = File(context.cacheDir, "images").apply { mkdirs() }
                    outDir.listFiles()?.filter { it.name.startsWith("luctify_story_") }?.forEach { it.delete() }
                    val outFile = File(outDir, "luctify_story_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(outFile).use { stream ->
                        storyBitmap.compress(Bitmap.CompressFormat.JPEG, 92, stream)
                    }
                    storyBitmap.recycle()
                    artwork?.recycle()
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                }.getOrNull()
            }

        withContext(Dispatchers.Main) {
            if (uri == null) {
                Toast.makeText(context, "Could not prepare Story card", Toast.LENGTH_SHORT).show()
                return@withContext
            }
            launchStoryIntent(context, uri, title, artist, target)
        }
    }

    private fun launchStoryIntent(
        context: Context,
        imageUri: Uri,
        title: String,
        artist: String,
        target: StoryTarget,
    ) {
        val (pkg, label) =
            when (target) {
                StoryTarget.INSTAGRAM -> "com.instagram.android" to "Instagram"
                StoryTarget.FACEBOOK -> "com.facebook.katana" to "Facebook"
            }

        if (!isPackageInstalled(context, pkg)) {
            Toast.makeText(context, "$label not installed — opening share sheet", Toast.LENGTH_SHORT).show()
            launchFallbackImageShare(context, imageUri, title, artist)
            return
        }

        if (target == StoryTarget.INSTAGRAM) {
            val igStoryIntent =
                Intent("com.instagram.share.ADD_TO_STORY").apply {
                    setPackage(pkg)
                    setDataAndType(imageUri, "image/jpeg")
                    clipData = ClipData.newRawUri("Luctify Story", imageUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    putExtra("source_application", context.packageName)
                }
            if (igStoryIntent.resolveActivity(context.packageManager) != null) {
                runCatching {
                    context.grantUriPermission(pkg, imageUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    context.startActivity(igStoryIntent)
                    return
                }
            }
            launchDirectPackageShareOrFallback(context, imageUri, title, artist, pkg)
            return
        }

        // Facebook's ADD_TO_STORY rejects intents without a registered Meta App ID,
        // so target Facebook's Story share activity via ACTION_SEND (falling back to FB share picker).
        val fbSendIntent =
            Intent(Intent.ACTION_SEND).apply {
                setPackage(pkg)
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, imageUri)
                clipData = ClipData.newRawUri("Luctify Story", imageUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        val fbActivities = context.packageManager.queryIntentActivities(fbSendIntent, 0)
        val fbStoryActivity =
            fbActivities.firstOrNull { info ->
                info.activityInfo.name.contains("Story", ignoreCase = true)
            }
        if (fbStoryActivity != null) {
            fbSendIntent.setClassName(fbStoryActivity.activityInfo.packageName, fbStoryActivity.activityInfo.name)
            runCatching {
                context.grantUriPermission(pkg, imageUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(fbSendIntent)
                return
            }
        }
        launchDirectPackageShareOrFallback(context, imageUri, title, artist, pkg)
    }

    private fun isPackageInstalled(
        context: Context,
        pkg: String,
    ): Boolean =
        runCatching {
            context.packageManager.getPackageInfo(pkg, 0)
            true
        }.getOrDefault(false)

    private fun launchDirectPackageShareOrFallback(
        context: Context,
        imageUri: Uri,
        title: String,
        artist: String,
        pkg: String,
    ) {
        val directIntent =
            Intent(Intent.ACTION_SEND).apply {
                setPackage(pkg)
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, imageUri)
                putExtra(Intent.EXTRA_TEXT, "$title — $artist · Listening on Luctify")
                clipData = ClipData.newRawUri("Luctify Story", imageUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        if (directIntent.resolveActivity(context.packageManager) != null) {
            runCatching {
                context.grantUriPermission(pkg, imageUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(directIntent)
            }.onFailure {
                launchFallbackImageShare(context, imageUri, title, artist)
            }
        } else {
            launchFallbackImageShare(context, imageUri, title, artist)
        }
    }

    private fun launchFallbackImageShare(
        context: Context,
        imageUri: Uri,
        title: String,
        artist: String,
    ) {
        val shareIntent =
            Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, imageUri)
                putExtra(Intent.EXTRA_TEXT, "$title — $artist · Listening on Luctify")
                clipData = ClipData.newRawUri("Luctify Story", imageUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        val chooser = Intent.createChooser(shareIntent, "Share Luctify Story Card").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    private fun loadArtworkBitmap(
        context: Context,
        thumbnailUrl: String?,
    ): Bitmap? {
        if (thumbnailUrl.isNullOrBlank()) return null
        return runCatching {
            when {
                thumbnailUrl.startsWith("content://") || thumbnailUrl.startsWith("file://") -> {
                    context.contentResolver.openInputStream(Uri.parse(thumbnailUrl))?.use {
                        BitmapFactory.decodeStream(it)
                    }
                }
                thumbnailUrl.startsWith("http://") || thumbnailUrl.startsWith("https://") -> {
                    val conn =
                        (URL(thumbnailUrl).openConnection() as HttpURLConnection).apply {
                            connectTimeout = 8_000
                            readTimeout = 8_000
                            instanceFollowRedirects = true
                        }
                    conn.inputStream.use { BitmapFactory.decodeStream(it) }
                }
                else -> BitmapFactory.decodeFile(thumbnailUrl)
            }
        }.getOrNull()
    }

    private fun extractAccentColor(artwork: Bitmap?): Int {
        if (artwork == null) return Color.parseColor("#F5A30A")
        val scaled = Bitmap.createScaledBitmap(artwork, 16, 16, true)
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0L
        for (y in 0 until scaled.height) {
            for (x in 0 until scaled.width) {
                val p = scaled.getPixel(x, y)
                val r = Color.red(p)
                val g = Color.green(p)
                val b = Color.blue(p)
                val lum = (r + g + b) / 3
                if (lum in 35..225) {
                    rSum += r
                    gSum += g
                    bSum += b
                    count++
                }
            }
        }
        scaled.recycle()
        if (count == 0L) return Color.parseColor("#F5A30A")
        return Color.rgb((rSum / count).toInt(), (gSum / count).toInt(), (bSum / count).toInt())
    }

    private fun renderStoryCardBitmap(
        title: String,
        artist: String,
        artwork: Bitmap?,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(STORY_WIDTH, STORY_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val accent = extractAccentColor(artwork)
        val darkAccent =
            Color.rgb(
                (Color.red(accent) * 0.34f).toInt(),
                (Color.green(accent) * 0.34f).toInt(),
                (Color.blue(accent) * 0.34f).toInt(),
            )

        // 1. Rich ambient gradient background
        val bgPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader =
                    LinearGradient(
                        0f,
                        0f,
                        0f,
                        STORY_HEIGHT.toFloat(),
                        intArrayOf(darkAccent, Color.parseColor("#11131C"), Color.parseColor("#08090E")),
                        floatArrayOf(0f, 0.55f, 1f),
                        Shader.TileMode.CLAMP,
                    )
            }
        canvas.drawRect(0f, 0f, STORY_WIDTH.toFloat(), STORY_HEIGHT.toFloat(), bgPaint)

        // 2. Soft radial glow behind the card
        val glowPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader =
                    RadialGradient(
                        STORY_WIDTH / 2f,
                        STORY_HEIGHT * 0.42f,
                        680f,
                        Color.argb(115, Color.red(accent), Color.green(accent), Color.blue(accent)),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP,
                    )
            }
        canvas.drawCircle(STORY_WIDTH / 2f, STORY_HEIGHT * 0.42f, 680f, glowPaint)

        // 3. Glassmorphic Now Playing Card
        val cardLeft = 110f
        val cardRight = STORY_WIDTH - 110f
        val cardTop = 360f
        val cardBottom = 1520f
        val cardRect = RectF(cardLeft, cardTop, cardRight, cardBottom)
        val cardPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(218, 22, 25, 36)
            }
        canvas.drawRoundRect(cardRect, 64f, 64f, cardPaint)

        val borderPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = Color.argb(46, 255, 255, 255)
            }
        canvas.drawRoundRect(cardRect, 64f, 64f, borderPaint)

        // 4. Rounded square Album Artwork
        val artMargin = 64f
        val artSize = (cardRight - cardLeft) - artMargin * 2f
        val artRect = RectF(cardLeft + artMargin, cardTop + artMargin, cardRight - artMargin, cardTop + artMargin + artSize)
        val artPath = Path().apply { addRoundRect(artRect, 44f, 44f, Path.Direction.CW) }

        canvas.save()
        canvas.clipPath(artPath)
        if (artwork != null) {
            val scale = maxOf(artRect.width() / artwork.width, artRect.height() / artwork.height)
            val dx = artRect.left + (artRect.width() - artwork.width * scale) / 2f
            val dy = artRect.top + (artRect.height() - artwork.height * scale) / 2f
            val dst = RectF(dx, dy, dx + artwork.width * scale, dy + artwork.height * scale)
            canvas.drawBitmap(artwork, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
            val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E293B") }
            canvas.drawRect(artRect, fallbackPaint)
        }
        canvas.restore()
        canvas.drawRoundRect(artRect, 44f, 44f, borderPaint)

        // 5. "NOW PLAYING" eyebrow
        val textLeft = cardLeft + artMargin
        val textWidth = artSize.toInt()
        var cursorY = artRect.bottom + 54f

        val eyebrowPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F5A30A")
                textSize = 28f
                letterSpacing = 0.16f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        canvas.drawText("NOW PLAYING", textLeft, cursorY, eyebrowPaint)
        cursorY += 24f

        // 6. Track Title (max 2 lines)
        val titlePaint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 54f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        val titleLayout =
            StaticLayout.Builder
                .obtain(title, 0, title.length, titlePaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setMaxLines(2)
                .setEllipsize(TextUtils.TruncateAt.END)
                .build()
        canvas.save()
        canvas.translate(textLeft, cursorY)
        titleLayout.draw(canvas)
        canvas.restore()
        cursorY += titleLayout.height + 16f

        // 7. Artist Name (1 line)
        val artistPaint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(190, 255, 255, 255)
                textSize = 36f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
        val artistLayout =
            StaticLayout.Builder
                .obtain(artist, 0, artist.length, artistPaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setMaxLines(1)
                .setEllipsize(TextUtils.TruncateAt.END)
                .build()
        canvas.save()
        canvas.translate(textLeft, cursorY)
        artistLayout.draw(canvas)
        canvas.restore()

        // 8. Luctify Stepped Cadence Logo Badge at bottom of card
        val badgeY = cardBottom - 96f
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F5A30A") }
        val lx = textLeft
        canvas.drawRoundRect(RectF(lx, badgeY + 14f, lx + 11f, badgeY + 46f), 5.5f, 5.5f, barPaint)
        canvas.drawRoundRect(RectF(lx + 19f, badgeY + 2f, lx + 30f, badgeY + 46f), 5.5f, 5.5f, barPaint)
        canvas.drawRoundRect(RectF(lx + 38f, badgeY + 22f, lx + 49f, badgeY + 46f), 5.5f, 5.5f, barPaint)
        canvas.drawCircle(lx + 43.5f, badgeY + 8f, 6.2f, dotPaint)

        val brandPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(230, 255, 255, 255)
                textSize = 34f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        canvas.drawText("Luctify", lx + 68f, badgeY + 38f, brandPaint)

        return bitmap
    }
}
