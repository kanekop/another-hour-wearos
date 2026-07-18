# M1 Mac 向け Wear OS 開発環境セットアップガイド

このガイドは、M1 Mac (16GB メモリ) 上で Another Hour Wear OS 開発環境を構築するための手順書です。

---

## 前提条件

- **OS**: macOS 12.0 以上（Monterey 以降）
- **Mac**: Apple Silicon（M1, M2, M3 など）搭載
- **メモリ**: 16GB RAM
- **ディスク**: 50GB 以上の空き容量
- **ネットワーク**: 安定したインターネット接続

---

## セクション 1: Android Studio インストール

### 1.1 Android Studio のダウンロード

Android Studio は **M1 ネイティブ版**をダウンロードしてください。

1. [Android Studio 公式サイト](https://developer.android.com/studio) を訪問
2. 「Download Android Studio」をクリック
3. **"Mac with Apple Silicon"** を選択（重要）
4. ライセンス規約に同意してダウンロード開始

### 1.2 インストール手順

1. ダウンロードした `.dmg` ファイルを開く
2. Android Studio アイコンを `Applications` フォルダにドラッグ
3. `Applications` フォルダから Android Studio を起動
4. 初回起動時に設定ウィザードが表示される

### 1.3 初期設定

Android Studio 起動後、以下の設定を行います：

1. **Welcome ウィザード** → 「Next」
2. **Install Type** → 「Standard」を選択（推奨）
3. **SDK Components Setup**
   - Android SDK がデフォルト位置 (`~/Library/Android/sdk`) に設定されることを確認
   - **重要**: M1 対応 Intel Emulator は自動的には選択されない場合がある。後述の「Emulator インストール」で追加対応
4. 「Finish」をクリック

---

## セクション 2: JDK セットアップ

Android Studio に **JDK 17** が同梱されています。通常は追加インストール不要です。

### 2.1 JDK バージョン確認

```bash
# Terminal で実行
java -version
```

出力例：
```
openjdk version "17.0.x" 2022-09-20
OpenJDK Runtime Environment (build 17.0.x+8-b829)
```

**版が 16 以下の場合**は、Android Studio の JDK を使用するよう PATH を設定します：

```bash
# ~/.zprofile または ~/.zshrc に追加
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
export PATH=$JAVA_HOME/bin:$PATH
```

その後、ターミナルを再起動して確認。

### 2.2 Gradle 互換性確認

プロジェクトの `build.gradle.kts` で以下を確認：

```kotlin
// Kotlin バージョン
kotlin {
    jvmToolchain(17)  // JDK 17 を明示的に指定
}
```

---

## セクション 3: Android SDK インストール

### 3.1 SDK Manager を開く

1. Android Studio 起動
2. メニュー → **Tools** → **SDK Manager**
3. または左パネルから **SDK Manager** アイコンをクリック

### 3.2 必須 SDK のインストール

以下のコンポーネントをインストール：

#### 3.2.1 API レベル

| SDK | バージョン | 理由 |
|-----|-----------|------|
| **Wear OS 3** | API 30, 31, 32, 33, 34 | Wear OS 3.0 互換 |
| **Android API 34** | API 34 | 最新 Android 互換 |

**インストール手順：**

1. SDK Manager パネルの **SDK Platforms** タブを選択
2. 「Show Package Details」にチェック
3. 以下にチェック：
   - **API 34**
   - **Wear OS API 30**（最小要件）
   - **Wear OS API 34**（推奨）
4. 「Apply」 → 「OK」でダウンロード・インストール開始

#### 3.2.2 Build Tools

1. **SDK Tools** タブを選択
2. **Android SDK Build-Tools 34** にチェック
3. **Android Gradle Plugin** は自動更新

#### 3.2.3 その他の推奨コンポーネント

以下も同時にインストール推奨：

- **Android SDK Platform-Tools**
- **Android SDK Tools**
- **Android Emulator**（M1 対応版）
- **Wear OS Image** for Emulator（後述参照）

### 3.3 SDK インストール完了確認

```bash
# Terminal で実行
$ANDROID_SDK_ROOT/cmdline-tools/latest/bin/sdkmanager --list_installed
```

出力に以下が含まれることを確認：
```
build-tools;34.x.x
platforms;android-34
system-images;wear_os_3_0;google_apis_playstore;arm64-v8a
```

---

## セクション 4: Wear OS エミュレータセットアップ

### 4.1 Wear OS エミュレータイメージのインストール

1. Android Studio → **SDK Manager**
2. **SDK Tools** タブ → **Android Emulator** が最新版であることを確認
3. **Wear OS** イメージをインストール

```bash
# Terminal 経由でインストール（オプション）
sdkmanager "system-images;wear_os_3_0;google_apis_playster;arm64-v8a"
```

### 4.2 Wear OS 仮想デバイスの作成

1. Android Studio メニュー → **Tools** → **Device Manager**
2. **Create Device** をクリック
3. **Select Hardware** で：
   - **Category**: Wear OS
   - **Device**: Pixel Watch を選択
   - 「Next」

4. **System Image** 選択：
   - **Release Name**: API 30 以上（推奨: API 34）
   - **ABI**: arm64-v8a（M1 ネイティブ対応）
   - 「Next」

5. **Emulator Settings**：
   - **Device Name**: `WearOS_PixelWatch` など任意
   - **Startup size and orientation**: デフォルト OK
   - **Graphics**: 
     - **Rendering Engine**: `Hardware（推奨）`
     - **Graphics Processing**: `Automatic`
   - 「Finish」

6. Device Manager に新しい仮想デバイスが表示される

### 4.3 エミュレータ起動テスト

1. Device Manager で作成した Wear OS デバイスを選択
2. **Launch** ボタンをクリック
3. Android ロゴが表示されて起動開始（初回は 1-2 分）
4. ホーム画面が表示されれば成功

---

## セクション 5: メモリ監視・M1 16GB での最適化

M1 16GB では、エミュレータ + IDE + ビルドツールで メモリが逼迫する可能性があります。

### 5.1 メモリ監視

```bash
# Activity Monitor で監視（GUI）
open /Applications/Utilities/Activity\ Monitor.app

# または Terminal で監視（CLI）
vm_stat  # システム全体のメモリ統計
top -o %MEM  # プロセス別メモリ使用率
```

### 5.2 Android Studio のメモリ設定

**Android Studio のヒープサイズを制限（必須）：**

1. Android Studio → **Preferences**（macOS の場合 **Android Studio** → **Settings**）
2. **Appearance & Behavior** → **Memory Settings**
3. **IDE max heap size**: `4096` MB に設定（デフォルト 8192 → 削減）
4. 「OK」→ Android Studio 再起動

**理由**: IDE のメモリ使用を抑え、エミュレータに余裕を残す。

### 5.3 Gradle デーモンの設定

プロジェクトの `gradle.properties` に以下を追加：

```properties
# Gradle メモリ設定
org.gradle.jvmargs=-Xmx2048m -XX:MaxPermSize=512m

# ビルド最適化
org.gradle.parallel=true
org.gradle.caching=true
org.gradle.daemon=true
```

### 5.4 エミュレータのメモリ制限

Device Manager で作成したデバイスの詳細設定：

1. Device Manager でデバイスを右クリック → **Edit**
2. **Emulator Settings** → **Memory and Storage**
3. **RAM**: 2048 MB に設定（デフォルト 4096 MB）
4. **Internal storage**: 1024 MB
5. 「Finish」

---

## セクション 6: トラブルシューティング

### 問題 A: エミュレータが起動しない

**症状**: Device Manager で Launch をクリックしても何も起動しない

**対策**:

1. 既存エミュレータプロセスを終了
   ```bash
   pkill -f qemu
   ```

2. エミュレータキャッシュをクリア
   ```bash
   rm -rf ~/.android/avd/*
   ```

3. Device Manager で再作成

### 問題 B: "Not enough space" エラー

**症状**: SDK Manager インストール時に容量不足エラー

**対策**:

1. `~/Library/Android/sdk/` の容量確認
   ```bash
   du -sh ~/Library/Android/sdk/
   ```

2. 不要な古い SDK を削除
   ```bash
   cd ~/Library/Android/sdk/platforms
   rm -rf android-30 android-31  # 古いバージョンを削除
   ```

3. または外部ドライブに SDK を移動
   ```bash
   # sdk を外部ドライブに移動
   mv ~/Library/Android/sdk /Volumes/ExternalDrive/android-sdk
   
   # Android Studio で新しい SDK 位置を設定
   # Preferences → System Settings → Android SDK → SDK Location
   ```

### 問題 C: エミュレータが非常に遅い

**症状**: エミュレータの UI 応答が 5 秒以上遅れる

**対策**:

1. **Hardware Acceleration を確認**
   ```bash
   emulator -accel-check
   ```
   出力に `hypervisor` が含まれることを確認。含まれない場合は次へ。

2. **Graphics Rendering 変更**
   - Device Manager でデバイス編集
   - **Graphics**: `Hardware` → `Angle` に変更
   - 再起動

3. **メモリ圧力軽減**
   - Android Studio のメモリを 2048 MB に削減
   - 他のアプリ（Chrome、IDE 等）を閉じる
   - 複数エミュレータ同時起動を避ける

### 問題 D: "Could not determine graphics API" エラー

**症状**: エミュレータ起動時に graphics API エラー

**対策**:

1. エミュレータ再起動
2. Graphics を `Auto` から `Angle` に変更
3. 外部ディスプレイを接続している場合は切断試行

### 問題 E: Gradle ビルド失敗 "Connection refused"

**症状**: Gradle ビルド時に "Could not connect to daemon" エラー

**対策**:

```bash
# Gradle デーモン再起動
cd /path/to/project
./gradlew --stop

# キャッシュクリア
./gradlew clean

# ビルド再実行
./gradlew build
```

---

## セクション 7: 動作確認チェックリスト

以下が全て完了していれば、開発環境は OK：

- [ ] Android Studio が M1 ネイティブ版で起動している
- [ ] `java -version` で JDK 17 が表示される
- [ ] SDK Manager に API 30 以上の Wear OS が表示される
- [ ] Wear OS 仮想デバイスが Device Manager に表示される
- [ ] エミュレータが正常に起動し、ホーム画面が表示される
- [ ] `gradle.properties` にメモリ設定が入っている
- [ ] Activity Monitor でメモリ使用率が 70% 以下（iOS 側+全エミュレータ合計）

---

## セクション 8: 初回プロジェクトビルド

環境構築完了後、プロジェクトのビルドを確認：

```bash
cd /Users/apple/AA/Apps/another-hour-wearos

# Gradle 同期
./gradlew sync

# ビルド実行
./gradlew build

# エミュレータでテスト実行
./gradlew installDebug connectedAndroidTest
```

初回ビルドは 3-5 分程度かかる場合があります。

---

## 参考資料

- [Android Studio 公式ドキュメント](https://developer.android.com/studio/intro)
- [Wear OS 開発ガイド](https://developer.android.com/wear)
- [Jetpack Compose for Wear OS](https://developer.android.com/training/wearables/compose)
- [emulator コマンドリファレンス](https://developer.android.com/studio/run/emulator-commandline)
- [Gradle パフォーマンスガイド](https://developer.android.com/build/optimize-your-build)

---

## 次のステップ

セットアップ完了後：

1. このプロジェクトのコードを確認: `/Users/apple/AA/Apps/another-hour-wearos/src/`
2. Another Hour 仕様を確認: `/Users/apple/AA/Apps/another-hour-clock/spec/`
3. Wear OS 向け実装を開始

Kaneko への報告は完了後に実施。

