# Dial AR (Clone) — Java + Material 3 + Linphone SIP

## Setup Instructions
1. Extract `DialAR_Clone_Complete.zip`.
2. Open the `DialAR_Clone` folder in Android Studio (JDK 17, Compile SDK 35).
3. Sync Gradle (`https://linphone.org/maven_repository` is configured in `settings.gradle`).
4. Run on a physical Android device to test Dual SIM calling, microphone, and incoming SIP notifications.

## Configuring Backend API & SIP Server
Open the app -> **Settings** tab:
- **API Base URL:** e.g. `https://your-server.com/api/`
- **API Key / Bearer Token:** your auth token
- **SIP ID / Username, Password, Host, Port:** manual fallback or override
- Tap **Test Connection (/balance)** to verify.
