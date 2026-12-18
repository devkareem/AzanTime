# Spec Delta

## Purpose

Plays the call to prayer in the viewer's chosen voice, followed by the dua after the azan, and lets anyone in the room stop it with the remote.

## ADDED Requirements

### Requirement: Azan plays at each enabled prayer
The system SHALL start the azan within 10 seconds of the prayer time for every prayer that is switched on.

#### Scenario: Enabled prayer
- **WHEN** Maghrib begins and its azan is switched on
- **THEN** the azan screen appears and the azan is audible within 10 seconds

#### Scenario: Disabled prayer
- **WHEN** Fajr begins and its azan is switched off
- **THEN** nothing appears and nothing plays

### Requirement: Fajr uses its own recording
The system SHALL play a separate Fajr recording, because the Fajr azan contains an additional phrase.

#### Scenario: Fajr azan
- **WHEN** Fajr begins
- **THEN** the recording chosen for Fajr plays rather than the general one

### Requirement: Dua follows the azan
The system SHALL play the dua after the azan and show its full Arabic text, unless the viewer has switched it off.

#### Scenario: Azan finishes
- **WHEN** the azan finishes playing
- **THEN** the dua text appears and its recording plays

#### Scenario: Azan stopped early
- **WHEN** the viewer stops the azan
- **THEN** the dua does not play

### Requirement: The remote stops playback
The system SHALL stop playback immediately when the viewer presses Back or selects the stop button.

#### Scenario: Back pressed
- **WHEN** Back is pressed during the azan
- **THEN** the sound stops and the azan screen closes

### Requirement: Volume is set per prayer and restored
The system SHALL play each prayer at the level chosen for it, or just above the household's current level when none is chosen, and SHALL restore the previous volume and mute state afterwards.

#### Scenario: Quiet household
- **WHEN** the household normally listens at level 5 of 100 and has not changed the azan volume
- **THEN** the azan plays only moderately louder than that level

#### Scenario: TV was muted
- **WHEN** an azan starts while the TV is muted
- **THEN** the azan is audible at its set level and the TV is muted again afterwards

### Requirement: A missed azan is not played late
The system SHALL NOT play an azan more than five minutes after its prayer time.

#### Scenario: TV reconnected to power
- **WHEN** the TV starts up 40 minutes after Asr
- **THEN** the Asr azan is skipped and the next azan is scheduled

### Requirement: Voices are streamed and only the chosen ones are kept
The system SHALL stream azan voices when the viewer browses them, and SHALL keep on the TV only the chosen azan, the chosen Fajr azan and the dua, using no more than 15 MB.

#### Scenario: Voice changed
- **WHEN** the viewer chooses a different azan voice
- **THEN** the new one is kept and the previous one is deleted

### Requirement: The azan does not depend on the internet
The system SHALL play the azan and the dua from the kept copies at prayer time.

#### Scenario: Internet down at prayer time
- **WHEN** a prayer begins while the internet is down or the TV is waking from standby
- **THEN** the chosen azan and the dua still play in full

#### Scenario: Download damaged
- **WHEN** a recording did not download completely
- **THEN** the previous recording stays in use and the viewer is told

### Requirement: Viewers can add their own recordings
The system SHALL let the viewer add an azan recording from a USB drive.

#### Scenario: USB recording
- **WHEN** the viewer picks an audio file from a USB drive
- **THEN** it appears in the voice list and still plays after the drive is removed
