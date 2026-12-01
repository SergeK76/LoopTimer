package io.github.sergek76.looptimer

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract

/** Аудиофайлы в самой папке (без вложенных), отсортированные. Любая ошибка → пустой список. */
fun listFolderTracks(context: Context, treeUri: Uri): List<FolderTrack> {
    return try {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri, DocumentsContract.getTreeDocumentId(treeUri)
        )
        val result = ArrayList<FolderTrack>()
        context.contentResolver.query(
            children,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            ),
            null, null, null
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0) ?: continue
                val name = c.getString(1) ?: continue
                val mime = c.getString(2)
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
                if (!isAudioFile(name, mime)) continue
                result.add(FolderTrack(id, name))
            }
        }
        sortTracks(result)
    } catch (_: Exception) {
        emptyList()
    }
}

fun trackUri(treeUri: Uri, documentId: String): Uri =
    DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
