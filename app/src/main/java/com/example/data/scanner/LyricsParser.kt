package com.example.data.scanner

import android.content.Context
import android.net.Uri
import com.example.model.LyricsData
import com.example.model.LyricsLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.nio.charset.Charset

object LyricsParser {

    private val TIME_TAG_REGEX = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val OFFSET_REGEX = Regex("""\[offset:\s*([+-]?\d+)\s*]""", RegexOption.IGNORE_CASE)
    private val META_TAG_REGEX = Regex("""^\[[a-zA-Z]+:.*]$""")

    fun parseLrc(rawText: String, sourceLabel: String): LyricsData? {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return null

        var offsetMs = 0L
        val syncedLines = mutableListOf<LyricsLine>()
        val plainLines = mutableListOf<LyricsLine>()

        cleaned.lines().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEach

            val offsetMatch = OFFSET_REGEX.find(trimmed)
            if (offsetMatch != null) {
                offsetMs = offsetMatch.groupValues[1].toLongOrNull() ?: 0L
                return@forEach
            }

            val matches = TIME_TAG_REGEX.findAll(trimmed).toList()
            if (matches.isNotEmpty()) {
                val lyricText = TIME_TAG_REGEX.replace(trimmed, "").trim()
                if (lyricText.isNotEmpty()) {
                    matches.forEach { m ->
                        val min = m.groupValues[1].toLongOrNull() ?: 0L
                        val sec = m.groupValues[2].toLongOrNull() ?: 0L
                        val fracStr = m.groupValues[3]
                        val millis = when (fracStr.length) {
                            1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                            2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                            3 -> fracStr.toLongOrNull() ?: 0L
                            else -> 0L
                        }
                        val ts = ((min * 60L + sec) * 1000L + millis + offsetMs).coerceAtLeast(0L)
                        syncedLines.add(LyricsLine(ts, lyricText))
                    }
                }
            } else if (!META_TAG_REGEX.matches(trimmed)) {
                plainLines.add(LyricsLine(-1L, trimmed))
            }
        }

