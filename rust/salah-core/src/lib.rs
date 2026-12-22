#![deny(clippy::unwrap_used, clippy::expect_used)]

pub mod astronomy;
pub mod jni_bridge;
pub mod qibla;
pub mod scheduler;
pub mod validation;

pub use astronomy::{calculate_prayer_times, PrayerTimes};
pub use qibla::{calculate_qibla, QiblaInfo};
pub use scheduler::{next_prayer_event, NextPrayerEvent, PrayerName};
pub use validation::{GeoDateInput, ValidationError};
