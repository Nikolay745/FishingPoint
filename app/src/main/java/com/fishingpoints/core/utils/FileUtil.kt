package com.fishingpoints.core.utils

import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.File
import java.io.IOException

object FileUtil {

    fun copyToInternalStorage(
        context: Context,
        sourceUri: Uri
    ): String? {
        return try {
            val inputStream =
                context.contentResolver.openInputStream(sourceUri)
                    ?: return null

            val fileName = "${System.currentTimeMillis()}.jpg"
            val internalFile = File(context.filesDir, fileName)

            inputStream.use { input ->
                internalFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            internalFile.absolutePath

        } catch (e: IOException) {

            Log.e(
                "FileUtil",
                "Ошибка копирования фото",
                e
            )
            null
        }
    }


    /**   * Удаляет файл. *
     * Возвращает true, если файл был удалён
     * или файла уже не существовало.
     */
    fun deleteFile(path: String?): Boolean {

        return path.isNullOrBlank() || try {
            val file = File(path)

            !file.exists() || file.delete()

        } catch (_: Exception) {
    //            Log.e("FileUtil", "Ошибка удаления файла: $path", e)
            false
        }
    }
}
