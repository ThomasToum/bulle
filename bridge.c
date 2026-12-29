// SPDX-License-Identifier: GPL-3.0-or-later
#include <jni.h>
#include <stdlib.h>
#include <string.h>
#include "tinyasr.h"

static int drain(tinyasr_file *file, char **buf, size_t *len) {
    const char *part;
    while ((part = tinyasr_file_next(file)) != NULL) {
        size_t n = strlen(part);
        if (n > 1024*1024 || *len + n + 1 > 1024*1024) return 0;
        char *tmp = realloc(*buf, *len + n + 1);
        if (!tmp) return 0;
        *buf = tmp;
        memcpy(tmp + *len, part, n);
        *len += n;
        tmp[(*len)++] = '\n';
    }
    return 1;
}

// Files are in the app's private directory. No audio or recognized text goes to disk.
JNIEXPORT jbyteArray JNICALL Java_fr_bulle_dictee_Engine_decode(
        JNIEnv *env, jclass type, jstring path, jstring voice, jshortArray input, jint count) {
    (void)type;
    if (count < 1 || count > 60*16000 || count > (*env)->GetArrayLength(env, input)) return NULL;
    const char *a = (*env)->GetStringUTFChars(env, path, NULL);
    if (!a) return NULL;
    const char *v = (*env)->GetStringUTFChars(env, voice, NULL);
    char err[512];
    tinyasr_models *model = v ? tinyasr_load_file(a, v, err, sizeof err) : NULL;
    (*env)->ReleaseStringUTFChars(env, path, a);
    if (v) (*env)->ReleaseStringUTFChars(env, voice, v);
    if (!model) return NULL;
    tinyasr_set_threads(model, 2);
    tinyasr_file *file = tinyasr_file_new(model, "fr", 0, err, sizeof err);
    jbyteArray out = NULL;
    size_t len = 0;
    char *result = NULL;
    if (!file) goto done;
    for (int pos = 0; pos < count; pos += 4096) {
        jshort samples[4096];
        float pcm[4096];
        int n = count - pos > 4096 ? 4096 : count - pos;
        (*env)->GetShortArrayRegion(env, input, pos, n, samples);
        if ((*env)->ExceptionCheck(env)) goto done;
        for (int i = 0; i < n; ++i) pcm[i] = samples[i] / 32768.0f;
        tinyasr_file_push(file, pcm, n);
        if (!drain(file, &result, &len)) goto done;
    }
    tinyasr_file_finish(file);
    if (!drain(file, &result, &len)) goto done;
    out = (*env)->NewByteArray(env, (jsize)len);
    if (out && len) (*env)->SetByteArrayRegion(env, out, 0, (jsize)len, (jbyte*)result);
done:
    free(result);
    tinyasr_file_free(file);
    tinyasr_free(model);
    return out;
}
