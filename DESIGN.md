# 🛡️ AEGIS Windowsクライアント 設計メモ

このドキュメントは、再実装（v1.0.0）における旧実装（v1.12.1）との対応表と、判断記録をまとめたものです。日々の運用・使い方は [README.md](README.md) を参照してください。

## 📖 位置づけ

- AEGIS の Windows デスクトップクライアント。地震・津波・EEW・警報・台風は A.A.S（Aegis Alert System）からのみ取得し、天気予報などは気象庁・Open-Meteo から取得する（直接取得モード）。または AEGIS サーバー（Python版/Java版の `serve`）の `/api/briefing` を表示する（サーバーモード）
- 旧実装 v1.12.1 の **全機能を再現する** ことを絶対条件としてゼロから書き直した。再現できなかった機能はない（対応表参照）

## 🧱 技術構成

| 項目 | 内容 |
|---|---|
| 言語 / UI | Java 21 + Swing |
| 依存 | 標準ライブラリのみ（外部依存ゼロ）。ビルドは素の `javac` / `jar`（Gradle / Maven なし） |
| 設定保存 | `java.util.prefs.Preferences`（旧実装と同一キー。旧設定はそのまま引き継がれる） |
| データ資産 | `src/main/resources/aegiswin/intensity-stations.csv`（震度観測点 4,361 件。jar 同梱） |
| テスト | JUnit を使わない main 方式の単体テスト 535 件（`CoreTest`） |
| CI | GitHub Actions（Ubuntu + Temurin 21）で `./build.sh` を実行 |

> ⚠ 前提の訂正: 本再実装の依頼当初は「.NET / WinForms プロジェクト」と想定されていたが、旧実装の実物は **Java 21 + Swing** であった（.NET 版は別リポジトリ aegis-windows-cs）。そのため再実装も実物の技術構成（Java 21 + Swing、標準ライブラリのみ、素の javac）に合わせて行った。WinForms への移植は機能完全一致の観点からも行っていない。

## 🔀 旧 → 新 対応表

### ファイル / クラス

| 旧 (v1.12.1) | 新 (v1.0.0) | 備考 |
|---|---|---|
| `Data.java`（互換ファサード＋レコード/定数） | **廃止**。レコード・定数は `Models.java` へ、メソッドは各ドメインクラスへ直接配置 | 呼び出し側（Main / テスト）がドメインクラスを直接使う形に統一 |
| `FetchCore.java` | `Http.java` | `HttpStatusException` / `FetchAttempt` は `Http` のネスト型。`FETCH_POOL` / `DISPLAY_WAIT_SECONDS`、時刻変換（`parseP2pTimeMs` / `parseJmaTimeMs`）、接続診断（`diagnose` / `formatDiag`）もここ |
| `Locations.java` | `Geo.java` | 地点検証・市区町村照合に加え、タイル座標・ハバーサイン距離も集約 |
| `QuakeData.java` | `Quakes.java` | `parseEarthquakes` / `parseTsunami` 等の入口名は旧と同一に維持 |
| `EewData.java` | `Eew.java` | `parseEew` / `parseArrivals` / `sectionFromItem` 等を維持。定数 `EEW_DANGER_MS` → `DANGER_MS`、`EEW_DISPLAY_MS` → `DISPLAY_MS` |
| `WeatherData.java` | `Weather.java` | 気象庁予報 / Open-Meteo に加え、A.A.S 警報・台風の変換（`warningEntriesFromA2s` / `warningNamesFromA2s` / `typhoonFromA2s` / `typhoonSection`）もここ |
| `BriefingData.java` | `Briefing.java` | ブリーフィング集約・地震タブ集約・サーバーモード |
| `RadarData.java` | `Radar.java` | `latestRadarPath` → `latestPath`、`parseJmaTargetTimes` → `parseTargetTimes`、`radarCoverTiles` → `coverTiles` など短縮。定数 `RADAR_STALE_MINUTES` → `STALE_MINUTES` |
| `NewsData.java` | `News.java` | `summarizeNews` → `summarize` |
| `NotifyData.java` | `Notify.java` | `parseQuakeNotifyEvents` → `parseQuakeEvents`、`warningNotifyEvent` → `warningEvent`、`warningNotifyId` → `warningId`、`isFreshForNotify` → `isFresh`、`filterNewEvents` → `filterNew` |
| `A2s.java` | `A2s.java`（同名） | 内部クラス `A2sStreamClient` → `StreamClient` |
| `UiFormat.java` / `Json.java` / `ProxySupport.java` | 同名 | 役割は同一 |
| `Main.java` | `Main.java`（同名） | Swing GUI。ブリーフィングキャッシュ上限判定は `UiFormat.briefingCacheFits` を直接使う |
| `DataTest.java`（384件） | `CoreTest.java`（384件） | 全チェックを新 API 名へ移植し、全件合格を確認。バージョン期待値のみ 1.12.1 → 1.0.0 に変更 |

