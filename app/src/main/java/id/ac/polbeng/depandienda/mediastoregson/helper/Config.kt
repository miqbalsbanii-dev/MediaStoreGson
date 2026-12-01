package id.ac.polbeng.depandienda.mediastoregson.helper

import android.os.Environment
import android.provider.MediaStore

object Config {
    const val FILE_NAME = "user.json"
    val RELATIVE_PATH = "${Environment.DIRECTORY_DOCUMENTS}/MyApp/"
    const val MIME_TYPE = "application/json"
    const val VOLUME_NAME = "external"
}
