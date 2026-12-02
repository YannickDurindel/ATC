# ATC

A clean, fast Android player for live air traffic control radio. Pick an airport, tap a frequency, listen. Keeps playing with the screen off.

<p align="center"><i>Kotlin · Jetpack Compose · Media3 / ExoPlayer</i></p>

## Features

- **Listen** tab with your favorites and recently played feeds
- **Airports** tab with search by ICAO, IATA, city or country
- **Background playback** with a media notification and lock-screen controls
- **Auto-reconnect** when a stream drops, with small buffers so audio stays close to real time
- **Sleep timer** (15 min – 90 min)
- **Add your own streams**: paste stream URLs or bare mount names, one per line, optionally as `Name | value`
- Dark "cockpit" theme and an adaptive radar icon

## Feed catalog

The app ships with an empty catalog (`app/src/main/assets/feeds.json`) and does not bundle anyone's stream list. Add feeds in the app under **More → Add streams**, or fill `feeds.json`:

```json
[
  {
    "icao": "KXXX", "iata": "XXX", "name": "Example Intl", "city": "Example", "country": "Nowhere",
    "feeds": [
      { "label": "Tower", "url": "https://example.com/stream" },
      { "label": "Ground", "mount": "kxxx_gnd" }
    ]
  }
]
```

A `mount` entry is expanded with the base URL in `Catalog.DEFAULT_BASE`. Change it to match your stream provider.

**Use only streams you are allowed to use.** Audio belongs to the volunteers and services that provide it, and many providers restrict third-party apps or redistribution. Check their terms first. This project is not affiliated with any ATC feed provider.

## Build

Requirements: JDK 17+, Android SDK (platform 34, build-tools 34).

```bash
echo "sdk.dir=$HOME/Android/Sdk" > local.properties
./gradlew testDebugUnitTest assembleDebug      # debug APK in app/build/outputs/apk/debug/
```

For a signed release, create a keystore and a `keystore.properties` (both git-ignored):

```properties
storeFile=atc-release.jks
storePassword=...
keyAlias=atc
keyPassword=...
```

then run `./gradlew assembleRelease`.

## Install on a phone

A prebuilt, signed APK is in [`releases/ATC-1.0.0.apk`](releases/ATC-1.0.0.apk) (empty catalog, add your own streams).


Copy the APK to the phone and open it. You will need to allow "Install unknown apps" for your file manager or browser. Requires Android 8.0+.

## License

MIT, see [LICENSE](LICENSE).