### 機能

| 機能 | 旧 | 新 | 備考 |
|---|---|---|---|
| 直接取得 / AEGISサーバーモード | ✓ | ✓ | Preferences キー・サーバー API とも同一 |
| ブリーフィング（要約・天気カード・津波・台風・最新地震） | ✓ | ✓ | 時間別/週間予報の表表示も同一 |
| ブリーフィングキャッシュ（次回起動時に先行表示） | ✓ | ✓ | 上限 100KB（UTF-8）、失敗セクションは保存しない規則も同一 |
| 地震モニター（30秒更新・最新を大きく表示） | ✓ | ✓ | |
| EEW 到達カウントダウン（1秒刻み・最上部固定） | ✓ | ✓ | |
| EEW（予報）/（警報）区別・行動文言の出し分け | ✓ | ✓ | |
| A.A.S SSE 主経路＋REST 回収、再生は通知しない | ✓ | ✓ | 重複判定は (key, updatedAt)、EEW 同一視は baseKey |
| 警報の有効集合（解除で除去）・区域照合 | ✓ | ✓ | prefecture 全域への拡大解釈なし |
| 天気（気象庁予報＋Open-Meteo、モデル指定 `jma_seamless,ecmwf_ifs025`） | ✓ | ✓ | 降水確率は ECMWF 側キー。best_match への暗黙フォールバックなし |
| レーダー（RainViewer＋気象庁ナウキャスト、3×3 合成・マーカー・鮮度注記） | ✓ | ✓ | |
| ニュース（NHK RSS、防災優先、クリックで開く） | ✓ | ✓ | |
| 通知（トレイバルーン、震度条件、注意報 opt-in、既読保存・初回 priming） | ✓ | ✓ | |
| A.A.S 全15種別の受信（汎用10種別は共通モデルで表示・通知） | — | ✓ | 段階 4 で追加（判断記録 14）。旧実装には無い拡張 |
| トレイ格納（閉じる/最小化） | ✓ | ✓ | |
| テスト表示（デモ。サンプル EEW カウントダウン連動） | ✓ | ✓ | 実データ更新で自動解除 |
| 接続テスト（自己診断）・サーバー接続テスト | ✓ | ✓ | GUI ダイアログと `--diag` の両方 |
| 任意地点の追加（都道府県→地域区分の候補取得、座標検証） | ✓ | ✓ | |
| CLI（`--version` / `--cli` / `--diag`） | ✓ | ✓ | |
| ランチャー（`aegis-win.bat` / `aegis-win-cli.bat`） | ✓ | ✓ | |
| 震度観測点 CSV 同梱＋生成スクリプト | ✓ | ✓ | 旧と同一データ（コードからは参照されないデータ資産として保持） |

**未再現の機能: なし。**

## 📝 判断記録

