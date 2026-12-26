#include <jni.h>

/*
 * Tiny ARM64-only marker library. Its only job is to make the APK contain an
 * arm64-v8a native library so Android refuses to install it on 32-bit or
 * non-ARM devices. The Java side also verifies the ABI at startup.
 */
JNIEXPORT jstring JNICALL
Java_com_masterstrap_rbx_NativeAbi_nativeAbi(JNIEnv *env, jclass clazz) {
    (void) clazz;
    return (*env)->NewStringUTF(env, "arm64-v8a");
}
