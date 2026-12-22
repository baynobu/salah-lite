#![forbid(unsafe_code)]

use crate::astronomy::{format_minutes_hhmm, PrayerTimes};
use crate::validation::ValidationError;
use serde::Serialize;

pub const REMINDER_LEAD_MINUTES: u32 = 15;

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize)]
pub enum PrayerName {
    Subuh,
    Dzuhur,
    Ashar,
    Maghrib,
    Isya,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize)]
pub struct NextPrayerEvent {
    pub name: PrayerName,
    pub time_hhmm: String,
    pub prayer_minutes_of_day: u32,
    pub minutes_until_prayer: u32,
    pub reminder_lead_minutes: u32,
    pub is_tomorrow: bool,
}

pub fn next_prayer_event(
    times: &PrayerTimes,
    current_minutes_of_day: u32,
) -> Result<NextPrayerEvent, ValidationError> {
    if current_minutes_of_day >= 1440 {
        return Err(ValidationError::InvalidTimeOfDay);
    }

    let schedule = [
        (PrayerName::Subuh, times.fajr_minutes),
        (PrayerName::Dzuhur, times.dhuhr_minutes),
        (PrayerName::Ashar, times.asr_minutes),
        (PrayerName::Maghrib, times.maghrib_minutes),
        (PrayerName::Isya, times.isha_minutes),
    ];

    for (name, mins) in schedule {
        if mins > current_minutes_of_day {
            return Ok(NextPrayerEvent {
                name,
                time_hhmm: format_minutes_hhmm(mins),
                prayer_minutes_of_day: mins,
                minutes_until_prayer: mins - current_minutes_of_day,
                reminder_lead_minutes: REMINDER_LEAD_MINUTES,
                is_tomorrow: false,
            });
        }
    }

    let fajr = times.fajr_minutes;
    let until_tomorrow = (1440 - current_minutes_of_day) + fajr;
    Ok(NextPrayerEvent {
        name: PrayerName::Subuh,
        time_hhmm: format_minutes_hhmm(fajr),
        prayer_minutes_of_day: fajr,
        minutes_until_prayer: until_tomorrow,
        reminder_lead_minutes: REMINDER_LEAD_MINUTES,
        is_tomorrow: true,
    })
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::astronomy::calculate_prayer_times;
    use crate::validation::GeoDateInput;

    #[test]
    fn rolls_over_to_tomorrow_subuh_after_isha() {
        let input = GeoDateInput {
            latitude: -6.2088,
            longitude: 106.8456,
            year: 2026,
            month: 6,
            day: 15,
            timezone_hours: 7.0,
        };
        if let Ok(times) = calculate_prayer_times(&input) {
            let next = next_prayer_event(&times, 23 * 60 + 30).ok();
            assert!(next.is_some());
            if let Some(ev) = next {
                assert_eq!(ev.name, PrayerName::Subuh);
                assert!(ev.is_tomorrow);
                assert_eq!(ev.reminder_lead_minutes, 15);
            }
        }
    }
}
