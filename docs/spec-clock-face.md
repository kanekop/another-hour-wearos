# Another Hour Wear OS — 時計文字盤仕様書

**作成日**: 2026-05-27  
**対象**: Pixel Watch（280×280px 円形）  
**言語**: Kotlin + Jetpack Compose Canvas  
**参考**: another-hour-clock v2.5 仕様

---

## 1. 全体構成

### 1.1 キャンバスサイズ

- **Wear OS 円形デバイス**: 280×280 DP（論理値）
- **描画原点**: 左上 (0, 0)
- **中心**: (centerX, centerY) = (size.width/2, size.height/2)
- **有効半径**: radius = min(size.width, size.height) / 2

レイアウト上の padding: 8DP（Box の padding で実装）

### 1.2 レイヤー構成

描画順序（奥から手前）：

1. **背景**（全体）
2. **60分目盛り**（外周）
3. **12時間数字**（目盛りの内側）
4. **時針・分針・秒針**（回転可能）
5. **「Another Hour」ブランディングテキスト**（下部）
6. **中央キャップ**（最前面）

---

## 2. 各要素の詳細仕様

### 2.1 背景色

| モード | 色コード | 色名 |
|--------|---------|------|
| **Designed / Night** (Light) | `#FFFAF7` | Paper white |
| **Another Hour** (Dark) | `#0F0F0E` | Deep ink |

**描画**: canvas 全体に `drawRect()`

### 2.2 60分目盛り（Minute Ticks）

#### 配置

- **本数**: 60 本（6度間隔）
- **開始角度**: 12時方向（0度）= 12 o'clock
- **角度計算**: `angle = (i * 6°) * π / 180`
  - i = 0...59
  - sin/cos で座標計算（12時が Y 軸負方向）

#### サイズ

| パラメータ | 値 | 説明 |
|-----------|-----|------|
| 外側半径 | `radius * 0.92` | 外端の位置 |
| 内側半径 | `radius * 0.87` | 内端の位置 |
| 線幅 | `radius * 0.005` | ストローク幅 |
| 色 | inkColor | テーマに応じて変動 |

**数学式**:
```
outerRadius = radius * 0.92
innerRadius = radius * 0.87
line_length = outerRadius - innerRadius ≈ radius * 0.05

x1 = centerX + innerRadius * sin(angle)
y1 = centerY - innerRadius * cos(angle)
x2 = centerX + outerRadius * sin(angle)
y2 = centerY - outerRadius * cos(angle)

drawLine(start=(x1, y1), end=(x2, y2), strokeWidth=0.005*radius)
```

### 2.3 12時間数字（Hour Numerals）

#### 配置

- **本数**: 12 個（1 ～ 12）
- **配置半径**: `radius * 0.78`
- **角度計算**: `angle = (h * 30° - 90°) * π / 180`
  - h = 1...12
  - 12時が上（-90° = -π/2）
  - 3時が右（0°）
  - 6時が下（90° = π/2）
  - 9時が左（180° = π）

#### フォント

| パラメータ | 値 | 説明 |
|-----------|-----|------|
| フォントサイズ | `radius * 0.06` | 約 6-7 SP（Wear OS では小さめ） |
| 色 | inkColor | テーマに応じて変動 |
| 配置 | 中央揃え（centerX, centerY を基準） | drawTextAtCenter() で実装 |

**数学式**:
```
numeralRadius = radius * 0.78
fontSize = radius * 0.06

for h in 1..12:
  angle = (h * 30 - 90) * π / 180
  x = centerX + numeralRadius * cos(angle)
  y = centerY + numeralRadius * sin(angle)
  drawTextAtCenter(text=h.toString(), x, y, fontSize)
```

### 2.4 時針（Hour Hand）

#### サイズ・位置

| パラメータ | 値 | 説明 |
|-----------|-----|------|
| 長さ | `radius * 0.55` | 中心から 55% の距離 |
| 線幅 | `radius * 0.035` | 短太め |
| 色 | inkColor | テーマに応じて変動 |
| 始点 | (centerX, centerY) | 中心 |
| 終点 | (centerX, centerY - hourHandLength) | 12時方向へ伸びる |

#### 回転

```
rotate(degrees=clockAngles.hourAngle, pivot=(centerX, centerY)):
  drawLine(start, end, strokeWidth)
```

- `hourAngle` は TimeCalculator で計算
- Classic Mode（00:00～23:00）: 正回転（時計回り）
- Another Hour（23:00～24:00）: 逆回転（反時計回り）

