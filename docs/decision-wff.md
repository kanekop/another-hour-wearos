# Decision: Watch Face は Watch Face Format (WFF) で実装する

日付: 2026-07-18
決定者: Kaneko(Watch Face 化の GO)/ 実装方式の選定は実装エージェント

## 背景

- アプリ(Activity)形態では、画面消灯やリューズ操作で OS の文字盤(実時間)に戻ってしまい、「Another Hour の時計として使う」という目的を満たせない。
- Kaneko の要望: 文字盤そのものを Another Hour にする。デジタル表示はなし、アナログのみ。丸い機体いっぱいにアナログ文字盤。

## 決定

Watch Face 化は **Watch Face Format(WFF、XML 宣言型)** で実装する。従来のコード型(AndroidX WatchFaceService)は使わない。

理由:
1. **Play ポリシー**: 2026-01-14 以降、コード型 watch face は Play ストアに新規公開・更新不可。WFF が唯一の公開手段(サイドロードはコード型も可だが将来性がない)。
2. **バッテリー**: システム側レンダリングで省電力。Another Hour の「バッテリー長持ち」philosophy に合致。
3. **AOD**: 常時表示(アンビエント)対応が Variant 機構で宣言的に書ける。アンビエント中も Another Hour 時間を表示できる。

## 実装構成

- `watchface/` モジュール(`app/` のデバッグ用アプリとは別 APK)
- WFF はループ/テンプレート機構がないため、`watchface/generate_watchface.py` が `src/main/res/raw/watchface.xml` を生成する。**XML を直接編集しない**こと。
- 時間計算(23時間圧縮 + AH 巻き戻し)は WFF の式で表現。`app/` の TimeCalculator と同一ロジック(TimeCalculator 側のユニットテストが仕様の検証を兼ねる)。

## 実機で得た WFF の知見(ハマりどころ)

- **座標属性は整数のみ**。小数(例 `x="223.5"`)を書くと属性が 0 扱いになり要素が壊れる。
- `Font` の `weight="MEDIUM"` は無視されるか要素が描画されない。使わない。
- `Template` + `numberFormat("%02d", …)` の文字列リテラルは正しく展開されなかった。数字を出すなら桁ごとに算術式で分解する。
- 有効化コマンド:
  `adb shell am broadcast -a com.google.android.wearable.app.DEBUG_SURFACE --es operation set-watchface --es watchFaceId com.kaneko.anotherhour.watchface`

## アナログ挙動の確認(Kaneko 確認済み 2026-07-18)

- 実時間 00:00〜23:00 の23時間で、12時文字盤を2周(24時間分、1.043倍速)
- 23:00 で時針が「1時」位置へ跳び、24:00 に向かって12時位置まで**逆回転**(全針逆回り)
- AH 中は文字盤が墨黒に反転(web 版のテーマ踏襲)
- デジタル表示はなし(AH 限定カウントダウン案は Kaneko が却下)
