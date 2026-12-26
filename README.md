# Google TTS for MicroG-RE

Patched Google TTS for BYD DiLink 3.0. Fixes voice downloads with Morphe MicroG 8.0.0, adds a **Google TTS** launcher icon, and installs as one ARM64 APK.

## Download and install

1. Install `microg-8.0.0-icon-arm64-v8a.apk` from [Morphe MicroG 8.0.0](https://github.com/MorpheApp/MicroG-RE/releases/tag/8.0.0). MicroG-RE 7 from MorpheApp is also accepted, but not tested yet on a car with this APK.
2. Download [Google TTS APK](https://github.com/fangkampanat/google-tts-microg/releases/download/v20260817.01_p0.966249458-r2/Google-TTS-MicroG-20260817.01_p0.966249458-r2-arm64-v8a.apk). If you have an older APK from this page, install over it and your voices stay. If stock Google TTS is installed, uninstall it first because the signing keys differ, then download voices again.
3. On BYD, open **Disable Autostart** and turn OFF **Speech Recognition and Synthesis from Google** (unchecked, gray, switch left). OFF allows automatic startup. Apply the same setting to **Morphe MicroG** (**MicroG RE** in version 7).
4. On BYD, add Google TTS to the Doze whitelist:

   ```bash
   adb shell dumpsys deviceidle whitelist +com.google.android.tts
   ```

5. Open **Google TTS** and download **Thai** and **English (US)** voices. Play a sample to check each download.
6. For street names in [patched Google Maps](https://github.com/fangkampanat/gmaps-patches), select **Default (language)** in navigation voice settings. Maps needs its own navigation TTS patch; installing this engine alone does not enable street names in every Maps build.

## Tested scope

BYD Dolphin / DiLink 3.0 / Android 10 / ARM64 / 4 KiB memory pages. The latest tested Maps version is `26.39.06.984891338`, patched with bundle `1.2.2`; the user reported normal use and TTS working.

This APK installed over the previous one, then downloaded a new voice and played its sample with Morphe MicroG 8.0.0 as the only MicroG on the car. Thai downloads and street-name speech, English downloads and place-name speech, and speech after vehicle restart passed on earlier builds with MicroG-RE 7.2.1. Other firmware, 16 KiB devices, English-script street-name maneuvers and automatic voice timing while driving are unverified.

## Patch source

The [source guide](SOURCE.md) describes the exact tools used for this build. TLS initialization loads the Conscrypt provider from a MicroG signed by MorpheApp and retains certificate and hostname checks. Speech synthesis and language selection are unchanged. This repository does not provide a Morphe `.mpp` bundle.

## File identity

| File | SHA-256 |
|---|---|
| Google TTS APK | `611515e97cc0ddb80c75929ef1b6bb241974847a1965fd803d0b6b594d584979` |
| MorpheApp's signing certificate (MicroG) | `0b6c9515afb195fac59601696ba0a7907a0b217ccf720b43148427ccf64343e7` |

Package: `com.google.android.tts`. Version code: `210673049`. APK size: `50,397,342` bytes. Signer SHA-256: `4cf39605b9b5bff806de9335a45fbb469800fb87d12887ef31de046bed853913`.

## Credits and license

[Morphe](https://github.com/MorpheApp) supplies the APK merge and patching libraries; [MicroG-RE](https://github.com/MorpheApp/MicroG-RE) supplies the TLS provider.

The patch source is licensed under [GPL-3.0](LICENSE). This license does not apply to Google's app or voice data. This is an unofficial project, unaffiliated with Google, BYD or Morphe.
