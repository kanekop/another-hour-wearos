# Installing the Another Hour watch face (beta)

> **This is a beta.** It is distributed as an APK on
> [GitHub Releases](https://github.com/kanekop/another-hour-wearos/releases)
> and installed by sideloading over ADB — it is not on the Play Store yet.
> Expect rough edges, and please report anything odd via
> [GitHub Issues](https://github.com/kanekop/another-hour-wearos/issues).

**What you need**

- A Wear OS 4+ watch (developed and tested on **Pixel Watch 4**)
- A computer with [ADB](https://developer.android.com/tools/adb) installed
  (comes with Android Studio, or standalone via
  [platform-tools](https://developer.android.com/tools/releases/platform-tools))
- The watch and the computer on the **same Wi-Fi network**

**Time required:** about 10–15 minutes the first time
(most of it is one-time developer-mode setup; updates later take ~1 minute).

---

## 1. On the watch: enable developer options

1. Open **Settings → System → About → Versions**.
2. Tap **Build number** 7 times, until it says you are a developer.
3. Go back to **Settings → Developer options** and turn on
   **ADB debugging**.
4. Still in Developer options, open **Wireless debugging** and turn it on
   (allow it on your current network when asked).

## 2. Pair the watch with your computer

1. On the watch, in **Wireless debugging**, tap **Pair new device**.
   The watch shows a **pairing code** and an `IP address & port`.
2. On your computer, run (with the values from the watch screen):

   ```sh
   adb pair 192.168.x.x:XXXXX
   ```

   and enter the pairing code when prompted.
3. Back on the **Wireless debugging** main screen (not the pairing screen),
   note the other `IP address & port`, then connect:

   ```sh
   adb connect 192.168.x.x:YYYYY
   ```

   `adb devices` should now list the watch.

> Pairing is a one-time step. Afterwards the watch usually reconnects
> automatically while Wireless debugging is on; if not, repeat `adb connect`
> (the port changes between sessions).
>
> **macOS note:** the first `adb pair` may trigger a *Local Network*
> permission dialog — allow it, or the connection fails with
> `No route to host`.

## 3. Install the watch face

1. Download the latest `*.apk` from the
   [Releases page](https://github.com/kanekop/another-hour-wearos/releases).
2. Install it:

   ```sh
   adb install another-hour-watchface-v0.1.0-beta.apk
   ```

   (Use `adb install -r ...` when updating an existing install.)

## 4. Select the watch face

On the watch: **long-press the current watch face → swipe to the end →
See all / Add watch face**, and pick **Another Hour**.

Or from the computer:

```sh
adb shell am broadcast -a com.google.android.wearable.app.DEBUG_SURFACE \
  --es operation set-watchface \
  --es watchFaceId com.kaneko.anotherhour.watchface
```

That's it — from 23:00 to midnight, the watch now lives in *Another Hour*.

---

## Uninstalling

```sh
adb uninstall com.kaneko.anotherhour.watchface
```

## Troubleshooting

- **`adb pair` says "No route to host"** — on macOS, check
  *System Settings → Privacy & Security → Local Network* and allow your
  terminal app.
- **The watch doesn't appear in `adb devices`** — the connect port changes
  every time Wireless debugging is toggled; re-check the port on the watch
  and run `adb connect` again.
- **Install succeeds but the face isn't listed** — make sure the watch runs
  Wear OS 4 or later (this face uses the Watch Face Format, which requires
  API 33+).
