//! JNI layer between com.voicex.app.engine.TinyAsrNative and tinyasr. Thin by design: policy lives in Kotlin (AsrEngine).
//! Errors and panics become a Java RuntimeException.

use std::panic::{AssertUnwindSafe, catch_unwind};
use std::sync::atomic::{AtomicBool, Ordering};

use jni::JNIEnv;
use jni::objects::{JByteArray, JFloatArray, JObject, JString};
use jni::sys::{jint, jlong, jstring};

struct Engine {
    models: tinyasr::Models,
    abort: AtomicBool,
}

fn guard<T>(env: &mut JNIEnv, fallback: T, body: impl FnOnce(&mut JNIEnv) -> Result<T, String>) -> T {
    let msg = match catch_unwind(AssertUnwindSafe(|| body(env))) {
        Ok(Ok(v)) => return v,
        Ok(Err(e)) => e,
        Err(_) => "TinyASR stopped unexpectedly".to_string(),
    };
    // a pending exception (e.g. out of memory while copying an array) already says what went wrong
    if !env.exception_check().unwrap_or(false) {
        let _ = env.throw_new("java/lang/RuntimeException", msg);
    }
    fallback
}

/// Loads a recognizer (.tzf, uncompressed) and Silero VAD (ONNX) from bytes. Returns the handle.
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_voicex_app_engine_TinyAsrNative_nativeOpen<'l>(
    mut env: JNIEnv<'l>, _this: JObject<'l>, asr: JByteArray<'l>, vad: JByteArray<'l>, threads: jint,
) -> jlong {
    guard(&mut env, 0, |env| {
        let asr = env.convert_byte_array(&asr).map_err(|e| e.to_string())?;
        let vad = env.convert_byte_array(&vad).map_err(|e| e.to_string())?;
        let mut models = tinyasr::Models::load(tinyasr::Files { asr: &asr, vad: &vad })?;
        models.set_threads(threads.max(1) as usize);
        Ok(Box::into_raw(Box::new(Engine { models, abort: AtomicBool::new(false) })) as jlong)
    })
}

/// Transcribes a whole 16 kHz mono recording in one language. Null when aborted.
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_voicex_app_engine_TinyAsrNative_nativeRun<'l>(
    mut env: JNIEnv<'l>, _this: JObject<'l>, handle: jlong, pcm: JFloatArray<'l>, lang: JString<'l>,
) -> jstring {
    guard(&mut env, std::ptr::null_mut(), |env| {
        // SAFETY: Kotlin passes a handle from nativeOpen that it has not closed, on the engine thread
        let e = unsafe { (handle as *const Engine).as_ref() }.ok_or("no model loaded")?;
        e.abort.store(false, Ordering::Relaxed);
        let lang: String = env.get_string(&lang).map_err(|e| e.to_string())?.into();
        let n = env.get_array_length(&pcm).map_err(|e| e.to_string())?;
        let mut x = vec![0f32; n as usize];
        env.get_float_array_region(&pcm, 0, &mut x).map_err(|e| e.to_string())?;

        let mut t = tinyasr::Transcription::new(&e.models, &lang, tinyasr::DEFAULT_BEAM)?;
        t.push(&x);
        t.finish();
        let mut text = String::new();
        loop {
            // checked between pieces, which are at most a few sentences long
            if e.abort.load(Ordering::Relaxed) {
                return Ok(std::ptr::null_mut());
            }
            let Some(words) = t.next() else { break };
            for w in words {
                if !w.join && !text.is_empty() {
                    text.push(' ');
                }
                text.push_str(&w.text);
            }
        }
        Ok(env.new_string(text).map_err(|e| e.to_string())?.into_raw())
    })
}

/// Stops a running nativeRun at its next piece. Callable from any thread.
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_voicex_app_engine_TinyAsrNative_nativeAbort<'l>(_env: JNIEnv<'l>, _this: JObject<'l>, handle: jlong) {
    // SAFETY: see nativeRun
    if let Some(e) = unsafe { (handle as *const Engine).as_ref() } {
        e.abort.store(true, Ordering::Relaxed);
    }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_voicex_app_engine_TinyAsrNative_nativeClose<'l>(_env: JNIEnv<'l>, _this: JObject<'l>, handle: jlong) {
    if handle != 0 {
        // SAFETY: Kotlin closes each handle once, on the engine thread
        drop(unsafe { Box::from_raw(handle as *mut Engine) });
    }
}
