package com.echoesofchoice.app.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.StyleSpan
import androidx.core.content.FileProvider
import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.domain.TurnRecord
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ExportFormat(val label: String, val subtitle: String) {
  FINISHED_BOOK(
    label = "Finished Book",
    subtitle = "Pure continuous novel prose without choice prompts.",
  ),
  PLAYTHROUGH_LOG(
    label = "Playthrough Log",
    subtitle = "Full story archive including every choice you made.",
  ),
}

data class StyledSegment(val text: String, val isItalic: Boolean)

data class SavedPdfResult(
  val uri: Uri,
  val displayLocation: String,
)

internal fun parseInlineItalicSegments(raw: String): List<StyledSegment> {
  if (raw.isEmpty()) return emptyList()
  val segments = mutableListOf<StyledSegment>()
  var i = 0
  val normalBuf = StringBuilder()

  fun flushNormal() {
    if (normalBuf.isNotEmpty()) {
      segments.add(StyledSegment(normalBuf.toString(), isItalic = false))
      normalBuf.clear()
    }
  }

  while (i < raw.length) {
    if (raw[i] == '*') {
      val close = raw.indexOf('*', startIndex = i + 1)
      if (close > i + 1) {
        val inner = raw.substring(i + 1, close)
        if (!inner.contains('\n')) {
          flushNormal()
          segments.add(StyledSegment(inner, isItalic = true))
          i = close + 1
          continue
        }
      }
      // Unmatched '*' -> omit raw asterisk so it never leaks as literal markdown
      i += 1
    } else {
      normalBuf.append(raw[i])
      i += 1
    }
  }
  flushNormal()
  return segments
}

internal fun shouldIncludePlayerInput(playerInput: String?, format: ExportFormat): Boolean {
  val trimmed = playerInput?.trim().orEmpty()
  if (trimmed.isEmpty()) return false
  if (trimmed.startsWith("Begin Chapter", ignoreCase = true)) return false
  if (trimmed.equals("Continue", ignoreCase = true)) return false
  return format == ExportFormat.PLAYTHROUGH_LOG
}

internal fun sanitizePdfFileName(title: String, format: ExportFormat): String {
  val base = title
    .replace("..", "")
    .replace(Regex("[/\\\\:*?\"<>|]"), "")
    .replace(Regex("[^A-Za-z0-9._ -]"), "")
    .trim('.', ' ')
    .replace(Regex("[\\s_]+"), "_")
    .take(64)
    .ifBlank { "Echoes_Story" }
  val suffix = if (format == ExportFormat.PLAYTHROUGH_LOG) "_Log" else ""
  return "$base$suffix.pdf"
}

/**
 * Renders stories into cleanly typeset A4 book PDFs (real *italics*, Inset Cards, Cover Page,
 * and Literary Epilogue) and exports via either FileProvider Share or MediaStore Downloads.
 */
object StoryPdfExporter {

  private const val PAGE_WIDTH = 595   // A4 points
  private const val PAGE_HEIGHT = 842
  private const val MARGIN_X = 56f
  private const val MARGIN_TOP = 60f
  private const val MARGIN_BOTTOM = 58f
  private const val CONTENT_WIDTH = (PAGE_WIDTH - MARGIN_X * 2).toInt()
  private const val MAX_PAGE_TEXT_HEIGHT = PAGE_HEIGHT - MARGIN_TOP - MARGIN_BOTTOM

