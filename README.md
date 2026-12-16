# Android Crypto Lab

A hands-on lab for learning cryptography on Android phones. Each lab asks one
question, answers it with experiments that run on real phones, and records what the
phones showed.

The lab is a learning journey: the code is written to be read, the results are kept
with the code, and each lab ends in a write-up.

## The labs

| Lab | The question | Branch | Status |
| --- | --- | --- | --- |
| [StrongBox vs TEE](docs/strongbox-vs-tee.md) | Where do hardware keys live, how fast are they, and what does each level accept? | `feature/strongbox-vs-tee` | In review |
| PIN and fingerprint | How do you make a key that needs the user before every signature? | | Planned |
| Signatures | What do ECDSA signatures look like, and why are some rejected? (DER vs raw, high-s) | | Planned |
| COSE | How do you sign with CBOR and COSE_Sign1 instead of JSON? | | Planned |
| Signature chains | How do you link signatures so a missing one shows up? | | Planned |
| Encryption and key agreement | How do AES-GCM, ECDH and HKDF work with hardware keys? | | Planned |
| Attestation | How does a server know where a key lives? | | Planned |

Each finished lab has a page in `docs/` with what it covers and what the phones
showed.

## How the repository is organised

| Path | What goes there |
| --- | --- |
| `core/` | Plain Kotlin, tested on the laptop: anything that needs no phone (encodings, statistics, reports) |
| `app/` | The Android app: one screen, a button per experiment |
| `docs/` | One page per lab |
| `results/` | Reports from real phones, kept with the code that made them |

Every experiment logs its results as `key=value` lines under the tag `CryptoLab`.
A report tool in `core/` turns a phone's log into Markdown tables, so results can be
compared across phones and over time.

## Build

You need JDK 17 and the Android SDK (`ANDROID_HOME` set). Gradle comes through the
wrapper.

```bash
./gradlew :core:test            # laptop tests
./gradlew :app:assembleDebug    # builds the app
```

## Adding a lab

1. Start a branch from `main`: `feature/<lab-name>`.
2. Put Keystore and Android code in `app/`, and anything testable without a phone in `core/`.
3. Log every result as `key=value` lines under `CryptoLab`.
4. Add `docs/<lab-name>.md`, and a report in `results/` from at least one real phone.
5. Update the table above, then open a pull request into `main`.

## Safety

The keys made here are test keys on test phones. Nothing in this lab is meant to
guard real data or money.
