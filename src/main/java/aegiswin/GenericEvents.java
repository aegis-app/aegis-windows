package aegiswin;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// ========================================
// 📋 GenericEvents (汎用種別: 詳細モデルを持たない15種別の共通表示)
// ========================================
// 📌 A.A.S の20種別のうち、専用表示を持つ5種別 (quake / eew /
// tsunami / warning / typhoon) 以外の15種別 (flood / sediment /
// tornado / record-rain / linear-rain / volcano / river / dam /
// heat / evacuation / quake-advisory / weather-info /
// power-outage / telecom-outage / road-closure) を、種別ごとのラベル・色の表と1つの共通
// レンダラで扱う (Android 版の GenericPayload、bosai の
// AdvisoryItem と同じ汎用モデル。Aegis 系全体統一・段階 4)。
// 専用変換を10個並べるのではなく、変換は「タイトル・本文行・
// 時刻ラベル・出典行」への薄い写像だけを種別ごとに持ち、表示
// (Section) と通知 (NotifyEvent) は共通形から組み立てる。
// 📝 ラベル・色の正は Aegis Bot の embed (aegis-bot src/embeds/
// <種別>.ts)。色は16進文字列で保持し、Section の level は色から
// 導く (danger / warn / ok / info)。
// 🕐 時刻ラベルは種別の性質で固定する: 報告のみの種別は
// 「発表時刻」、河川・ダムは観測値のため「観測時刻」。発生時刻と
// 誤読される出し方はしない (共通仕様 §2)。
// 📌 河川・ダムはハブ側の川の防災情報取り込みが本番で無効の
// ため実イベントは届かないが、フィクスチャで正しく扱い、
// 空・欠落の集合でもエラーにしない。
public final class GenericEvents {
    private GenericEvents() {}

    // 📦 A.A.S の全20種別 (ハブ src/types.ts の EVENT_KINDS と同一)
    public static final List<String> ALL_KINDS = List.of(
            "quake", "eew", "tsunami", "warning", "typhoon",
            "flood", "sediment", "tornado", "record-rain", "linear-rain",
            "volcano", "river", "dam", "heat", "evacuation",
            "quake-advisory", "weather-info", "power-outage", "telecom-outage",
            "road-closure");

    // 📋 汎用モデルで扱う15種別
    public static final List<String> GENERIC_KINDS = List.of(
            "flood", "sediment", "tornado", "record-rain", "linear-rain",
            "volcano", "river", "dam", "heat", "evacuation",
            "quake-advisory", "weather-info", "power-outage", "telecom-outage",
            "road-closure");

    private static final Set<String> GENERIC_SET = new LinkedHashSet<>(GENERIC_KINDS);

    // 🏃 避難情報の地区表示上限 (Bot の EVACUATION_DISTRICT_LIMIT と同一)
    static final int EVACUATION_DISTRICT_LIMIT = 10;

    // 🔌 停電情報の市区町村表示上限 (超過分は「ほかN市区町村」と明示する)
    static final int POWER_OUTAGE_MUNICIPALITY_LIMIT = 10;

    // 📶 通信障害情報の影響エリア表示上限 (超過分は「ほかNエリア」と明示する)
    static final int TELECOM_OUTAGE_AREA_LIMIT = 10;

    // 🌊 洪水予報の観測所表示上限 (Bot と同一)
    static final int FLOOD_STATION_LIMIT = 8;

    public static boolean isGenericKind(String kind) {
        return kind != null && GENERIC_SET.contains(kind);
    }

    // 🏷️ 種別名 (bosai の KIND_LABELS / ハブの種別名と同一)
    public static String kindLabel(String kind) {
        return switch (kind == null ? "" : kind) {
            case "quake" -> "地震情報";
            case "eew" -> "緊急地震速報";
            case "tsunami" -> "津波情報";
            case "warning" -> "気象警報・注意報";
            case "typhoon" -> "台風情報";
            case "flood" -> "指定河川洪水予報";
            case "sediment" -> "土砂災害警戒情報";
            case "tornado" -> "竜巻注意情報";
            case "record-rain" -> "記録的短時間大雨情報";
            case "linear-rain" -> "顕著な大雨に関する情報";
            case "volcano" -> "火山情報";
            case "river" -> "河川情報";
            case "dam" -> "ダム情報";
            case "heat" -> "熱中症警戒アラート";
            case "evacuation" -> "避難情報";
            case "quake-advisory" -> "地震関連の臨時・解説情報";
            case "weather-info" -> "気象情報";
            case "power-outage" -> "停電情報";
            case "telecom-outage" -> "通信障害情報";
            case "road-closure" -> "道路規制情報";
            default -> "防災情報";
        };
    }

    // 🏷️ セクション見出し・通知タイトルに付ける絵文字 (既存5種別の
    // 見出しの流儀に合わせる)
    static String emoji(String kind) {
        return switch (kind == null ? "" : kind) {
            case "flood" -> "🌊";
            case "sediment" -> "🏔️";
            case "tornado" -> "🌪️";
            case "record-rain", "linear-rain" -> "🌧️";
            case "volcano" -> "🌋";
            case "river", "dam" -> "🏞️";
            case "heat" -> "🌡️";
            case "evacuation" -> "🏃";
            case "quake-advisory" -> "🌏";
            case "weather-info" -> "🌦️";
            case "power-outage" -> "🔌";
            case "telecom-outage" -> "📶";
            case "road-closure" -> "🛣️";
            default -> "📢";
        };
    }

    // ----------------------------------------
    // 📋 共通形 (タイトル・本文行・時刻・出典)
    // ----------------------------------------
    // 📝 timeLabel は「発表時刻」または「観測時刻」で固定し、timeText は
    // 表示用の原表記 (ISO は JST 表記へ整形済み)。released は解除・
    // 全解除などの終端イベント (表示はするが通知はしない)
    public record GenericEvent(String kind, String key, String color, String title,
                               List<String> lines, String timeLabel, String timeText,
                               long timeMs, boolean released, String sourceLine) {}

