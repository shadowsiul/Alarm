# Fed Alarm

An Alarm clock that silence alarms on US Federal holidays.
Vibe-coded with Grok and Claude.

## Compatibilty

Android 8 and newer.

## Tested on

- OnePlus 8T
- Samsung Galaxy S20+

## Features

- Create Alarms that can ring on Federal Holidays.

### Personalize:
	- Alarm Sound
	- Snooze Length (5, 10, 15)
	- Auto Turn Off (10, 15)
	- Math Problem for Constant Snoozers



### Language Support

- English
- Spanish
- Chinese

## Backup

App creates "alarms-bk.json" in Downloads.

## Updates

The app looks for a new version once a day. You can also check in Options.

To publish one, change `versionName` in `app/build.gradle.kts` and push to `main`. GitHub builds it and
posts the release. The commit message becomes the release notes.
