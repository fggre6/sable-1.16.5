package dev.ryanhcode.sable.sublevel.debug;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 独立调试日志写入器，直接写文件到 .sable/debug.log
 * 不依赖 log4j 配置，同时输出到 stdout 作为双保险
 */
public class SubLevelDebugLog {

    private static final String LOG_DIR = ".sable";
    private static final String LOG_FILE = LOG_DIR + "/debug.log";
    private static final SimpleDateFormat DATE_FMT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");

    private static PrintWriter writer = null;
    private static boolean initialized = false;
    private static long lastFlush = 0;

    static {
        init();
    }

    public static synchronized void init() {
        if (initialized) return;
        try {
            File dir = new File(LOG_DIR);
            if (!dir.exists()) dir.mkdirs();
            File file = new File(LOG_FILE);
            // 追加模式，不覆盖旧日志
            writer = new PrintWriter(new FileWriter(file, true), true);
            initialized = true;
            log("=== SubLevelDebugLog initialized, file=" + file.getAbsolutePath() + " ===");
        } catch (Exception e) {
            // 如果文件创建失败，仍然可以通过 stdout 输出
            System.err.println("[SubLevelDebugLog] Failed to init file logger: " + e);
            initialized = true; // 标记已尝试，避免反复重试
        }
    }

    /**
     * 写一条调试日志，同时输出到文件和 stdout
     */
    public static void log(String tag, String format, Object... args) {
        String msg;
        try {
            msg = String.format(format, args);
        } catch (Exception e) {
            msg = format + " [FORMAT ERROR: " + e.getMessage() + "]";
        }
        String line = "[" + DATE_FMT.format(new Date()) + "] [" + tag + "] " + msg;

        // 写文件
        if (writer != null) {
            try {
                writer.println(line);
                long now = System.currentTimeMillis();
                if (now - lastFlush > 1000) {
                    writer.flush();
                    lastFlush = now;
                }
            } catch (Exception ignored) {
            }
        }

        // 双保险：同时输出到 stdout
        System.out.println("[SABLE-DBG] " + line);
    }

    /** 简化版，tag 自动为 SUBLEVEL */
    public static void log(String format, Object... args) {
        log("SUBLEVEL", format, args);
    }

    /** 记录异常堆栈 */
    public static void logError(String tag, String message, Throwable throwable) {
        StringWriter sw = new StringWriter();
        throwable.printStackTrace(new PrintWriter(sw));
        log(tag, message + "\n" + sw.toString());
    }

    /** 强制刷新文件 */
    public static synchronized void flush() {
        if (writer != null) {
            try {
                writer.flush();
                lastFlush = System.currentTimeMillis();
            } catch (Exception ignored) {
            }
        }
    }
}
