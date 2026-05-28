#include <jni.h>
#include <string>
#include <android/log.h>

extern "C"
JNIEXPORT jstring JNICALL
Java_com_gamebazar_topup_helper_security_Security_getPass(JNIEnv *env, jclass clazz) {
    std::string encrypted = "ODI5MzIxVF9hWTIwMjVOdw==";
    return env->NewStringUTF(encrypted.c_str());
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_gamebazar_topup_utilities_api_ApiHelper_GETBASEURL(JNIEnv *env, jclass clazz) {
    std::string encrypted = "G+dpsy2AWPnHIuhjHao13VYEyDD3otq4EC8/uz2NaxU=";
    return env->NewStringUTF(encrypted.c_str());
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_gamebazar_topup_utilities_api_ApiHelper_GETIMAGEURL(JNIEnv *env, jclass clazz) {
    std::string encrypted = "G+dpsy2AWPnHIuhjHao13dzxHvkblZMfZE5Is1/v3Gs=";
    return env->NewStringUTF(encrypted.c_str());
}