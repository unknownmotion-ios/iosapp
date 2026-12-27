@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package app.unknownmotion.media

import app.unknownmotion.ios.*
import app.unknownmotion.ios.engine.*

internal object MotionTrackerJni {
    fun nativeCreate(points: DoubleArray, patchRadius: Int, searchRadius: Int): Long = jni { Java_app_unknownmotion_media_MotionTracker_nativeCreate(jniEnv, null, d(points), patchRadius, searchRadius) }
    fun nativeTrack(handle: Long, luma: ByteArray, width: Int, height: Int, out: DoubleArray): Boolean = jni { Java_app_unknownmotion_media_MotionTracker_nativeTrack(jniEnv, null, handle, b(luma), width, height, d(out)).jni() }
    fun nativeRelease(handle: Long): Unit = jni { Java_app_unknownmotion_media_MotionTracker_nativeRelease(jniEnv, null, handle) }
}
