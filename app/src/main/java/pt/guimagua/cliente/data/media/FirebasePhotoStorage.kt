package pt.guimagua.cliente.data.media

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import pt.guimagua.cliente.data.auth.runCatchingFirebase
import pt.guimagua.cliente.domain.repository.CameraFile
import pt.guimagua.cliente.domain.repository.PhotoStorage
import java.io.File
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fotografias dos pedidos: ficam na cache da app (`request_photos/`) até serem enviadas para o Storage, em
 * `tickets/{id}/…` (D-09). A pasta é a única partilhada com a app de câmara (`res/xml/file_paths.xml`).
 */
@Singleton
class FirebasePhotoStorage @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val storage: FirebaseStorage,
    private val compressor: PhotoCompressor,
) : PhotoStorage {

    private val folder get() = File(context.cacheDir, FOLDER).apply { mkdirs() }

    override fun newCameraFile(): Result<CameraFile> = runCatching {
        val file = File(folder, "camera_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        CameraFile(localPath = file.path, contentUri = uri.toString())
    }

    override suspend fun importPicked(contentUri: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val target = File(folder, "picked_${UUID.randomUUID()}.jpg")
            val input = context.contentResolver.openInputStream(contentUri.toUri())
                ?: throw IOException("Fotografia indisponível")
            input.use { source -> target.outputStream().use { source.copyTo(it) } }
            target.path
        }
    }

    // A cópia comprimida é apagada no fim; a original fica até o envio correr bem (para "Tentar de novo").
    override suspend fun upload(localPath: String, storagePath: String): Result<Unit> = withContext(Dispatchers.IO) {
        val prepared = File(folder, "upload_${UUID.randomUUID()}.jpg")
        try {
            runCatchingFirebase {
                compressor.compress(File(localPath), prepared)
                val metadata = StorageMetadata.Builder().setContentType(JPEG).build()
                storage.reference.child(storagePath).putFile(Uri.fromFile(prepared), metadata).await()
                Unit
            }
        } finally {
            prepared.delete()
        }
    }

    override fun discard(localPath: String) {
        val file = File(localPath)
        // Só apaga ficheiros da pasta temporária dos pedidos.
        if (file.parentFile?.canonicalPath == folder.canonicalPath) file.delete()
    }

    private companion object {
        const val FOLDER = "request_photos"
        const val JPEG = "image/jpeg"
    }
}
