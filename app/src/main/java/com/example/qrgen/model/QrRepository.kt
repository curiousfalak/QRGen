package com.example.qrgen.model

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.WriterException
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class SaveResult { SAVED, NEEDS_PERMISSION, FAILED }


class QrRepository(
    private val context: Context,
    private val io: CoroutineDispatcher = Dispatchers.IO
) {


    suspend fun generate(text: String, size: Int = QR_SIZE_PX): Bitmap = withContext(io) {
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",   // Hindi, emoji, any language
            EncodeHintType.MARGIN to 1
        )
        val grid = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                pixels[y * size + x] = if (grid[x, y]) Color.BLACK else Color.WHITE
            }
        }
        Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    suspend fun save(bitmap: Bitmap): SaveResult = withContext(io) {
        val fileName = "QR_${System.currentTimeMillis()}.png"
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/$ALBUM")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext SaveResult.FAILED
                resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    ?: return@withContext SaveResult.FAILED
                // Image becomes visible in the Gallery only after IS_PENDING is cleared
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } else {
                val granted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.WRITE_EXTERNAL_STORAGE
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return@withContext SaveResult.NEEDS_PERMISSION

                @Suppress("DEPRECATION")
                val folder = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), ALBUM
                ).apply { mkdirs() }
                val file = File(folder, fileName)
                FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), null, null)
            }
            SaveResult.SAVED
        } catch (e: Exception) {
            Log.e(TAG, "Saving QR image failed", e)
            SaveResult.FAILED
        }
    }


    suspend fun shareUri(bitmap: Bitmap): Uri = withContext(io) {
        val folder = File(context.cacheDir, "qr").apply { mkdirs() }   // matches file_paths.xml
        val file = File(folder, "qr_code.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private companion object {
        const val TAG = "QrRepository"
        const val ALBUM = "QRGenerator"
        const val QR_SIZE_PX = 800
    }
}
