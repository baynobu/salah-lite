#![forbid(unsafe_code)]

use serde::Serialize;
use std::fmt;

#[derive(Debug, Clone, Copy, PartialEq)]
pub struct GeoDateInput {
    pub latitude: f64,
    pub longitude: f64,
    pub year: i32,
    pub month: u32,
    pub day: u32,
    pub timezone_hours: f64,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize)]
pub enum ValidationError {
    NonFiniteCoordinate,
    InvalidLatitude,
    InvalidLongitude,
    InvalidTimezone,
    InvalidYear,
    InvalidMonth,
    InvalidDay,
    InvalidTimeOfDay,
}

impl fmt::Display for ValidationError {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        let msg = match self {
            Self::NonFiniteCoordinate => "coordinates must be finite numbers",
            Self::InvalidLatitude => "latitude must be between -90 and 90",
            Self::InvalidLongitude => "longitude must be between -180 and 180",
            Self::InvalidTimezone => "timezone offset must be between -12 and +14 hours",
            Self::InvalidYear => "year must be between 1970 and 2100",
            Self::InvalidMonth => "month must be between 1 and 12",
            Self::InvalidDay => "day is out of range for the given month and year",
            Self::InvalidTimeOfDay => "current minutes must be between 0 and 1439",
        };
        f.write_str(msg)
    }
}

impl std::error::Error for ValidationError {}

pub fn validate_coordinates(latitude: f64, longitude: f64) -> Result<(), ValidationError> {
    if !latitude.is_finite() || !longitude.is_finite() {
        return Err(ValidationError::NonFiniteCoordinate);
    }
    if !(-90.0..=90.0).contains(&latitude) {
        return Err(ValidationError::InvalidLatitude);
    }
    if !(-180.0..=180.0).contains(&longitude) {
        return Err(ValidationError::InvalidLongitude);
    }
    Ok(())
}

pub fn validate_timezone(timezone_hours: f64) -> Result<(), ValidationError> {
    if !timezone_hours.is_finite() || !(-12.0..=14.0).contains(&timezone_hours) {
        return Err(ValidationError::InvalidTimezone);
    }
    Ok(())
}

pub fn is_leap_year(year: i32) -> bool {
    (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
}

pub fn days_in_month(year: i32, month: u32) -> Option<u32> {
    let days = match month {
        1 | 3 | 5 | 7 | 8 | 10 | 12 => 31,
        4 | 6 | 9 | 11 => 30,
        2 => {
            if is_leap_year(year) {
                29
            } else {
                28
            }
        }
        _ => return None,
    };
    Some(days)
}

pub fn validate_date(year: i32, month: u32, day: u32) -> Result<(), ValidationError> {
    if !(1970..=2100).contains(&year) {
        return Err(ValidationError::InvalidYear);
    }
    let Some(max_day) = days_in_month(year, month) else {
        return Err(ValidationError::InvalidMonth);
    };
    if day == 0 || day > max_day {
        return Err(ValidationError::InvalidDay);
    }
    Ok(())
}

pub fn validate_geo_date(input: &GeoDateInput) -> Result<(), ValidationError> {
    validate_coordinates(input.latitude, input.longitude)?;
    validate_timezone(input.timezone_hours)?;
    validate_date(input.year, input.month, input.day)?;
    Ok(())
}
