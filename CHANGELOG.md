# 変更履歴

## Unreleased

### 変更
- 「Aegis 系共通仕様」の正式化に合わせ、DESIGN.md に共通仕様への参照と本コンポーネント固有の例外（EEW の発表時刻は経過注記で伝える）を明記した（Aegis 系全体統一・段階 5。コードの変更はない）

### 追加
- 対応種別を A.A.S の全15種別へ拡張した。新たに指定河川洪水予報・土砂災害警戒情報・竜巻注意情報・記録的短時間大雨情報・顕著な大雨に関する情報・火山情報・河川情報・ダム情報・熱中症警戒アラート・避難情報の10種別を受信し、ブリーフィング表示とデスクトップ通知の対象にした（従来は5種別以外を無言で落としていた）。追加種別は専用表示を並べず、種別ごとのラベル・色の表と共通レンダラによる汎用モデル（`GenericEvents`、Android 版・bosai と同方式）で表示する。ラベル・色は Aegis Bot の正典に合わせ、避難情報は警戒レベル色と公式/非公式の出典区別を含む。時刻は発表のみの種別を「発表時刻」、河川・ダムを「観測時刻」と明示する（Aegis 系全体統一・段階 4）
- 地震の詳細表示に発表時刻を併記するようにした（「発生 / 発表:」形式。Aegis 系全体統一・段階 2）

### 修正
- 津波ラベル（tsunamiKind の文言・grade の Unknown）の表示を Aegis Bot の正典へ統一した（ラベル表は TsunamiLabels に一本化。Aegis 系全体統一・段階 1）

## v1.0.0（2026-11-28）

### 追加

- 統一開発フロー（Issue テンプレート / PR テンプレート / CONTRIBUTING / CI）に沿ってリポジトリをゼロから再構築
- GitHub Actions CI（Ubuntu + Temurin 21 で `./build.sh` = コンパイル＋単体テスト＋jar＋`--version` スモーク）

### 変更

- 旧 v1.12.1 の全機能を再実装し、バージョンを 1.0.0 に振り直し（設定・データ形式の互換は維持）
- 旧 `Data` ファサードを廃止し、レコード/定数を `Models` へ分離。ドメインクラス名を短縮（`FetchCore` → `Http`、`QuakeData` → `Quakes`、`EewData` → `Eew`、`WeatherData` → `Weather`、`BriefingData` → `Briefing`、`RadarData` → `Radar`、`NewsData` → `News`、`NotifyData` → `Notify`、`Locations` → `Geo`）。振る舞い・表示・出力形式は旧と同一
- 単体テストを `DataTest` から `CoreTest` へ改名し、新 API 名へ移植（384件、全件合格）
