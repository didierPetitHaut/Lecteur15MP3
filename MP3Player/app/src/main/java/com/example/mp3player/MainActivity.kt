package com.example.mp3player

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import java.io.File
import kotlin.concurrent.thread

class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var nowPlaying: TextView
    private var scannedOnce = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        status = findViewById(R.id.status)
        nowPlaying = findViewById(R.id.nowPlaying)

        findViewById<Button>(R.id.btnShuffle).setOnClickListener {
            if (Library.tracks.isEmpty()) {
                Toast.makeText(this, "Aucun MP3 dans la liste", Toast.LENGTH_SHORT).show()
            } else startPlayer(PlayerService.ACTION_START)
        }
        findViewById<Button>(R.id.btnNext).setOnClickListener {
            if (Library.tracks.isEmpty()) return@setOnClickListener
            startPlayer(PlayerService.ACTION_NEXT)
        }
        findViewById<Button>(R.id.btnFolder).setOnClickListener {
            if (hasAccess()) showFolderDialog(null)
        }

        findViewById<Button>(R.id.btnOnline).setOnClickListener {
            startActivity(Intent(this, SearchActivity::class.java))
        }

        Library.onTitle = { t -> runOnUiThread { nowPlaying.text = t } }

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    override fun onResume() {
        super.onResume()
        if (hasAccess()) {
            if (!scannedOnce) {
                scannedOnce = true
                scanAndShow(Library.storageRoots(this))
            }
        } else {
            askAllFilesAccess()
        }
    }

    override fun onDestroy() {
        Library.onTitle = null
        super.onDestroy()
    }

    private fun hasAccess() = Environment.isExternalStorageManager()

    private fun askAllFilesAccess() {
        Toast.makeText(this, "Autorisez l'accès à tous les fichiers", Toast.LENGTH_LONG).show()
        val i = Intent(
            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
            Uri.parse("package:$packageName")
        )
        startActivity(i)
    }

    private fun startPlayer(action: String) {
        startForegroundService(Intent(this, PlayerService::class.java).setAction(action))
    }

    private fun scanAndShow(dirs: List<File>) {
        status.text = "Recherche des MP3…"
        thread {
            val list = Library.scan(dirs)
            Library.tracks = list
            runOnUiThread { status.text = "${list.size} MP3 trouvés" }
        }
    }

    /** Navigation dans les répertoires ; dir == null affiche les racines (interne / SD). */
    private fun showFolderDialog(dir: File?) {
        val entries: List<File> =
            if (dir == null) Library.storageRoots(this)
            else (dir.listFiles()?.filter { it.isDirectory && !it.name.startsWith(".") }
                ?.sortedBy { it.name.lowercase() } ?: emptyList())

        val labels = ArrayList<String>()
        if (dir != null) labels.add("⬆  ..")
        entries.forEach { labels.add("📁  " + (if (dir == null) it.absolutePath else it.name)) }

        val b = AlertDialog.Builder(this)
            .setTitle(dir?.absolutePath ?: "Mémoires")
            .setItems(labels.toTypedArray()) { d, which ->
                d.dismiss()
                if (dir != null && which == 0) {
                    val parent = dir.parentFile
                    val roots = Library.storageRoots(this)
                    showFolderDialog(if (parent == null || roots.contains(dir)) null else parent)
                } else {
                    showFolderDialog(entries[if (dir != null) which - 1 else which])
                }
            }
            .setNegativeButton("Annuler", null)
        if (dir != null) {
            b.setPositiveButton("Choisir ce dossier") { _, _ -> scanAndShow(listOf(dir)) }
        }
        b.show()
    }
}