    // 🎨 Bot の色 (16進) から Section の level を導く
    static String levelOf(String color) {
        return switch (color == null ? "" : color) {
            case "#d32f2f", "#8e24aa", "#212121" -> "danger";
            case "#ef6c00", "#e64a19", "#f9a825", "#5e35b1" -> "warn";
            case "#43a047" -> "ok";
            default -> "info";
        };
    }

    // ----------------------------------------
    // 🕐 時刻ヘルパー
    // ----------------------------------------
    // 🕐 ハブの時刻表記 (JST テキスト "2026/11/26 11:20[:00]" /
    // ISO 8601) を epoch ミリ秒へ。解釈できなければ -1
    static long timeMsOf(String value) {
        if (value == null || value.isEmpty()) return -1;
        long ms = Http.parseP2pTimeMs(value);
        if (ms < 0 && value.length() == 16) ms = Http.parseP2pTimeMs(value + ":00");
        if (ms < 0) ms = Http.parseJmaTimeMs(value);
        return ms;
    }

    // 🕐 表示用の時刻表記。ISO 8601 は JST の "yyyy/MM/dd HH:mm" へ
    // 整形し、JST テキストは原表記のまま使う
    static String displayTime(String value) {
        if (value == null) return "";
        String text = value.trim();
        if (text.contains("T")) {
            long ms = Http.parseJmaTimeMs(text);
            if (ms >= 0) {
                java.text.SimpleDateFormat format =
                        new java.text.SimpleDateFormat("yyyy/MM/dd HH:mm", java.util.Locale.JAPAN);
                format.setTimeZone(java.util.TimeZone.getTimeZone("Asia/Tokyo"));
                return format.format(new java.util.Date(ms));
            }
        }
        return text;
    }

    // 📝 メタ行: 空でない部品だけを「 ／ 」でつなぐ
    private static String metaLine(String... parts) {
        List<String> kept = new ArrayList<>();
        for (String part : parts) if (part != null && !part.isEmpty()) kept.add(part);
        return String.join(" ／ ", kept);
    }

    // 📝 見出し文＋本文の行 (本文が見出しと同一なら見出しだけ)
    private static void addTextLines(List<String> lines, String headline, String text) {
        if (headline != null && !headline.isEmpty()) lines.add(headline);
        if (text != null && !text.isEmpty() && !text.equals(headline)) lines.add(text);
    }

    private static void addMeta(List<String> lines, String meta) {
        if (!meta.isEmpty()) lines.add(meta);
    }

    // ----------------------------------------
    // 🎨 種別ごとの色 (Bot の embed が正)
    // ----------------------------------------
    static String floodColor(int severity, boolean cancelled) {
        if (cancelled || severity <= 0) return "#43a047";
        if (severity >= 5) return "#8e24aa";
        if (severity == 4) return "#d32f2f";
        if (severity == 3) return "#ef6c00";
        return "#f9a825";
    }

    static String volcanoColor(String category, Double level) {
        if ("噴火速報".equals(category)) return "#d32f2f";
        if (level != null && level >= 4) return "#d32f2f";
        if (level != null && level >= 3) return "#ef6c00";
        if ("噴火警報・予報".equals(category)) return "#ef6c00";
        return "#607d8b";
    }

    static String riverColor(double stateSeverity) {
        if (stateSeverity >= 5) return "#8e24aa";
        if (stateSeverity == 4) return "#d32f2f";
        if (stateSeverity == 3) return "#e64a19";
        if (stateSeverity == 2) return "#ef6c00";
        if (stateSeverity == 1) return "#f9a825";
        if (stateSeverity < 0) return "#757575";
        return "#42a5f5";
    }

    static String heatColor(double level) {
        if (level >= 3) return "#8e24aa";
        if (level == 2) return "#d32f2f";
        if (level == 1) return "#ef6c00";
        return "#757575";
    }

    // 🏃 避難情報の色: 発令中は警戒レベルの公式色 (3=赤 #d32f2f /
    // 4=紫 #8e24aa / 5=黒 #212121)、レベル不明は警戒色の橙、
    // 解除は灰 (Bot の evacuationColor と同一)
    static String evacuationColor(String status, Double maxLevel) {
        if ("lifted".equals(status)) return "#78909c";
        if (maxLevel != null) {
            if (maxLevel == 5) return "#212121";
            if (maxLevel == 4) return "#8e24aa";
            if (maxLevel == 3) return "#d32f2f";
        }
        return "#ef6c00";
    }

    // ⚠️ 警戒レベルの名称 (3=高齢者等避難 / 4=避難指示 / 5=緊急安全確保)
    static String evacuationLevelLabel(double level) {
        if (level == 3) return "レベル3 高齢者等避難";
        if (level == 4) return "レベル4 避難指示";
        if (level == 5) return "レベル5 緊急安全確保";
        return "レベル" + (level == Math.floor(level) ? String.valueOf((long) level) : String.valueOf(level));
    }

    // 🌧️ 雨量の種別 (電文の文面上の区別: 「付近で約」は解析雨量、
    // 約なしの数値は観測。Bot の rainfallTypeLabel と同一)
    static String rainfallTypeLabel(String type) {
        if ("observed".equals(type)) return "観測";
        if ("analysis".equals(type)) return "解析雨量";
        return "";
    }

    // ----------------------------------------
    // 🔀 変換: A.A.S イベント → 共通形
    // ----------------------------------------
    // 変換は「A.A.S が持っている情報だけ」で正直に行い、値を補完
    // しない。種別ごとの差はタイトル・本文行・時刻・出典の写像だけ
    public static GenericEvent fromEvent(Map<String, Object> event) {
        String kind = Json.str(event.get("kind"));
        String key = Json.str(event.get("key"));
        return switch (kind) {
            case "flood" -> flood(event, key);
            case "sediment" -> sediment(event, key);
            case "tornado" -> tornado(event, key);
            case "record-rain" -> recordRain(event, key);
            case "linear-rain" -> linearRain(event, key);
            case "volcano" -> volcano(event, key);
            case "river" -> river(event, key);
            case "dam" -> dam(event, key);
            case "heat" -> heat(event, key);
            case "evacuation" -> evacuation(event, key);
            case "quake-advisory" -> quakeAdvisory(event, key);
            case "weather-info" -> weatherInfo(event, key);
            case "power-outage" -> powerOutage(event, key);
            case "telecom-outage" -> telecomOutage(event, key);
            case "road-closure" -> roadClosure(event, key);
            default -> null;
        };
    }

