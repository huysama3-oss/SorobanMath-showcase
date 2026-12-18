# Soroban Math

そろばんの考え方を、レッスン・練習・ミニゲームで学べる Android アプリです。個人で開発しています。

筆算には慣れているけれど、そろばんは初めてという大人を主な対象にしています。「なぜこの珠を動かすのか」を理解しながら、そろばん式暗算を身につけることを目指しています。

| ホーム | レッスン | 練習 |
|:---:|:---:|:---:|
| <img src="docs/images/home.png" width="220" alt="ホーム画面"> | <img src="docs/images/lesson.png" width="220" alt="会話形式のレッスン画面"> | <img src="docs/images/play.png" width="220" alt="そろばんで答える練習画面"> |
| **ミニゲーム** | **Flash Anzan** | **練習プリント（PDF）** |
| <img src="docs/images/games.png" width="220" alt="ミニゲームの一覧画面"> | <img src="docs/images/flash.png" width="220" alt="Flash Anzan の級・段の選択画面"> | <img src="docs/images/print.png" width="220" alt="練習プリントのプレビュー"> |

## 主な機能

- **レッスン**：リスとハリネズミの会話を読み、画面のそろばんを弾きながら、基本・たし算・ひき算を学びます（かけ算・わり算は準備中）。
- **練習**：たし算・ひき算・見取り算・かけ算・わり算・ミックスの6種類。スピード（10問正解までの時間）・タイム（制限時間内の正解数）・連続（連続正解数）・カスタム（問題数か時間を自分で選ぶ）の4モードと、4段階の難易度・カスタム設定があり、そろばんでもテンキーでも答えられます。
- **苦手分析**：珠の動きから間違えた手順を推定し、苦手な技能を多めに出題します。
- **ミニゲーム**：そろばん探偵（珠を読む）、なかよしペア（5と10の補数）、Flash Anzan（20級〜8段の28段階）。
- **グラフ**：直近20回の成績を表示します。
- **練習プリント**：問題と解答を PDF で書き出せます。
- **フリーそろばん**：自由に珠を弾けます。

日本語・英語・ベトナム語・中国語（簡体字／繁体字）・韓国語・フランス語・スペイン語・ロシア語・ラオ語の10言語に対応しています。

## 技術面の工夫

- **技能に基づく問題生成**：「そのまま」「5の補数」「10の補数」などの技能を仮想そろばんで再現し、練習したい技能に合わせて問題を作ります。Android に依存しない Java で書いているため、単体テストだけで確認できます。
- **間違えた手順の推定**：珠の状態の変化を追い、どの手順で誤ったかを推定して、次の出題に反映します。
- **独自の描画**：そろばんや成績グラフなどは、Canvas を使ったカスタム View です。
- **フレーム単位の表示制御**：Flash Anzan の数字は、`Choreographer` で画面のフレームに合わせて切り替えます。

## 使用技術

| 項目 | 内容 |
|---|---|
| 言語 | Java 17 |
| 対応 OS | Android 7.0（API 24）以上、targetSdk 36 |
| 画面構成 | 1つの Activity と機能ごとの Fragment、XML レイアウト |
| データ保存 | SQLite（成績）、SharedPreferences（設定・学習履歴） |
| 利用状況の計測 | Firebase Analytics |
| テスト | JUnit 4（95ケース） |
| ビルド | Gradle（Kotlin DSL） |

## インストール

[Releases](../../releases/latest) から APK をダウンロードし、Android 端末で開いてください。

## ビルドとテスト

Android Studio でプロジェクトを開くか、次のコマンドを実行します（Windows では `gradlew.bat`）。

```bash
./gradlew :app:assembleDebug        # デバッグ版 APK を作成
./gradlew :app:testDebugUnitTest    # 単体テストを実行
```

リリース版の署名には `keystore.properties` と鍵ファイルが必要です。どちらもリポジトリには含まれていません。

## パッケージ構成

コードは `app/src/main/java/com/nguyenvanhuy/sorobanmath/` に、機能ごとに分けています。

| パッケージ | 役割 |
|---|---|
| `home` | ホーム画面 |
| `guide` | レッスン |
| `practice` | 練習画面と結果画面 |
| `question`, `sinhde` | 問題の設定と生成 |
| `progress` | 学習履歴、間違えた手順の推定 |
| `abacus` | そろばんの View、フリーそろばん |
| `games` | ミニゲーム（`soi`、`pairs`、`flash`） |
| `chart`, `scores` | 成績グラフ、端末内の成績保存 |
| `print` | 練習プリントの PDF 作成 |
| `settings`, `common` | 設定、共通部品 |

コード内のコメントとコミットメッセージはベトナム語です。

## 制作

- 企画・開発：Nguyễn Văn Huy（グエン・ヴァン・フイ）
- グラフィックデザイン：Passer

## ライセンス

MIT License（[LICENSE](LICENSE)）
