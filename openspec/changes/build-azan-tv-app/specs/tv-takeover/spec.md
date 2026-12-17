# Spec Delta

## Purpose

Makes sure the azan or recitation is seen and heard whatever the TV is doing, whether another app is playing, the TV is idle, or it is in standby.

## ADDED Requirements

### Requirement: Playing apps are interrupted
The system SHALL cover the current app with a full-screen display and take over the sound when an azan or recitation begins.

#### Scenario: Video app playing
- **WHEN** a video is playing in another app and an azan begins
- **THEN** the azan screen covers the video and the video's sound stops

#### Scenario: HDMI input in use
- **WHEN** the viewer is watching a device on an HDMI input and an azan begins
- **THEN** the azan screen covers the input and the azan is heard

### Requirement: Idle TV is used
The system SHALL start on time when the TV is on its home screen or showing a screensaver.

#### Scenario: Screensaver showing
- **WHEN** the screensaver is showing and an azan begins
- **THEN** the azan screen replaces the screensaver

### Requirement: Standby TV is woken
The system SHALL turn the screen on from standby for each prayer that is allowed to wake the TV.

#### Scenario: TV in standby
- **WHEN** the TV was switched off with the remote and an azan allowed to wake it begins
- **THEN** the TV turns on and the azan plays

#### Scenario: Picture is slow to appear
- **WHEN** the TV needs a few seconds to light up after being woken
- **THEN** the azan screen is already showing as the picture appears, and the sound begins from the first word once it can be seen

#### Scenario: Waking not allowed
- **WHEN** the TV is in standby and Fajr is not allowed to wake it
- **THEN** the TV stays in standby

### Requirement: The TV is handed back
The system SHALL close its screen when playback ends, returning to what was on screen before, and SHALL let a TV it woke go back to standby.

#### Scenario: Return to an app
- **WHEN** the dua finishes after interrupting another app
- **THEN** that app is on screen again

#### Scenario: Return to standby
- **WHEN** the dua finishes on a TV the app woke and nobody has used the remote
- **THEN** the TV returns to standby within 15 minutes

### Requirement: Schedule survives restarts
The system SHALL restore its schedule after the TV restarts without the viewer opening the app.

#### Scenario: Power cut
- **WHEN** power returns after a cut, the TV finishes starting, and nobody opens the app
- **THEN** the next azan plays on time
