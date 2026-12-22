use crate::astronomy::calculate_prayer_times;
use crate::qibla::calculate_qibla;
use crate::scheduler::next_prayer_event;
use crate::validation::GeoDateInput;
use jni::objects::JClass;
use jni::sys::{jdouble, jint, jstring};
use jni::JNIEnv;
use serde::Serialize;

#[derive(Serialize)]
struct ErrorPayload {
    error: String,
}

fn to_jstring(env: &JNIEnv<'_>, payload: String) -> jstring {
    match env.new_string(payload) {
        Ok(s) => s.into_raw(),
        Err(_) => std::ptr::null_mut(),
    }
}

fn error_json(msg: impl ToString) -> String {
    serde_json::to_string(&ErrorPayload {
        error: msg.to_string(),
    })
    .unwrap_or_else(|_| "{\"error\":\"serialization_failed\"}".to_string())
}

#[no_mangle]
pub extern "system" fn Java_io_github_baynobu_salahlite_core_SalahCoreBridge_nativeCalculatePrayerTimes(
    env: JNIEnv<'_>,
    _class: JClass<'_>,
    latitude: jdouble,
    longitude: jdouble,
    year: jint,
    month: jint,
    day: jint,
    timezone_hours: jdouble,
) -> jstring {
    let input = GeoDateInput {
        latitude,
        longitude,
        year,
        month: month.max(0) as u32,
        day: day.max(0) as u32,
        timezone_hours,
    };

    let json = match calculate_prayer_times(&input) {
        Ok(times) => serde_json::to_string(&times).unwrap_or_else(|e| error_json(e)),
        Err(err) => error_json(err),
    };
    to_jstring(&env, json)
}

#[no_mangle]
pub extern "system" fn Java_io_github_baynobu_salahlite_core_SalahCoreBridge_nativeCalculateQibla(
    env: JNIEnv<'_>,
    _class: JClass<'_>,
    latitude: jdouble,
    longitude: jdouble,
) -> jstring {
    let json = match calculate_qibla(latitude, longitude) {
        Ok(info) => serde_json::to_string(&info).unwrap_or_else(|e| error_json(e)),
        Err(err) => error_json(err),
    };
    to_jstring(&env, json)
}

#[no_mangle]
pub extern "system" fn Java_io_github_baynobu_salahlite_core_SalahCoreBridge_nativeNextPrayer(
    env: JNIEnv<'_>,
    _class: JClass<'_>,
    latitude: jdouble,
    longitude: jdouble,
    year: jint,
    month: jint,
    day: jint,
    timezone_hours: jdouble,
    current_minutes_of_day: jint,
) -> jstring {
    let input = GeoDateInput {
        latitude,
        longitude,
        year,
        month: month.max(0) as u32,
        day: day.max(0) as u32,
        timezone_hours,
    };

    let json = match calculate_prayer_times(&input)
        .and_then(|times| next_prayer_event(&times, current_minutes_of_day.max(0) as u32))
    {
        Ok(event) => serde_json::to_string(&event).unwrap_or_else(|e| error_json(e)),
        Err(err) => error_json(err),
    };
    to_jstring(&env, json)
}
