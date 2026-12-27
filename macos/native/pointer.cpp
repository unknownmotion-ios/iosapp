#include <jni.h>
#include <ApplicationServices/ApplicationServices.h>

extern "C" JNIEXPORT jboolean JNICALL
Java_app_unknownmotion_pc_engine_DesktopNative_warpPointer(JNIEnv *, jobject, jint x, jint y) {
    if (CGWarpMouseCursorPosition(CGPointMake(x, y)) != kCGErrorSuccess) return JNI_FALSE;
    CGAssociateMouseAndMouseCursorPosition(true);
    return JNI_TRUE;
}
