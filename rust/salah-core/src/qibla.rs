#![forbid(unsafe_code)]

use crate::validation::{validate_coordinates, ValidationError};
use serde::Serialize;

pub const KAABA_LAT_DEG: f64 = 21.422487;
pub const KAABA_LON_DEG: f64 = 39.826206;
const EARTH_RADIUS_KM: f64 = 6371.0088;

#[derive(Debug, Clone, Copy, PartialEq, Serialize)]
pub struct QiblaInfo {
    /// Forward azimuth clockwise from true North in [0.0, 360.0).
    pub bearing_degrees: f64,
    /// Great-circle distance to the Ka'bah in kilometers.
    pub distance_km: f64,
}

pub fn calculate_qibla(latitude: f64, longitude: f64) -> Result<QiblaInfo, ValidationError> {
    validate_coordinates(latitude, longitude)?;

    let lat1 = latitude.to_radians();
    let lon1 = longitude.to_radians();
    let lat2 = KAABA_LAT_DEG.to_radians();
    let lon2 = KAABA_LON_DEG.to_radians();
    let d_lon = lon2 - lon1;

    // Great-circle initial bearing
    let y = d_lon.sin();
    let x = lat1.cos() * lat2.tan() - lat1.sin() * d_lon.cos();
    let mut bearing = y.atan2(x).to_degrees();
    bearing = (bearing + 360.0) % 360.0;

    // Haversine distance
    let d_lat = lat2 - lat1;
    let a = (d_lat / 2.0).sin().powi(2) + lat1.cos() * lat2.cos() * (d_lon / 2.0).sin().powi(2);
    let c = 2.0
        * a.clamp(0.0, 1.0)
            .sqrt()
            .atan2((1.0 - a).clamp(0.0, 1.0).sqrt());
    let distance_km = EARTH_RADIUS_KM * c;

    Ok(QiblaInfo {
        bearing_degrees: (bearing * 100.0).round() / 100.0,
        distance_km: (distance_km * 10.0).round() / 10.0,
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn jakarta_qibla_bearing_matches_west_northwest() {
        let info = calculate_qibla(-6.2088, 106.8456).ok();
        assert!(info.is_some());
        if let Some(q) = info {
            // Jakarta to Makkah is ~295.15°, distance ~7920 km
            assert!((294.5..=295.8).contains(&q.bearing_degrees));
            assert!((7880.0..=7960.0).contains(&q.distance_km));
        }
    }

    #[test]
    fn makkah_distance_is_near_zero() {
        let info = calculate_qibla(KAABA_LAT_DEG, KAABA_LON_DEG).ok();
        assert!(info.is_some());
        if let Some(q) = info {
            assert!(q.distance_km < 0.1);
        }
    }
}
