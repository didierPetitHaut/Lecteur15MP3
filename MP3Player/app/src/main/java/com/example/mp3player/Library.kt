package com.example.mp3player

import android.content.Context
import android.os.Environment
import java.io.File

/** Liste courante des MP3 (partagée entre l'activité et le service, même processus). */
object Library {
    @Volatile var tracks: List<String> = emptyList()
    @Volatile var onTitle: ((String) -> Unit)? = null

    /** Racines de stockage : mémoire interne + cartes SD / USB. */
    fun storageRoots(ctx: Context): List<File> {
        val roots = linkedSetOf<File>()
        roots.add(Environment.getExternalStorageDirectory())
        ctx.getExternalFilesDirs(null).filterNotNull().forEach { f ->
            val p = f.absolutePath
            val i = p.indexOf("/Android/data")
            if (i > 0) roots.add(File(p.substring(0, i)))
        }
        return roots.filter { it.exists() && it.canRead() }
    }

    /** Parcours récursif (répertoire + sous-répertoires). */
    fun scan(dirs: List<File>): List<String> {
        val out = ArrayList<String>()
        fun walk(d: File) {
            val children = d.listFiles() ?: return
            for (c in children) {
                if (c.isDirectory) {
                    if (!c.name.startsWith(".")) walk(c)
                } else if (c.name.endsWith(".mp3", ignoreCase = true)) {
                    out.add(c.absolutePath)
                }
            }
        }
        dirs.forEach { walk(it) }
        return out
    }
}
