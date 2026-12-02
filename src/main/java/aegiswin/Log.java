package aegiswin;

import java.io.PrintStream;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

// ========================================
// 📝 Log (ログ出力)
// ========================================
// 📌 形式は Aegis ファミリー標準 (COMMON-SPEC §6、A.A.S ハブ
// src/util.ts / Discord Bot src/log.ts と同一):
//   `2026-12-02 14:19:33 JST [WARN] [a2s] 本文`
// - 時刻は JST の壁時計表記 (UTC の ISO は運用時に読みにくいため)
// - レベルタグ [INFO]/[WARN]/[ERROR] で grep と目視の両方をしやすくする
// - ソースタグ (コンポーネント名 = 呼び出しモジュール名) で発生元を
//   一目で分かるようにする
// ⚠️ ログに秘密情報を出さない: トークン等の認証情報は本文に含めない
// こと (呼び出し側の責務。URL にもトークンを載せない)。
public final class Log {
    private Log() {}

    public static final String INFO = "INFO";
    public static final String WARN = "WARN";
    public static final String ERROR = "ERROR";

    // 🕐 JST 壁時計表記 (例: 2026-12-02 14:19:33 JST)。端末のデフォルト
    // TZ に依存しないよう Asia/Tokyo を明示する
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'JST'", Locale.JAPAN)
                    .withZone(ZoneId.of("Asia/Tokyo"));

    // 🕐 時刻を JST 壁時計表記にする
    public static String formatLogTime(Instant instant) {
        return TIME_FORMAT.format(instant);
    }

    // 📝 1行分のログ文字列を組み立てる
    public static String formatLogLine(String level, String source, String message, Instant instant) {
        return formatLogTime(instant) + " [" + level + "] [" + source + "] " + message;
    }

    public static String formatLogLine(String level, String source, String message) {
        return formatLogLine(level, source, message, Instant.now());
    }

    // 🧯 エラーを原因チェーン (cause) まで 1 行に展開する。
    // 通信失敗は本体のメッセージだけでは切り分けられない (DNS なのか
    // 接続タイムアウトなのか TLS なのかは原因側にしか無い) ため、
    // 例外クラス名付きで最大4階層まで辿る。Java の getCause() は
    // Python の __cause__ / __context__ に相当する連鎖を返す。例:
    //   IllegalStateException: fetch failed ← ConnectException: Connection refused
    public static String describeError(Throwable err) {
        StringBuilder sb = new StringBuilder();
        Throwable cur = err;
        for (int depth = 0; depth < 4 && cur != null; depth++) {
            if (sb.length() > 0) sb.append(" ← ");
            String name = cur.getClass().getSimpleName();
            String message = cur.getMessage();
            sb.append(name);
            if (message != null && !message.isEmpty() && !message.equals(name)) {
                sb.append(": ").append(message);
            }
            cur = cur.getCause();
        }
        return sb.toString();
    }

    // 📝 INFO (標準出力)
    public static void info(String source, String message) {
        emit(System.out, INFO, source, message);
    }

    // 📝 WARN (標準エラー出力)
    public static void warn(String source, String message) {
        emit(System.err, WARN, source, message);
    }

    // 📝 ERROR (標準エラー出力)
    public static void error(String source, String message) {
        emit(System.err, ERROR, source, message);
    }

    // 📝 ERROR + 原因チェーン (標準エラー出力)
    public static void error(String source, String message, Throwable err) {
        emit(System.err, ERROR, source, message + ": " + describeError(err));
    }

    private static void emit(PrintStream out, String level, String source, String message) {
        out.println(formatLogLine(level, source, message));
    }
}
