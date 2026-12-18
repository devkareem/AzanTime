# Spec Delta

## Purpose

Plays Surah Al-Kahf automatically once each week within its Friday window, which runs from sunset on Thursday to sunset on Friday.

## ADDED Requirements

### Requirement: Al-Kahf plays every Friday
The system SHALL play the complete surah once in each Friday window, interrupting and waking the TV in the same way as an azan.

#### Scenario: Friday recitation
- **WHEN** the chosen time arrives on Friday
- **THEN** the recitation screen appears and the surah plays from its beginning

#### Scenario: Switched off
- **WHEN** the weekly recitation is switched off
- **THEN** nothing plays at that time

### Requirement: The viewer chooses the time
The system SHALL offer one hour before Dhuhr, one hour after sunrise, and Thursday night after Isha, with one hour before Dhuhr as the default.

#### Scenario: Default time
- **WHEN** Dhuhr on Friday is at 12:17 and the default is kept
- **THEN** the recitation starts at 11:17

### Requirement: The viewer chooses the reciter
The system SHALL offer several reciters of the complete surah.

#### Scenario: Reciter changed
- **WHEN** the viewer selects another reciter
- **THEN** the next recitation uses that reciter

### Requirement: The recitation is streamed
The system SHALL stream the recitation from the internet without keeping a copy on the TV, starting from the first verse.

#### Scenario: Storage unchanged
- **WHEN** a recitation has finished
- **THEN** the TV's free storage is the same as before it started

#### Scenario: Network slow to return after waking
- **WHEN** the TV wakes from standby and its internet connection is not ready yet
- **THEN** the recitation starts by itself once the connection is ready

#### Scenario: Reciter's stream unavailable
- **WHEN** the chosen reciter's stream cannot be reached but the internet works
- **THEN** another reciter's stream plays instead

#### Scenario: Internet down
- **WHEN** the internet stays down for the first 30 minutes
- **THEN** the recitation is skipped, the home screen says why, and the viewer can start it later that Friday

### Requirement: Azan takes priority over the recitation
The system SHALL pause the recitation for an azan and its dua, then continue from the same position.

#### Scenario: Azan during recitation
- **WHEN** a prayer time arrives while the surah is playing
- **THEN** the azan and dua play and the surah then resumes where it paused

### Requirement: The recitation can be controlled
The system SHALL let the viewer pause, resume and end the recitation with the remote.

#### Scenario: Started by hand
- **WHEN** the viewer chooses to play the surah now from settings
- **THEN** it plays at once, whatever the day

#### Scenario: Ended by the viewer
- **WHEN** the viewer ends the recitation
- **THEN** it does not start again by itself until the next Friday window
