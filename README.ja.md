# Agy any Android patches

[English](README.md) | 日本語

Google Antigravity Desktop のコード2370を、Android の標準 Terminal で起動した Debian VM に接続するための Morphe パッチです。開発中です。対象は Android 16 以降の arm64-v8a、アプリ版 2026.11.03.1014295909 です。別パッケージ `com.google.android.apps.antigravity.morphe` としてインストールします。

[![Add to Morphe](https://img.shields.io/badge/Add%20to%20Morphe-51468B?style=for-the-badge)](https://morphe.software/add-source?github=Himare4092/Agy-any-android-patches)

Android でボタンを開き、Morphe Manager の確認画面でこのパッチソースを追加してください。

## 含まれるパッチ

<!-- PATCHES_START EXPANDED -->
> **[v1.0.0-beta.1](https://github.com/Himare4092/Agy-any-android-patches/releases/tag/v1.0.0-beta.1)**&nbsp;&nbsp;•&nbsp;&nbsp;`main`&nbsp;&nbsp;•&nbsp;&nbsp;4 patches total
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



## パッチを適用する

Morphe で、自分で入手した対象版の APKM と、[GitHub Release](https://github.com/Himare4092/Agy-any-android-patches/releases/tag/v1.0.0-beta.1) の MPP（またはソースからビルドした MPP）を指定します。アプリ本体、Google のバイナリ、署名鍵は同梱しません。更新時は同じ署名鍵を使用してください。

```sh
java -jar morphe-desktop-2.4.0-all.jar patch --exclusive -p patches-1.0.0-beta.1.mpp -e "Connect to an existing Linux VM" -e "Prioritize effort selection on touch" -e "Enable developer mode and feature flags" -e "Change app language" -Olanguage=ja -o agy-local.apk original.apkm
adb install -r agy-local.apk
```

公式版とアイコン・名前が同じ場合、次のコマンドでパッチ版を起動できます。

```sh
adb shell am start -n com.google.android.apps.antigravity.morphe/com.google.android.apps.antigravity.MainActivity
```

## 初回のVM設定

Android 17では、接続時にローカルネットワークへのアクセスを許可してください。拒否した場合はアプリの権限設定で許可し、接続画面の **Connect** を押してください。

1. Android の標準 Terminal で Debian を起動します。ゲストのユーザー名が `droid` で、Android のダウンロードフォルダが `/mnt/shared/Download` に見えることを確認します。Android から到達できる SSH サーバーと、ループバックへの SSH 転送をサポートする構成が必要です。
2. パッチ版の **Save SSH public key** を押し、ダウンロード配下の専用サブフォルダに保存します。ファイル選択画面が拡張子 `.txt` を付ける場合があります。秘密鍵はアプリ内に保持されます。
3. Debian の Terminal で次を実行します。下記の `KEY` を実際に保存したファイルに合わせて変更します。登録前に、表示された公開鍵が自分で保存したものか確認してください。

```sh
KEY='/mnt/shared/Download/AgySetup/antigravity-vm.pub.txt'
ssh-keygen -lf "$KEY"
install -d -m 700 ~/.ssh
touch ~/.ssh/authorized_keys
chmod 600 ~/.ssh/authorized_keys
# 標準の22番ポートを使う場合。既存の鍵を保持し、この公開鍵だけを追加する。
(printf '\nrestrict,pty,port-forwarding,permitopen="127.0.0.1:22" '; cat "$KEY"; printf '\n') >> ~/.ssh/authorized_keys
hostname -I
ssh-keygen -lf /etc/ssh/ssh_host_ecdsa_key.pub
```

4. アプリで VM のアドレス、SSH ポート、Terminal で確認した ECDSA P-256 ホスト鍵の `SHA256:…` を入力して **Connect** を押します。初版はユーザー名 `droid` を使用します。ポートを変更した場合は、鍵に指定する転送先ポートも合わせます。SSH 認証後は、アプリがホスト鍵を照合したセッション内にローカル転送を作り、元のネイティブ SSH クライアントを接続します。
5. Antigravity のセットアップで、内部ストレージの **Download 配下のサブフォルダ**を選択します。アプリが一時ファイルを書き、VM から同じ値を読めることを検査します。作業フォルダにはプロジェクトやアプリ設定が保存されるため、他の利用者と共有するフォルダは避けてください。
6. **Start Antigravity Service** を進め、Google の認証を端末で完了します。通常起動時には保存した設定で接続します。IP が変わった場合は接続画面で修正してください。ホスト鍵が変わった場合は、VM のコンソールで新しい指紋を確認してください。

## ファイル操作の権限

Terminal経由の編集には選択したフォルダの共有を使います。内蔵のファイルツールはAndroidの絶対パスを直接開くため、Galaxyの標準設定では `permission denied` が返る場合があります。Terminal経由で編集するか、必要に応じてAndroidの「全てのファイルへのアクセス」をパッチ版に許可してください。この許可は選択したフォルダ以外の共有ストレージにも及びます。標準のアプリ別設定画面は次のコマンドで開けます。

```sh
adb shell am start -a android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION -d package:com.google.android.apps.antigravity.morphe
```

SSHでのコマンド実行にはPTYが必要です。接続後に `pty-req failed` が出る場合は、登録した鍵のオプションを確認してください。VMからパッチ版へのアクセスを取り消すには、`~/.ssh/authorized_keys` から公開鍵が一致する行だけを削除します。

## ソースからビルドする

JDK 21、Python 3、Android SDK Platform 36、Build Tools 36.1.0 を用意し、`ANDROID_HOME` を SDK ディレクトリに設定します。Morphe の Gradle プラグインを GitHub Packages から取得する環境では、Gradle のユーザー設定に `gpr.user` と `gpr.key`（パッケージ読み取り権限）を設定します。

```sh
./gradlew :patches:buildAndroid
```

Windows は `gradlew.bat :patches:buildAndroid`。Python コマンド名が異なる環境では `-PpythonExecutable=python3` を指定します。出力は `patches/build/libs/` の MPP です。ビルドは固定バージョンの JSch を取得して SHA-256 を検証します。ライセンス表示は [third-party/jsch](third-party/jsch/) にあります。

## 実機検証

Galaxy Tab SM-X730、Android 16、コード2370で、公式版との共存、端末固有鍵によるVM接続、Googleログイン、プロジェクト作成と再オープンを確認しました。選択フォルダの権限でLinux経由の編集・保存・読み戻しが成功しました。アプリの強制終了後にプロジェクトを再び開き、全ファイルアクセスを明示的に許可した状態では内蔵ツールによる読み取りと編集も実ファイルに反映されました。

同じ SM-X730 を Android 17（One UI 9）に更新した後も、更新後の Debian で IP とホスト鍵を確認し、ローカルネットワーク権限を許可したパッチ版で SSH 接続、サービス起動、既存プロジェクトの再オープンを確認しました。他機種・他の Antigravity バージョンは未検証です。

追加検証では、再起動後に内蔵ツールで複製したファイルの SHA-256 が元ファイルと一致しました。一方、Terminal 経由で再コピーした際は、VM の停止が観測され、コピー先が空のまま処理が完了しませんでした。VM の自動復旧には対応していません。この場合は Terminal で Debian を起動し直し、接続先 IP と SSH サーバーの稼働を確認してからパッチ版を開き直してください。中断した操作はコピー先の内容を確認してから再実行してください。