    // 📌 発表系の共通の締め: 時刻は reportDatetime (無ければ time)
    private static GenericEvent report(String kind, String key, String color, String title,
                                       List<String> lines, Map<String, Object> event, boolean released,
                                       String sourceLine) {
        String report = Json.str(event.get("reportDatetime"));
        if (report.isEmpty()) report = Json.str(event.get("time"));
        return new GenericEvent(kind, key, color, title, lines, "発表時刻", displayTime(report),
                timeMsOf(report), released, sourceLine);
    }

    private static final String JMA_SOURCE = "出典: 気象庁｜A.A.S 編集電文";
    private static final String RIVER_SOURCE = "出典: 国土交通省 川の防災情報｜A.A.S 編集電文";
    private static final String ROAD_MLIT_SOURCE = "出典: 国土交通省 道路情報提供システム｜A.A.S 編集電文";
    private static final String ROAD_NEXCO_SOURCE = "出典: NEXCO東日本｜A.A.S 編集電文";
    private static final String HEAT_SOURCE = "出典: 環境省熱中症予防情報サイトからの提供情報を利用｜A.A.S 編集電文";

    // 🌊 指定河川洪水予報
    private static GenericEvent flood(Map<String, Object> event, String key) {
        int severity = (int) Json.dbl(event.get("severity"), 0);
        boolean cancelled = Json.bool(event.get("cancelled"));
        String title = Json.str(event.get("title"));
        if (title.isEmpty()) title = (Json.str(event.get("river")) + " " + Json.str(event.get("category"))).trim();
        if (cancelled) title += "（解除）";
        List<String> lines = new ArrayList<>();
        List<String> rivers = new ArrayList<>();
        for (Object riverObj : Json.arr(event.get("rivers"))) {
            String river = Json.str(riverObj);
            if (!river.isEmpty()) rivers.add(river);
        }
        addMeta(lines, metaLine(
                rivers.isEmpty() ? null : "対象河川: " + String.join("、", rivers),
                Json.str(event.get("area")).isEmpty() ? null : "予報区域: " + Json.str(event.get("area")),
                Json.str(event.get("category")).isEmpty() ? null : "種別: " + Json.str(event.get("category")),
                Json.str(event.get("office")).isEmpty() ? null : "発表官署: " + Json.str(event.get("office"))));
        addTextLines(lines, Json.str(event.get("headline")), Json.str(event.get("text")));
        List<Object> stations = Json.arr(event.get("stations"));
        if (!stations.isEmpty()) {
            List<String> parts = new ArrayList<>();
            for (Object stationObj : stations.subList(0, Math.min(FLOOD_STATION_LIMIT, stations.size()))) {
                Map<String, Object> station = Json.obj(stationObj);
                List<String> part = new ArrayList<>();
                part.add(Json.str(station.get("name")));
                if (!Json.str(station.get("waterLevel")).isEmpty()) part.add("水位 " + Json.str(station.get("waterLevel")) + "m");
                if (!Json.str(station.get("condition")).isEmpty()) part.add(Json.str(station.get("condition")));
                parts.add(String.join(" / ", part));
            }
            int rest = stations.size() - parts.size();
            lines.add("対象観測所の現況: " + String.join("、", parts) + (rest > 0 ? " ほか" + rest + "観測所" : ""));
        }
        return report("flood", key, floodColor(severity, cancelled), title, lines, event, cancelled, JMA_SOURCE);
    }

    // 🏔️ 土砂災害警戒情報 (有効集合型。解除は released で届く)
    private static GenericEvent sediment(Map<String, Object> event, String key) {
        boolean released = Json.bool(event.get("released"));
        String title = "土砂災害警戒情報 " + Json.str(event.get("prefName")) + " " + Json.str(event.get("cityName"))
                + (released ? "（解除）" : "");
        List<String> lines = new ArrayList<>();
        if (!Json.str(event.get("headline")).isEmpty()) lines.add(Json.str(event.get("headline")));
        return report("sediment", key, released ? "#43a047" : "#d32f2f", title.trim(), lines, event, released, JMA_SOURCE);
    }

    // 🌪️ 竜巻注意情報
    private static GenericEvent tornado(Map<String, Object> event, String key) {
        List<String> lines = new ArrayList<>();
        List<String> areas = strList(event.get("areas"));
        addMeta(lines, metaLine(
                areas.isEmpty() ? null : "対象地域: " + String.join("、", areas),
                Json.str(event.get("office")).isEmpty() ? null : "発表官署: " + Json.str(event.get("office")),
                Json.str(event.get("validUntil")).isEmpty() ? null : "有効期限: " + displayTime(Json.str(event.get("validUntil")))));
        addTextLines(lines, Json.str(event.get("headline")), Json.str(event.get("text")));
        String title = Json.bool(event.get("witnessed")) ? "竜巻注意情報（目撃情報あり）" : "竜巻注意情報";
        return report("tornado", key, "#e64a19", title, lines, event, false, JMA_SOURCE);
    }

    // 🌧️ 記録的短時間大雨情報
    private static GenericEvent recordRain(Map<String, Object> event, String key) {
        List<String> lines = new ArrayList<>();
        List<String> areas = strList(event.get("areas"));
        String type = rainfallTypeLabel(Json.str(event.get("rainfallType")));
        String rain = null;
        if (!Json.str(event.get("rainfallLabel")).isEmpty()) {
            rain = "雨量（1時間）: " + Json.str(event.get("rainfallLabel")) + (type.isEmpty() ? "" : "（" + type + "）");
        }
        addMeta(lines, metaLine(
                Json.str(event.get("station")).isEmpty() ? null : "地点: " + Json.str(event.get("station")),
                rain,
                areas.isEmpty() ? null : "対象地域: " + String.join("、", areas)));
        addTextLines(lines, Json.str(event.get("headline")), Json.str(event.get("text")));
        return report("record-rain", key, "#5e35b1", "記録的短時間大雨情報", lines, event, false, JMA_SOURCE);
    }

