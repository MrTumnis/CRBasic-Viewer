package com.example.crbasic.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LoadedFileContent(
  val uriString: String,
  val fileName: String,
  val text: String
)

class CrBasicFileLoader(private val context: Context) {

  suspend fun readUri(uri: Uri): Result<LoadedFileContent> = withContext(Dispatchers.IO) {
    runCatching {
      runCatching {
        context.contentResolver.takePersistableUriPermission(
          uri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
      }

      val fileName = resolveDisplayName(uri) ?: "Script.CRB"
      val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
        stream.readBytes()
      } ?: error("Unable to open stream for URI")

      val text = decodeBestCharset(bytes)
      LoadedFileContent(
        uriString = uri.toString(),
        fileName = fileName,
        text = text
      )
    }
  }

  private fun resolveDisplayName(uri: Uri): String? {
    runCatching {
      context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
          if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) {
              val name = cursor.getString(idx)
              if (!name.isNullOrBlank()) return name
            }
          }
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
  }

  private fun decodeBestCharset(bytes: ByteArray): String {
    // Strip UTF-8 BOM if present
    val cleanBytes = if (
      bytes.size >= 3 &&
      bytes[0] == 0xEF.toByte() &&
      bytes[1] == 0xBB.toByte() &&
      bytes[2] == 0xBF.toByte()
    ) {
      bytes.copyOfRange(3, bytes.size)
    } else {
      bytes
    }

    val utf8Decoder = Charsets.UTF_8.newDecoder()
      .onMalformedInput(CodingErrorAction.REPORT)
      .onUnmappableCharacter(CodingErrorAction.REPORT)

    return try {
      utf8Decoder.decode(ByteBuffer.wrap(cleanBytes)).toString()
    } catch (_: Exception) {
      // Fallback to Windows-1252 common in older Campbell Scientific PC400/CRBasic files
      val win1252 = Charset.forName("windows-1252")
      String(cleanBytes, win1252)
    }
  }
}
