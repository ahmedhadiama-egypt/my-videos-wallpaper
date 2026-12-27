package com.ahmedhadi.myvideoswallpaper

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.switchmaterial.SwitchMaterial

class MainActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences("wallpaper_prefs", Context.MODE_PRIVATE)
    }

    private lateinit var tvCount: TextView

    private val pickVideosLauncher = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            val uriStrings = mutableSetOf<String>()
            for (uri in uris) {
                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) { }
                uriStrings.add(uri.toString())
            }
            prefs.edit().putStringSet("video_uris", uriStrings).apply()
            updateCount()
            Toast.makeText(this, "تم حفظ ${uriStrings.size} فيديو في مكتبتك", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val btnPickVideos = findViewById<Button>(R.id.btnPickVideos)
        val switchShuffle = findViewById<SwitchMaterial>(R.id.switchShuffle)
        val btnSetWallpaper = findViewById<Button>(R.id.btnSetWallpaper)
        tvCount = findViewById(R.id.tvCount)

        switchShuffle.isChecked = prefs.getBoolean("shuffle_mode", false)
        updateCount()

        btnPickVideos.setOnClickListener {
            pickVideosLauncher.launch(arrayOf("video/*"))
        }

        switchShuffle.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("shuffle_mode", isChecked).apply()
        }

        btnSetWallpaper.setOnClickListener {
            val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                putExtra(
                    WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                    ComponentName(this@MainActivity, VideoWallpaperService::class.java)
                )
            }
            startActivity(intent)
        }
    }

    private fun updateCount() {
        val count = prefs.getStringSet("video_uris", emptySet())?.size ?: 0
        tvCount.text = "عدد الفيديوهات المختارة: $count"
    }
}
