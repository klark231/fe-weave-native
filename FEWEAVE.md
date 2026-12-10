# FE Weave Native

Fire Emblem Fortune's Weave (Switch 2, `04007EF01F8AE000`, v131072) on Android, from your own dump.

This repository is a fork of [Swap2-Native](https://github.com/mamcjr/Swap2-Native) (mamcjr; itself from [Banana Native](https://github.com/Raphix91/BananaNative) and seedds'
[nxnative](https://github.com/seedds/nxnative)). Everything that runs the game is theirs; this fork builds one app for this game (`com.swap2native.feweave`, "FE Weave Native")
as a signed release, and carries its fixes for it. MIT, and GPL-3.0-or-later as a whole with Lossless Scaling frame generation and the shader translator: see
[LICENSE](LICENSE), [android/NOTICE.md](android/NOTICE.md). No game files are in this repository or the app.

## Builds

`.github/workflows/feweave.yml`: a push to `test` builds the APK (artifact), a `v*` tag builds it and publishes a release. It needs the repository secrets
`KEYSTORE_BASE64`, `KEY_ALIAS` and `KEY_PASSWORD`.

## Use

As Swap2-Native ([android/README.md](android/README.md)): put the dump in `/sdcard/Switch2/Games/` (`base/exefs`, `base/romfs`, or a `.nup`), add it in the app and
**Prepare** it once (the code is rewritten and the 16,888 shaders are translated on the phone), then Play. The profile asks for at least 10 GB of RAM (12 GB or more recommended).

## Changes from Swap2-Native

- `dm/host/hle_fs.c`: the guest never gets descriptor 0 as a file handle (handle 0 is the null handle). Swap2-Native/Banana Native #303: the game aborted at start in
  its sound setup (`GetFileSize` on the handle `OpenFile` had just returned, `main+0x2b3730`). Descriptors 0..2 are held on `/dev/null` from the host's load, and a
  descriptor below 3 that `open` returns anyway is moved above them.
- Loose game folders: a folder with `exefs/` and `romfs/` (or `romfs.bin`) at its top, the layout PC emulators such as Eden or Eglantine load, is a dump
  as it is: its version is the profile build its `exefs/main` is, and it is prepared and played in place, nothing moved or copied (`DumpLayout.loose`,
  `scripts/pack_dump.py` `loose_version`, `DumpCheck`). A folder where a move of those files into `base/` or `updates/<version>/` was cut short is offered
  "Finish moving" behind a progress window (`VersionFolder.java`; renames only, the files still at the top win).
- `android/app/build.gradle`: a release key in the environment (`NX_SIGN_*`) signs test-app builds too, not debuggable.
