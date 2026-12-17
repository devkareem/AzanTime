# Spec Delta

## Purpose

Lets the household listen to live radio on the TV, with Quran channels first and stations from around the world alongside, without ever missing an azan.

## ADDED Requirements

### Requirement: Quran channels are listed
The system SHALL list live Quran channels, including national Quran stations and channels for individual reciters.

#### Scenario: Playing a Quran channel
- **WHEN** the viewer selects a Quran channel
- **THEN** its live broadcast starts and its name is shown

### Requirement: Any station can be found
The system SHALL let the viewer browse stations worldwide by country and search them by name.

#### Scenario: Search by name
- **WHEN** the viewer searches for part of a station's name
- **THEN** matching stations that are currently broadcasting are listed and can be played

### Requirement: A station can be added by address
The system SHALL let the viewer add a station that is not listed by entering its stream address.

#### Scenario: Unlisted station
- **WHEN** the viewer enters a working stream address and a name
- **THEN** the station plays and is kept in favourites

### Requirement: Favourites are kept
The system SHALL let the viewer mark stations as favourites and keep them across restarts.

#### Scenario: Favourite added
- **WHEN** the viewer marks a station as a favourite
- **THEN** it appears under favourites, including after a restart

### Requirement: Azan and Al-Kahf take priority over radio
The system SHALL stop the radio for an azan, its dua, or the Friday recitation, and SHALL return to the same station afterwards.

#### Scenario: Azan during radio
- **WHEN** a prayer begins while a station is playing
- **THEN** the station stops, the azan and dua play, and the station then returns live

### Requirement: Radio plays while the app is open
The system SHALL play radio while its own screens are showing and SHALL stop it when the viewer opens another app.

#### Scenario: Another app opened
- **WHEN** the viewer leaves for another app
- **THEN** the radio stops

### Requirement: A failing station is explained
The system SHALL try to reconnect when a station drops and SHALL say when it is not broadcasting.

#### Scenario: Station offline
- **WHEN** a station cannot be reached after several attempts
- **THEN** the screen says it is unavailable and the channel list stays usable