    // 🌧️ 顕著な大雨に関する情報 (線状降水帯)
    private static GenericEvent linearRain(Map<String, Object> event, String key) {
        List<String> lines = new ArrayList<>();
        List<String> areas = strList(event.get("areas"));
        addMeta(lines, metaLine(
                areas.isEmpty() ? null : "対象地域: " + String.join("、", areas),
                Json.str(event.get("office")).isEmpty() ? null : "発表官署: " + Json.str(event.get("office"))));
        addTextLines(lines, Json.str(event.get("headline")), Json.str(event.get("text")));
        String title = Json.str(event.get("title"));
        if (title.isEmpty()) title = "顕著な大雨に関する情報";
        return report("linear-rain", key, "#5e35b1", title, lines, event, false, JMA_SOURCE);
    }

    // 🌋 火山情報
    private static GenericEvent volcano(Map<String, Object> event, String key) {
        Double level = event.get("level") instanceof Number ? ((Number) event.get("level")).doubleValue() : null;
        List<String> lines = new ArrayList<>();
        String levelLabel = null;
        if (level != null) {
            levelLabel = "レベル" + (level == Math.floor(level) ? String.valueOf((long) level.doubleValue()) : String.valueOf(level))
                    + (Json.str(event.get("levelName")).isEmpty() ? "" : "（" + Json.str(event.get("levelName")) + "）");
        }
        List<String> areas = strList(event.get("areas"));
        addMeta(lines, metaLine(
                levelLabel == null ? null : "噴火警戒レベル: " + levelLabel,
                areas.isEmpty() ? null : "対象市町村: " + String.join("、", areas)));
        addTextLines(lines, Json.str(event.get("headline")), Json.str(event.get("text")));
        String title = (Json.str(event.get("volcanoName")) + " " + Json.str(event.get("category"))).trim();
        return report("volcano", key, volcanoColor(Json.str(event.get("category")), level), title, lines, event, false, JMA_SOURCE);
    }

    // 🏞️ 河川観測値 (観測時刻のみを持つスナップショット型)
    private static GenericEvent river(Map<String, Object> event, String key) {
        String metric = Json.str(event.get("metric"));
        boolean isLevel = !"rain".equals(metric);
        Double value = event.get("value") instanceof Number ? ((Number) event.get("value")).doubleValue() : null;
        List<String> lines = new ArrayList<>();
        String current;
        if (isLevel) {
            current = value != null ? "現在水位: " + trimNum(value) + "m" : "現在水位: 欠測";
            Map<String, Object> thresholds = Json.obj(event.get("thresholds"));
            List<String> parts = new ArrayList<>();
            addThreshold(parts, thresholds, "standby", "水防団待機");
            addThreshold(parts, thresholds, "caution", "氾濫注意");
            addThreshold(parts, thresholds, "refuge", "避難判断");
            addThreshold(parts, thresholds, "danger", "氾濫危険");
            addThreshold(parts, thresholds, "flood", "氾濫発生");
            if (!parts.isEmpty()) lines.add("基準水位: " + String.join(" / ", parts));
        } else {
            List<String> parts = new ArrayList<>();
            if (value != null) parts.add("時間雨量: " + trimNum(value) + "mm");
            if (event.get("rain10m") instanceof Number) {
                parts.add("10分雨量: " + trimNum(((Number) event.get("rain10m")).doubleValue()) + "mm");
            }
            current = parts.isEmpty() ? "雨量: 欠測" : String.join(" ／ ", parts);
        }
        addMeta(lines, metaLine(
                Json.str(event.get("systemName")).isEmpty() ? null : "水系: " + Json.str(event.get("systemName")),
                current));
        lines.add("値は速報値（未精査）です。");
        String observed = Json.str(event.get("observedAt"));
        if (observed.isEmpty()) observed = Json.str(event.get("time"));
        String title = (Json.str(event.get("riverName")) + " " + Json.str(event.get("stationName"))
                + "（" + Json.str(event.get("levelState")) + "）").trim();
        double severity = Json.dbl(event.get("stateSeverity"), 0);
        return new GenericEvent("river", key, riverColor(severity), title, lines, "観測時刻",
                displayTime(observed), timeMsOf(observed), false, RIVER_SOURCE);
    }

    private static void addThreshold(List<String> parts, Map<String, Object> thresholds, String field, String label) {
        if (thresholds.get(field) instanceof Number) {
            parts.add(label + " " + trimNum(((Number) thresholds.get(field)).doubleValue()) + "m");
        }
    }

    // 🏞️ ダム諸量 (観測時刻のみを持つスナップショット型)
    private static GenericEvent dam(Map<String, Object> event, String key) {
        boolean discharging = Json.bool(event.get("discharging"));
        List<String> lines = new ArrayList<>();
        addMeta(lines, metaLine(
                Json.str(event.get("systemName")).isEmpty() ? null : "水系: " + Json.str(event.get("systemName")),
                "貯水率: " + numOrMissing(event.get("storageRate"), "%"),
                "貯水位: " + numOrMissing(event.get("storageLevel"), "m"),
                "全流入量: " + numOrMissing(event.get("inflow"), "m³/s"),
                "全放流量: " + numOrMissing(event.get("outflow"), "m³/s")));
        lines.add("値は速報値（未精査）です。");
        String observed = Json.str(event.get("observedAt"));
        if (observed.isEmpty()) observed = Json.str(event.get("time"));
        String title = (Json.str(event.get("name")) + "（" + Json.str(event.get("riverName")) + "） "
                + (discharging ? "放流中" : "放流停止")).trim();
        return new GenericEvent("dam", key, discharging ? "#ef6c00" : "#42a5f5", title, lines, "観測時刻",
                displayTime(observed), timeMsOf(observed), false, RIVER_SOURCE);
    }

    private static String numOrMissing(Object value, String unit) {
        return value instanceof Number ? trimNum(((Number) value).doubleValue()) + unit : "欠測";
    }

