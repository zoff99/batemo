#!/usr/bin/env bash
#
# Takes a screenshot of the main screen on a running emulator.
#
#     bash tools/ci_screenshot.sh batemo_nightly_main.png
#
# A new emulator has no battery history, so the graph would be empty.
# This script stores sample data first. Do not run it on your own phone,
# because it replaces the battery history of the app.

set -euo pipefail

PACKAGE=app.batemo
APK=app/build/outputs/apk/debug/app-debug.apk
PICTURE="$1"

# Writes 3 days of samples in the format of HistoryText.java, one sample
# every 15 minutes. The newest sample is from now, with a level of 73 %.
create_history()
{
    awk -v now="$1" '
        function add_until(end, step, charging)
        {
            while (level != end)
            {
                level += step
                if ((step > 0 && level > end) || (step < 0 && level < end))
                {
                    level = end
                }
                count++
                sample[count] = sprintf("%.0f,%d", level, charging)
            }
        }

        BEGIN {
            level = 100
            for (day = 1; day <= 3; day++)
            {
                add_until(65, -1.5, 0)
                add_until(35, -0.6, 0)
                add_until(100, 9, 1)
            }
            add_until(73, -1.2, 0)

            for (i = 1; i <= count; i++)
            {
                # The app wants milliseconds, so "000" is added.
                printf "%d000,%s;", now - (count - i) * 900, sample[i]
            }
        }'
}

echo "=== install the app"
adb wait-for-device
adb install -r "$APK"
adb shell am force-stop "$PACKAGE"

echo "=== set the battery to 73 %, not charging"
adb shell dumpsys battery unplug
adb shell dumpsys battery set status 3
adb shell dumpsys battery set level 73

echo "=== store the sample data"
NOW=$(adb shell date +%s | tr -d '\r')
HISTORY=$(create_history "$NOW")
adb shell "run-as $PACKAGE mkdir -p shared_prefs"
adb shell "run-as $PACKAGE sh -c 'cat > shared_prefs/batemo.xml'" <<XML
<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <string name="history">$HISTORY</string>
    <long name="average_used_millis" value="216900000" />
    <long name="average_used_percent" value="218" />
</map>
XML

echo "=== start the app"
adb shell am start -W -n "$PACKAGE/.MainActivity"
sleep 10

# Without this check, a crash would give a picture of the home screen.
ACTIVITIES=$(adb shell dumpsys activity activities)
if ! grep -q "ResumedActivity.*$PACKAGE/.MainActivity" <<< "$ACTIVITIES"
then
    echo "ERROR: the main screen is not visible" >&2
    adb logcat -d -t 300 >&2
    exit 1
fi

echo "=== take the screenshot"
adb exec-out screencap -p > "$PICTURE"
if [ ! -s "$PICTURE" ]
then
    echo "ERROR: the screenshot is empty" >&2
    exit 1
fi
ls -l "$PICTURE"
