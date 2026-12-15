package com.augustos.augmusic

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns

/** Nome de exibição de um arquivo recebido de outro app ("Abrir com"). */
internal fun displayNameOf(context: Context, uri: Uri): String? {
    var name: String? = null
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cur ->
            if (cur.moveToFirst()) name = cur.getString(0)
        }
    }
    return name ?: uri.lastPathSegment?.substringAfterLast('/')
}

/**
 * Procura na biblioteca a faixa que corresponde ao arquivo aberto:
 * 1) id do MediaStore (content://media/.../audio/media/123 ou .../document/audio:123);
 * 2) caminho (file://);
 * 3) nome + tamanho do arquivo.
 */
internal fun findLibraryTrack(context: Context, uri: Uri, data: LibraryData): AudioTrack? {
    val seg = uri.lastPathSegment.orEmpty()
    val id = seg.toLongOrNull() ?: seg.substringAfter(':', "").toLongOrNull()
    if (id != null) data.byId[id]?.let { return it }
    if (uri.scheme == "file") {
        val p = uri.path
        if (p != null) data.tracks.firstOrNull { it.path == p }?.let { return it }
    }
    var name: String? = null
    var size = -1L
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cur ->
            if (cur.moveToFirst()) {
                name = cur.getString(0)
                size = cur.getLong(1)
            }
        }
    }
    val n = name ?: return null
    return data.tracks.firstOrNull { t ->
        t.path?.substringAfterLast('/') == n && (size <= 0L || t.size == size)
    }
}
