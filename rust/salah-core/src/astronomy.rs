#![forbid(unsafe_code)]

use crate::validation::{validate_geo_date, GeoDateInput, ValidationError};
use serde::Serialize;

/// Standar Kemenag RI:
/// - Subuh (Fajr): -20.0°
/// - Terbit (Sunrise): -0.833°
/// - Maghrib: -0.833°
/// - Isya (Isha): -18.0°
/// - Ashar: Syafi'i (shadow factor 1.0)
/// - Ihtiyati: +2 menit (Terbit -2 menit)
const FAJR_ANGLE_DEG: f64 = -20.0;
const SUNRISE_ANGLE_DEG: f64 = -0.833;
const ISHA_ANGLE_DEG: f64 = -18.0;
const IHTIYATI_MINUTES: f64 = 2.0;

#[derive(Debug, Clone, PartialEq, Eq, Serialize)]
pub struct PrayerTimes {
    pub fajr_minutes: u32,
    pub sunrise_minutes: u32,
    pub dhuhr_minutes: u32,
    pub asr_minutes: u32,
    pub maghrib_minutes: u32,
    pub isha_minutes: u32,
    pub fajr: String,
    pub sunrise: String,
    pub dhuhr: String,
    pub asr: String,
    pub maghrib: String,
    pub isha: String,
}

fn julian_date(year: i32, month: u32, day: u32) -> f64 {
    let (y, m) = if month <= 2 {
        (year - 1, month + 12)
    } else {
        (year, month)
    };
    let a = (y as f64 / 100.0).floor();
    let b = 2.0 - a + (a / 4.0).floor();
    (365.25 * (y as f64 + 4716.0)).floor()
        + (30.6001 * (m as f64 + 1.0)).floor()
        + day as f64
        + b
        - 1524.5
}

fn fix_angle(angle: f64) -> f64 {
    let mut a = angle % 360.0;
    if a < 0.0 {
        a += 360.0;
    }
    a
}

fn fix_hour(hour: f64) -> f64 {
    let mut h = hour % 24.0;
    if h < 0.0 {
        h += 24.0;
    }
    h
}

/// Returns (declination_deg, equation_of_time_hours).
fn sun_position(jd: f64) -> (f64, f64) {
    let d = jd - 2451545.0;
    let g = fix_angle(357.529 + 0.98560028 * d).to_radians();
    let q = fix_angle(280.459 + 0.98564736 * d);
    let l = fix_angle(q + 1.915 * g.sin() + 0.020 * (2.0 * g).sin()).to_radians();
    let e = (23.439 - 0.00000036 * d).to_radians();

    let ra_hours = (e.cos() * l.sin()).atan2(l.cos()).to_degrees() / 15.0;
    let decl_deg = (e.sin() * l.sin()).asin().to_degrees();
    let eq_time = q / 15.0 - fix_hour(ra_hours);
    (decl_deg, eq_time)
}

fn hour_angle_hours(lat_deg: f64, decl_deg: f64, altitude_deg: f64) -> Option<f64> {
    let lat = lat_deg.to_radians();
    let decl = decl_deg.to_radians();
    let alt = altitude_deg.to_radians();
    let denom = lat.cos() * decl.cos();
    if denom.abs() < 1e-12 {
        return None;
    }
    let cos_h = (alt.sin() - lat.sin() * decl.sin()) / denom;
    if !(-1.0..=1.0).contains(&cos_h) {
        return None;
    }
    Some(cos_h.acos().to_degrees() / 15.0)
}

fn asr_altitude_deg(lat_deg: f64, decl_deg: f64, shadow_factor: f64) -> f64 {
    let lat_rad = lat_deg.to_radians();
    let decl_rad = decl_deg.to_radians();
    let diff = (lat_rad - decl_rad).abs();
    (1.0 / (shadow_factor + diff.tan())).atan().to_degrees()
}

fn round_to_minutes(hours: f64) -> u32 {
    let total_minutes = (fix_hour(hours) * 60.0).round() as i64;
    total_minutes.rem_euclid(1440) as u32
}

pub fn format_minutes_hhmm(minutes: u32) -> String {
    let m = minutes % 1440;
    format!("{:02}:{:02}", m / 60, m % 60)
}

