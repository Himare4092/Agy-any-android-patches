# Agy any Android patches

English | [日本語](README.ja.md)

Morphe patches for Google Antigravity Desktop (version code `2472`, app version `2026.11.30.1034257917`, `arm64-v8a` on Android 16+). Currently under active development. The patched app is installed under a separate package name: `com.google.android.apps.antigravity.morphe`.

[![Add to Morphe](https://img.shields.io/badge/Add%20to%20Morphe-51468B?style=for-the-badge)](https://morphe.software/add-source?github=Himare4092/Agy-any-android-patches)

Open this button on Android to add this patch source in Morphe Manager.

## Included Patches

<!-- PATCHES_START EXPANDED -->
> **[v1.0.0-beta.2](https://github.com/Himare4092/Agy-any-android-patches/releases/tag/v1.0.0-beta.2)**&nbsp;&nbsp;•&nbsp;&nbsp;`main`&nbsp;&nbsp;•&nbsp;&nbsp;4 patches total
<details open>
<summary>📦 Antigravity Desktop&nbsp;&nbsp;•&nbsp;&nbsp;4 patch</summary>
<br>

**Package name:** `com.google.android.apps.antigravity`
| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [Change app language](#Change-app-language) | Translate the in-app UI into Japanese, Chinese, or Korean.If the patch is not applied, the language will remain English. | •ja (Japanese)<br>•zh-CN (Chinese/简体中文)<br>•zh-TW (Chinese/繁體中文)<br>•ko (Korean) |
| [Connect to an existing Linux VM](#Connect-to-an-existing-Linux-VM) | Establish a verified SSH connection to the user's Android Linux VM. |  |
| [Enable developer mode and feature flags](#Enable-developer-mode-and-feature-flags) | Add "Developer options" to the settings menu, and enable all feature flags—excluding those that would negatively impact the user. |  |
| [Prioritize effort selection on touch](#Prioritize-effort-selection-on-touch) | When an AI model is clicked, the "Effort" submenu is displayed as a priority, rather than immediately selecting the model itself. |  |

</details>

<!-- PATCHES_END -->

---


## Applying the Patches

In Morphe, select your own copy of the target APKM along with the MPP from [GitHub Releases](https://github.com/Himare4092/Agy-any-android-patches/releases/tag/v1.0.0-beta.3) (or an MPP built from source). This repository does not include the app itself, Google binaries, or signing keys. When updating an existing patched installation, make sure to sign with the same keystore.

```sh
java -jar morphe-desktop-2.4.0-all.jar patch --exclusive -p patches-1.0.0-beta.3.mpp -e "Connect to an existing Linux VM" -e "Prioritize effort selection on touch" -e "Enable developer mode and feature flags" -e "Change app language" -Olanguage=ja -o agy-local.apk original.apkm
adb install -r agy-local.apk
```

If the patched app shares the same icon and label as the official app, you can launch it directly with:

```sh
adb shell am start -n com.google.android.apps.antigravity.morphe/com.google.android.apps.antigravity.MainActivity
```

## Initial VM Setup

On Android 17, allow local network access when prompted on connection. If you denied it, grant the permission in the app's system settings and tap **Connect** on the connection screen.

1. Start Debian in Android's standard Terminal. Verify that the guest username is `droid` and Android's Downloads folder is visible at `/mnt/shared/Download`. You need an SSH server reachable from Android that supports SSH forwarding to loopback.
2. In the patched app, tap **Save SSH public key** and save it into a dedicated subfolder under Downloads (the system file picker may append `.txt` to the filename). The private key stays inside the app.
3. Run the following in the Debian Terminal, adjusting `KEY` to the actual saved file path. Verify that the displayed fingerprint matches your exported public key before adding it:

```sh
KEY='/mnt/shared/Download/AgySetup/antigravity-vm.pub.txt'
ssh-keygen -lf "$KEY"
install -d -m 700 ~/.ssh
touch ~/.ssh/authorized_keys
chmod 600 ~/.ssh/authorized_keys
# For the standard port 22: keep existing keys and append only this restricted public key.
(printf '\nrestrict,pty,port-forwarding,permitopen="127.0.0.1:22" '; cat "$KEY"; printf '\n') >> ~/.ssh/authorized_keys
hostname -I
ssh-keygen -lf /etc/ssh/ssh_host_ecdsa_key.pub
```

4. In the app, enter the VM's IP address, SSH port, and the ECDSA P-256 host key fingerprint (`SHA256:…`) checked in Terminal, then tap **Connect**. The current version uses the username `droid`. If you changed the SSH port, update the `permitopen` target port in `authorized_keys` to match. After SSH authentication, the app creates a local port forward over the host-key-verified session and connects the original native SSH client to it.
5. During Antigravity setup, choose a **subfolder under Download** in internal storage. The app writes a temporary file and verifies that the VM can read the same value. Avoid folders shared with other users, as projects and app settings are stored in this workspace directory.
6. Proceed with **Start Antigravity Service** and complete Google sign-in on the device. On subsequent launches, the app connects using the saved settings. If the VM's IP address changes, update it on the connection screen; if the host key changes, check the new fingerprint in the VM console.

## File Access Permissions

Editing via Terminal uses the selected shared folder. Because built-in file tools open Android absolute paths directly, Galaxy devices may return `permission denied` under default settings. Either edit through Terminal or grant **All files access** to the patched app if needed (note that this grants access to shared storage outside the selected folder as well). You can open the app-specific settings screen with:

```sh
adb shell am start -a android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION -d package:com.google.android.apps.antigravity.morphe
```

SSH command execution requires a PTY. If you see `pty-req failed` after connecting, check the options on the registered key in `~/.ssh/authorized_keys`. To revoke access from the VM, remove only the matching public key line from `~/.ssh/authorized_keys`.

## Building from Source

Prepare JDK 21, Python 3, Android SDK Platform 36, and Build Tools 36.1.0, and set `ANDROID_HOME` to your SDK directory. In environments that fetch the Morphe Gradle plugin from GitHub Packages, configure `gpr.user` and `gpr.key` (with `read:packages` scope) in your Gradle user properties.

```sh
./gradlew :patches:buildAndroid
```

On Windows, run `gradlew.bat :patches:buildAndroid`. If your Python executable has a different name, pass `-PpythonExecutable=python3`. The output MPP is written to `patches/build/libs/`. The build downloads a pinned version of JSch and verifies its SHA-256 checksum; third-party notices are in [third-party/jsch](third-party/jsch/).

## Tested Devices & Notes

Verified on a Galaxy Tab SM-X730 (Android 16, version code `2370`): coexistence with the official app, VM connection using device-specific keys, Google sign-in, and project creation/reopening. Editing, saving, and reading back files via Linux worked with selected-folder permission, and reading/editing via built-in tools also updated actual files after force-closing and reopening the project with All files access explicitly granted.

After updating the same SM-X730 to Android 17 (One UI 9), SSH connection, service startup, and reopening existing projects were verified with the updated Debian IP/host key and local network permission granted. Other devices and other Antigravity versions have not been tested.

In additional testing, a file duplicated with built-in tools after a reboot matched the original file's SHA-256, whereas re-copying via Terminal observed a VM stop that left the destination file empty. Automatic VM recovery is not supported: if the VM stops, restart Debian in Terminal, verify the IP address and SSH server status, reopen the patched app, and check the destination file contents before retrying interrupted operations.
