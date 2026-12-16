# StrongBox vs TEE

**The question:** Where do hardware keys live on Android, how fast are they, and what does each level accept?

## What this lab covers

- The three places a key can live: StrongBox, the TEE and software
- Asking for StrongBox, and falling back when a phone has none
- Checking where a key really landed
- Timing key creation and signing in each level
- Which key types and digests each level accepts

## Status

In progress on `feature/strongbox-vs-tee`.

The experiments, the code and the results land here when the branch is merged.