pub fn calculate_prayer_times(input: &GeoDateInput) -> Result<PrayerTimes, ValidationError> {
    validate_geo_date(input)?;

    let jd = julian_date(input.year, input.month, input.day) - input.longitude / (15.0 * 24.0);
    let (decl_noon, eqt_noon) = sun_position(jd + 0.5);
    let transit = 12.0 + input.timezone_hours - input.longitude / 15.0 - eqt_noon;

    let iht_hours = IHTIYATI_MINUTES / 60.0;

    let fajr_h = hour_angle_hours(input.latitude, decl_noon, FAJR_ANGLE_DEG)
        .map(|h| transit - h + iht_hours)
        .unwrap_or(transit - 6.0);

    let sunrise_h = hour_angle_hours(input.latitude, decl_noon, SUNRISE_ANGLE_DEG)
        .map(|h| transit - h - iht_hours)
        .unwrap_or(transit - 6.0);

    let dhuhr_h = transit + iht_hours;

    let asr_alt = asr_altitude_deg(input.latitude, decl_noon, 1.0);
    let asr_h = hour_angle_hours(input.latitude, decl_noon, asr_alt)
        .map(|h| transit + h + iht_hours)
        .unwrap_or(transit + 3.5);

    let maghrib_h = hour_angle_hours(input.latitude, decl_noon, SUNRISE_ANGLE_DEG)
        .map(|h| transit + h + iht_hours)
        .unwrap_or(transit + 6.0);

    let isha_h = hour_angle_hours(input.latitude, decl_noon, ISHA_ANGLE_DEG)
        .map(|h| transit + h + iht_hours)
        .unwrap_or(transit + 7.2);

    let fajr_minutes = round_to_minutes(fajr_h);
    let sunrise_minutes = round_to_minutes(sunrise_h);
    let dhuhr_minutes = round_to_minutes(dhuhr_h);
    let asr_minutes = round_to_minutes(asr_h);
    let maghrib_minutes = round_to_minutes(maghrib_h);
    let isha_minutes = round_to_minutes(isha_h);

    Ok(PrayerTimes {
        fajr_minutes,
        sunrise_minutes,
        dhuhr_minutes,
        asr_minutes,
        maghrib_minutes,
        isha_minutes,
        fajr: format_minutes_hhmm(fajr_minutes),
        sunrise: format_minutes_hhmm(sunrise_minutes),
        dhuhr: format_minutes_hhmm(dhuhr_minutes),
        asr: format_minutes_hhmm(asr_minutes),
        maghrib: format_minutes_hhmm(maghrib_minutes),
        isha: format_minutes_hhmm(isha_minutes),
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn jakarta_prayer_times_are_ordered_and_reasonable() {
        let input = GeoDateInput {
            latitude: -6.2088,
            longitude: 106.8456,
            year: 2026,
            month: 6,
            day: 15,
            timezone_hours: 7.0,
        };
        let times = calculate_prayer_times(&input).ok();
        assert!(times.is_some());
        if let Some(t) = times {
            assert!(t.fajr_minutes < t.sunrise_minutes);
            assert!(t.sunrise_minutes < t.dhuhr_minutes);
            assert!(t.dhuhr_minutes < t.asr_minutes);
            assert!(t.asr_minutes < t.maghrib_minutes);
            assert!(t.maghrib_minutes < t.isha_minutes);
            // Jakarta mid-June ranges (loose bounds for astronomical verification)
            assert!((260..=305).contains(&t.fajr_minutes));
            assert!((700..=735).contains(&t.dhuhr_minutes));
            assert!((1050..=1090).contains(&t.maghrib_minutes));
        }
    }

    #[test]
    fn rejects_invalid_coordinates_and_dates() {
        let bad_lat = GeoDateInput {
            latitude: 95.0,
            longitude: 106.8,
            year: 2026,
            month: 1,
            day: 1,
            timezone_hours: 7.0,
        };
        assert_eq!(
            calculate_prayer_times(&bad_lat).err(),
            Some(ValidationError::InvalidLatitude)
        );

        let nan_lon = GeoDateInput {
            latitude: -6.2,
            longitude: f64::NAN,
            year: 2026,
            month: 1,
            day: 1,
            timezone_hours: 7.0,
        };
        assert_eq!(
            calculate_prayer_times(&nan_lon).err(),
            Some(ValidationError::NonFiniteCoordinate)
        );

        let bad_feb = GeoDateInput {
            latitude: -6.2,
            longitude: 106.8,
            year: 2026,
            month: 2,
            day: 29,
            timezone_hours: 7.0,
        };
        assert_eq!(
            calculate_prayer_times(&bad_feb).err(),
            Some(ValidationError::InvalidDay)
        );
    }
}
