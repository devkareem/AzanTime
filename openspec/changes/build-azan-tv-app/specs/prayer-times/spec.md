# Spec Delta

## Purpose

Determines when each of the five daily prayers begins at the viewer's location, so that everything else in the app happens at the right moment.

## ADDED Requirements

### Requirement: Times are calculated on the TV
The system SHALL calculate Fajr, sunrise, Dhuhr, Asr, Maghrib and Isha for the chosen place without an internet connection.

#### Scenario: No internet
- **WHEN** the TV has no internet connection and a place has been chosen
- **THEN** today's and tomorrow's times are shown and azans still play

### Requirement: Location is found automatically
The system SHALL find its own approximate location at first run from its internet connection, and SHALL show the result for confirmation.

#### Scenario: First run
- **WHEN** the app is opened for the first time with internet access
- **THEN** it shows the city it found, today's prayer times for it, and choices to accept or change it

#### Scenario: Location cannot be found
- **WHEN** the lookup still gives no location after several attempts
- **THEN** the app asks the viewer to choose a city

### Requirement: Location is looked up only when needed
The system SHALL keep the accepted location and SHALL look it up again only when the viewer asks or the TV's time zone changes, so that a VPN or provider change does not move prayer times.

#### Scenario: Internet provider change
- **WHEN** the internet connection later appears to be in another city
- **THEN** the prayer times stay with the accepted location

### Requirement: The viewer can set the location
The system SHALL let the viewer choose a city from a built-in list or enter coordinates in place of the automatic result.

#### Scenario: City changed
- **WHEN** the viewer selects a different city
- **THEN** the displayed times and all upcoming azans use that city

### Requirement: The viewer chooses the calculation method
The system SHALL offer the recognised calculation methods and both Asr opinions, and SHALL preselect the method customary in the chosen city's country.

#### Scenario: Method suggested from the city
- **WHEN** the location is in the United States
- **THEN** the North America (ISNA) method is preselected and can be changed

### Requirement: Times can be corrected per prayer
The system SHALL let the viewer shift each prayer by up to 30 minutes either way to match the local mosque.

#### Scenario: Shifted prayer
- **WHEN** Isha is shifted by +5 minutes
- **THEN** Isha is displayed and announced five minutes later than calculated

### Requirement: Times follow clock changes
The system SHALL recalculate and reschedule when the date, time or time zone of the TV changes.

#### Scenario: Daylight saving
- **WHEN** the TV's clock moves for daylight saving
- **THEN** the next azan plays at the correct local time
