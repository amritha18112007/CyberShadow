package utils;

import java.io.Console;
import java.util.Scanner;

public class Ui {

    public static final String RESET = "\u001B[0m";
    public static final String BOLD = "\u001B[1m";
    public static final String ITALIC = "\u001B[3m";
    public static final String RED = "\u001B[31m";
    public static final String GREEN = "\u001B[32m";
    public static final String YELLOW = "\u001B[33m";
    public static final String BLUE = "\u001B[34m";
    public static final String MAGENTA = "\u001B[35m";
    public static final String CYAN = "\u001B[36m";
    public static final String GRAY = "\u001B[90m";
    public static final String NEON = "\u001B[38;5;46m";
    public static final String ORANGE = "\u001B[38;5;208m";
    public static final String WHITE = "\u001B[97m";
    public static final int WIDTH = 125;
    public static final Scanner sc = new Scanner(System.in);

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> setTerminalSilent(false)));
    }

    // Disables/enables terminal echo & line-buffering
    public static void setTerminalSilent(boolean silent) {
        try {
            String cmd = silent ? "stty -echo -icanon </dev/tty" : "stty echo icanon </dev/tty";
            new ProcessBuilder("/bin/sh", "-c", cmd).inheritIO().start().waitFor();
        } catch (Exception e) {
        }
    }

    public static void flushInput() {
        try {
            while (System.in.available() > 0) {
                System.in.read();
            }
        } catch (Exception e) {
        }
    }

    public static void runSilentAnimation(Runnable animation) {
        setTerminalSilent(true);
        try {
            animation.run();
        } finally {
            flushInput();
            setTerminalSilent(false);
        }
    }

    // Clears the terminal screen
    public static void clear() {
        System.out.print("\u001B[H\u001B[2J");
    }

    // Pauses execution for animation timing
    public static void sleep(int millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // Calculates left spaces to center text in the terminal
    public static String centerPad(int contentWidth) {
        int spaces = Math.max(0, (WIDTH - contentWidth) / 2);
        return " ".repeat(spaces);
    }

    // Prints a horizontal divider line
    public static void divider() {
        System.out.println(GRAY + "-".repeat(WIDTH) + RESET);
    }

    // Prints a section header
    public static void title(String text) {
        System.out.println();
        System.out.println(NEON + BOLD + "=== " + text.toUpperCase() + " ===" + RESET);
        divider();
        System.out.println();
    }

    public static void banner() {
        int pad = Math.max(0, (145 - 121) / 2);

        String logo = """
     ::::::::  :::   ::: :::::::::  :::::::::: :::::::::          ::::::::  :::    :::     :::     :::::::::   ::::::::  :::       ::: 
    :+:    :+: :+:   :+: :+:    :+: :+:        :+:    :+:        :+:    :+: :+:    :+:   :+: :+:   :+:    :+: :+:    :+: :+:       :+:  
   +:+         +:+ +:+  +:+    +:+ +:+        +:+    +:+        +:+        +:+    +:+  +:+   +:+  +:+    +:+ +:+    +:+ +:+       +:+   
  +#+          +#++:   +#++:++#+  +#++:++#   +#++:++#:         +#++:++#++ +#++:++#++ +#++:++#++: +#+    +:+ +#+    +:+ +#+  +:+  +#+    
 +#+           +#+    +#+    +#+ +#+        +#+    +#+               +#+ +#+    +#+ +#+     +#+ +#+    +#+ +#+    +#+ +#+ +#+#+ +#+     
#+#    #+#    #+#    #+#    #+# #+#        #+#    #+#        #+#    #+# #+#    #+# #+#     #+# #+#    #+# #+#    #+#  #+#+# #+#+#       
########     ###    #########  ########## ###    ###         ########  ###    ### ###     ### #########   ########    ###   ###                                                                                                                                                                                                                                                                                                                      
                """;

        runSilentAnimation(() -> {
            System.out.println();
            clear();
            String[] lines = logo.indent(pad).split("\n");
            for (String line : lines) {
                System.out.println(NEON + BOLD + line + RESET);
                sleep(50);
            }
            System.out.println();
            String sub1 = "A Cybersecurity Adventure";
            String sub2 = "Investigate. Uncover. Prevent.";
            System.out.print(centerPad(sub1.length()) + CYAN + BOLD);
            typeLine(sub1, 15);
            System.out.print(RESET);
            System.out.print(centerPad(sub2.length()) + GRAY);
            typeLine(sub2, 12);
            System.out.print(RESET);
            System.out.println();
            divider();
            System.out.println();
        });
    }

    // Status message helpers
    public static void success(String message) {
        System.out.println(GREEN + "[+] " + message + RESET);
    }

    public static void error(String message) {
        System.out.println(RED + "[-] " + message + RESET);
    }

    public static void warn(String message) {
        System.out.println(YELLOW + "[!] " + message + RESET);
    }

    public static void info(String message) {
        System.out.println(CYAN + "[*] " + message + RESET);
    }

    // Prints text character-by-character
    public static void typeLine(String text) {
        typeLine(text, 20);
    }

    // Prints mission briefing with keyboard input locked during playback
    public static void storyBlock(String text, int delay) {
        runSilentAnimation(() -> {
            int charDelay = Math.max(delay, 10);
            String marker = "Examine ";
            int splitIdx = text.indexOf(marker);
            if (splitIdx == -1)
                splitIdx = text.indexOf("Investigate ");
            if (splitIdx == -1)
                splitIdx = text.indexOf("Inspect ");
            if (splitIdx == -1)
                splitIdx = text.indexOf("Analyze ");
            if (splitIdx == -1)
                splitIdx = text.indexOf("Review ");

            if (splitIdx > 0) {
                String story = text.substring(0, splitIdx).trim();
                String objective = text.substring(splitIdx).trim();
                printWrapped(story, CYAN + "  | " + RESET, charDelay);
                sleep(350);
                System.out.println();
                divider();
                System.out.println(YELLOW + BOLD + "  >> MISSION OBJECTIVE:" + RESET);
                sleep(250);
                printWrapped(objective, YELLOW + "  > " + RESET, charDelay + 4);
            } else {
                printWrapped(text, CYAN + "  | " + RESET, charDelay);
            }
        });
    }

    // live clock , command bar
    public static void liveBoard(int missionId, int security, int threat, int trust, int collected, int total,int elapsedSeconds) {
        String threatColor = (threat <= 25) ? GREEN : (threat <= 60) ? YELLOW : RED;
        String timeText = game.EndingEvaluator.formatDuration(elapsedSeconds);
        System.out.println();
        divider();
        System.out.println("  " + GRAY + "[" + RESET + CYAN + BOLD + "CASE #" + String.format("%02d", missionId) + RESET
                + GRAY + " | " + RESET
                + "SEC: " + GREEN + BOLD + security + "/100" + RESET + GRAY + " | " + RESET + "THREAT: " + threatColor
                + BOLD + threat + "%" + RESET + GRAY + " | " + RESET
                + "TRUST: " + CYAN + BOLD + trust + "/100" + RESET + GRAY + " | " + RESET + "CLUES: " + YELLOW + BOLD
                + collected + "/" + total + RESET + GRAY + " | " + RESET
                + "TIME: " + MAGENTA + BOLD + timeText + RESET + GRAY + "]" + RESET);
        divider();
        System.out.println(
                "  " + GRAY + "COMMANDS: " + RESET + NEON + "inspect" + GRAY + " | " + NEON + "ask" + GRAY + " | "
                        + NEON + "hint" + GRAY + " | " + NEON + "decide" + GRAY + " | " + NEON + "notes" + GRAY + " | "
                        + NEON + "vocab" + GRAY + " | "
                        + NEON + "look" + GRAY + " | " + NEON + "status" + GRAY + " | " + NEON + "help" + GRAY + " | "
                        + RED + "quit" + RESET);
        divider();
    }

    // Prints text character with [keyword] highlighting
    public static void typeLine(String text, int delay) {
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == '[') {
                System.out.print(CYAN + BOLD);
            } else if (ch == ']') {
                System.out.print(RESET);
            } else {
                System.out.print(ch);
                sleep(delay);
            }
        }
        System.out.println();
    }

    // Converts [] words to cyan
    public static String highlight(String text) {
        return text.replace("[", CYAN + BOLD).replace("]", RESET);
    }

    // Prints a wrapped option or clue with an index badge
    public static void itemBlock(String badge, String badgeColor, String text) {
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        int visibleLength = 0;
        boolean firstLine = true;
        for (String word : words) {
            String cleanWord = word.replace("[", "").replace("]", "");
            if (visibleLength + cleanWord.length() + 1 > 68) {
                if (firstLine) {
                    System.out.println("  " + badgeColor + BOLD + badge + RESET + " " + highlight(line.toString()));
                    firstLine = false;
                } else {
                    System.out.println("      " + highlight(line.toString()));
                }
                line = new StringBuilder();
                visibleLength = 0;
            }
            if (line.length() > 0) {
                line.append(" ");
                visibleLength++;
            }
            line.append(word);
            visibleLength += cleanWord.length();
        }

        if (line.length() > 0) {
            if (firstLine) {
                System.out.println("  " + badgeColor + BOLD + badge + RESET + " " + highlight(line.toString()));
            } else {
                System.out.println("      " + highlight(line.toString()));
            }
        }
    }

    // Wraps long text
    public static void printWrapped(String text, String prefix, int delay) {
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        int visibleLength = 0;

        for (String word : words) {
            String cleanWord = word.replace("[", "").replace("]", "");
            if (visibleLength + cleanWord.length() + 1 > 74) {
                System.out.print(prefix);
                typeLine(line.toString(), delay);
                line = new StringBuilder();
                visibleLength = 0;
            }
            if (line.length() > 0) {
                line.append(" ");
                visibleLength++;
            }
            line.append(word);
            visibleLength += cleanWord.length();
        }

        if (line.length() > 0) {
            System.out.print(prefix);
            typeLine(line.toString(), delay);
        }
    }

    // Displays progress bar
    public static void loading(String message) {
        info(message);
        for (int i = 0; i <= 20; i++) {
            System.out.print("\r" + NEON + "[" +
                    "█".repeat(i) +
                    "░".repeat(20 - i) +
                    "] " + (i * 5) + "%" + RESET);
            sleep(40);
        }
        System.out.println();
    }

    // Prints start lines
    public static void bootSequence(String... steps) {
        for (String step : steps) {
            System.out.println(GRAY + "[ " + GREEN + "OK" +
                    GRAY + " ] " + RESET + step);
            sleep(150);
        }
    }

    // Framed box around short lines
    public static void box(String title, String... lines) {
        int length = title.length();
        for (String line : lines) {
            if (line.length() > length)
                length = line.length();
        }
        String border = "+" + "-".repeat(length + 2) + "+";
        System.out.println(NEON + border + RESET);
        System.out.println(NEON + "| " + RESET + BOLD + title + RESET +
                " ".repeat(length - title.length()) + NEON + " |" + RESET);
        System.out.println(NEON + border + RESET);
        for (String line : lines) {
            System.out.println(NEON + "| " + RESET + line +
                    " ".repeat(length - line.length()) + NEON + " |" + RESET);
        }
        System.out.println(NEON + border + RESET);
    }

    // Prints a red security alert
    public static void alert(String... lines) {
        System.out.println(RED + BOLD + "\n!!! SECURITY ALERT !!!" + RESET);
        for (String line : lines) {
            System.out.println(RED + line + RESET);
        }
    }

    // Formats a key-value pair
    public static String kv(String label, String value) {
        return CYAN + label + RESET + " : " + value;
    }

    // Prints a numbered menu
    public static void menu(String... options) {
        System.out.println();
        for (int i = 0; i < options.length; i++) {
            System.out.println("  " + NEON + (i + 1) + "." + RESET + " " + options[i]);
        }
        System.out.println();
        divider();
    }

    // Renders a visual score bar
    public static String meter(int value, int max) {
        int clamped = Math.max(0, Math.min(max, value));
        int filled = clamped * 20 / max;
        return GREEN + "[" + "█".repeat(filled) + GRAY + "░".repeat(20 - filled) +
                RESET + "] " + clamped + "/" + max;
    }

    // Returns color-coded threat text
    public static String threatLabel(int threat) {
        if (threat < 30)
            return GREEN + "LOW" + RESET + " (" + threat + "%)";
        if (threat < 60)
            return YELLOW + "MEDIUM" + RESET + " (" + threat + "%)";
        if (threat < 80)
            return ORANGE + "HIGH" + RESET + " (" + threat + "%)";
        return RED + BOLD + "CRITICAL" + RESET + " (" + threat + "%)";
    }

    // Prints the shell
    public static void prompt(String user, String place) {
        System.out.print(NEON + user + "@shadow" + GRAY + ":" + BLUE + place +
                GRAY + "$ " + RESET);
    }

    // Prompts and reads user command input
    public static String ask(String user, String place) {
        prompt(user, place);
        return sc.nextLine().trim();
    }

    // Prompts and reads labeled text input
    public static String input(String label) {
        System.out.print(CYAN + label + RESET);
        return sc.nextLine().trim();
    }

    public static void pause() {
        System.out.print(GRAY + "\nPress ENTER to continue..." + RESET);
        sc.nextLine();
    }

    // Reads a password and masks it
    public static String askPassword(String label) {
        System.out.print(NEON + label + RESET);
        Console console = System.console();
        String pwd = new String(console.readPassword());
        System.out.println("\u001B[1A\u001B[2K\r" + NEON + label + RESET + "*".repeat(pwd.length()));
        return pwd;
    }

    // Prints a double-lined mission header
    public static void missionBanner(int missionId, String title) {
        String header = "CASE FILE #" + String.format("%02d", missionId) + "  //  " + title.toUpperCase();
        String border = "═".repeat(header.length() + 4);
        System.out.println();
        System.out.println(NEON + "  ╔" + border + "╗" + RESET);
        System.out.println(NEON + "  ║  " + BOLD + header + RESET + NEON + "  ║" + RESET);
        System.out.println(NEON + "  ╚" + border + "╝" + RESET);
        System.out.println();
    }

    // Formats a signed score
    public static String delta(String label, int change) {
        if (change == 0)
            return "";
        String color = (change > 0) ? GREEN : RED;
        String sign = (change > 0) ? "+" : "-";
        return color + BOLD + sign + Math.abs(change) + " " + label + RESET;
    }

    // Displays the ending card
    public static void endingCard(String rankTitle, String color, String endingText) {
        runSilentAnimation(() -> {
            System.out.println();
            System.out.println(color + BOLD
                    + "  ╔════════════════════════════════════════════════════════════════════════╗" + RESET);
            System.out.println(
                    color + BOLD + "  ║  FINAL ASSESSMENT: " + String.format("%-52s", rankTitle) + "║" + RESET);
            System.out.println(color + BOLD
                    + "  ╚════════════════════════════════════════════════════════════════════════╝" + RESET);
            System.out.println();
            printWrapped(endingText, color + "  | " + RESET, 8);
            System.out.println();
            divider();
        });
    }

    // Renders loader bar for bonus badge
    public static String loaderBar(int current, int max) {
        int clamped = Math.max(0, Math.min(max, current));
        int filled = (int) Math.round((clamped * 20.0) / max);
        String color = (clamped >= max) ? NEON : CYAN;
        return color + "[" + "█".repeat(filled) + GRAY + "░".repeat(20 - filled) + RESET + "] " + clamped + "/" + max;
    }
}