AVS MISSED CALL ASSISTANT - UPDATED ANDROID PROJECT

IMPORTANT:
This is a prototype project. WhatsApp cannot be silently auto-sent through a normal WhatsApp account.
When a missed call is detected, the app shows a notification. Tapping it opens WhatsApp with a prefilled
message; the user must tap Send.

SETUP IN GITHUB:
1. Create a new empty GitHub repository.
2. Upload ALL contents of this ZIP into the repository root.
   The root must show:
   .github
   app
   build.gradle.kts
   gradle.properties
   settings.gradle.kts
   README_HINDI.txt
3. Check that app/build.gradle.kts is inside app, and root build.gradle.kts is OUTSIDE app.
4. Open Actions. Choose "Build AVS Android APK". Press Run workflow.
5. Wait for green tick. Open the successful run and download the artifact:
   AVS-Missed-Call-Assistant-debug
6. Extract the downloaded artifact ZIP. Install app-debug.apk on Android.

APP SETUP:
1. Open app and allow requested permissions.
2. Enter your registered Device ID.
3. Enter the SAME API Token that is set in Apps Script CFG.API_TOKEN.
4. Press Verify Device.

BACKEND:
Apps Script URL is configured in app/src/main/java/in/avsmedworks/missedcall/Api.kt.
Appointment link is configured in MissedCallReceiver.kt.
If your Apps Script code expects different JSON field names or response format, backend integration
must be aligned with that exact Code.gs.

LIMITATIONS:
- SMS attempt depends on Android permissions, SIM configuration, carrier, and device restrictions.
- The app does not guarantee SMS delivery.
- Dual-SIM identification is not implemented; the log sends "Not identified".
- Android background/broadcast restrictions and manufacturer battery settings may affect detection.
- API token embedded in an APK can be extracted; do not use this prototype as a secure production system.
- Do not distribute widely without testing and reviewing privacy, permissions, and applicable rules.