  private fun buildItalicSpannable(raw: String): CharSequence {
    val segments = parseInlineItalicSegments(raw)
    if (segments.none { it.isItalic }) return segments.joinToString("") { it.text }
    val ssb = SpannableStringBuilder()
    for (seg in segments) {
      val start = ssb.length
      ssb.append(seg.text)
      if (seg.isItalic) {
        ssb.setSpan(
          StyleSpan(Typeface.ITALIC),
          start,
          ssb.length,
          Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
      }
    }
    return ssb
  }

  private fun renderPdfBytes(
    snapshot: FullSaveSnapshot,
    turns: List<TurnRecord>,
    format: ExportFormat,
  ): ByteArray {
    val doc = PdfDocument()
    val out = ByteArrayOutputStream()
    try {
      var pageNum = 1
      var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
      var canvas = page.canvas
      var cursorY = MARGIN_TOP

      val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1E1B18")
        textSize = 24f
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
      }
      val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#8C3B2B")
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        letterSpacing = 0.08f
      }
      val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#6E675F")
        textSize = 11.5f
        typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
      }
      val actPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#8C3B2B")
        textSize = 11.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        letterSpacing = 0.06f
      }
      val choicePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#7A5230")
        textSize = 10.5f
        typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
      }
      val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#24201B")
        textSize = 11.5f
        typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
      }
      val cardTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#8C3B2B")
        textSize = 9.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
      val cardBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2E2924")
        textSize = 10f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
      }
      val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F4EFE6")
        style = Paint.Style.FILL
      }
      val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D9D0C2")
        style = Paint.Style.STROKE
        strokeWidth = 1f
      }
      val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#9A938B")
        textSize = 9.5f
        textAlign = Paint.Align.CENTER
      }
      val rulePaint = Paint().apply {
        color = Color.parseColor("#DDD6CA")
        strokeWidth = 1f
      }

      fun finishPageAndStartNext() {
        canvas.drawText("$pageNum", PAGE_WIDTH / 2f, PAGE_HEIGHT - 28f, footerPaint)
        doc.finishPage(page)
        pageNum += 1
        page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        canvas = page.canvas
        cursorY = MARGIN_TOP
      }

      fun drawStaticBlock(
        text: CharSequence,
        paint: TextPaint,
        spacingAfter: Float,
        indentLeft: Float = 0f,
      ) {
        if (text.isBlank()) return
        val width = (CONTENT_WIDTH - indentLeft.toInt()).coerceAtLeast(120)
        val layout = StaticLayout.Builder
          .obtain(text, 0, text.length, paint, width)
          .setAlignment(Layout.Alignment.ALIGN_NORMAL)
          .setLineSpacing(3.5f, 1.18f)
          .build()

        if (layout.height <= MAX_PAGE_TEXT_HEIGHT) {
          if (cursorY + layout.height > PAGE_HEIGHT - MARGIN_BOTTOM && cursorY > MARGIN_TOP) {
            finishPageAndStartNext()
          }
          canvas.save()
          canvas.translate(MARGIN_X + indentLeft, cursorY)
          layout.draw(canvas)
          canvas.restore()
          cursorY += layout.height + spacingAfter
        } else {
          // Very long single paragraph fallback: break by sentence, or by words if still one chunk
          val sentenceParts = text.toString().split(Regex("(?<=[.!?])\\s+")).filter { it.isNotBlank() }
          if (sentenceParts.size > 1) {
            for (part in sentenceParts) {
              drawStaticBlock(buildItalicSpannable(part), paint, 4f, indentLeft)
            }
          } else {
            val words = text.toString().split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.size > 1) {
              val mid = words.size / 2
              drawStaticBlock(buildItalicSpannable(words.take(mid).joinToString(" ")), paint, 2f, indentLeft)
              drawStaticBlock(buildItalicSpannable(words.drop(mid).joinToString(" ")), paint, 4f, indentLeft)
            } else {
              // Single huge unbreakable token: draw clipped on current page instead of infinite recursion
              if (cursorY > MARGIN_TOP) finishPageAndStartNext()
              canvas.save()
              canvas.translate(MARGIN_X + indentLeft, cursorY)
              layout.draw(canvas)
              canvas.restore()
              cursorY = PAGE_HEIGHT - MARGIN_BOTTOM
            }
          }
          cursorY += spacingAfter
        }
      }

      fun drawProseParagraphs(raw: String, spacingAfterBlock: Float) {
        val paragraphs = raw.split(Regex("\\n\\s*\\n"))
          .map { it.trim() }
          .filter { it.isNotEmpty() }
        paragraphs.forEachIndexed { idx, para ->
          val after = if (idx == paragraphs.lastIndex) spacingAfterBlock else 8f
          drawStaticBlock(buildItalicSpannable(para), bodyPaint, after)
        }
      }

      fun drawArtifactCard(title: String?, body: String) {
        val innerWidth = CONTENT_WIDTH - 24
        val titleLayout = title?.takeIf { it.isNotBlank() }?.let {
          StaticLayout.Builder.obtain(it.uppercase(), 0, it.length, cardTitlePaint, innerWidth)
            .setLineSpacing(2f, 1.1f).build()
        }
        val bodyLayout = StaticLayout.Builder.obtain(body, 0, body.length, cardBodyPaint, innerWidth)
          .setLineSpacing(2.5f, 1.15f).build()
        val boxHeight = 20f + (titleLayout?.height ?: 0) + (if (titleLayout != null) 6f else 0f) + bodyLayout.height
        if (cursorY + boxHeight > PAGE_HEIGHT - MARGIN_BOTTOM && cursorY > MARGIN_TOP) {
          finishPageAndStartNext()
        }
        val rect = RectF(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + boxHeight)
        canvas.drawRoundRect(rect, 8f, 8f, cardBgPaint)
        canvas.drawRoundRect(rect, 8f, 8f, cardStrokePaint)

        var innerY = cursorY + 10f
        if (titleLayout != null) {
          canvas.save()
          canvas.translate(MARGIN_X + 12f, innerY)
          titleLayout.draw(canvas)
          canvas.restore()
          innerY += titleLayout.height + 6f
        }
        canvas.save()
        canvas.translate(MARGIN_X + 12f, innerY)
        bodyLayout.draw(canvas)
        canvas.restore()
        cursorY += boxHeight + 14f
      }

      // Cover / Title Page Header
      val editionLabel = if (format == ExportFormat.PLAYTHROUGH_LOG) {
        "ECHOES OF CHOICE · PLAYTHROUGH ARCHIVE"
      } else {
        "ECHOES OF CHOICE"
      }
      drawStaticBlock(editionLabel, metaPaint, 8f)
      drawStaticBlock(snapshot.run.title, titlePaint, 8f)
      val sagaSuffix = if (snapshot.run.sagaBookNumber > 1) " · Book ${snapshot.run.sagaBookNumber}" else ""
      val playedLine = if (snapshot.character.pronouns.isNotBlank()) {
        "As ${snapshot.character.name} (${snapshot.character.pronouns})$sagaSuffix"
      } else {
        "As ${snapshot.character.name}$sagaSuffix"
      }
      drawStaticBlock(playedLine, subtitlePaint, 10f)
      if (snapshot.run.premise.isNotBlank()) {
        drawStaticBlock(snapshot.run.premise, subtitlePaint, 12f)
      }
      val dateStamp = SimpleDateFormat("MMMM d, yyyy", Locale.US).format(
        Date(snapshot.run.lastUpdatedAtMs.takeIf { it > 0L } ?: System.currentTimeMillis()),
      )
      drawStaticBlock(dateStamp, subtitlePaint, 14f)
      canvas.drawLine(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY, rulePaint)
      cursorY += 22f

      var lastAct = 0
      for (turn in turns) {
        if (turn.actNumber != lastAct) {
          lastAct = turn.actNumber
          if (cursorY + 46f > PAGE_HEIGHT - MARGIN_BOTTOM) finishPageAndStartNext()
          val beatLabel = snapshot.run.chapterSpine
            .firstOrNull { it.chapter == lastAct }
            ?.label
            ?.takeIf { it.isNotBlank() }
            ?: "CHAPTER $lastAct"
          val heading = if (beatLabel.startsWith("Chapter", ignoreCase = true)) {
            beatLabel.uppercase()
          } else {
            "CHAPTER $lastAct — ${beatLabel.uppercase()}"
          }
          drawStaticBlock(heading, actPaint, 10f)
        }
        if (shouldIncludePlayerInput(turn.playerInput, format)) {
          drawStaticBlock("> ${turn.playerInput!!.trim()}", choicePaint, 8f)
        }
        drawProseParagraphs(turn.proseText, 12f)
        if (!turn.artifactBody.isNullOrBlank()) {
          drawArtifactCard(turn.artifactTitle, turn.artifactBody.trim())
        }
      }

      // Closing Literary Epilogue Section
      val epilogue = snapshot.run.epilogueProse.trim()
      if (epilogue.isNotBlank()) {
        if (cursorY + 80f > PAGE_HEIGHT - MARGIN_BOTTOM) {
          finishPageAndStartNext()
        } else {
          cursorY += 8f
          canvas.drawLine(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY, rulePaint)
          cursorY += 20f
        }
        val epHeading = snapshot.run.endingTitle.trim()
          .takeIf { it.isNotBlank() }
          ?.let { "EPILOGUE — ${it.uppercase()}" }
          ?: "EPILOGUE"
        drawStaticBlock(epHeading, actPaint, 10f)
        drawProseParagraphs(epilogue, 14f)
      }

      canvas.drawText("$pageNum", PAGE_WIDTH / 2f, PAGE_HEIGHT - 28f, footerPaint)
      doc.finishPage(page)
      doc.writeTo(out)
      return out.toByteArray()
    } finally {
      doc.close()
    }
  }

  fun exportToPdfUri(
    context: Context,
    snapshot: FullSaveSnapshot,
    turns: List<TurnRecord>,
    format: ExportFormat = ExportFormat.FINISHED_BOOK,
  ): Uri {
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val outFile = File(exportDir, sanitizePdfFileName(snapshot.run.title, format))
    val bytes = renderPdfBytes(snapshot, turns, format)
    FileOutputStream(outFile).use { it.write(bytes) }
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
  }

  fun saveToDownloads(
    context: Context,
    snapshot: FullSaveSnapshot,
    turns: List<TurnRecord>,
    format: ExportFormat = ExportFormat.FINISHED_BOOK,
  ): SavedPdfResult {
    val fileName = sanitizePdfFileName(snapshot.run.title, format)
    val bytes = renderPdfBytes(snapshot, turns, format)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/Echoes of Choice"
      val values = ContentValues().apply {
        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
        put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
        put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
        put(MediaStore.Downloads.IS_PENDING, 1)
      }
      val resolver = context.contentResolver
      val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        ?: error("Unable to create PDF in Downloads")
      resolver.openOutputStream(uri)?.use { it.write(bytes) }
        ?: error("Unable to write PDF to Downloads")
      values.clear()
      values.put(MediaStore.Downloads.IS_PENDING, 0)
      resolver.update(uri, values, null, null)
      return SavedPdfResult(uri = uri, displayLocation = "Downloads/Echoes of Choice/$fileName")
    } else {
      val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        ?: File(context.cacheDir, "exports").apply { mkdirs() }
      val outFile = File(dir, fileName)
      FileOutputStream(outFile).use { it.write(bytes) }
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
      return SavedPdfResult(uri = uri, displayLocation = outFile.name)
    }
  }
}
