package ar.gob.santacruzdellago.vscl.core.claims.data

import java.io.File

/** Acceso a las fotos guardadas por `AndroidPhotoStore`; en los tests se reemplaza. */
interface LocalFiles {
    fun read(path: String): ByteArray

    fun delete(path: String)
}

object FileSystemLocalFiles : LocalFiles {
    override fun read(path: String): ByteArray = File(path).readBytes()

    override fun delete(path: String) {
        File(path).delete()
    }
}
