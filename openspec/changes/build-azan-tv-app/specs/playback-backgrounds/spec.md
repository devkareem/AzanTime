# Spec Delta

## Purpose

Gives the azan, dua, Quran and radio screens calm full-screen photographs that change while the sound plays, without making the words harder to read.

## ADDED Requirements

### Requirement: Photos change during playback
The system SHALL show full-screen photos that blend from one to the next at the chosen interval while an azan, dua, recitation or radio station plays.

#### Scenario: During an azan
- **WHEN** an azan plays for three minutes with the default interval of 30 seconds
- **THEN** several photos are shown, each blending into the next without a black gap

#### Scenario: Next session
- **WHEN** another azan plays later
- **THEN** it does not start with the photo that opened the previous one

### Requirement: The viewer chooses the kind of background
The system SHALL offer mosques, nature, or a plain colour, chosen separately for the azan with its dua and for Quran with radio.

#### Scenario: Plain colour
- **WHEN** the viewer chooses the plain colour for the azan
- **THEN** no photos appear during the azan or dua

### Requirement: Text stays readable over photos
The system SHALL keep all text over photos at a contrast of at least 4.5 to 1.

#### Scenario: Bright photo
- **WHEN** a bright photo is showing
- **THEN** it is darkened enough for the text to meet that contrast

### Requirement: Photos work offline in little space
The system SHALL carry its photos within the app, using no more than 10 MB.

#### Scenario: No internet
- **WHEN** an azan plays without an internet connection
- **THEN** the photos still appear and change

### Requirement: Photographers are credited
The system SHALL show the photographer and licence of every photo that requires it.

#### Scenario: Viewing credits
- **WHEN** the viewer opens the photo credits from the backgrounds settings
- **THEN** each photo's author and licence are listed
