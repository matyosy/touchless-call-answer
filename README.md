# Touchless Call Answer

When a call comes in from the one number you’ve saved, the phone answers and turns on the speaker. The person receiving the call can hear the caller and speak back without touching the phone. Calls from other numbers ring as usual.

I built this personal prototype for someone who finds it difficult to answer a phone by touch. I defined the call behavior, adapted Fossify Phone with AI assistance, and tested it by placing real calls. *Touchless Call Answer* is the working name. On the device, the app appears as **自動応答電話（試作）**.

## What worked on the test phone

I used an arrows We A101FC running Android 14. For the audio checks, the caller and recipient each confirmed they could hear the other person.

| Incoming call | What happened |
| --- | --- |
| Saved number, screen off | The phone answered without a tap. The speaker came on and we could hear each other. |
| Different number | The phone rang. I answered manually and we could hear each other. |
| Saved number after a restart, before I entered the unlock code | The phone kept ringing until I hung up from the calling phone. |
| Same number after I unlocked the phone, reached Home and turned the screen off | The phone answered on speakerphone with two-way audio. I repeated this after another restart without opening the app, with the same result. |

**After a restart on this device:** Unlock once, reach the home screen, then place a test call from the saved number. You can leave the screen off for the call. The tests establish a sequence that worked on this phone. They did not isolate which step made the difference.

## Set up or switch back

1. On Android 14 or later, select **自動応答電話（試作）** as the default phone app. This gives the prototype responsibility for ordinary calls too. On the A101FC, Android granted access to contacts, call history, phone functions, the microphone and notifications through this role.
2. In the app, open **設定 → 番号限定の自動応答** (Settings → Auto-answer for one number). Enter one Japanese domestic number or a supported international number starting with `+`. Save it, then turn on **自動応答を有効にする** (Enable auto-answer). Auto-answer starts off and saving a number turns it off again. Some text on this Japanese-language screen was difficult to read against the light background on the test phone.
3. Call from the saved number and check that both people can hear each other. Then call from a different number and check that the phone rings for a manual answer.

To switch back, turn off auto-answer and select your previous phone app in Android’s default app settings. Make and receive a call, checking audio in both directions.

## How it works

The [number-matching code](app/src/main/kotlin/org/fossify/phone/helpers/AutoAnswerPolicy.kt) compares the full numbers in international format. It skips calls with withheld caller ID and calls received while another call is in progress. Once an automatically answered call is active, the [call controller](app/src/main/kotlin/org/fossify/phone/helpers/AutoAnswerController.kt) asks Android to route audio to the speaker. The saved number and the auto-answer setting stay on the device and are excluded from Android backup and device transfer.

## Build and checks

On Windows, configure Microsoft OpenJDK 21 and Android SDK Platform 36. From the source repository root, run the Gradle wrapper to build the debug app, run unit tests and check the code with Android Lint.

```powershell
.\gradlew.bat assembleFossDebug testFossDebugUnitTest lintFossDebug
```

All four number-matching unit tests passed in the recorded build. The device results above cover the debug build on one phone. Release signing and distribution are pending.

## Origin and license

This is an independent modification of [Fossify Phone 1.11.1](https://github.com/FossifyOrg/Phone/tree/7de52a31a4d3cfc53e6cbc298a17ffca4e69141e). The November–December 2026 changes add selective auto-answer and automatic speaker switching. The project retains the upstream [GNU General Public License v3](LICENSE). Dependencies carry their respective licenses.
