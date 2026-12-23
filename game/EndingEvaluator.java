package game;

import java.util.ArrayList;
import java.util.Map;

import db.GameDAO;
import model.Player;
import utils.Ui;

public class EndingEvaluator {

    public static String formatDuration(int totalSeconds) {
        if (totalSeconds <= 0) {
            return "00:00";
        }
        int hrs = totalSeconds / 3600;
        int mins = (totalSeconds % 3600) / 60;
        int secs = totalSeconds % 60;
        if (hrs > 0) {
            return String.format("%d:%02d:%02d", hrs, mins, secs);
        }
        return String.format("%02d:%02d", mins, secs);
    }

    public static void evaluateAndShow(Player player, GameDAO gameDAO, Map<String, String> textMap) {
        String trackCode = player.getTrackCode();
        int security = player.getSecurityScore();
        int threat = player.getThreatLevel();
        int trust = player.getTrustScore();
        int evidenceCount = gameDAO.countEvidenceByTrack(player.getPlayerId(), trackCode);
        int totalEvidence = gameDAO.getTotalEvidenceByTrack(trackCode);
        String tier;
        String rankTitle;
        String color;

        if (security >= 75 && trust >= 70 && threat <= 25) {
            tier = "GOOD";
            rankTitle = getGoodRankTitle(trackCode);
            color = Ui.NEON;
        } else if (security >= 45 && trust >= 45 && threat <= 60) {
            tier = "NEUTRAL";
            rankTitle = "PARTIAL TRUTH  //  ATTACK STOPPED";
            color = Ui.YELLOW;
        } else {
            tier = "BAD";
            rankTitle = "BREACH UNRESOLVED  //  DATA STOLEN";
            color = Ui.RED;
        }

        String endingKey = getTrackEndingKey(trackCode, tier);
        gameDAO.saveEnding(player.getPlayerId(), trackCode, tier);
        String endingText = textMap.getOrDefault(endingKey,textMap.getOrDefault("ENDING_" + tier, "Investigation finished."));

        Ui.clear();
        Ui.bootSequence("Checking All 5 Case Files in " + Game.getTrackDisplayName(trackCode) + "...","Reviewing Asterion Security Logs...","Creating Final Report...");
        Ui.endingCard(rankTitle, color, endingText);
        Ui.divider();
        System.out.println("\n  " + Ui.kv("Agent Name         ", player.getUsername()) +
        "\n  " + Ui.kv("Branch Completed   ", Game.getTrackDisplayName(trackCode)) +
        "\n  " + Ui.kv("Final Security     ", Ui.meter(security, 100)) +
        "\n  " + Ui.kv("Final Threat       ", Ui.threatLabel(threat)) +
        "\n  " + Ui.kv("Final Trust        ", Ui.meter(trust, 100)) +
        "\n  " + Ui.kv("Evidence Collected ", evidenceCount + " / " + totalEvidence) +
        "\n  " + Ui.kv("Time Taken         ", formatDuration(player.getTimeTakenSeconds())) +
        "\n  " + Ui.kv("Total Hints Used   ", String.valueOf(player.getTotalHints())) + "\n");

        ArrayList<String> badges = computeBadges(player, evidenceCount, totalEvidence, tier, gameDAO);
        System.out.println("  " + Ui.CYAN + Ui.BOLD + "Badges Earned (" + badges.size() + "):" + Ui.RESET);
        if (badges.isEmpty()) {
            System.out.println("    " + Ui.GRAY+ "No badges earned yet — replay to collect all clues or beat the clock!" + Ui.RESET);
        } else {
            for (String badge : badges) {
                System.out.println("    " + Ui.NEON + "[★] " + badge + Ui.RESET);
            }
        }
        System.out.println();
        Ui.divider();
        Ui.pause();

        showLeaderboard(player.getUsername(), trackCode, gameDAO);
    }

