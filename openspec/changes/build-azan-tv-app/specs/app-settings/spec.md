# Spec Delta

## Purpose

Gives the household an Arabic home screen showing the day's prayers and a settings area, both usable from the sofa with a TV remote.

## ADDED Requirements

### Requirement: Interface is Arabic and right to left
The system SHALL present all text in Arabic with a right-to-left layout.

#### Scenario: English TV
- **WHEN** the TV's own language is English
- **THEN** the app is still in Arabic

### Requirement: Numbers use Western digits
The system SHALL show every number in Western digits (0123456789) by default, and SHALL offer Arabic-Indic digits in settings.

#### Scenario: Default digits
- **WHEN** the app is used without changing the digits setting
- **THEN** times, dates, countdowns and percentages appear in Western digits within the Arabic text

### Requirement: Home shows the day
The system SHALL show the five prayer times, the next prayer with the time remaining, the Hijri and Gregorian dates, and the next Al-Kahf recitation.

#### Scenario: After Isha
- **WHEN** Isha has passed
- **THEN** the next prayer shown is tomorrow's Fajr

### Requirement: Everything works with the remote
The system SHALL make every control reachable with the direction keys, with a clearly visible focus position readable from three metres.

#### Scenario: Moving between sections
- **WHEN** the viewer presses the direction keys in settings
- **THEN** the focus moves predictably and every option can be reached

### Requirement: Voices can be previewed
The system SHALL play a short preview when the viewer focuses on an azan voice and presses select.

#### Scenario: Preview a voice
- **WHEN** the viewer selects an azan voice
- **THEN** it becomes the chosen voice and a preview plays until the viewer moves away

### Requirement: Changes apply immediately
The system SHALL save each change at once and use it for the next azan without a save button.

#### Scenario: Prayer switched off
- **WHEN** the viewer switches off Dhuhr and leaves settings
- **THEN** the next Dhuhr is silent, including after a restart
