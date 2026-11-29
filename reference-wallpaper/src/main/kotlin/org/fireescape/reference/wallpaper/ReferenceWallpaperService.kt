package org.fireescape.reference.wallpaper

import android.app.Service
import android.content.Intent
import android.graphics.Canvas
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.IBinder
import android.os.ParcelFileDescriptor
import org.fireescape.plugin.wallpaper.IWallpaper
import org.fireescape.plugin.wallpaper.WallpaperMedia
import java.io.File

/**
 * Reference wallpaper plugin (M1.4): a bundled still and a short video encoded on first
 * use with MediaCodec/MediaMuxer, so the sample needs no network and no binary assets
 * beyond the still. Media bytes only decode or play; they never execute.
 */
open class ReferenceWallpaperService : Service() {

    private val binder = object : IWallpaper.Stub() {
        override fun getPluginApiVersion(): Int = 1

        override fun media(): List<WallpaperMedia> = listOf(
            WallpaperMedia("still", "still", "Reference still", "FireEscape", 0),
            WallpaperMedia("video", "video", "Reference video", "FireEscape", 2),
        )

        override fun openMedia(id: String): ParcelFileDescriptor? {
            val file = when (id) {
                "still" -> stillFile()
                "video" -> videoFile()
                else -> return null
            }
            return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        }
    }

    private fun stillFile(): File {
        val out = File(cacheDir, "still.png")
        if (!out.isFile) {
            assets.open("still.png").use { input -> out.outputStream().use { input.copyTo(it) } }
        }
        return out
    }

    private fun videoFile(): File {
        val out = File(cacheDir, "video.mp4")
        if (!out.isFile) encodeVideo(out)
        return out
    }

    /** Two seconds of alternating teal frames, 320x180 at 15 fps. */
    private fun encodeVideo(out: File) {
        val width = 320
        val height = 180
        val frames = 30
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 200_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, 15)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val surface = codec.createInputSurface()
        codec.start()
        // 0 = MUXER_OUTPUT_FORMAT_MPEG_4; the constant is stripped from newer SDK jars.
        val muxer = MediaMuxer(out.absolutePath, 0)
        var track = -1
        var presented = 0
        var signaled = false
        var done = false
        val info = MediaCodec.BufferInfo()
        while (!done) {
            if (presented < frames) {
                val canvas: Canvas = surface.lockCanvas(null)
                canvas.drawColor(if (presented % 2 == 0) 0xFF0E2A2B.toInt() else 0xFF17444A.toInt())
                surface.unlockCanvasAndPost(canvas)
                presented++
            } else if (!signaled) {
                codec.signalEndOfInputStream()
                signaled = true
            }
            while (true) {
                val index = codec.dequeueOutputBuffer(info, 10_000)
                when {
                    index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        track = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                    }
                    index >= 0 -> {
                        val buffer = codec.getOutputBuffer(index)!!
                        if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                        if (info.size > 0 && track >= 0) muxer.writeSampleData(track, buffer, info)
                        codec.releaseOutputBuffer(index, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) done = true
                    }
                    else -> break
                }
            }
        }
        codec.stop()
        codec.release()
        surface.release()
        muxer.stop()
        muxer.release()
    }

    override fun onBind(intent: Intent): IBinder = binder
}