        return when {
            syncedLines.isNotEmpty() -> LyricsData(
                isSynced = true,
                lines = syncedLines.sortedBy { it.timestampMs },
                sourceLabel = sourceLabel
            )
            plainLines.isNotEmpty() -> LyricsData(
                isSynced = false,
                lines = plainLines,
                sourceLabel = sourceLabel
            )
            else -> null
        }
    }

    suspend fun loadLyricsForSong(
        context: Context,
        songPath: String,
        overrideLrcPathOrUri: String?,
        contentUri: String? = null
    ): LyricsData? = withContext(Dispatchers.IO) {
        // 1. User-selected LRC override URI/path
        if (!overrideLrcPathOrUri.isNullOrBlank()) {
            val loaded = readFromUriOrPath(context, overrideLrcPathOrUri, "Selected LRC File")
            if (loaded != null) return@withContext loaded
        }

        // 2. Companion .lrc file in same folder (exact name match)
        val audioFile = File(songPath)
        if (audioFile.exists()) {
            val lrcCandidate = File(audioFile.parentFile, audioFile.nameWithoutExtension + ".lrc")
            if (lrcCandidate.exists() && lrcCandidate.canRead()) {
                val text = runCatching { lrcCandidate.readText() }.getOrNull()
                if (!text.isNullOrBlank()) {
                    parseLrc(text, lrcCandidate.name)?.let { return@withContext it }
                }
            }
        }

        // 3. Embedded lyrics inside ID3v2 USLT (MP3) or Vorbis Comment LYRICS/UNSYNCEDLYRICS (FLAC)
        if (audioFile.exists() && audioFile.canRead()) {
            val embedded = extractEmbeddedLyrics(audioFile)
            if (!embedded.isNullOrBlank()) {
                parseLrc(embedded, "Embedded Audio Tag")?.let { return@withContext it }
            }
        }

        // 4. Scoped-storage fallback via ContentResolver stream
        if (!contentUri.isNullOrBlank() && (contentUri.startsWith("content://") || contentUri.startsWith("file://"))) {
            val ext = songPath.substringAfterLast('.', "").lowercase()
            val embeddedFromUri = runCatching {
                context.contentResolver.openInputStream(Uri.parse(contentUri))?.use { stream ->
                    extractEmbeddedLyricsFromStream(stream, ext)
                }
            }.getOrNull()
            if (!embeddedFromUri.isNullOrBlank()) {
                parseLrc(embeddedFromUri, "Embedded Audio Tag")?.let { return@withContext it }
            }
        }

        null
    }

    private fun readFromUriOrPath(context: Context, value: String, label: String): LyricsData? {
        return runCatching {
            val text = if (value.startsWith("content://") || value.startsWith("file://")) {
                context.contentResolver.openInputStream(Uri.parse(value))?.bufferedReader()?.use { it.readText() }
            } else {
                File(value).takeIf { it.exists() && it.canRead() }?.readText()
            }
            if (text.isNullOrBlank()) null else parseLrc(text, label)
        }.getOrNull()
    }

    private fun extractEmbeddedLyrics(file: File): String? {
        return runCatching {
            val ext = file.extension.lowercase()
            file.inputStream().use { stream ->
                extractEmbeddedLyricsFromStream(stream, ext)
            }
        }.getOrNull()
    }

    private fun extractEmbeddedLyricsFromStream(stream: InputStream, ext: String): String? {
        return when (ext) {
            "mp3" -> extractId3v2Uslt(stream)
            "flac" -> extractFlacVorbisLyrics(stream)
            else -> extractId3v2Uslt(stream) // fallback for untyped content:// streams
        }
    }

    private fun extractId3v2Uslt(stream: InputStream): String? {
        val header = ByteArray(10)
        if (!readExact(stream, header, 10)) return null
        if (header[0] != 'I'.code.toByte() || header[1] != 'D'.code.toByte() || header[2] != '3'.code.toByte()) {
            return null
        }
            val major = header[3].toInt() and 0xFF
            val tagSize = ((header[6].toInt() and 0x7F) shl 21) or
                ((header[7].toInt() and 0x7F) shl 14) or
                ((header[8].toInt() and 0x7F) shl 7) or
                (header[9].toInt() and 0x7F)
            val safeSize = tagSize.coerceAtMost(2 * 1024 * 1024)
            val data = ByteArray(safeSize)
            var readTotal = 0
            while (readTotal < safeSize) {
                val r = stream.read(data, readTotal, safeSize - readTotal)
                if (r <= 0) break
                readTotal += r
            }
            var pos = 0
            val frameHeaderSize = if (major >= 3) 10 else 6
            while (pos + frameHeaderSize < readTotal) {
                if (data[pos] == 0.toByte()) break
                val frameId = if (major >= 3) {
                    String(data, pos, 4, Charsets.ISO_8859_1)
                } else {
                    String(data, pos, 3, Charsets.ISO_8859_1)
                }
                val frameSize = if (major == 4) {
                    ((data[pos + 4].toInt() and 0x7F) shl 21) or
                        ((data[pos + 5].toInt() and 0x7F) shl 14) or
                        ((data[pos + 6].toInt() and 0x7F) shl 7) or
                        (data[pos + 7].toInt() and 0x7F)
                } else if (major == 3) {
                    ((data[pos + 4].toInt() and 0xFF) shl 24) or
                        ((data[pos + 5].toInt() and 0xFF) shl 16) or
                        ((data[pos + 6].toInt() and 0xFF) shl 8) or
                        (data[pos + 7].toInt() and 0xFF)
                } else {
                    ((data[pos + 3].toInt() and 0xFF) shl 16) or
                        ((data[pos + 4].toInt() and 0xFF) shl 8) or
                        (data[pos + 5].toInt() and 0xFF)
                }
                val bodyStart = pos + frameHeaderSize
                if (frameSize <= 0 || bodyStart + frameSize > readTotal) break
                if (frameId == "USLT" || frameId == "ULT") {
                    return decodeUsltBody(data, bodyStart, frameSize)
                }
                pos = bodyStart + frameSize
            }
            return null
    }

    private fun decodeUsltBody(data: ByteArray, offset: Int, length: Int): String? {
        if (length < 5) return null
        val encodingByte = data[offset].toInt() and 0xFF
        val charset: Charset = when (encodingByte) {
            1 -> Charsets.UTF_16
            2 -> Charsets.UTF_16BE
            3 -> Charsets.UTF_8
            else -> Charsets.ISO_8859_1
        }
        // Skip 1 byte encoding + 3 bytes language
        var cursor = offset + 4
        val end = offset + length
        // Skip content descriptor terminated by null
        val isTwoByteNull = encodingByte == 1 || encodingByte == 2
        if (isTwoByteNull) {
            while (cursor + 1 < end) {
                if (data[cursor] == 0.toByte() && data[cursor + 1] == 0.toByte()) {
                    cursor += 2
                    break
                }
                cursor += 2
            }
        } else {
            while (cursor < end) {
                if (data[cursor] == 0.toByte()) {
                    cursor += 1
                    break
                }
                cursor++
            }
        }
        if (cursor >= end) return null
        return String(data, cursor, end - cursor, charset).trim('\u0000', ' ', '\n', '\r')
    }

    private fun extractFlacVorbisLyrics(stream: InputStream): String? {
        val magic = ByteArray(4)
        if (!readExact(stream, magic, 4) || String(magic, Charsets.ISO_8859_1) != "fLaC") return null
        var isLast = false
        while (!isLast) {
            val blockHeader = ByteArray(4)
            if (!readExact(stream, blockHeader, 4)) break
            val first = blockHeader[0].toInt() and 0xFF
            isLast = (first and 0x80) != 0
            val blockType = first and 0x7F
            val blockLen = ((blockHeader[1].toInt() and 0xFF) shl 16) or
                ((blockHeader[2].toInt() and 0xFF) shl 8) or
                (blockHeader[3].toInt() and 0xFF)
            if (blockType == 4 && blockLen in 8..(1024 * 1024)) {
                val buf = ByteArray(blockLen)
                if (readExact(stream, buf, blockLen)) {
                    return parseVorbisCommentForLyrics(buf)
                }
                break
            } else {
                if (!skipExact(stream, blockLen.toLong())) break
            }
        }
        return null
    }

    private fun readExact(stream: InputStream, dest: ByteArray, count: Int): Boolean {
        var total = 0
        while (total < count) {
            val r = stream.read(dest, total, count - total)
            if (r <= 0) return false
            total += r
        }
        return true
    }

    private fun skipExact(stream: InputStream, bytesToSkip: Long): Boolean {
        var remaining = bytesToSkip
        while (remaining > 0L) {
            val skipped = stream.skip(remaining)
            if (skipped > 0L) {
                remaining -= skipped
            } else {
                // InputStream.skip() may return 0 without EOF; fall back to a bounded single read
                if (stream.read() == -1) return false
                remaining--
            }
        }
        return true
    }

    private fun parseVorbisCommentForLyrics(buf: ByteArray): String? {
        var pos = 0
        if (pos + 4 > buf.size) return null
        val vendorLen = readLittleEndianInt(buf, pos)
        pos += 4 + vendorLen.coerceAtLeast(0)
        if (pos + 4 > buf.size) return null
        val count = readLittleEndianInt(buf, pos)
        pos += 4
        for (i in 0 until count.coerceAtMost(256)) {
            if (pos + 4 > buf.size) break
            val commentLen = readLittleEndianInt(buf, pos)
            pos += 4
            if (commentLen <= 0 || pos + commentLen > buf.size) break
            val entry = String(buf, pos, commentLen, Charsets.UTF_8)
            pos += commentLen
            val eqIdx = entry.indexOf('=')
            if (eqIdx > 0) {
                val key = entry.substring(0, eqIdx).uppercase()
                if (key == "LYRICS" || key == "UNSYNCEDLYRICS" || key == "SYNCEDLYRICS") {
                    return entry.substring(eqIdx + 1)
                }
            }
        }
        return null
    }

    private fun readLittleEndianInt(b: ByteArray, offset: Int): Int {
        return (b[offset].toInt() and 0xFF) or
            ((b[offset + 1].toInt() and 0xFF) shl 8) or
            ((b[offset + 2].toInt() and 0xFF) shl 16) or
            ((b[offset + 3].toInt() and 0xFF) shl 24)
    }
}
