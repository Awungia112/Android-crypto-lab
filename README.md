# Android Crypto Lab

Hands-on experiments with cryptography on Android phones: where keys live, how fast
the hardware is, and what it really accepts. Each topic is a set of experiments in the
app, and a write-up of what the experiments showed.

| Topic | What it covers | Status |
| --- | --- | --- |
| StrongBox vs TEE | Where hardware keys live, falling back, timings, supported key types | In progress |
| PIN and fingerprint | Keys that need the user before every signature | Planned |
| Signatures | ECDSA, DER vs raw, the high-s problem | Planned |
| COSE | Signing with CBOR and COSE_Sign1 | Planned |
| Signature chains | Linking signatures so missing ones show up | Planned |
| Encryption and key agreement | AES-GCM with hardware keys, ECDH and HKDF | Planned |
| Attestation | Proving to a server where a key lives | Planned |

## StrongBox vs TEE in one minute

A key made through the Android Keystore lives in one of three places:

- **StrongBox:** a separate secure chip, with its own processor, storage and random
  number generator. Built to resist physical attacks. Some phones since Android 9.
- **TEE (Trusted Execution Environment):** a walled-off secure mode of the main
  processor. Nearly every modern phone.
- **Software:** encrypted on disk and used by an Android process. Emulators and very
  old phones.

In the first two, the private key never leaves the hardware. The app only holds a
handle, and asks the hardware to sign.

## What the app does

One screen, one button per experiment. Every result is shown on screen and logged
as a `key=value` line under the tag `CryptoLab`.

1. **About this phone:** maker, model, Android version, whether it has StrongBox,
   and the KeyMint versions of the TEE and StrongBox.
2. **Make a key:** a P-256 signing key in StrongBox, or in the TEE when there is
   none, and where it really landed.
3. **Sign and verify:** one signature, shown as DER and as raw `r|s`.
4. **Benchmark:** in each level, make 5 keys and sign 20 times; medians on screen.
5. **What each level accepts:** tries 10 key types (EC P-256/384/521, RSA 2048/4096,
   AES 128/256, HMAC SHA-256/512) in StrongBox and in the TEE.

## Build and run

You need JDK 17 and the Android SDK (`ANDROID_HOME` set). Gradle comes through the
wrapper.

```bash
./gradlew :core:test            # laptop tests: DER conversion, stats, report
./gradlew :app:assembleDebug    # builds app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Open **Crypto Lab** on the phone and press the buttons in order.

## Turn a run into a report

```bash
adb logcat -d -s CryptoLab > lab.log
./gradlew -q :core:run --args="$PWD/lab.log" > report.md
```

The report has the phone, a timings table (min, median, max per step and level),
and a table of which key types each level accepted.

## Layout

| Path | What is there |
| --- | --- |
| `core/` | Plain Kotlin, tested on the laptop: DER and raw signatures, stats, log lines, the report |
| `app/.../keys/HardwareKeys.kt` | Every call to the Android Keystore |
| `app/.../experiments/Lab.kt` | The experiments behind the buttons |
| `app/.../MainActivity.kt` | The screen |