    // 🌡️ 熱中症警戒アラート (有効集合型。解除は released で届く)
    private static GenericEvent heat(Map<String, Object> event, String key) {
        double level = Json.dbl(event.get("level"), 0);
        boolean released = Json.bool(event.get("released"));
        List<String> lines = new ArrayList<>();
        List<String> targets = new ArrayList<>();
        Map<String, Object> target1 = Json.obj(event.get("target1"));
        Map<String, Object> target2 = Json.obj(event.get("target2"));
        if (Json.dbl(target1.get("flag"), 0) >= 1) targets.add("当日（" + Json.str(target1.get("date")) + "）");
        if (Json.dbl(target2.get("flag"), 0) >= 1) targets.add("翌日（" + Json.str(target2.get("date")) + "）");
        String wbgt = null;
        if (event.get("maxWbgt") instanceof Number) {
            wbgt = "日最高WBGT: " + trimNum(((Number) event.get("maxWbgt")).doubleValue())
                    + (Json.str(event.get("maxWbgtStation")).isEmpty() ? "" : "（" + Json.str(event.get("maxWbgtStation")) + "）");
        }
        addMeta(lines, metaLine(
                Json.str(event.get("prefName")).isEmpty() ? null : "都道府県: " + Json.str(event.get("prefName")),
                targets.isEmpty() ? null : "対象日: " + String.join(" / ", targets),
                wbgt));
        String title = (Json.str(event.get("levelName")) + " " + Json.str(event.get("areaName"))).trim();
        return report("heat", key, heatColor(level), title, lines, event, released, HEAT_SOURCE);
    }

    // 🏃 避難情報 (有効集合型。解除は status: "lifted" で届く)
    private static GenericEvent evacuation(Map<String, Object> event, String key) {
        boolean lifted = "lifted".equals(Json.str(event.get("status")));
        Double maxLevel = event.get("maxLevel") instanceof Number ? ((Number) event.get("maxLevel")).doubleValue() : null;
        String place = Json.str(event.get("prefName")) + Json.str(event.get("cityName"));
        String title = lifted ? "避難情報 解除 " + place : "避難情報 " + place;
        List<String> lines = new ArrayList<>();
        boolean official = Json.bool(event.get("official"));
        // ⚠️ 非公式ソース (Yahoo! フォールバック) は公式発表と取り
        // 違えないよう本文で明示する (Bot の規則と同一)
        if (!official) {
            lines.add("⚠ 非公式ソース: この情報は公式ポータル由来ではありません。避難の判断は自治体・都道府県の公式発表を確認してください");
        }
        if (!lifted && maxLevel != null) lines.add("警戒レベル: " + evacuationLevelLabel(maxLevel));
        if (!Json.str(event.get("headline")).isEmpty()) lines.add(Json.str(event.get("headline")));
        List<Object> districts = Json.arr(event.get("districts"));
        if (!districts.isEmpty()) {
            List<String> parts = new ArrayList<>();
            for (Object districtObj : districts.subList(0, Math.min(EVACUATION_DISTRICT_LIMIT, districts.size()))) {
                Map<String, Object> district = Json.obj(districtObj);
                String name = Json.str(district.get("name"));
                parts.add(Json.str(district.get("category")).isEmpty() ? name : name + "（" + Json.str(district.get("category")) + "）");
            }
            int rest = districts.size() - parts.size();
            lines.add("対象地区（" + districts.size() + "地区）: " + String.join("、", parts) + (rest > 0 ? " ほか" + rest + "地区" : ""));
        }
        List<String> totals = new ArrayList<>();
        if (event.get("totalHouseholds") instanceof Number) {
            totals.add("対象世帯数: " + (long) ((Number) event.get("totalHouseholds")).doubleValue() + "世帯");
        }
        if (event.get("totalPeople") instanceof Number) {
            totals.add("対象人数: " + (long) ((Number) event.get("totalPeople")).doubleValue() + "人");
        }
        if (!totals.isEmpty()) lines.add(String.join(" ／ ", totals));
        // 🔗 出典ラベルは由来に合わせる: 公式は「<都道府県>防災
        // ポータル」、非公式フォールバックは媒体名そのもの
        String sourceLine = official
                ? "出典: " + Json.str(event.get("prefName")) + "防災ポータル｜A.A.S 編集電文"
                : "出典: Yahoo!天気・災害｜A.A.S 編集電文";
        String announced = Json.str(event.get("announcedAt"));
        if (announced.isEmpty()) announced = Json.str(event.get("time"));
        return new GenericEvent("evacuation", key, evacuationColor(Json.str(event.get("status")), maxLevel), title,
                lines, "発表時刻", displayTime(announced), timeMsOf(announced), lifted, sourceLine);
    }

    // 🌏 地震関連の臨時・解説情報の系統名 (ハブの category の表示名)
    static String quakeAdvisoryCategoryLabel(String category) {
        return switch (category == null ? "" : category) {
            case "nankai-temporary" -> "南海トラフ地震臨時情報";
            case "nankai-commentary" -> "南海トラフ地震関連解説情報";
            case "hokkaido-sanriku" -> "北海道・三陸沖後発地震注意情報";
            default -> "地震関連の臨時・解説情報";
        };
    }

    // 🌏 地震関連の臨時・解説情報の色: 臨時情報のキーワードで決め、
    // キーワードが無い系統 (解説情報・北海道三陸沖) は系統で決める
    static String quakeAdvisoryColor(String category, String keyword) {
        if ("巨大地震警戒".equals(keyword)) return "#d32f2f";
        if ("巨大地震注意".equals(keyword)) return "#ef6c00";
        if ("調査中".equals(keyword)) return "#f9a825";
        if ("調査終了".equals(keyword)) return "#43a047";
        if ("hokkaido-sanriku".equals(category)) return "#ef6c00";
        return "#607d8b";
    }

