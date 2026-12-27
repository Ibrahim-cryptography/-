package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.data.FamilyTree
import com.example.data.Gender
import com.example.ui.state.ComputedTreeLayout
import com.example.ui.state.TreeLayoutEngine
import kotlin.math.max

/**
 * Generates a FREE printable, high-resolution PNG poster of the family tree
 * using zero-permission MediaStore (API 29+) and launches the system share sheet.
 */
object TreePosterExporter {

    fun exportAndSharePoster(
        context: Context,
        tree: FamilyTree,
        layout: ComputedTreeLayout,
    ): Boolean {
        return try {
            val scale = 2.0f
            val headerH = 190
            val footerH = 110
            val contentW = max(900, (layout.boundsWidth * scale).toInt())
            val contentH = max(700, (layout.boundsHeight * scale).toInt())
            val width = contentW.coerceAtMost(3200)
            val height = (contentH + headerH + footerH).coerceAtMost(4000)

            val fitScale = minOf(
                (width - 100f) / layout.boundsWidth.coerceAtLeast(1f),
                (height - headerH - footerH - 40f) / layout.boundsHeight.coerceAtLeast(1f),
            ).coerceIn(0.4f, 2.2f)

            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            // Warm heritage parchment background
            canvas.drawColor(Color.parseColor("#F8F4EC"))

            // Outer ornate navy & gold frame
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 6f
                color = Color.parseColor("#08253E")
            }
            canvas.drawRoundRect(RectF(24f, 24f, width - 24f, height - 24f), 28f, 28f, borderPaint)

            val innerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = Color.parseColor("#C69B3A")
            }
            canvas.drawRoundRect(RectF(38f, 38f, width - 38f, height - 38f), 20f, 20f, innerBorderPaint)

            // Header navy banner
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#08253E")
            }
            canvas.drawRoundRect(RectF(56f, 56f, width - 56f, headerH.toFloat()), 20f, 20f, headerPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 48f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("شجرة عائلة ${tree.name}", width / 2f, 120f, titlePaint)

            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E6D2A2")
                textSize = 24f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                "${ArabicFormatting.membersCount(layout.nodes.size)}  •  ${ArabicFormatting.generationsCount(layout.generationCount)}",
                width / 2f,
                162f,
                subPaint,
            )

            // Center tree area
            val offsetX = (width - layout.boundsWidth * fitScale) / 2f
            val offsetY = headerH + 24f + ((height - headerH - footerH - 40f) - layout.boundsHeight * fitScale) / 2f

            canvas.save()
            canvas.translate(offsetX, offsetY)
            canvas.scale(fitScale, fitScale)

            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#8FA3B3")
                strokeWidth = 2.6f
                strokeCap = Paint.Cap.ROUND
            }
            val spousePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#8FA3B3")
                strokeWidth = 2.2f
                pathEffect = android.graphics.DashPathEffect(floatArrayOf(8f, 6f), 0f)
            }

            for (edge in layout.spouseEdges) {
                if (kotlin.math.abs(edge.from.y - edge.to.y) < 2f) {
                    canvas.drawLine(edge.from.x, edge.from.y, edge.to.x, edge.to.y, spousePaint)
                } else {
                    val midX = (edge.from.x + edge.to.x) / 2f
                    canvas.drawLine(edge.from.x, edge.from.y, midX, edge.from.y, spousePaint)
                    canvas.drawLine(midX, edge.from.y, midX, edge.to.y, spousePaint)
                    canvas.drawLine(midX, edge.to.y, edge.to.x, edge.to.y, spousePaint)
                }
            }
            for (edge in layout.parentChildEdges) {
                val route = edge.routePoints
                if (route.size >= 2) {
                    for (i in 0 until route.lastIndex) {
                        canvas.drawLine(route[i].x, route[i].y, route[i + 1].x, route[i + 1].y, linePaint)
                    }
                } else {
                    canvas.drawLine(edge.parentPoint.x, edge.parentPoint.y, edge.parentPoint.x, edge.midY, linePaint)
                    canvas.drawLine(edge.parentPoint.x, edge.midY, edge.childPoint.x, edge.midY, linePaint)
                    canvas.drawLine(edge.childPoint.x, edge.midY, edge.childPoint.x, edge.childPoint.y, linePaint)
                }
            }

            val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
                color = Color.parseColor("#DDD3BF")
            }
            val maleCircle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0B2C42") }
            val femaleCircle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#4B1216") }
            val maleRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = Color.parseColor("#267052")
            }
            val femaleRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = Color.parseColor("#9E3C43")
            }
            val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#102436")
                textSize = 15f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }

            for (node in layout.nodes) {
                val left = node.centerX - TreeLayoutEngine.NODE_WIDTH_PX / 2f
                val cardRect = RectF(left, node.topY + 24f, left + TreeLayoutEngine.NODE_WIDTH_PX, node.topY + 82f)
                canvas.drawRoundRect(cardRect, 14f, 14f, cardFill)
                canvas.drawRoundRect(cardRect, 14f, 14f, cardStroke)

                val cx = node.centerX
                val cy = node.topY + 22f
                val isMale = node.member.genderEnum == Gender.MALE
                canvas.drawCircle(cx, cy, 20f, if (isMale) maleCircle else femaleCircle)
                canvas.drawCircle(cx, cy, 22f, if (isMale) maleRing else femaleRing)

                val displayName = if (node.member.name.length > 14) node.member.name.take(13) + "…" else node.member.name
                canvas.drawText(displayName, cx, node.topY + 62f, namePaint)
            }
            canvas.restore()

            // Footer watermark
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6C757E")
                textSize = 20f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("أُنشئ مجاناً بواسطة تطبيق شجرة", width / 2f, height - 54f, footerPaint)

            val uri = saveBitmapToMediaStore(context, bitmap, "shajara_poster_${System.currentTimeMillis()}.png")
            bitmap.recycle()
            if (uri != null) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, "ملصق شجرة عائلة «${tree.name}»")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "حفظ أو مشاركة ملصق الشجرة"))
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun saveBitmapToMediaStore(context: Context, bitmap: Bitmap, fileName: String): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Shajara")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        resolver.openOutputStream(uri)?.use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
        } ?: return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        return uri
    }
}
