package id.ac.polbeng.depandienda.mediastoregson.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import id.ac.polbeng.depandienda.mediastoregson.helper.Config
import java.io.BufferedReader
import java.io.InputStreamReader

class UserRepository(private val context: Context) {
    private val gson = Gson()

    private fun getCollectionUri(): Uri {
        return MediaStore.Files.getContentUri(Config.VOLUME_NAME)
    }

    fun saveUsers(users: List<User>) {
        try {
            val json = gson.toJson(users)
            val contentResolver = context.contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, Config.FILE_NAME)
                put(MediaStore.MediaColumns.MIME_TYPE, Config.MIME_TYPE)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Config.RELATIVE_PATH)
                }
            }

            val uri = getFileUri() ?: contentResolver.insert(getCollectionUri(), contentValues)
            uri?.let {
                contentResolver.openOutputStream(it, "rwt")?.use { outputStream ->
                    outputStream.write(json.toByteArray(Charsets.UTF_8))
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun loadUsers(): MutableList<User> {
        val uri = getFileUri() ?: return mutableListOf()
        return try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                val json = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).readText()
                if (json.isBlank()) return mutableListOf()
                val type = object : TypeToken<MutableList<User>>() {}.type
                gson.fromJson<MutableList<User>>(json, type) ?: mutableListOf()
            } ?: mutableListOf()
        } catch (e: Exception) {
            e.printStackTrace()
            mutableListOf()
        }
    }

    private fun getFileUri(): Uri? {
        val contentResolver = context.contentResolver
        val queryUri = getCollectionUri()
        val projection = arrayOf(MediaStore.MediaColumns._ID)

        val selection: String
        val selectionArgs: Array<String>
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            selection = "${MediaStore.MediaColumns.DISPLAY_NAME}=? AND ${MediaStore.MediaColumns.RELATIVE_PATH}=?"
            selectionArgs = arrayOf(Config.FILE_NAME, Config.RELATIVE_PATH)
        } else {
            selection = "${MediaStore.MediaColumns.DISPLAY_NAME}=?"
            selectionArgs = arrayOf(Config.FILE_NAME)
        }

        try {
            contentResolver.query(queryUri, projection, selection, selectionArgs, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID))
                    return Uri.withAppendedPath(queryUri, id.toString())
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    fun exportToUri(uri: Uri, users: List<User>): Boolean {
        return try {
            val json = gson.toJson(users)
            context.contentResolver.openOutputStream(uri, "rwt")?.use {
                it.write(json.toByteArray(Charsets.UTF_8))
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun importFromUri(uri: Uri): MutableList<User> {
        return try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                val json = inputStream.bufferedReader(Charsets.UTF_8).readText()
                if (json.isBlank()) return mutableListOf()
                val type = object : TypeToken<MutableList<User>>() {}.type
                gson.fromJson<MutableList<User>>(json, type) ?: mutableListOf()
            } ?: mutableListOf()
        } catch (e: Exception) {
            e.printStackTrace()
            mutableListOf()
        }
    }
}
