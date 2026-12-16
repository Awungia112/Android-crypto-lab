# Android Crypto Lab

A hands-on lab for learning cryptography on Android phones. Each lab asks one
question, answers it with experiments that run on real phones, and records what the
phones showed.

The lab is a learning journey: the code is written to be read, the results are kept
with the code, and each lab ends in a write-up.

## The labs

Each lab is a folder of its own, with its own build, code, results and write-up.

| Lab | The question | Status |
| --- | --- | --- |
| [01-strongbox-vs-tee](01-strongbox-vs-tee/) | Where do hardware keys live on Android, how fast are they, and what does each level accept? | In progress: `feature/strongbox-vs-tee` |
| [02-pin-and-fingerprint](02-pin-and-fingerprint/) | How do you make a key that needs the user's PIN or fingerprint before every signature? | Planned |
| [03-signatures](03-signatures/) | What do ECDSA signatures look like, and why do strict verifiers reject some of them? | Planned |
| [04-cose](04-cose/) | How do you sign with CBOR and COSE_Sign1 instead of JSON and JWS? | Planned |
| [05-signature-chains](05-signature-chains/) | How do you link signatures so a missing or reordered one shows up? | Planned |
| [06-encryption-and-key-agreement](06-encryption-and-key-agreement/) | How do AES-GCM, ECDH and HKDF work with keys held in hardware? | Planned |
| [07-attestation](07-attestation/) | How does a server know where a key lives, without trusting the app? | Planned |

## Inside a lab folder

| Path | What goes there |
| --- | --- |
| `README.md` | The question, how to run the experiments, and what the phones showed |
| `core/` | Plain Kotlin, tested on the laptop: anything that needs no phone (encodings, statistics, reports) |
| `app/` | The Android app: one screen, a button per experiment |
| `results/` | Reports from real phones, kept with the code that made them |

Every experiment logs its results as `key=value` lines under the tag `CryptoLab`.
A report tool in `core/` turns a phone's log into Markdown tables, so results can be
compared across phones and over time.

## Build

You need JDK 17 and the Android SDK (`ANDROID_HOME` set). Gradle comes through the
wrapper.

Build a lab from its folder:

```bash
cd 01-strongbox-vs-tee
./gradlew :core:test            # laptop tests
./gradlew :app:assembleDebug    # builds the app
```

## Adding a lab

1. Start a branch from `main`: `feature/<lab-name>`.
2. Work inside the lab's folder. Put Keystore and Android code in `app/`, and anything testable without a phone in `core/`.
3. Log every result as `key=value` lines under `CryptoLab`.
4. Write up the lab in its `README.md`, with a report in `results/` from at least one real phone.
5. Update the table above, then open a pull request into `main`.

## Safety

The keys made here are test keys on test phones. Nothing in this lab is meant to
guard real data or money.
