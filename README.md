# Mlaku V6.1 — Functional Completion

Native Android Java travel planner for Surabaya. This revision uses the latest group source ZIP (`FP-Pemmob-Mlaku(1).zip`) as baseline; it retains the group's Poppins typography, green palette, Home layout, destination images, existing Explore map, trip cards, navigation and SQLite database. The new controls use the existing design system. Application ID remains `com.tripmind.app`.

## Open and run in Android Studio (Windows)

1. Extract the ZIP into a **new folder**, not over an existing Git checkout. Open the folder `Mlaku_V6_1` containing `settings.gradle`, `app`, `backend`, and `gradlew.bat` using Android Studio > Open.
2. In SDK Manager install Android SDK Platform **36** and platform-tools. Use an Android Studio release supporting Android Gradle Plugin 9.4.1. The original Gradle wrapper 9.6.0 and its original SHA-256 are preserved. The initial dependency/toolchain download requires internet access.
3. Gradle daemon configuration requests JDK **25**; the backend compilation toolchain requests **17**. A Foojay resolver is now configured in `settings.gradle` for toolchain provisioning. If auto-provisioning fails (e.g. campus proxy), install both JDKs locally, configure Android Studio's Gradle JDK (Settings > Build, Execution, Deployment > Build Tools > Gradle), and ensure JDK 17 is discoverable by Gradle. Use `java -version`, `gradlew.bat --version`, and `gradlew.bat -q javaToolchains` to diagnose.
4. Sync and select the `app` run configuration. Start Pixel 6 / API 34 or another device (API 26+). Click Run. If IDE does not yet support the AGP version, use a compatible IDE or the terminal commands below.

```powershell
.\gradlew.bat --version
.\gradlew.bat -q javaToolchains
.\gradlew.bat assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :backend:build
.\gradlew.bat installDebug
```

APK, after successful local build: `app/build/outputs/apk/debug/app-debug.apk`. No stale APK is included. Android Studio generates `local.properties` using the SDK location on the new computer; do not copy another person's path.

## Planner and navigation

- Open **Plan**. Select budget type (total or per person), traveler count, date, start/end hours, starting location, transport, multiple categories, lunch/dinner and budget mode. Enter a request in Indonesian or English. The optional Extract Budget button extracts supported numeric phrases without silently changing manual input.
- For example, Rp200,000 per person x 2 travelers equals a hard group cap of Rp400,000. Food and tickets scale by travelers; transport uses mode/capacity estimates. The reserve and optional shopping allocation are separate from mandatory estimated spending.
- Generate Itinerary works locally; Optimize with AI uses backend preferences then validates with the local planner. The model preserves time and budget. Tap a timeline stop to replace/remove it; use Add Destination, Generate Alternative or Optimize Budget. Where the selected categories are infeasible, a clearly marked alternative may relax categories; the user must choose it explicitly. Required meals, time and budget remain constraints.
- View on Map opens the active itinerary map (A, numbered stops, L/D meals), not the full Explore map. Full Route and Route Segment use the public OSRM driving endpoint. For walking/public transport, the app does not present a driving route as a route for those modes. A failed route request retains pins and shows a failure message.
- Save Trip stores the date, origin, coordinates, category, budget basis and schedules with the itinerary. Existing saved trips are compatible with the unchanged SQLite schema; edits use stable database IDs. Long-press a saved card to delete after confirmation.

## GPS, emulator and sensors

- Use Current Location / Refresh requests Android device location; grant precise or approximate location permission. A fresh device coordinate is used, and an address is displayed if Android Geocoder can resolve it. GPS is not fabricated when location is unavailable. The city center is only a default map center or an explicitly labeled assumed origin.
- Manual origin choices: catalog destination, manual coordinates, a point chosen on the map, or Android Geocoder address search. Geocoder may be unavailable; coordinates and map remain usable. The coverage check is approximate, not an authoritative municipal boundary.
- On emulator, Extended Controls > Location > set a point in Surabaya, or run:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" emu geo fix 112.7945 -7.2819
```

  This is simulated emulator location, not physical GPS. A real phone is required to validate real-world fixes and movement. Check **Activity** for location/sensor status, start/finish tracking. Completed sessions are saved locally in `tripmind.db` (`tracking_sessions`) with steps, GPS distance and sampled route points, duration, and the last accelerometer/gyroscope/heading readings. A session is saved when **Selesaikan & Simpan** is pressed; continuous raw sensor events are not stored. Denying activity recognition does not disable the accelerometer, gyroscope or magnetometer. Some emulators do not provide step sensors. Foreground tracking only; displayed distance is an estimate derived from accepted GPS samples.

## Camera, gallery and AI

Open **Activity > Photo Recognition**. Take a photo or select an image from the gallery/document picker. The camera writes a full-size image through FileProvider; a thumbnail is used only if the camera app returns one instead. Emulator users can drag a JPG onto the emulator and select it from Downloads. The Photo screen checks backend readiness and lets you set its URL directly. Preview the photo and choose Identify with AI. The application requests confirmation before uploading the image. The AI prediction is not verified fact; a matched catalog place can be opened on the map or added if valid for the active plan. No fake result is returned when the backend fails.

Start the Java backend in a separate terminal in the same project root:

```powershell
$env:GEMINI_API_KEY = "YOUR_OWN_KEY"
$env:GEMINI_MODEL = "gemini-3.8-flash"
.\gradlew.bat :backend:run
```

The default Gemini model was updated from the old 1.5 family to `gemini-3.8-flash`; change `GEMINI_MODEL` to a supported multimodal model accessible to your account if needed. API availability, access and fees depend on the account. Do not put API keys in source code, APK or Git.

Emulator backend URL: `http://10.0.2.2:8787`. Open Activity > Advanced Settings to change the URL and check `/health`. A configured key is not the same as a successful Gemini API call. The local planner works even when backend is unavailable.

For a physical phone on a trusted LAN, set `$env:HOST = "0.0.0.0"` before running the backend and configure the phone app to `http://<computer-LAN-IP>:8787`; allow the port only on the trusted private network, and stop the server when finished. This student demo backend has no authentication and uses local HTTP; do not expose it publicly. Production requires authentication, TLS, and appropriate privacy controls.

## Data and limitations

The existing catalog is an offline seed dataset; prices, opening times and coordinates are not verified live. Schedule durations and costs are estimates. OSRM road routing and OSM tile downloads require connectivity and public service availability. Walking/transit routing, live opening hours, payment, authentication and continuous background tracking are outside this revision. Existing destination assets are retained, including illustrative images. No new credential files, old build outputs, nested Git repository, or machine-specific IDE settings are included.

Prior catalog references: [Surabaya Tourism](https://tourism.surabaya.go.id/), [Surabaya ticket portal](https://tiketwisata.surabaya.go.id/). Technical references: [Gradle toolchains](https://docs.gradle.org/current/userguide/toolchains.html), [Foojay resolver](https://plugins.gradle.org/plugin/org.gradle.toolchains.foojay-resolver-convention), [Gemini models and pricing](https://ai.google.dev/gemini-api/docs/pricing), [OSM tile usage](https://operations.osmfoundation.org/policies/tiles/).

## Validation status

See [V6.1 change and test report](docs/MLAKU_V61_REVIEW_FIX.md). Java syntax/XML parsing and isolated planner smoke tests passed. **Full Android compilation, Gradle sync, instrumentation, physical GPS, gallery and live Gemini were not verified here.** The attempt to download the Gradle distribution failed with `UnknownHostException: services.gradle.org`; no Android SDK/emulator was available in the revision environment. Run the commands above on your computer before submitting or merging to GitHub.
