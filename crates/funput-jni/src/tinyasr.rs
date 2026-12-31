//! TinyASR offline Vietnamese speech recognition (Giang Key, 2026-12-31).
//!
//! Wraps dkaraush/tinyasr (Apache-2.0): streaming partial text plus a
//! full-context re-decode, punctuation/capitalisation and Silero VAD built
//! in. The model files ship inside the APK and are extracted by Kotlin to
//! app-private storage; nothing here touches the network.
//!
//! Events cross JNI as one string, one event per line:
//! `P\t<open+tail words>` partial, `C\t<words>` committed append,
//! `R\t<words>` replace everything. Kotlin owns accumulation.

use std::path::Path;
use std::sync::OnceLock;

use jni::EnvUnowned;
use jni::objects::{JByteArray, JString};
use jni::sys::{jboolean, jlong};
use tinyasr::{Event, Models, Options, Session, Word};

use crate::abi::{JavaObject, neutral, safe, string_result};

static MODELS: OnceLock<Models> = OnceLock::new();

fn words_text(words: &[Word]) -> String {
    let mut out = String::new();
    for word in words {
        if !out.is_empty() && !word.join {
            out.push(' ');
        }
        out.push_str(&word.text);
    }
    out
}

fn encode(events: Vec<Event>) -> String {
    let mut lines = Vec::new();
    for event in events {
        match event {
            Event::Commit(words) => lines.push(format!("C\t{}", words_text(&words))),
            Event::Replace(words) => lines.push(format!("R\t{}", words_text(&words))),
            Event::Partial { open, tail } => {
                let mut all = open;
                all.extend(tail);
                lines.push(format!("P\t{}", words_text(&all)));
            }
            Event::Eou { .. } => {}
        }
    }
    lines.join("\n")
}

/// Load the recognizer + VAD model files once. Returns false on any failure;
/// Kotlin then falls back to the platform recognizer.
#[unsafe(no_mangle)]
pub extern "system" fn Java_app_funput_funput_ime_speech_tinyasr_TinyAsrNative_nativeLoad(
    mut env: EnvUnowned<'_>,
    _this: JavaObject<'_>,
    asr_path: JString<'_>,
    vad_path: JString<'_>,
) -> jboolean {
    safe(false, || {
        if MODELS.get().is_some() {
            return true;
        }
        let asr = neutral(env.with_env(|env| asr_path.try_to_string(env)).into_outcome());
        let vad = neutral(env.with_env(|env| vad_path.try_to_string(env)).into_outcome());
        if asr.is_empty() || vad.is_empty() {
            return false;
        }
        match Models::load_file(Path::new(&asr), Path::new(&vad)) {
            Ok(mut models) => {
                models.set_threads(4);
                let _ = MODELS.set(models);
                MODELS.get().is_some()
            }
            Err(_) => false,
        }
    })
}

/// Start a recognition session for one language code ("vi"). 0 on failure.
#[unsafe(no_mangle)]
pub extern "system" fn Java_app_funput_funput_ime_speech_tinyasr_TinyAsrNative_nativeSessionNew(
    mut env: EnvUnowned<'_>,
    _this: JavaObject<'_>,
    lang: JString<'_>,
) -> jlong {
    safe(0, || {
        let Some(models) = MODELS.get() else { return 0 };
        let lang = neutral(env.with_env(|env| lang.try_to_string(env)).into_outcome());
        // SAFETY: MODELS lives for the process lifetime, so the session's
        // borrow of it is effectively 'static.
        let models: &'static Models = unsafe { &*(models as *const Models) };
        match Session::new(models, &lang, Options::default()) {
            Ok(session) => Box::into_raw(Box::new(session)) as jlong,
            Err(_) => 0,
        }
    })
}

/// Push 16 kHz mono PCM16 little-endian audio; returns encoded events.
#[unsafe(no_mangle)]
pub extern "system" fn Java_app_funput_funput_ime_speech_tinyasr_TinyAsrNative_nativePush<'a>(
    mut env: EnvUnowned<'a>,
    _this: JavaObject<'a>,
    handle: jlong,
    pcm16: JByteArray<'a>,
) -> JString<'a> {
    let bytes: Vec<i8> = neutral(
        env.with_env(|env| {
            // SAFETY: the array is a valid JNI local ref for this call and
            // the elements are copied out before the guard releases them.
            unsafe { pcm16.get_elements(env, jni::objects::ReleaseMode::NoCopyBack) }
                .map(|elements| elements.to_vec())
        })
        .into_outcome(),
    );
    let samples: Vec<f32> = bytes
        .chunks_exact(2)
        .map(|pair| i16::from_le_bytes([pair[0] as u8, pair[1] as u8]) as f32 / 32768.0)
        .collect();
    string_result(env, || {
        if handle == 0 {
            return String::new();
        }
        // SAFETY: handle comes from nativeSessionNew and Kotlin frees it once.
        let session = unsafe { &mut *(handle as *mut Session<'static>) };
        encode(session.push(&samples))
    })
}

/// Finish the session: flush remaining audio, return encoded final events.
#[unsafe(no_mangle)]
pub extern "system" fn Java_app_funput_funput_ime_speech_tinyasr_TinyAsrNative_nativeFinish<'a>(
    env: EnvUnowned<'a>,
    _this: JavaObject<'a>,
    handle: jlong,
) -> JString<'a> {
    string_result(env, || {
        if handle == 0 {
            return String::new();
        }
        // SAFETY: handle comes from nativeSessionNew and Kotlin frees it once.
        let session = unsafe { &mut *(handle as *mut Session<'static>) };
        encode(session.finish())
    })
}

/// Free a session handle from nativeSessionNew.
#[unsafe(no_mangle)]
pub extern "system" fn Java_app_funput_funput_ime_speech_tinyasr_TinyAsrNative_nativeFree(
    _env: EnvUnowned<'_>,
    _this: JavaObject<'_>,
    handle: jlong,
) {
    safe((), || {
        if handle != 0 {
            // SAFETY: handle comes from nativeSessionNew and is freed once.
            drop(unsafe { Box::from_raw(handle as *mut Session<'static>) });
        }
    });
}