    // 🌏 地震関連の臨時・解説情報 (南海トラフ臨時情報・関連解説情報・
    // 北海道・三陸沖後発地震注意情報)
    private static GenericEvent quakeAdvisory(Map<String, Object> event, String key) {
        String category = Json.str(event.get("category"));
        String keyword = Json.str(event.get("keyword"));
        List<String> lines = new ArrayList<>();
        addMeta(lines, metaLine(
                "分類: " + quakeAdvisoryCategoryLabel(category),
                keyword.isEmpty() ? null : "キーワード: " + keyword,
                Json.str(event.get("office")).isEmpty() ? null : "発表官署: " + Json.str(event.get("office"))));
        addTextLines(lines, Json.str(event.get("headline")), Json.str(event.get("text")));
        String title = Json.str(event.get("title"));
        if (title.isEmpty()) title = quakeAdvisoryCategoryLabel(category);
        return report("quake-advisory", key, quakeAdvisoryColor(category, keyword), title, lines, event, false, JMA_SOURCE);
    }

    // 🌦️ 気象情報の色 (分類ごと)
    static String weatherInfoColor(String category) {
        return switch (category == null ? "" : category) {
            case "台風" -> "#d32f2f";
            case "大雨", "高温" -> "#ef6c00";
            case "大雪・暴風雪" -> "#5e35b1";
            case "少雨" -> "#f9a825";
            case "低温" -> "#42a5f5";
            default -> "#607d8b";
        };
    }

    // 🌦️ 気象情報 (顕著な大雨以外の大雨・大雪・台風・高温・低温・
    // 少雨・早期天候などの気象情報電文)
    private static GenericEvent weatherInfo(Map<String, Object> event, String key) {
        String category = Json.str(event.get("category"));
        List<String> lines = new ArrayList<>();
        List<String> areas = strList(event.get("areas"));
        addMeta(lines, metaLine(
                category.isEmpty() ? null : "分類: " + category,
                areas.isEmpty() ? null : "対象地域: " + String.join("、", areas),
                Json.str(event.get("office")).isEmpty() ? null : "発表官署: " + Json.str(event.get("office"))));
        addTextLines(lines, Json.str(event.get("headline")), Json.str(event.get("text")));
        String title = Json.str(event.get("title"));
        if (title.isEmpty()) title = "気象情報";
        return report("weather-info", key, weatherInfoColor(category), title, lines, event, false, JMA_SOURCE);
    }

    // 🔄 停電情報の遷移の表示名 (ハブが配信時にだけ付ける注記)
    static String powerOutageTransitionLabel(String transition) {
        return switch (transition == null ? "" : transition) {
            case "occurred" -> "新規発生";
            case "grew" -> "停電戸数が増加";
            case "shrank" -> "停電戸数が減少（部分復旧）";
            case "changed" -> "内訳が変化";
            case "recovered" -> "全復旧";
            default -> "";
        };
    }

    // 🔌 停電情報 (有効集合型。復旧は status: "recovered" の配信専用
    // イベントで届き、ストアからは取り除かれる)
    private static GenericEvent powerOutage(Map<String, Object> event, String key) {
        boolean recovered = "recovered".equals(Json.str(event.get("status")));
        String transition = powerOutageTransitionLabel(Json.str(event.get("transition")));
        List<String> lines = new ArrayList<>();
        String total = Json.str(event.get("totalHouseholdsLabel"));
        if (total.isEmpty() && event.get("totalHouseholds") instanceof Number) {
            total = "約" + (long) ((Number) event.get("totalHouseholds")).doubleValue() + "軒";
        }
        addMeta(lines, metaLine(
                recovered ? "状態: 復旧" : "状態: 停電中",
                transition.isEmpty() ? null : "遷移: " + transition,
                total.isEmpty() ? null : "合計停電戸数: " + total));
        List<Object> municipalities = Json.arr(event.get("municipalities"));
        if (!municipalities.isEmpty()) {
            List<String> parts = new ArrayList<>();
            for (Object municipalityObj : municipalities.subList(0, Math.min(POWER_OUTAGE_MUNICIPALITY_LIMIT, municipalities.size()))) {
                Map<String, Object> municipality = Json.obj(municipalityObj);
                String label = Json.str(municipality.get("householdsLabel"));
                if (label.isEmpty() && municipality.get("households") instanceof Number) {
                    label = (long) ((Number) municipality.get("households")).doubleValue() + "戸";
                }
                String part = Json.str(municipality.get("name")) + (label.isEmpty() ? "" : " " + label);
                List<Object> districts = Json.arr(municipality.get("districts"));
                if (!districts.isEmpty()) {
                    List<String> districtParts = new ArrayList<>();
                    for (Object districtObj : districts) {
                        Map<String, Object> district = Json.obj(districtObj);
                        String districtLabel = Json.str(district.get("householdsLabel"));
                        districtParts.add(Json.str(district.get("name")) + (districtLabel.isEmpty() ? "" : " " + districtLabel));
                    }
                    part += "（" + String.join("、", districtParts) + "）";
                }
                parts.add(part);
            }
            int rest = municipalities.size() - parts.size();
            lines.add("停電中の市区町村: " + String.join("、", parts) + (rest > 0 ? " ほか" + rest + "市区町村" : ""));
        }
        if (!Json.str(event.get("sourceUrl")).isEmpty()) lines.add("出典ページ: " + Json.str(event.get("sourceUrl")));
        String utilityName = Json.str(event.get("utilityName"), "電力会社");
        String title = (utilityName + " " + Json.str(event.get("prefName")) + " 停電情報" + (recovered ? "（復旧）" : "")).trim();
        String reported = Json.str(event.get("reportedAt"));
        if (reported.isEmpty()) reported = Json.str(event.get("time"));
        String sourceLine = "出典: " + utilityName + "｜A.A.S 編集電文";
        return new GenericEvent("power-outage", key, recovered ? "#43a047" : "#ef6c00", title, lines,
                "情報時刻", displayTime(reported), timeMsOf(reported), recovered, sourceLine);
    }


    // 📶 通信障害情報の状態の表示名 (ハブの状態値をそのまま出さず、
    // 出典の文言へ写す。degraded = ご利用しづらい / down = ご利用
    // いただけない / recovered = 復旧)
    static String telecomOutageStatusLabel(String status) {
        return switch (status == null ? "" : status) {
            case "degraded" -> "ご利用しづらい";
            case "down" -> "ご利用いただけない";
            case "recovered" -> "復旧";
            default -> "";
        };
    }

