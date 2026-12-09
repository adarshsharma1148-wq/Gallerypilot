package com.adarsh.gallerypilot

import android.Manifest
import android.app.Activity
import android.content.ContentValues
import android.content.pm.PackageManager
import android.database.Cursor
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.security.MessageDigest

class MainActivity : Activity() {
    private data class Photo(val id: Long, val name: String, val size: Long, val path: String, val width: Int, val height: Int, val reasons: List<String>)
    private val candidates = mutableListOf<Photo>()
    private lateinit var status: TextView
    private lateinit var details: TextView
    private lateinit var scanButton: Button
    private lateinit var copyButton: Button

    private val permissions: Array<String> get() = when {
        Build.VERSION.SDK_INT >= 34 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
        Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
        else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(36, 42, 36, 32) }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(TextView(this).apply { text = "GalleryPilot"; textSize = 30f; setTextColor(0xff172033.toInt()) })
        content.addView(TextView(this).apply { text = "Private, on-device photo review"; textSize = 16f; setPadding(0, 6, 0, 24) })
        status = TextView(this).apply { text = "Ready. Grant photo access, then scan."; textSize = 16f; setPadding(0, 8, 0, 18) }
        scanButton = Button(this).apply { text = "Scan my gallery"; setOnClickListener { requestOrScan() } }
        copyButton = Button(this).apply { text = "Copy flagged photos to Review album"; isEnabled = false; setOnClickListener { copyCandidates() } }
        details = TextView(this).apply { textSize = 14f; setPadding(0, 18, 0, 0) }
        content.addView(status); content.addView(scanButton); content.addView(copyButton); content.addView(details)
        content.addView(TextView(this).apply {
            text = "\nSafety rules\n• Originals are never deleted, moved, or edited.\n• Flagged items are COPIED into Pictures/Review – Unwanted Photos.\n• No internet permission; analysis stays on this phone.\n• This first version uses simple heuristics, not semantic AI. Review results before copying.\n\nFlags include screenshot-like paths/names, very small images, and exact duplicate file sizes (a rough candidate signal, not proof)."
            textSize = 13f
        })
        scroll.addView(content); root.addView(scroll); setContentView(root)
    }

    private fun hasPhotoAccess(): Boolean = permissions.any { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    private fun requestOrScan() {
        if (!hasPhotoAccess()) requestPermissions(permissions, 71) else scanGallery()
    }

    override fun onRequestPermissionsResult(requestCode: Int, p: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(requestCode, p, results)
        if (requestCode == 71) {
            if (hasPhotoAccess()) scanGallery() else status.text = "Photo access not granted. Allow access to scan your gallery."
        }
    }

    private fun scanGallery() {
        candidates.clear()
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME, MediaStore.Images.Media.SIZE, MediaStore.Images.Media.RELATIVE_PATH, MediaStore.Images.Media.WIDTH, MediaStore.Images.Media.HEIGHT)
        val sizes = mutableMapOf<Long, Int>()
        val rows = mutableListOf<Array<Any?>>()
        val selection = "${MediaStore.Images.Media.RELATIVE_PATH} IS NULL OR ${MediaStore.Images.Media.RELATIVE_PATH} NOT LIKE ?"
        contentResolver.query(collection, projection, selection, arrayOf("%Review – Unwanted Photos%"), "${MediaStore.Images.Media.DATE_ADDED} DESC")?.use { c ->
            val idI = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameI = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val sizeI = c.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            val pathI = c.getColumnIndexOrThrow(MediaStore.Images.Media.RELATIVE_PATH)
            val wI = c.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
            val hI = c.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
            while (c.moveToNext()) {
                val size = c.getLong(sizeI)
                sizes[size] = (sizes[size] ?: 0) + 1
                rows.add(arrayOf(c.getLong(idI), c.getString(nameI), size, c.getString(pathI) ?: "", c.getInt(wI), c.getInt(hI)))
            }
        }
        rows.forEach { r ->
            val name = r[1] as? String ?: "image"
            val size = r[2] as Long
            val path = r[3] as String
            val width = r[4] as Int
            val height = r[5] as Int
            val lower = (name + " " + path).lowercase()
            val reasons = mutableListOf<String>()
            if (lower.contains("screenshot") || lower.contains("screen_shot") || lower.contains("screenshots/")) reasons.add("Screenshot-like name/path")
            if (size in 1..(35L * 1024L)) reasons.add("Very small image (under 35 KB)")
            if (sizes[size] != null && sizes[size]!! > 1 && size > 0) reasons.add("Same file size as ${sizes[size]} other item(s) — verify manually")
            if (width in 1..320 && height in 1..320) reasons.add("Very small dimensions (${width}×${height})")
            if (reasons.isNotEmpty()) candidates.add(Photo(r[0] as Long, name, size, path, width, height, reasons))
        }
        status.text = "Scanned ${rows.size} accessible images. Found ${candidates.size} review candidates."
        details.text = candidates.take(100).mapIndexed { i, p -> "${i + 1}. ${p.name}\n   ${p.reasons.joinToString("; ")}" }.joinToString("\n\n") + if (candidates.size > 100) "\n\n…and ${candidates.size - 100} more." else ""
        copyButton.isEnabled = candidates.isNotEmpty()
    }

    private fun copyCandidates() {
        var copied = 0
        var failed = 0
        candidates.forEach { photo ->
            try {
                val source = android.content.ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, photo.id)
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "${photo.id}_${photo.name}")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/*")
                    if (Build.VERSION.SDK_INT >= 29) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Review – Unwanted Photos")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val dest = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: throw IllegalStateException("Insert failed")
                contentResolver.openInputStream(source).use { input ->
                    contentResolver.openOutputStream(dest).use { output ->
                        if (input == null || output == null) throw IllegalStateException("Stream unavailable")
                        input.copyTo(output)
                    }
                }
                if (Build.VERSION.SDK_INT >= 29) contentResolver.update(dest, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
                copied++
            } catch (_: Exception) { failed++ }
        }
        status.text = "Finished. Copied $copied items to Pictures/Review – Unwanted Photos. Failed: $failed. Originals were not changed."
        copyButton.isEnabled = false
        Toast.makeText(this, "Copied $copied candidates", Toast.LENGTH_LONG).show()
    }
}
