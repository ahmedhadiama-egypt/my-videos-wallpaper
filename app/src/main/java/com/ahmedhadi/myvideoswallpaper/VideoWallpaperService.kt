package com.ahmedhadi.myvideoswallpaper

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

class VideoWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = VideoEngine()

    inner class VideoEngine : Engine(), SharedPreferences.OnSharedPreferenceChangeListener {

        private var player: ExoPlayer? = null
        private val prefs: SharedPreferences by lazy {
            getSharedPreferences("wallpaper_prefs", Context.MODE_PRIVATE)
        }

        private var videoUris: List<Uri> = emptyList()
        private var currentIndex = 0
        private var isMuted = true

        private var tapCount = 0
        private val handler = Handler(Looper.getMainLooper())
        private val tapRunnable = Runnable {
            when (tapCount) {
                1 -> togglePlayPause()
                2 -> toggleMute()
                3 -> playNextVideo()
            }
            tapCount = 0
        }

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            prefs.registerOnSharedPreferenceChangeListener(this)
            loadVideosFromPrefs()
        }

        private fun loadVideosFromPrefs() {
            val uriSet = prefs.getStringSet("video_uris", emptySet()) ?: emptySet()
            videoUris = uriSet.mapNotNull {
                try { Uri.parse(it) } catch (_: Exception) { null }
            }
            if (currentIndex >= videoUris.size) currentIndex = 0
            if (player != null && videoUris.isNotEmpty()) {
                prepareCurrentVideo()
            }
        }

        private fun initializePlayer(holder: SurfaceHolder) {
            if (player == null) {
                player = ExoPlayer.Builder(this@VideoWallpaperService).build().apply {
                    repeatMode = Player.REPEAT_MODE_ONE
                    volume = if (isMuted) 0f else 1f
                    setVideoSurface(holder.surface)
                }
            } else {
                player?.setVideoSurface(holder.surface)
            }
            if (videoUris.isNotEmpty()) {
                prepareCurrentVideo()
            }
        }

        private fun prepareCurrentVideo() {
            val exo = player ?: return
            if (videoUris.isEmpty()) return
            val item = MediaItem.fromUri(videoUris[currentIndex])
            exo.setMediaItem(item)
            exo.prepare()
            exo.playWhenReady = true
        }

        private fun togglePlayPause() {
            val exo = player ?: return
            exo.playWhenReady = !exo.playWhenReady
        }

        private fun toggleMute() {
            isMuted = !isMuted
            player?.volume = if (isMuted) 0f else 1f
        }

        private fun playNextVideo() {
            if (videoUris.isEmpty()) return
            val shuffle = prefs.getBoolean("shuffle_mode", false)
            currentIndex = if (shuffle && videoUris.size > 1) {
                var next = (videoUris.indices).random()
                while (next == currentIndex) {
                    next = (videoUris.indices).random()
                }
                next
            } else {
                (currentIndex + 1) % videoUris.size
            }
            prepareCurrentVideo()
        }

        override fun onTouchEvent(event: MotionEvent?) {
            super.onTouchEvent(event)
            if (event?.action == MotionEvent.ACTION_UP) {
                tapCount++
                handler.removeCallbacks(tapRunnable)
                handler.postDelayed(tapRunnable, 350L)
            }
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            initializePlayer(holder)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            if (visible) {
                player?.playWhenReady = true
            } else {
                player?.playWhenReady = false
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            super.onSurfaceDestroyed(holder)
            player?.clearVideoSurface()
        }

        override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
            if (key == "video_uris") {
                handler.post { loadVideosFromPrefs() }
            }
        }

        override fun onDestroy() {
            super.onDestroy()
            handler.removeCallbacks(tapRunnable)
            prefs.unregisterOnSharedPreferenceChangeListener(this)
            player?.release()
            player = null
        }
    }
}
