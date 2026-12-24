package com.example.qabiltoo.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Validated, metadata-stripped government ID payload ready for storage
 * inside the private admin-only `/privateIdDocuments` Firestore collection.
 */
data class ValidatedIdDocument(
    val fileName: String,
    val mimeType: String,
    val originalSizeBytes: Long,
    val encodedDataUri: String,
)

object IdDocumentHelper {
    val ACCEPTED_DOC_TYPES: List<String> = listOf(
        "Aadhaar",
        "Passport",
        "Voter ID",
        "Driving Licence",
        "PAN",
    )

    val DOC_TYPES_WITH_BACK_SIDE: Set<String> = setOf(
        "Aadhaar",
        "Voter ID",
        "Driving Licence",
    )

    val ALLOWED_MIME_TYPES: Set<String> = setOf(
        "image/jpeg",
        "image/png",
        "application/pdf",
    )

    val OPEN_DOCUMENT_MIME_FILTER: Array<String> = arrayOf(
        "image/jpeg",
        "image/png",
        "application/pdf",
    )

    const val MAX_FILE_SIZE_BYTES: Long = 5L * 1024L * 1024L
    private const val MAX_IMAGE_DIMENSION = 1024
    private const val MAX_ENCODED_DATA_URI_CHARS = 620_000

    /** Keeps strictly the last 4 digits — never stores a full Aadhaar or PAN number. */
    fun sanitizeLastFourDigits(raw: String): String =
        raw.filter { it.isDigit() }.takeLast(4)

    /** Rejects attempts to type more than 4 digits (e.g., full 12-digit Aadhaar). */
    fun validateLastFourDigitsInput(raw: String): String? {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length > 4) {
            "For your privacy (DPDP Act 2023), enter only the last 4 digits — never your full ID number."
        } else {
            null
        }
    }

    /**
     * Checks file magic bytes rather than trusting the file extension alone.
     * Supports JPEG (`FF D8 FF`), PNG (`89 50 4E 47 0D 0A 1A 0A`), and PDF (`%PDF-`).
     */
    fun detectMimeByMagicBytes(header: ByteArray): String? {
        if (header.size >= 3 &&
            (header[0].toInt() and 0xFF) == 0xFF &&
            (header[1].toInt() and 0xFF) == 0xD8 &&
            (header[2].toInt() and 0xFF) == 0xFF
        ) {
            return "image/jpeg"
        }
        if (header.size >= 8 &&
            (header[0].toInt() and 0xFF) == 0x89 &&
            (header[1].toInt() and 0xFF) == 0x50 &&
            (header[2].toInt() and 0xFF) == 0x4E &&
            (header[3].toInt() and 0xFF) == 0x47 &&
            (header[4].toInt() and 0xFF) == 0x0D &&
            (header[5].toInt() and 0xFF) == 0x0A &&
            (header[6].toInt() and 0xFF) == 0x1A &&
            (header[7].toInt() and 0xFF) == 0x0A
        ) {
            return "image/png"
        }
        if (header.size >= 5 &&
            header[0] == '%'.code.toByte() &&
            header[1] == 'P'.code.toByte() &&
            header[2] == 'D'.code.toByte() &&
            header[3] == 'F'.code.toByte() &&
            header[4] == '-'.code.toByte()
        ) {
            return "application/pdf"
        }
        return null
    }

    suspend fun readAndValidateDocument(
        context: Context,
        uri: Uri,
    ): Result<ValidatedIdDocument> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val declaredMime = resolver.getType(uri)?.lowercase()?.trim().orEmpty()
            var fileName = "document"
            var reportedSize = -1L

            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) fileName = cursor.getString(nameIdx).orEmpty().ifBlank { "document" }
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) reportedSize = cursor.getLong(sizeIdx)
                    }
                }

            if (reportedSize > MAX_FILE_SIZE_BYTES) {
                return@withContext Result.failure(
                    IllegalArgumentException("File exceeds the 5 MB maximum size limit."),
                )
            }

            val rawBytes = resolver.openInputStream(uri)?.use { stream ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0L
                while (true) {
                    val read = stream.read(buf)
                    if (read == -1) break
                    total += read
                    if (total > MAX_FILE_SIZE_BYTES) {
                        return@withContext Result.failure(
                            IllegalArgumentException("File exceeds the 5 MB maximum size limit."),
                        )
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            } ?: return@withContext Result.failure(
                IllegalArgumentException("Could not open the selected file."),
            )

            if (rawBytes.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Selected file is empty."))
            }

            val detectedMime = detectMimeByMagicBytes(rawBytes)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("Invalid file format. Upload a genuine JPG, PNG, or PDF file."),
                )

            if (declaredMime.isNotBlank() && declaredMime !in ALLOWED_MIME_TYPES) {
                return@withContext Result.failure(
                    IllegalArgumentException("Unsupported MIME type. Only JPG, PNG, and PDF are accepted."),
                )
            }

            val encodedDataUri = if (detectedMime == "application/pdf") {
                val b64 = Base64.encodeToString(rawBytes, Base64.NO_WRAP)
                val uriStr = "data:application/pdf;base64,$b64"
                if (uriStr.length > MAX_ENCODED_DATA_URI_CHARS) {
                    return@withContext Result.failure(
                        IllegalArgumentException("PDF is too large for secure encrypted vault upload. Please upload a JPG/PNG scan or smaller PDF (<450 KB)."),
                    )
                }
                uriStr
            } else {
                // Decode + re-encode strictly strips all EXIF, GPS, and camera metadata from images.
                stripExifAndEncodeImage(rawBytes, detectedMime)
                    ?: return@withContext Result.failure(
                        IllegalArgumentException("Could not process image safely. Please choose a clear JPG or PNG."),
                    )
            }

            Result.success(
                ValidatedIdDocument(
                    fileName = fileName.take(80),
                    mimeType = detectedMime,
                    originalSizeBytes = rawBytes.size.toLong(),
                    encodedDataUri = encodedDataUri,
                ),
            )
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException(e.localizedMessage ?: "Could not validate ID document."))
        }
    }

    private fun stripExifAndEncodeImage(bytes: ByteArray, detectedMime: String): String? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        var sampleSize = 1
        val longest = max(boundsOpts.outWidth, boundsOpts.outHeight)
        while (longest / sampleSize > MAX_IMAGE_DIMENSION * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null
        val scale = minOf(1f, MAX_IMAGE_DIMENSION.toFloat() / max(decoded.width, decoded.height).toFloat())
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                decoded,
                max(1, (decoded.width * scale).roundToInt()),
                max(1, (decoded.height * scale).roundToInt()),
                true,
            ).also { if (it !== decoded) decoded.recycle() }
        } else {
            decoded
        }

        // Always re-encode as JPEG for reliable metadata stripping and compact storage.
        var quality = 82
        var encoded: String? = null
        while (quality >= 40) {
            val out = ByteArrayOutputStream()
            val format = if (detectedMime == "image/png" && quality >= 82) {
                Bitmap.CompressFormat.JPEG
            } else {
                Bitmap.CompressFormat.JPEG
            }
            scaled.compress(format, quality, out)
            val dataUri = "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (dataUri.length <= MAX_ENCODED_DATA_URI_CHARS) {
                encoded = dataUri
                break
            }
            quality -= 10
        }
        scaled.recycle()
        return encoded
    }

    fun formatFileSize(bytes: Long): String = when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
        else -> String.format("%.1f MB", bytes.toFloat() / (1024f * 1024f))
    }
}