    // 📶 通信障害情報の色: 状態の梯子 (停電情報と同じ3色。
    // down = 赤 / degraded = 橙 / recovered = 緑)
    static String telecomOutageColor(String status) {
        return switch (status == null ? "" : status) {
            case "down" -> "#d32f2f";
            case "recovered" -> "#43a047";
            default -> "#ef6c00";
        };
    }

    // 📶 通信障害情報 (有効集合型。スコープは事業者。復旧は
    // status: "recovered" の配信専用イベントで届き、ストアからは
    // 取り除かれる。停電情報と同じ作法)
    private static GenericEvent telecomOutage(Map<String, Object> event, String key) {
        String status = Json.str(event.get("status"));
        boolean recovered = "recovered".equals(status);
        String statusLabel = telecomOutageStatusLabel(status);
        List<String> lines = new ArrayList<>();
        addMeta(lines, metaLine(
                statusLabel.isEmpty() ? null : "状態: " + statusLabel));
        List<Object> areas = Json.arr(event.get("areas"));
        if (!areas.isEmpty()) {
            List<String> parts = new ArrayList<>();
            for (Object areaObj : areas.subList(0, Math.min(TELECOM_OUTAGE_AREA_LIMIT, areas.size()))) {
                Map<String, Object> area = Json.obj(areaObj);
                String part = Json.str(area.get("name"));
                // 📍 県単位の状態はドコモの行だけが持つ。状態の無い行
                // には付けない (出典に無い状態を作らない)
                String areaStatus = telecomOutageStatusLabel(Json.str(area.get("status")));
                if (!areaStatus.isEmpty()) part += "（" + areaStatus + "）";
                parts.add(part);
            }
            int rest = areas.size() - parts.size();
            lines.add("影響エリア: " + String.join("、", parts) + (rest > 0 ? " ほか" + rest + "エリア" : ""));
        }
        if (!Json.str(event.get("detail")).isEmpty()) lines.add("概要: " + Json.str(event.get("detail")));
        if (!Json.str(event.get("startedAt")).isEmpty()) lines.add("発生時刻: " + displayTime(Json.str(event.get("startedAt"))));
        if (!Json.str(event.get("endedAt")).isEmpty()) lines.add("復旧時刻: " + displayTime(Json.str(event.get("endedAt"))));
        if (!Json.str(event.get("sourceUrl")).isEmpty()) lines.add("出典ページ: " + Json.str(event.get("sourceUrl")));
        String carrierName = Json.str(event.get("carrierName"), "通信事業者");
        String title = (carrierName + " 通信障害情報" + (recovered ? "（復旧）" : "")).trim();
        // 🕐 時刻は出典データの時点 (reportedAt。ドコモは出典に無い
        // ため null で、その場合は代表時刻 time へ倒す) を停電情報と
        // 同じく「情報時刻」と呼ぶ
        String reported = Json.str(event.get("reportedAt"));
        if (reported.isEmpty()) reported = Json.str(event.get("time"));
        String sourceLine = "出典: " + carrierName + "｜A.A.S 編集電文";
        return new GenericEvent("telecom-outage", key, telecomOutageColor(status), title, lines,
                "情報時刻", displayTime(reported), timeMsOf(reported), recovered, sourceLine);
    }

    // 🛣️ 道路規制情報の色: 原因分類 (category) で決める。Bot 側に
    // 正典が無いため本クライアントで新設した (判断記録 18)。
    // 事故・気象災害・緊急工事は警戒色、それ以外 (落下物・故障車・
    // 計画工事・その他) は情報色、解除は復旧色 (停電・通信障害の
    // 復旧と同じ #43a047)
    static String roadClosureColor(String category, boolean lifted) {
        if (lifted) return "#43a047";
        return switch (category == null ? "" : category) {
            case "accident", "weather-disaster", "emergency-work" -> "#ef6c00";
            default -> "#42a5f5";
        };
    }

    // 🛣️ 道路規制情報 (有効集合型。ハブは現在有効な通行止めの
    // スナップショットを持ち、消えた通行止めは status: "lifted" で
    // 1回だけ配信される。解除は配信専用イベントとしてストアから
    // 取り除き通知しない。停電情報・通信障害情報と同じ作法)
    private static GenericEvent roadClosure(Map<String, Object> event, String key) {
        boolean lifted = "lifted".equals(Json.str(event.get("status")));
        String roadName = Json.str(event.get("roadName"));
        String section = Json.str(event.get("section"));
        String title = Json.str(event.get("title"));
        if (title.isEmpty()) title = (roadName + " " + section + " 通行止").trim();
        if (lifted) title += "（解除）";
        List<String> lines = new ArrayList<>();
        String route = roadName;
        if (!route.isEmpty() && !Json.str(event.get("routeCode")).isEmpty()) {
            route += "（" + Json.str(event.get("routeCode")) + "）";
        }
        if (!route.isEmpty() && !Json.str(event.get("direction")).isEmpty()) {
            route += " " + Json.str(event.get("direction"));
        }
        addMeta(lines, metaLine(
                Json.str(event.get("prefecture")).isEmpty() ? null : "都道府県: " + Json.str(event.get("prefecture")),
                route.isEmpty() ? null : "路線: " + route,
                section.isEmpty() ? null : "区間: " + section,
                Json.str(event.get("causeText")).isEmpty() ? null : "原因: " + Json.str(event.get("causeText")),
                Json.str(event.get("administrator")).isEmpty() ? null : "管理者: " + Json.str(event.get("administrator"))));
        if (!Json.str(event.get("startedAt")).isEmpty()) lines.add("規制開始: " + displayTime(Json.str(event.get("startedAt"))));
        if (!Json.str(event.get("liftPlannedAt")).isEmpty()) lines.add("解除予定: " + displayTime(Json.str(event.get("liftPlannedAt"))));
        if (event.get("lengthKm") instanceof Number) {
            lines.add("規制延長: " + trimNum(((Number) event.get("lengthKm")).doubleValue()) + "km");
        }
        if (Json.bool(event.get("winter"))) lines.add("冬期通行規制");
        if (!Json.str(event.get("note")).isEmpty()) lines.add("備考: " + Json.str(event.get("note")));
        if (!Json.str(event.get("sourceUrl")).isEmpty()) lines.add("出典ページ: " + Json.str(event.get("sourceUrl")));
        // 🔗 出典行は提供元で切り替える (MLIT 一覧 / NEXCO東日本
        // 発表 RSS)。提供元の分からない形は MLIT 側へ倒す
        String sourceLine = "nexco-east-rss".equals(Json.str(event.get("provider")))
                ? ROAD_NEXCO_SOURCE : ROAD_MLIT_SOURCE;
        // 🕐 代表時刻 time は規制開始 (startedAt) → 発表
        // (announcedAt) → 取得時刻の順に倒れた値で、どれ由来か
        // 出典からは区別できないため、ラベルは中立な「情報時刻」
        // とする (停電情報・通信障害情報と同じ作法)
        String time = Json.str(event.get("time"));
        return new GenericEvent("road-closure", key, roadClosureColor(Json.str(event.get("category")), lifted), title,
                lines, "情報時刻", displayTime(time), timeMsOf(time), lifted, sourceLine);
    }