### 2.5 分針（Minute Hand）

#### サイズ・位置

| パラメータ | 値 | 説明 |
|-----------|-----|------|
| 長さ | `radius * 0.78` | 中心から 78% の距離（長い） |
| 線幅 | `radius * 0.02` | 細め |
| 色 | inkColor | テーマに応じて変動 |
| 始点 | (centerX, centerY) | 中心 |
| 終点 | (centerX, centerY - minuteHandLength) | 12時方向へ伸びる |

#### 回転

```
rotate(degrees=clockAngles.minuteAngle, pivot=(centerX, centerY)):
  drawLine(start, end, strokeWidth)
```

- `minuteAngle` は TimeCalculator で計算
- Classic / Another Hour 両方で対応

### 2.6 秒針（Second Hand + Counterweight）

#### 秒針（上側の細い線）

| パラメータ | 値 | 説明 |
|-----------|-----|------|
| 長さ | `radius * 0.82` | 中心から 82% の距離 |
| 線幅 | `radius * 0.008` | 最も細い |
| 色 | accentColor | 赤（Light: #C8322B、Dark: #E63946） |
| 始点 | (centerX, centerY) | 中心 |
| 終点 | (centerX, centerY - secondHandLength) | 12時方向へ伸びる |

#### カウンターウェイト（下側の小円）

| パラメータ | 値 | 説明 |
|-----------|-----|------|
| 半径 | `radius * 0.022` | 小さな円 |
| 色 | accentColor | 赤（秒針と同じ） |
| 中心 | (centerX, centerY + radius * 0.115) | 中心下の約 11.5% |

#### 回転

```
rotate(degrees=clockAngles.secondAngle, pivot=(centerX, centerY)):
  drawCircle(counterweight)
  drawLine(secondHand)
```

- 両要素が一体で回転
- 秒針と反対側に円が来る（古典的な時計デザイン）
- `secondAngle` は TimeCalculator で計算

### 2.7 中央キャップ（Center Dot）

#### サイズ・位置

| パラメータ | 値 | 説明 |
|-----------|-----|------|
| 半径 | `radius * 0.03` | 小さな円 |
| 色 | inkColor | テーマに応じて変動 |
| 中心 | (centerX, centerY) | 時計の中心 |

**描画**:
```
drawCircle(
  color=theme.inkColor,
  radius=3 * (radius / 100),  // 正規化
  center=(centerX, centerY)
)
```

### 2.8 「Another Hour」ブランディングテキスト

#### 配置

| パラメータ | 値 | 説明 |
|-----------|-----|------|
| テキスト | "Another Hour" | 固定文字列 |
| 位置（X） | centerX | 水平中央 |
| 位置（Y） | centerY + radius * 0.28 | 下部（12時方向から 28% 下） |
| フォントサイズ | `radius * 0.08` | 小さめ |
| 色 | inkColor @ alpha 0.5 | 半透明（Theme に応じて） |
| 配置 | 中央揃え（drawTextAtCenter） | テキスト中心が指定座標 |

**配置イメージ**:
```
┌─────────────────────┐
│                     │
│       [12]          │
│   9       3         │
│       🔴            │  ← centerY（中央キャップ）
│                     │
│  Another Hour       │  ← centerY + radius * 0.28
│       [6]           │
└─────────────────────┘
```

**数学式**:
```
y_text = centerY + radius * 0.28
drawTextAtCenter(
  text="Another Hour",
  x=centerX,
  y=y_text,
  color=theme.inkColor.copy(alpha=0.5f),
  fontSize=radius * 0.08
)
```

---

## 3. カラースキーム

### 3.1 Light Theme（Designed / Night Period）

| 要素 | HEX | RGB | 説明 |
|------|-----|-----|------|
| **背景** | #FFFAF7 | (250, 250, 247) | Paper white |
| **インク（線・文字）** | #1A1A1A | (26, 26, 26) | Near black |
| **アクセント（秒針）** | #C8322B | (200, 50, 43) | Vermilion red |

### 3.2 Dark Theme（Another Hour Period）

| 要素 | HEX | RGB | 説明 |
|------|-----|-----|------|
| **背景** | #0F0F0E | (15, 15, 14) | Deep ink |
| **インク（線・文字）** | #FAFAF7 | (250, 250, 247) | Paper white |
| **アクセント（秒針）** | #E63946 | (230, 57, 70) | Bright red |