    public static String getTrackEndingKey(String trackCode, String tier) {
        if ("WEB_APPSEC".equals(trackCode)) {
            return "WEB_ENDING_" + tier;
        }
        if ("CLOUD_IAM".equals(trackCode)) {
            return "CLOUD_ENDING_" + tier;
        }
        return "ENDING_" + tier;
    }

    public static String getGoodRankTitle(String trackCode) {
        if ("WEB_APPSEC".equals(trackCode)) {
            return "GLASS FORTRESS SECURED  //  LEAD APPSEC ANALYST";
        }
        if ("CLOUD_IAM".equals(trackCode)) {
            return "SKYLINE LOCKED DOWN  //  LEAD CLOUD DEFENDER";
        }
        return "SHADOW EXPOSED  //  LEAD CYBER ANALYST";
    }

    public static ArrayList<String> computeBadges(Player player, int evidenceCount, int totalEvidence,String tier, GameDAO gameDAO) {
        ArrayList<String> badges = new ArrayList<>();
        int playerId = player.getPlayerId();

        if (player.getTotalHints() == 0) {
            badges.add("Zero-Hint Sleuth (Finished without using any hints)");
            GameDAO.awardBadgeByCode(playerId, "ZERO_HINT_SLEUTH");
        }
        if (evidenceCount >= totalEvidence && totalEvidence > 0) {
            badges.add("Clue Master (Collected all " + totalEvidence + "/" + totalEvidence + " clues)");
            GameDAO.awardBadgeByCode(playerId, "CLUE_MASTER");
        }
        if (player.getSecurityScore() >= 90 && player.getThreatLevel() <= 10) {
            badges.add("Ironclad Defender (Security 90+ and Threat 10 or lower)");
            GameDAO.awardBadgeByCode(playerId, "IRONCLAD_DEFENDER");
        }
        if (player.getTrustScore() >= 90 && player.getSecurityScore() >= 85) {
            badges.add("Trusted Guardian (Maintained 90+ Leadership Trust)");
            GameDAO.awardBadgeByCode(playerId, "TRUSTED_GUARDIAN");
        }
        if (player.getTimeTakenSeconds() > 0 && player.getTimeTakenSeconds() <= 180) {
            badges.add("Speed Runner (Completed branch in under 3 minutes)");
            GameDAO.awardBadgeByCode(playerId, "SPEED_RUNNER");
        } else if (player.getTimeTakenSeconds() > 0 && player.getTimeTakenSeconds() <= 600) {
            badges.add("Swift Analyst (Completed branch in under 10 minutes)");
            GameDAO.awardBadgeByCode(playerId, "SWIFT_ANALYST");
        }
        if ("GOOD".equals(tier)) {
            badges.add("Branch Champion (Achieved full containment)");
            GameDAO.awardBadgeByCode(playerId, "BRANCH_CHAMPION");
        }
        return badges;
    }

    public static void showLeaderboard(String currentUser, String trackCode, GameDAO gameDAO) {
        Ui.clear();
        Ui.title("Top Agents — " + Game.getTrackDisplayName(trackCode));
        ArrayList<String[]> rows = gameDAO.getLeaderboard(trackCode);
        if (rows.isEmpty()) {
            Ui.warn("No agent scores found yet for this branch.");
            Ui.pause();
            return;
        }

        System.out.printf("  " + Ui.CYAN + Ui.BOLD + "%-6s %-16s %-9s %-7s %-7s %-6s %-8s %-7s" + Ui.RESET + "%n",
        "RANK", "AGENT", "SECURITY", "TRUST", "THREAT", "HINTS", "TIME", "RATING");
        Ui.divider();
        for (int i = 0; i < rows.size(); i++) {
            String[] r = rows.get(i);
            boolean isMe = r[0].equalsIgnoreCase(currentUser);
            String rowColor = isMe ? Ui.NEON + Ui.BOLD : (i == 0 ? Ui.YELLOW : "");
            String reset = rowColor.isEmpty() ? "" : Ui.RESET;
            String timeFormatted = formatDuration(Integer.parseInt(r[5]));
            System.out.printf("  " + rowColor + "#%-5d %-16s %-9s %-7s %-7s %-6s %-8s %-7s" + reset + "%n",
            (i + 1), r[0], r[1], r[2], r[3], r[4], timeFormatted, r[6]);
        }
        System.out.println();
        Ui.divider();
        Ui.pause();
    }

