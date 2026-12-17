# Spec Delta

## Purpose

Shows whether the TV will allow azans to run on time and lets the owner prove it, because TV makers restrict background apps in ways an app cannot always detect.

## ADDED Requirements

### Requirement: Permissions are shown plainly
The system SHALL list each permission it needs, whether it is in place, and how to fix it on a TCL TV.

#### Scenario: Missing permission
- **WHEN** the app is not allowed to appear over other apps
- **THEN** readiness marks it as missing and shows the steps to allow it, saying so when it can only be done from a computer

#### Scenario: State cannot be read
- **WHEN** the TV does not let the app read the auto-start state
- **THEN** readiness says it is unconfirmed rather than reporting it as working

### Requirement: The owner can run a real test
The system SHALL offer a test azan one minute later that uses exactly the same path as a real one.

#### Scenario: Standby test
- **WHEN** the owner starts the test and switches the TV off with the remote
- **THEN** the TV wakes and plays the azan after one minute, and readiness records the success

### Requirement: Recent results are recorded
The system SHALL record whether each recent azan played on time, was late, was stopped or was missed.

#### Scenario: Missed azan
- **WHEN** an azan did not play because the TV blocked the app
- **THEN** readiness and the home screen show that it was missed

### Requirement: Notifications are never read
The system SHALL use notification access only to stay running, and SHALL NOT receive or store any notification.

#### Scenario: Another app notifies
- **WHEN** another app posts a notification on the TV
- **THEN** none of its content reaches this app

### Requirement: No data leaves the TV
The system SHALL keep settings and history on the TV, with no accounts or analytics.

#### Scenario: Network use
- **WHEN** the app runs normally
- **THEN** its only network use is the location lookup, streaming recitations, voices and radio, looking up radio stations, and fetching the chosen azan and dua