### 3.3 テーマ切り替え

- **時刻に基づく自動切り替え**: TimeCalculator の `timeResult.isAH` により判定
- **isAH = false**: Light Theme（00:00 ～ 23:00）
- **isAH = true**: Dark Theme（23:00 ～ 24:00）
- **Ambient Mode**: Light Theme（常時表示でも視認性確保）

---

## 4. スケーリング参照表

すべての寸法は `radius` を基準に計算。Wear OS で 280×280 px の場合、radius ≈ 140 px。

| 要素 | 係数 | 280×280px での値（参考） | 単位 |
|------|------|---------|------|
| 外側目盛り | radius * 0.92 | ≈ 128.8 px | - |
| 内側目盛り | radius * 0.87 | ≈ 121.8 px | - |
| 目盛り線幅 | radius * 0.005 | ≈ 0.7 px | - |
| 数字配置半径 | radius * 0.78 | ≈ 109.2 px | - |
| 数字フォント | radius * 0.06 | ≈ 8.4 SP | - |
| 時針長 | radius * 0.55 | ≈ 77 px | - |
| 時針幅 | radius * 0.035 | ≈ 4.9 px | - |
| 分針長 | radius * 0.78 | ≈ 109.2 px | - |
| 分針幅 | radius * 0.02 | ≈ 2.8 px | - |
| 秒針長 | radius * 0.82 | ≈ 114.8 px | - |
| 秒針幅 | radius * 0.008 | ≈ 1.1 px | - |
| カウンター半径 | radius * 0.022 | ≈ 3.1 px | - |
| カウンター位置 | radius * 0.115 | ≈ 16.1 px | 中心下 |
| 中央キャップ | radius * 0.03 | ≈ 4.2 px | - |
| テキスト位置Y | radius * 0.28 | ≈ 39.2 px | 中心下 |
| テキストサイズ | radius * 0.08 | ≈ 11.2 SP | - |

---

## 5. 実装上の注意点

### 5.1 回転座標系

- **Compose Canvas の角度**: 12時 = 0度（時計回り正の方向）
- **sin/cos の計算**: 12時が上（Y 軸負方向）に来るよう調整済み
  ```
  x = centerX + radius * sin(angle)
  y = centerY - radius * cos(angle)
  ```

### 5.2 テキスト配置

- **drawTextAtCenter()**: 指定座標を中心にテキストを配置
- テキスト測定後、自動的に中央揃え処理
- フォントサイズは SP 単位（`radius * 0.08f` の値に `.sp` を付与）

### 5.3 アルファ値（透明度）

- **「Another Hour」テキスト**: `Color.copy(alpha = 0.5f)`
- alpha = 0.0（完全透明）～ 1.0（完全不透明）
- 現在 0.5 は、ブランディング要素として主張しすぎず、邪魔もしない設定

### 5.4 角度計算

- **時針**: 1時間 = 30度（360° / 12）
- **分針**: 1分 = 6度（360° / 60）
- **秒針**: 1秒 = 6度（360° / 60）
- Classic Mode 時は scaleFactor (≈1.0435) を適用（TimeCalculator 内）
- Another Hour 時は逆回転（TimeCalculator で負の角度を出力）

---

## 6. 調整ポイント（デザイナー向け）

テキストの配置や見栄えを変える場合：

1. **位置の上下移動**: `centerY + radius * 0.28` の `0.28` を変更
   - 増加 → 下へ移動
   - 減少 → 上へ移動

2. **フォントサイズ**: `radius * 0.08` の係数を変更
   - 増加 → 大きく
   - 減少 → 小さく

3. **透明度**: `Color.copy(alpha = 0.5f)` の `0.5f` を変更
   - 1.0f → 完全不透明（目立つ）
   - 0.0f → 完全透明（見えない）

4. **色**: `theme.inkColor` を他の色に変更（例：`theme.accentColor`）

---

## 7. 参考リンク

- **参照実装**: `/Users/apple/AA/Apps/another-hour-clock/index.html`
- **仕様書（v2.5）**: `/Users/apple/AA/Apps/another-hour-clock/spec/Another Hour Clock Spec v2.5.md`
- **Compose Canvas ドキュメント**: https://developer.android.com/reference/kotlin/androidx/compose/foundation/Canvas
- **時計計算ロジック**: `TimeCalculator.kt`

---

**変更履歴**:
- 2026-05-27: 初版作成（テキスト配置の仕様化）