    public static void showGlobalLeaderboard(String currentUser, GameDAO gameDAO) {
        Ui.clear();
        Ui.title("Asterion Global Leaderboard (All 3 Branches)");
        ArrayList<String[]> rows = gameDAO.getGlobalLeaderboard();
        if (rows.isEmpty()) {
            Ui.warn("No global agent scores found yet.");
            Ui.pause();
            return;
        }

        System.out.printf("  " + Ui.CYAN + Ui.BOLD + "%-6s %-15s %-9s %-9s %-7s %-7s %-6s %-8s %-7s" + Ui.RESET + "%n",
        "RANK", "AGENT", "BRANCHES", "SECURITY", "TRUST", "THREAT", "HINTS", "TIME", "RATING");
        Ui.divider();

        for (int i = 0; i < rows.size(); i++) {
            String[] r = rows.get(i);
            boolean isMe = r[0].equalsIgnoreCase(currentUser);
            String rowColor = isMe ? Ui.NEON + Ui.BOLD : (i == 0 ? Ui.YELLOW : "");
            String reset = rowColor.isEmpty() ? "" : Ui.RESET;
            String timeFormatted = formatDuration(Integer.parseInt(r[6]));

            System.out.printf("  " + rowColor + "#%-5d %-15s %-9s %-9s %-7s %-7s %-6s %-8s %-7s" + reset + "%n",
                    (i + 1), r[0], r[1], r[2], r[3], r[4], r[5], timeFormatted, r[7]);
        }

        System.out.println();
        Ui.divider();
        Ui.pause();
    }

    public static void showMissionPaceFeedback(Player player, int missionSeconds, int cluesFound, int totalClues,int hintsUsed) {
        String styleTitle;
        String message;
        int bonusSecurity = 0;
        int bonusTrust = 0;
        String color;
        if (missionSeconds <= 90) {
            styleTitle = "RAPID RESPONDER";
            message = "Fast containment! You acted before the threat escalated.";
            bonusSecurity = 5;
            color = Ui.NEON;
        } else if (missionSeconds <= 240 && cluesFound >= totalClues) {
            styleTitle = "TACTICAL ANALYST";
            message = "Great balance of speed and thorough evidence gathering.";
            bonusSecurity = 3;
            bonusTrust = 5;
            color = Ui.CYAN;
        } else if (cluesFound >= totalClues && hintsUsed == 0) {
            styleTitle = "DEEP ANALYSER";
            message = "Methodical and thorough. Every clue verified without hints.";
            bonusTrust = 8;
            color = Ui.YELLOW;
        } else {
            styleTitle = "STEADY INVESTIGATOR";
            message = "Mission logged. Try inspecting all clues.";
            color = Ui.GRAY;
        }
        player.applyChanges(bonusSecurity, 0, bonusTrust);
        System.out.println();
        Ui.divider();
        System.out.println("  " + color + Ui.BOLD + ">> MISSION PACE: " + styleTitle + Ui.RESET + Ui.GRAY + "  ("
                + formatDuration(missionSeconds) + ")" + Ui.RESET);
        System.out.println("  " + message);

        String bonusLine = (bonusSecurity > 0 ? Ui.delta("SEC", bonusSecurity) + "  " : "")
                + (bonusTrust > 0 ? Ui.delta("TRUST", bonusTrust) : "");
        if (!bonusLine.isBlank()) {
            System.out.println("  " + bonusLine);
        }
        Ui.divider();
    }
}