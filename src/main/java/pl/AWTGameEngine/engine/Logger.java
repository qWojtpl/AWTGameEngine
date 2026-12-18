package pl.AWTGameEngine.engine;

import pl.AWTGameEngine.engine.enums.ConsoleColor;
import pl.AWTGameEngine.engine.helpers.TextUtils;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.Calendar;
import java.util.logging.*;

@SuppressWarnings("CallToPrintStackTrace")
public class Logger {

    private static final int TABLE_SIZE = 100;
    private static final int CLASS_NAME_SPACES = 26;
    private static int level = 0;
    private static boolean append = false;
    private static boolean logFile = false;
    private static String fileName;
    private static boolean callerClass = false;

    private static String lastLog = "";

    Logger() {

    }

    public static void info(String message) {
        log(1, "[INFO]", ConsoleColor.GREEN, message, ConsoleColor.RESET);
    }

    private static void julInfo(String message) {
        log(1, "[JUL]", ConsoleColor.CYAN, message, ConsoleColor.RESET);
    }

    public static void error(String message) {
        log(2, "[ERROR]", ConsoleColor.RED, message, ConsoleColor.RED);
    }

    public static void warning(String message) {
        log(3, "[WARN]", ConsoleColor.YELLOW, message, ConsoleColor.YELLOW);
    }

    public static void netInfo(String message, boolean server) {
        log(1, "[NET" + (server ? "-S" : "-C") + "]", ConsoleColor.BLUE, message, ConsoleColor.YELLOW);
    }

    public static void logTest(String message) {
        log(1, "[TEST]", ConsoleColor.PURPLE, message, ConsoleColor.RESET);
    }

    public static void log(int level, String prefix, ConsoleColor prefixColor, String message, ConsoleColor color) {
        if(Logger.level < level) {
            return;
        }
        lastLog = message;
        String className = "";
        if(callerClass) {
            int stackTraceIndex = 2;
            while(Thread.currentThread().getStackTrace()[stackTraceIndex].getClassName().equals(Logger.class.getName())) {
                stackTraceIndex++;
            }
            String[] split = Thread.currentThread().getStackTrace()[stackTraceIndex].getClassName().split("\\.");
            className = " [" + split[split.length - 1] + "]";
            className = TextUtils.getSpaces(className, CLASS_NAME_SPACES) + className;
        }
        prefix = prefix + TextUtils.getSpaces(prefix, 8);
        String output = getTimeString() + className + " ";
        if(logFile) {
            try(FileWriter writer = new FileWriter(getLogFile(), append)) {
                writer.write(output + prefix + message + "\n");
            } catch(IOException e) {
                System.out.println("Exception while saving log: " + message);
                e.printStackTrace();
            }
            if(!append) {
                append = true;
            }
        }
        System.out.print("\r" + output + prefixColor.value + prefix + color.value + message + "\n" + ConsoleColor.RESET.value);
        CommandConsole.pass();
    }

    public static void exception(String message, Throwable exception) {
        if(exception instanceof InvocationTargetException && exception.getCause() != null) {
            exception = exception.getCause();
        }
        String title = exception.getClass().getSimpleName() + ": " + exception.getMessage();
        message += "\n┌" + TextUtils.getCharacters('─', "", TABLE_SIZE - 2) + "┐\n"; // top
        message += "│ " + title + ((title.length() <= TABLE_SIZE - 4) ? (TextUtils.getSpaces(title, TABLE_SIZE - 4) + " │") : "");
        StringBuilder messageBuilder = new StringBuilder(message);
        for(StackTraceElement element : exception.getStackTrace()) {
            messageBuilder.append("\n│     ");
            messageBuilder.append(element.toString());
            if(TABLE_SIZE - 8 >= element.toString().length()) {
                messageBuilder.append(TextUtils.getSpaces(element.toString(), TABLE_SIZE - 8));
                messageBuilder.append(" │");
            }
        }
        messageBuilder.append("\n└");
        messageBuilder.append(TextUtils.getCharacters('─', "", TABLE_SIZE - 2));
        messageBuilder.append("┘");
        error(messageBuilder.toString());
    }

    public static void clearLog() {
        append = false;
        info("");
    }

    public static String getTimeString() {
        Calendar calendar = Calendar.getInstance();
        return "[" +
                parseNumber(calendar.get(Calendar.DAY_OF_MONTH)) + "-" +
                parseNumber(calendar.get(Calendar.MONTH) + 1) + "-" +
                calendar.get(Calendar.YEAR) + " " +
                parseNumber(calendar.get(Calendar.HOUR_OF_DAY)) + ":" +
                parseNumber(calendar.get(Calendar.MINUTE)) + ":" +
                parseNumber(calendar.get(Calendar.SECOND)) + ":" +
                parseThreeNumber(calendar.get(Calendar.MILLISECOND)) + "]";
    }

    public static File getLogFile() {
        File logFile = new File(fileName);
        try {
            if(!logFile.exists()) {
                if(!logFile.createNewFile()) {
                    throw new Exception("Cannot create file.");
                }
            }
        } catch(Exception e) {
            System.out.println("Cannot create log file!");
            e.printStackTrace();
        }
        return logFile;
    }

    public static int getLevel() {
        return level;
    }

    public static boolean isLogFile() {
        return logFile;
    }

    public static String getLogFileName() {
        return fileName;
    }

    public static boolean isCallerClass() {
        return callerClass;
    }

    public static void setLevel(int level) {
        if(level < 0 || level > 3) {
            level = 3;
        }
        Logger.level = level;
    }

    public static void setLogFile(boolean logFile) {
        Logger.logFile = logFile;
    }

    public static void setLogFileName(String name) {
        Logger.fileName = name;
    }

    public static void setCallerClass(boolean callerClass) {
        Logger.callerClass = callerClass;
    }

    private static String parseNumber(int number) {
        if(number < 10) {
            return "0" + number;
        }
        return number + "";
    }

    private static String parseThreeNumber(int number) {
        if(number < 10) {
            return "00" + number;
        }
        if(number < 100) {
            return "0" + number;
        }
        return number + "";
    }

    public static String getLastLog() {
        return lastLog;
    }

    public static void redirectJULLogger() {
        LogManager.getLogManager().reset();
        java.util.logging.Logger rootLogger = java.util.logging.Logger.getLogger("");

        rootLogger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                Logger.julInfo(record.getMessage());
            }

            @Override
            public void flush() {}

            @Override
            public void close() throws SecurityException {}
        });
    }

}
