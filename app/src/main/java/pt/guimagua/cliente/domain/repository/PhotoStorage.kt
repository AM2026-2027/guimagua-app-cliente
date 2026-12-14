package pt.guimagua.cliente.domain.repository

/** Ficheiro onde a app de câmara grava a fotografia: o caminho local e o `content://` para a câmara. */
data class CameraFile(val localPath: String, val contentUri: String)

/** Fotografias dos pedidos: ficheiros temporários no dispositivo e envio para o Storage (D-09). */
interface PhotoStorage {
    fun newCameraFile(): Result<CameraFile>

    /** Copia a fotografia escolhida na galeria para os ficheiros da app e devolve o caminho local. */
    suspend fun importPicked(contentUri: String): Result<String>

    /** Comprime (máx. 1,5 MB, RNF-COM01) e envia para [storagePath]. */
    suspend fun upload(localPath: String, storagePath: String): Result<Unit>

    fun discard(localPath: String)
}