1. **技術構成は実物に合わせる（Java 21 + Swing）**: 依頼時の想定（.NET / WinForms）は旧実装の実物と異なっていた。機能完全一致を優先し、実物の構成で再実装した
2. **`Data` ファサードを廃止**: 旧は「互換のためだけの委譲層」が残っていた。再実装ではレコード/定数を `Models` に分離し、呼び出し側がドメインクラスを直接使う。振る舞い・出力形式・設定キーは変えていない
3. **A.A.S 一本化を維持**: 地震・津波・EEW・警報・台風の取得経路は A.A.S のみ。P2P / Wolfx / 気象庁警報の直接取得とフォールバックは旧（v1.11.0 / v1.12.0 の決定）と同じく持たない
4. **Open-Meteo のモデル指定を維持**: `models=jma_seamless,ecmwf_ifs025` の順序指定と接尾辞キー読みを厳密に再現。暗黙の best_match フォールバックはしない
5. **地点震度は実測のみ**: 市区町村一致の DetailScale 観測点がある場合だけ数値を出し、それ以外は「実測なし」。最寄り観測点からの推定表示は旧で廃止済みのため再実装でも持たない
6. **深さのセンチネル処理を維持**: 深さ 0 = 「ごく浅い」、負値・欠落・null = 「不明」（0km と表示しない）。後報で判明した深さが主報のセンチネルに勝つ
7. **津波の有無は明示値のみで判定**: 明示的な None だけを「心配なし」とし、Unknown / Checking / 未知の値は「確認中」とする
8. **時刻依存テストは時刻を固定する**: テストは `nowMs` を引数で渡せる設計を維持し、実時刻に依存させない（他リポジトリで実時刻依存テストが時間帯で落ちた教訓）
9. **CI は Ubuntu で回す**: ビルドとテストはプラットフォーム非依存（素の javac＋main 方式テスト）のため、Windows ランナーは使わず Ubuntu + Temurin 21 で `./build.sh` を実行する。GUI の起動確認は CI でも行わない（ヘッドレスのため）。Windows 実機確認は利用者のリリースビルド時に委ねる
10. **バージョンは 1.0.0 に振り直し**: 再実装に伴いリセット。設定（Preferences）・データ形式の互換は維持しているため、旧版からの移行で設定は引き継がれる
11. **A.A.S トークンをコードに含めない**: トークンは利用者が設定タブ（または環境変数）で入力するものだけを使い、リポジトリ・コードには一切含めない
12. **ログはファミリー標準形式に準拠（2026-12-02）**: Aegis ファミリー共通仕様 COMMON-SPEC §6 のログ標準に準拠する。各行は `YYYY-MM-DD HH:mm:ss JST [LEVEL] [source] 本文`（時刻は JST 壁時計、LEVEL は INFO / WARN / ERROR、source はコンポーネント名）とし、共通ヘルパー `Log.java` を唯一の整形経路とする。エラーは原因チェーン（`getCause()`、Python の `__cause__` / `__context__` 相当）を例外クラス名付きで最大4階層まで ` ← ` で連結して1行に展開する。従来はログ基盤自体が無く、失敗は握りつぶすか画面表示のみだったため、取得の要である `Http.withRetry` の最終失敗・即時失敗とバイナリ取得の失敗、A.A.S SSE 切断（再接続時）を記録対象とした。`--version` / `--cli` / `--diag` の標準出力は利用者向け出力でありログではないため対象外。ログにトークン等の秘密情報は含めない
12. **津波ラベルを Aegis Bot の正典へ統一する**（2026-11-30、Aegis 系全体統一・段階 1）: 地震の津波の見通し（tsunamiKind）の文言が Bot と別系統（「津波注意報レベル」「津波の有無は確認中」等）で、NonEffective と Checking が確認中に落ちていた。判断記録 7 の安全側方針（None 以外は断定しない）は維持したまま、文言を `TsunamiLabels` に一本化し Bot の正典へ統一した（国外の Unknown は「情報なし」、表に無い値は「調査中」）。津波 grade の Unknown は中立な「津波情報」とし、警報級の無い発表の見出し「津波予報/情報」は grade の表示名に置き換えた
13. **地震の詳細に発表時刻を併記する**（2026-12-01、Aegis 系全体統一・段階 2）: 発表時刻（A.A.S の announcedTime）は統合・並び替えのために保持していたが画面に出しておらず、詳細は発生時刻だけだった。ハブ側で発生/発表の明示ペアが必須化された（ハブ判断記録 25）ことに合わせ、詳細表示を「<発生>発生 / 発表: <発表>」の形にし、発生と発表の区別が利用者に伝わるようにした。材料に発表時刻が無い場合（旧形式）は item.time へ倒し、それも無ければ併記しない。EEW は発表からの経過（「発表から約N分」）を既に出しており、絶対時刻の併記は行わない
14. **対応種別を A.A.S の全15種別へ広げ、追加10種別は汎用モデルで扱う**（2026-12-01、Aegis 系全体統一・段階 4）: 従来は5種別（地震・EEW・津波・警報・台風）以外を検証・SSE フィルタ・ストアの各段で無言で落としていた。洪水・土砂・竜巻・記録的短時間大雨・線状降水帯・火山・河川・ダム・熱中症・避難の10種別を追加し、どの段でも落とさないようにした。表示は専用レンダラを10個並べず、Android 版の GenericPayload / bosai の AdvisoryItem と同じ汎用モデル（種別ごとのラベル・色の表＋共通レンダラ `GenericEvents`）を採用した。種別ごとの変換はタイトル・本文行・時刻・出典への薄い写像だけにし、ラベル・色は Aegis Bot の embed を正とした（避難の警戒レベル色 L3 赤 / L4 紫 / L5 黒・レベル不明は橙・解除は灰、地区表示は10件＋ほかN地区、公式/非公式（Yahoo! フォールバック）の出典区別を含む）。時刻は報告のみの種別を「発表時刻」、河川・ダムを「観測時刻（observedAt）」とし、発生時刻と誤読される出し方はしない。通知は既存のデスクトップ通知経路にそのまま乗せ（ID は種別＋同一視キー、重複排除・鮮度判定・通知設定の有効/無効は既存種別と共通）、解除などの終端イベントは津波・警報と同じく通知しない。有効集合型（土砂・熱中症・避難）の解除はストアから取り除く。河川・ダムはハブ側の川の防災情報取り込みが本番で無効のため実イベントは届かないが、フィクスチャで正しく扱い、空・欠測の集合でもエラーにしない。単体テストは全15種別をパイプラインへ通す無言破棄ゼロ検証を含め 535 件

## ⚠ 未検証事項

- GUI の実機表示・Windows 実機での動作（開発環境が Linux のため。コンパイル＋単体テスト535件＋jar の `--version` スモークまでを確認済み）
- 汎用10種別の実イベントでの表示（河川・ダムはハブ側の取り込みが本番で無効のため実イベント自体が無く、他種別も含めフィクスチャ検証のみ）
- ライブネットワーク取得（開発VMでは Java プロセスの直接通信が制限されるため、旧版と同じく実データフィクスチャで代替検証）
- `build.bat` の Windows 実機実行（スクリプト内容は旧版と同等構成）

## 🌐 Aegis 系共通仕様

本コンポーネントは「Aegis 系共通仕様」（正本: aegis-bot リポジトリ
`docs/COMMON-SPEC.md`、2026-12-01 正式化）に従う。仕様本文は正本を
参照すること（写しは置かない）。本コンポーネント固有の例外は次の
とおり:

- **EEW の発表時刻は絶対時刻の行として出さない**（段階 2 の判断）:
  地震の詳細には「発表:」を併記するが、EEW では発表からの経過を
  注記（「発表から約N分が経過しています」）で伝える形にしている。
  発生時刻は EEW の同一視と到達予想に使う。
