# StrongBox vs TEE

**The question:** Where do hardware keys live on Android, how fast are they, and
what does each level accept?

## The idea in one minute

A key made through the Android Keystore lives in one of three places:

- **StrongBox:** a separate secure chip, with its own processor, storage and random
  number generator. Built to resist physical attacks. Some phones since Android 9.
- **TEE (Trusted Execution Environment):** a walled-off secure mode of the main
  processor. Nearly every modern phone.
- **Software:** encrypted on disk and used by an Android process. Emulators and very
  old phones.

In the first two, the private key never leaves the hardware. The app only holds a
handle, and asks the hardware to sign.

## The experiments

One button each in the app:

1. **About this phone:** maker, model, Android version, whether it has StrongBox,
   and the KeyMint versions of the TEE and StrongBox.
2. **Make a key:** a P-256 signing key in StrongBox, or in the TEE when there is
   none, and where it really landed.
3. **Sign and verify:** one signature, shown as DER and as raw `r|s`.
4. **Benchmark:** in each level, make 5 keys and sign 20 times; medians on screen.
5. **What each level accepts:** tries 10 key types (EC P-256/384/521, RSA 2048/4096,
   AES 128/256, HMAC SHA-256/512) in StrongBox and in the TEE.

## Run it

From this folder:

```bash
./gradlew :core:test            # laptop tests: DER conversion, stats, report
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Open **Crypto Lab** on the phone and press the buttons in order. Then make a report:

```bash
adb logcat -d -s CryptoLab > lab.log
./gradlew -q :core:run --args="$PWD/lab.log" > report.md
```

The report has the phone, a timings table (min, median, max per step and level),
and a table of which key types each level accepted.

## The code

| File | What it does |
| --- | --- |
| `app/.../keys/HardwareKeys.kt` | Every call to the Android Keystore |
| `app/.../experiments/Lab.kt` | The experiments behind the buttons |
| `app/.../MainActivity.kt` | The screen |
| `core/.../Der.kt` | DER ↔ raw `r|s` signatures |
| `core/.../Report.kt` | Turns a phone's log into the report |

## What the phones showed

Not measured yet. Reports go in `results/`, one per phone.
