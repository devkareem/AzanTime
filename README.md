# AzanTime

An Arabic Google TV app that plays the azan and the dua after it at each prayer time, and Surah Al-Kahf every Friday, over whatever the TV is doing.

Status: a test app proves the azan can interrupt and wake the TV. Results are in [docs/tv-findings.md](docs/tv-findings.md).

- Screen design: https://claude.ai/artifact/PbYoqbmchD19yRLaUGhrRP (private to the owner)
- Plan: [proposal](openspec/changes/build-azan-tv-app/proposal.md), [technical design](openspec/changes/build-azan-tv-app/design.md), [tasks](openspec/changes/build-azan-tv-app/tasks.md), [specs](openspec/changes/build-azan-tv-app/specs)

OpenSpec needs Node 22 or newer:

    nvm use
    npx @fission-ai/openspec@2.4.1 validate build-azan-tv-app --strict

Build and install on the TV (needs Java 17 and the Android SDK):

    ./gradlew assembleDebug
    scripts/install-tv.sh <TV address>

`testplayer` is a development tool that stands in for a video app on the emulator.