    private static List<String> strList(Object value) {
        List<String> out = new ArrayList<>();
        for (Object item : Json.arr(value)) {
            String text = Json.str(item);
            if (!text.isEmpty()) out.add(text);
        }
        return out;
    }

    // 🔢 数値の表示 (5.0 → "5" のように末尾ゼロを落とす)
    static String trimNum(double value) {
        if (value == Math.floor(value) && !Double.isInfinite(value)) return String.valueOf((long) value);
        return String.valueOf(value);
    }

    // ----------------------------------------
    // 🖥️ 表示 (Section) と 🔔 通知 (NotifyEvent) への共通組み立て
    // ----------------------------------------
    // 🖥️ 汎用イベント1件をカード表示用の Section にする。本文は
    // 本文行＋時刻行 (ラベルつき) ＋出典行の順
    public static Models.Section section(GenericEvent generic) {
        StringBuilder body = new StringBuilder();
        for (String line : generic.lines()) {
            if (body.length() > 0) body.append("\n");
            body.append(line);
        }
        if (!generic.timeText().isEmpty()) {
            if (body.length() > 0) body.append("\n");
            body.append(generic.timeLabel()).append(": ").append(generic.timeText());
        }
        if (!generic.sourceLine().isEmpty()) {
            if (body.length() > 0) body.append("\n");
            body.append(generic.sourceLine());
        }
        return new Models.Section(emoji(generic.kind()) + " " + generic.title(), body.toString(), levelOf(generic.color()));
    }

    // 🖥️ 保持中の汎用イベントを時刻の新しい順に Section 化する
    // (上限件数で打ち切る)。空の集合は空リスト (エラーにしない)
    public static List<Models.Section> sections(List<Map<String, Object>> events, int limit) {
        List<GenericEvent> generics = convertSorted(events);
        List<Models.Section> sections = new ArrayList<>();
        for (GenericEvent generic : generics) {
            if (limit > 0 && sections.size() >= limit) break;
            sections.add(section(generic));
        }
        return sections;
    }

    // 🔔 汎用イベント1件を通知用イベントにする。ID は種別＋同一視
    // キーで、重複排除 (Notify.filterNew) と鮮度判定 (Notify.isFresh)
    // は既存種別と同じ経路に乗る。解除・全解除などの終端イベントは
    // 通知しない (津波の解除・警報の解除と同じ規則)
    public static Models.NotifyEvent notifyEvent(GenericEvent generic) {
        if (generic == null || generic.released()) return null;
        StringBuilder body = new StringBuilder();
        for (String line : generic.lines()) {
            if (body.length() > 0) body.append("\n");
            body.append(line);
        }
        if (!generic.timeText().isEmpty()) {
            if (body.length() > 0) body.append("\n");
            body.append(generic.timeLabel()).append(": ").append(generic.timeText());
        }
        return new Models.NotifyEvent(generic.kind() + ":" + generic.key(), generic.kind(),
                emoji(generic.kind()) + " " + generic.title(), body.toString(), generic.timeMs());
    }

    // 🔔 保持中の汎用イベントから通知候補を作る (終端イベントは除く)
    public static List<Models.NotifyEvent> notifyEvents(List<Map<String, Object>> events) {
        List<Models.NotifyEvent> out = new ArrayList<>();
        for (GenericEvent generic : convertSorted(events)) {
            Models.NotifyEvent notify = notifyEvent(generic);
            if (notify != null) out.add(notify);
        }
        return out;
    }

    // ----------------------------------------
    // 📥 ストアからの取得 (REST 回収つき)
    // ----------------------------------------
    // 🖥️ 種別ごとに REST 回収してから保持分を Section 化する
    // (台風の typhoonSection と同じ作法)。未設定・失敗時は保持分
    // だけで答え、呼び出し側を落とさない
    public static List<Models.Section> sectionsFromStore(int limit) {
        try {
            if (!A2s.enabled()) return List.of();
            for (String kind : GENERIC_KINDS) A2s.refreshFromEvents(kind, 50);
            return sections(A2s.genericEvents(), limit);
        } catch (Exception e) {
            return List.of();
        }
    }

    // 🔔 種別ごとに REST 回収してから保持分を通知候補化する
    public static List<Models.NotifyEvent> notifyEventsFromStore() {
        for (String kind : GENERIC_KINDS) A2s.refreshFromEvents(kind, 50);
        return notifyEvents(A2s.genericEvents());
    }

    // 🔀 変換して時刻の新しい順に並べる (変換できないものは落とさない
    // 設計のため、ここに来るのは検証済みの汎用種別だけ)
    static List<GenericEvent> convertSorted(List<Map<String, Object>> events) {
        List<GenericEvent> generics = new ArrayList<>();
        if (events != null) {
            for (Map<String, Object> event : events) {
                GenericEvent generic = fromEvent(event);
                if (generic != null) generics.add(generic);
            }
        }
        generics.sort((a, b) -> Long.compare(b.timeMs(), a.timeMs()));
        return generics;
    }
}
