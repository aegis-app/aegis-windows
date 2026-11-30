package aegiswin;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

// ========================================
// 📝 専用種別 (地震・津波・EEW) の出典行
// ========================================
// 📌 汎用種別 (GenericEvents) には種別ごとの出典行があるのに、
// 専用セクション (地震の詳細・津波・EEW) にはイベントごとの出典が
// 無かった (Aegis 系全体統一・段階 5 追補 G-2)。文言のモデルは
// Bot の src/attribution.ts (地震) と他クライアントの出典行
// (津波・EEW) に合わせ、形式は汎用種別と同じ
// 「出典: <機関>｜A.A.S 編集電文」に統一する
public final class Attribution {
    private Attribution() {}

    // 🌍 国外の提供機関の表示名 (Bot の QUAKE_AGENCY_LABELS と同一。
    // EMSC は CC BY 4.0 のクレジット形式で表示する)
    private static final Map<String, String> QUAKE_AGENCY_LABELS = Map.of(
            "cwa", "台湾中央気象署（CWA）",
            "usgs", "アメリカ地質調査所（USGS）",
            "emsc", "EMSC-CSEM",
            "bmkg", "インドネシア気象気候地球物理庁（BMKG）");

    // 📝 国内の既定表記 (Bot の DOMESTIC_AGENCY_TEXT と同一)
    public static final String DOMESTIC_AGENCY_TEXT = "気象庁・P2P地震情報";

    // 🌏 地震の出典表記 (機関名の列挙)。国内は既定表記。国外は
    // 統合された全経路 (sources) から国外機関を順に拾い、気象庁
    // 経路 (p2p / dmdss) が混ざれば「気象庁」も併記する。国外
    // 機関が 1 つも無ければ発表主体である気象庁の既定表記にする
    // (Bot の quakeAgencyText と同一規則)
    public static String quakeAgencyText(boolean foreign, List<String> sources) {
        if (!foreign) return DOMESTIC_AGENCY_TEXT;
        List<String> ids = sources == null ? List.of() : sources;
        boolean hasAgency = ids.stream().anyMatch(QUAKE_AGENCY_LABELS::containsKey);
        if (!hasAgency) return DOMESTIC_AGENCY_TEXT;
        LinkedHashSet<String> parts = new LinkedHashSet<>();
        for (String id : ids) {
            String agency = QUAKE_AGENCY_LABELS.get(id);
            if (agency != null) parts.add(agency);
            else if ("p2p".equals(id) || "dmdss".equals(id)) parts.add("気象庁");
        }
        return String.join("・", parts);
    }

    // 🌏 地震セクション末尾の出典行
    public static String quakeLine(boolean foreign, List<String> sources) {
        return "出典: " + quakeAgencyText(foreign, sources) + "｜A.A.S 編集電文";
    }

    // 🌊 津波セクション末尾の出典行
    public static String tsunamiLine() {
        return "出典: 気象庁・P2P地震情報（津波情報）｜A.A.S 編集電文";
    }

    // 🚨 EEW セクション末尾の出典行 (警報/予報は発表種別に合わせる)
    public static String eewLine(boolean isWarn) {
        return "出典: 気象庁 緊急地震速報（" + (isWarn ? "警報" : "予報") + "）｜A.A.S 編集電文";
    }

    // 📋 item 群から sources (寄与した全経路) の和集合を順序つきで集める
    static List<String> unionSources(Iterable<Map<String, Object>> items) {
        LinkedHashSet<String> ids = new LinkedHashSet<>();
        for (Map<String, Object> item : items) {
            for (Object s : Json.arr(item.get("sources"))) {
                String v = Json.str(s);
                if (!v.isEmpty()) ids.add(v);
            }
        }
        return new ArrayList<>(ids);
    }
}
