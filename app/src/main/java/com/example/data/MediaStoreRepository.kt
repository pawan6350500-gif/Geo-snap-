package com.example.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.ExifInterface
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.model.CapturedPhoto
import com.example.model.LocationData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

class MediaStoreRepository(private val context: Context) {

    companion object {
        private const val ALBUM_FOLDER = "GeoSnap"
        private const val RELATIVE_DCIM_PATH = "DCIM/$ALBUM_FOLDER"
    }

    private val externalImagesUri: Uri
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

    suspend fun saveStampedPhoto(
        bitmap: Bitmap,
        location: LocationData,
        timestampMillis: Long = System.currentTimeMillis(),
    ): CapturedPhoto? = withContext(Dispatchers.IO) {
        val formatter = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US)
        val fileName = "GEOSNAP_${formatter.format(Date(timestampMillis))}.jpg"

        // 1. Compress JPEG and embed EXIF GPS + DateTime on a local cache file first.
        //    This avoids MediaStore "rw" ParcelFileDescriptor issues across OEMs.
        val tempFile = File(context.cacheDir, "tmp_$fileName")
        try {
            FileOutputStream(tempFile).use { fos ->
                val ok = bitmap.compress(Bitmap.CompressFormat.JPEG, 94, fos)
                fos.flush()
                if (!ok) throw IOException("Failed to compress JPEG bitmap")
            }
            writeExifToFile(tempFile, location, timestampMillis)

            val fileSize = tempFile.length()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveToMediaStoreApi29Plus(
                    tempFile = tempFile,
                    fileName = fileName,
                    width = bitmap.width,
                    height = bitmap.height,
                    fileSize = fileSize,
                    timestampMillis = timestampMillis,
                )
            } else {
                saveToPublicDcimLegacy(
                    tempFile = tempFile,
                    fileName = fileName,
                    width = bitmap.width,
                    height = bitmap.height,
                    fileSize = fileSize,
                    timestampMillis = timestampMillis,
                )
            }
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    private fun saveToMediaStoreApi29Plus(
        tempFile: File,
        fileName: String,
        width: Int,
        height: Int,
        fileSize: Long,
        timestampMillis: Long,
    ): CapturedPhoto? {
        val resolver = context.contentResolver
        val nowSeconds = timestampMillis / 1000L

        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, RELATIVE_DCIM_PATH)
            put(MediaStore.Images.Media.DATE_TAKEN, timestampMillis)
            put(MediaStore.Images.Media.DATE_ADDED, nowSeconds)
            put(MediaStore.Images.Media.DATE_MODIFIED, nowSeconds)
            put(MediaStore.Images.Media.WIDTH, width)
            put(MediaStore.Images.Media.HEIGHT, height)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }

        val uri = resolver.insert(externalImagesUri, contentValues) ?: return null

        return try {
            resolver.openOutputStream(uri)?.use { outStream ->
                FileInputStream(tempFile).use { inStream ->
                    inStream.copyTo(outStream)
                }
                outStream.flush()
            } ?: throw IOException("Could not open MediaStore output stream")

            val publishValues = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
                put(MediaStore.Images.Media.SIZE, fileSize)
                put(MediaStore.Images.Media.DATE_MODIFIED, System.currentTimeMillis() / 1000L)
            }
            resolver.update(uri, publishValues, null, null)

            val id = ContentUris.parseId(uri)
            CapturedPhoto(
                id = id,
                uri = uri,
                displayName = fileName,
                dateTakenMillis = timestampMillis,
                sizeBytes = fileSize,
            )
        } catch (_: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun saveToPublicDcimLegacy(
        tempFile: File,
        fileName: String,
        width: Int,
        height: Int,
        fileSize: Long,
        timestampMillis: Long,
    ): CapturedPhoto? {
        val resolver = context.contentResolver
        val nowSeconds = timestampMillis / 1000L

        val dcimDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM),
            ALBUM_FOLDER,
        )
        if (!dcimDir.exists()) {
            dcimDir.mkdirs()
        }
        val destFile = File(dcimDir, fileName)
        FileInputStream(tempFile).use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
                output.flush()
            }
        }

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DATA, destFile.absolutePath)
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.DATE_TAKEN, timestampMillis)
            put(MediaStore.Images.Media.DATE_ADDED, nowSeconds)
            put(MediaStore.Images.Media.DATE_MODIFIED, nowSeconds)
            put(MediaStore.Images.Media.WIDTH, width)
            put(MediaStore.Images.Media.HEIGHT, height)
            put(MediaStore.Images.Media.SIZE, fileSize)
        }

        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        MediaScannerConnection.scanFile(
            context,
            arrayOf(destFile.absolutePath),
            arrayOf("image/jpeg"),
            null,
        )

        val finalUri = uri ?: Uri.fromFile(destFile)
        val id = runCatching { ContentUris.parseId(finalUri) }.getOrDefault(timestampMillis)
        return CapturedPhoto(
            id = id,
            uri = finalUri,
            displayName = fileName,
            dateTakenMillis = timestampMillis,
            sizeBytes = fileSize,
        )
    }

    private fun writeExifToFile(
        file: File,
        location: LocationData,
        timestampMillis: Long,
    ) {
        try {
            val exif = ExifInterface(file.absolutePath)
            val exifDate = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US)
                .format(Date(timestampMillis))
            exif.setAttribute(ExifInterface.TAG_DATETIME, exifDate)
            exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, exifDate)
            exif.setAttribute(ExifInterface.TAG_DATETIME_DIGITIZED, exifDate)
            exif.setAttribute(ExifInterface.TAG_MAKE, Build.MANUFACTURER)
            exif.setAttribute(ExifInterface.TAG_MODEL, Build.MODEL)
            exif.setAttribute(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL.toString(),
            )

            val lat = location.latitude
            val lon = location.longitude
            if (lat != null && lon != null) {
                exif.setAttribute(ExifInterface.TAG_GPS_LATITUDE, decimalToDms(lat))
                exif.setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, if (lat >= 0) "N" else "S")
                exif.setAttribute(ExifInterface.TAG_GPS_LONGITUDE, decimalToDms(lon))
                exif.setAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF, if (lon >= 0) "E" else "W")
            }
            val alt = location.altitudeMeters
            if (alt != null) {
                val absAlt = abs(alt)
                exif.setAttribute(ExifInterface.TAG_GPS_ALTITUDE, "${(absAlt * 100).toInt()}/100")
                exif.setAttribute(ExifInterface.TAG_GPS_ALTITUDE_REF, if (alt >= 0) "0" else "1")
            }
            exif.saveAttributes()
        } catch (_: Exception) {
            // Non-fatal: image bytes remain intact even if EXIF write fails
        }
    }

    private fun decimalToDms(coord: Double): String {
        val absolute = abs(coord)
        val degrees = floor(absolute).toInt()
        val minutesFloat = (absolute - degrees) * 60.0
        val minutes = floor(minutesFloat).toInt()
        val seconds = ((minutesFloat - minutes) * 60.0 * 1000.0).toInt()
        return "$degrees/1,$minutes/1,$seconds/1000"
    }

    suspend fun loadGeoSnapPhotos(): List<CapturedPhoto> = withContext(Dispatchers.IO) {
        val photos = mutableListOf<CapturedPhoto>()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.SIZE,
        )

        val selection: String
        val selectionArgs: Array<String>
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            selection =
                "${MediaStore.Images.Media.IS_PENDING} = 0 AND (${MediaStore.Images.Media.RELATIVE_PATH} LIKE ? OR ${MediaStore.Images.Media.DISPLAY_NAME} LIKE ?)"
            selectionArgs = arrayOf("%$ALBUM_FOLDER%", "GEOSNAP_%")
        } else {
            @Suppress("DEPRECATION")
            val dataCol = MediaStore.Images.Media.DATA
            selection = "$dataCol LIKE ? OR ${MediaStore.Images.Media.DISPLAY_NAME} LIKE ?"
            selectionArgs = arrayOf("%$ALBUM_FOLDER%", "GEOSNAP_%")
        }

        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"
        try {
            context.contentResolver.query(
                externalImagesUri,
                projection,
                selection,
                selectionArgs,
                sortOrder,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val dateTakenCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
                val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: "GeoSnap.jpg"
                    val dateTaken = cursor.getLong(dateTakenCol).takeIf { it > 0L }
                        ?: (cursor.getLong(dateAddedCol) * 1000L)
                    val size = cursor.getLong(sizeCol)
                    val uri = ContentUris.withAppendedId(externalImagesUri, id)
                    photos.add(
                        CapturedPhoto(
                            id = id,
                            uri = uri,
                            displayName = name,
                            dateTakenMillis = dateTaken,
                            sizeBytes = size,
                        )
                    )
                }
            }
        } catch (_: Exception) {
            // Return whatever was collected
        }
        photos
    }

    suspend fun deletePhoto(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.delete(uri, null, null) > 0
        } catch (_: Exception) {
            false
        }
    }
}
