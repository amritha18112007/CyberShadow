package game;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import db.GameDAO;
import db.PlayerDAO;
import model.Evidence;
import model.Player;
import utils.PwdUtil;
import utils.SecurityQuestions;
import utils.TextLoader;
import utils.Ui;

public class Game {

    static final Logger logger = Logger.getLogger(Game.class.getName());
    static final int BADGE_LOADER_MAX = 3;

    Player player;
    final PlayerDAO playerDAO = new PlayerDAO();
    final GameDAO gameDAO = new GameDAO();
    final Map<String, String> textMap;
    CommandHandler commandHandler;

    public Game(Player player) {
        this.player = player;
        this.textMap = TextLoader.loadAll();
        this.commandHandler = new CommandHandler(player, playerDAO, gameDAO);
    }

    public static String getTrackDisplayName(String trackCode) {
        switch (trackCode) {
            case "WEB_APPSEC":
                return "Web & Application Security (5 Cases)";
            case "CLOUD_IAM":
                return "Cloud & Identity Security (5 Cases)";
            default:
                return "Network & SOC Defense (5 Cases)";
        }
    }

    public void start() {
        if (player.isAdmin()) {
            runAdminConsole();
            return;
        }

        SecurityQuestionIfMissing();

        boolean loggedIn = true;
        while (loggedIn) {
            showDashboard();
            boolean campaignDone = isCampaignComplete();
            if (campaignDone) {
                Ui.menu("View Final Report", "View Top Agents Leaderboard", "View My Badges",
                        "Switch Cybersecurity Branch", "Play Side Quest (Bonus)", "Replay / Reset This Branch",
                        "Logout");
                String choice = Ui.ask(player.getUsername(), "dashboard");
                switch (choice) {
                    case "1":
                        EndingEvaluator.evaluateAndShow(player, gameDAO, textMap);
                        break;
                    case "2":
                        openLeaderboardMenu();
                        break;
                    case "3":
                        showBadges();
                        break;
                    case "4":
                        switchBranch();
                        break;
                    case "5":
                        playSideQuest();
                        break;
                    case "6":
                        confirmAndResetBranch();
                        break;
                    case "7":
                        logout();
                        loggedIn = false;
                        break;
                    default:
                        Ui.error("Please enter 1, 2, 3, 4, 5, 6, or 7.");
                        Ui.sleep(700);
                }
            } else {
                int firstId = gameDAO.getFirstMissionId(player.getTrackCode());
                boolean isFirstTime = (player.getCurrentMissionId() == firstId
                        && gameDAO.getMissionStatus(player.getPlayerId(), firstId) == null);
                String startLabel = isFirstTime ? "Start Investigation" : "Continue Investigation";
                Ui.menu(startLabel, "View Top Agents Leaderboard", "View My Badges", "Switch Cybersecurity Branch",
                        "Logout");
                String choice = Ui.ask(player.getUsername(), "dashboard");
                switch (choice) {
                    case "1":
                        runMissionFlow();
                        break;
                    case "2":
                        openLeaderboardMenu();
                        break;
                    case "3":
                        showBadges();
                        break;
                    case "4":
                        switchBranch();
                        break;
                    case "5":
                        logout();
                        loggedIn = false;
                        break;
                    default:
                        Ui.error("Please enter 1, 2, 3, 4, or 5.");
                        Ui.sleep(700);
                }
            }
        }
    }

    public void SecurityQuestionIfMissing() {
        if (player.hasSecurityQuestion()) {
            return;
        }
        String[] creds = playerDAO.getCredentials(player.getUsername());
        if (creds == null || creds[1] == null) {
            return;
        }
        Ui.clear();
        Ui.title("Account Recovery Setup");
        Ui.info("No security question is set for " + player.getUsername() + ".");
        String ans = Ui.input("Add a security question now for password recovery? [y/n]: ").trim().toLowerCase();
        if (!ans.equals("y") && !ans.equals("yes")) {
            return;
        }
        SecurityQuestions.printMenu();
        int qId = readSecurityQuestionId();
        String rawAnswer = "";
        while (rawAnswer.isBlank()) {
            rawAnswer = Ui.input("Your answer: ").trim();
            if (rawAnswer.isBlank()) {
                Ui.error("Answer cannot be empty.");
            }
        }

        String answerHash = PwdUtil.hash(rawAnswer.toLowerCase(), creds[1]);
        if (playerDAO.updateSecurityQuestionId(player.getPlayerId(), qId, answerHash)) {
            player.setSecurityQuestionId(qId);
            Ui.success("Security question saved.");
        } else {
            Ui.error("Could not save security question.");
        }
        Ui.sleep(800);
    }

    public int readSecurityQuestionId() {
        while (true) {
            String pick = Ui.input("Pick a question [1-" + SecurityQuestions.questions.length + "]: ").trim();
            try {
                int id = Integer.parseInt(pick);
                if (id >= 1 && id <= SecurityQuestions.questions.length) {
                    return id;
                }
            } catch (NumberFormatException e) {
            }
            Ui.error("Please enter a number between 1 and " + SecurityQuestions.questions.length + ".");
        }
    }

    public void runAdminConsole() {
        boolean active = true;
        while (active) {
            Ui.clear();
            Ui.title("Admin Console — " + player.getUsername());
            Ui.menu("View / Manage Players",
                    "View Game Analytics",
                    "View Recent Logs",
                    "Logout");
            String choice = Ui.ask(player.getUsername(), "admin");
            switch (choice) {
                case "1":
                    adminManagePlayers();
                    break;
                case "2":
                    adminShowAnalytics();
                    break;
                case "3":
                    adminViewAuditLogs();
                    break;
                case "4":
                    logger.info(player.getUsername() + " logged out of Admin Console.");
                    Ui.success("Logged out.");
                    Ui.sleep(600);
                    active = false;
                    break;
                default:
                    Ui.error("Please enter 1, 2, 3, or 4.");
                    Ui.sleep(700);
            }
        }
    }

    public void adminManagePlayers() {
        Ui.clear();
        Ui.title("Registered Players");
        ArrayList<String[]> players = playerDAO.listAllPlayers();
        if (players.isEmpty()) {
            Ui.info("No players found.");
            Ui.pause();
            return;
        }
        for (String[] row : players) {
            System.out.printf("  ID %-3s | %-14s | %-6s | %s%n", row[0], row[1], row[2], row[3]);
        }
        System.out.println();
        String action = Ui.input("[f] Full reset  [b] Reset branch  [d] Delete player  [enter] Back: ")
                .trim().toLowerCase();
        if (action.equals("f")) {
            int id = readPositiveInt("Enter player_id to full-reset: ");
            if (id > 0) {
                boolean ok = playerDAO.resetPlayerProgress(id);
                logger.warning("Admin " + player.getUsername() + " full-reset player_id " + id + " -> " + ok);
                Ui.success(ok ? "Full progress reset." : "Reset failed.");
                Ui.pause();
            }
        } else if (action.equals("b")) {
            int id = readPositiveInt("Enter player_id: ");
            if (id > 0) {
                System.out.println("  [1] SOC_DEFENSE  [2] WEB_APPSEC  [3] CLOUD_IAM");
                String t = Ui.input("Branch [1-3]: ").trim();
                String track = t.equals("2") ? "WEB_APPSEC" : t.equals("3") ? "CLOUD_IAM" : "SOC_DEFENSE";
                boolean ok = playerDAO.resetPlayerTrack(id, track);
                logger.warning(
                        "Admin " + player.getUsername() + " reset " + track + " for player_id " + id + " -> " + ok);
                Ui.success(ok ? track + " reset." : "Branch reset failed.");
                Ui.pause();
            }
        } else if (action.equals("d")) {
            int id = readPositiveInt("Enter player_id to delete: ");
            if (id > 0 && id == player.getPlayerId()) {
                Ui.error("You cannot delete your own active admin account.");
                Ui.pause();
            } else if (id > 0) {
                String confirm = Ui.input("Delete player_id " + id + "? [y/n]: ").trim().toLowerCase();
                if (confirm.equals("y") || confirm.equals("yes")) {
                    boolean ok = playerDAO.deletePlayer(id);
                    logger.warning("Admin " + player.getUsername() + " deleted player_id " + id + " -> " + ok);
                    Ui.success(ok ? "Player deleted." : "Delete failed (ADMIN accounts cannot be deleted).");
                    Ui.pause();
                }
            }
        }
    }

    public void adminShowAnalytics() {
        Ui.clear();
        Ui.title("Game Analytics");
        int totalPlayers = playerDAO.getTotalPlayerCount();
        line("Total Players", String.valueOf(totalPlayers));
        System.out.println();
        printBarChart("Active Progress by Branch",playerDAO.getPlayersByTrackStats(),totalPlayers,Ui.NEON);
        printBarChart("Security Recovery Adoption",playerDAO.getRecoveryAdoptionStats(),totalPlayers,Ui.GREEN);
        Ui.pause();
    }
    
    public void printBarChart(String heading, ArrayList<String[]> rows,int denominator, String barColor) {
    
        Ui.info(heading + ":");
        if (rows.isEmpty() || denominator <= 0) {
            System.out.println("  " + Ui.GRAY + "(no data)" + Ui.RESET);
            System.out.println();
            return;
        }
        List<String> order = List.of("SOC_DEFENSE","WEB_APPSEC","CLOUD_IAM");
        rows.sort(Comparator.comparingInt(row -> {
            int index = order.indexOf(row[0]);
            return index == -1 ? Integer.MAX_VALUE : index;
        }));
        int barWidth = 25;
        for (String[] row : rows) {
            String label = row[0];
            int count = Integer.parseInt(row[1]);
            double pct = (count * 100) / denominator;
            int filled = (int) Math.round((Math.min(pct, 100.0) / 100.0) * barWidth);
            String bar = barColor+ "█".repeat(filled)+ Ui.GRAY+ "░".repeat(barWidth - filled)+ Ui.RESET;
    
            System.out.println("  " + label);
            System.out.printf( "  %s  %s%.1f%%%s (%d)%n%n",bar,Ui.CYAN + Ui.BOLD,pct,Ui.RESET,count);
        }
        System.out.println();
    }

    public int readPositiveInt(String prompt) {
        String raw = Ui.input(prompt).trim();
        try {
            int val = Integer.parseInt(raw);
            if (val > 0) {
                return val;
            }
        } catch (NumberFormatException e) {
        }
        Ui.error("Please enter a valid positive number.");
        Ui.sleep(700);
        return -1;
    }

    void showBadges() {
        if (isCampaignComplete()) {
            GameDAO.awardBadgeByCode(player.getPlayerId(), "BRANCH_" + player.getTrackCode());
        }
        Ui.clear();
        Ui.title("Agent Badges — " + player.getUsername());
        List<String> earnedBadges = gameDAO.getPlayerBadgeNames(player.getPlayerId());
        if (earnedBadges.isEmpty()) {
            Ui.info("No badges earned yet. Complete a branch or fill the Side Quest Loader!");
        } else {
            Ui.info("Unlocked Badges (" + earnedBadges.size() + "):");
            System.out.println();
            for (String badgeName : earnedBadges) {
                System.out.println("  " + Ui.NEON + "[★] " + Ui.BOLD + badgeName + Ui.RESET);
            }
        }
        System.out.println();
        Ui.divider();
        System.out.println("  " + Ui.kv(String.format("%-16s", "Badge Loader"),
                Ui.loaderBar(player.getLoaderScore(), BADGE_LOADER_MAX)));
        Ui.pause();
    }

    void switchBranch() {
        Ui.clear();
        Ui.title("Select Cybersecurity Branch");
        System.out.println("  " + Ui.CYAN + "[1]" + Ui.RESET + "  Network & SOC Defense       " + Ui.GRAY
                + "(Phishing, Stolen Passwords, C2 Beacons, Jump Hosts)" + Ui.RESET +
                "\n  " + Ui.CYAN + "[2]" + Ui.RESET + "  Web & Application Security  " + Ui.GRAY
                + "(SQL Injection, XSS, IDOR APIs, JWT Tokens, npm Supply Chain)" + Ui.RESET +
                "\n  " + Ui.CYAN + "[3]" + Ui.RESET + "  Cloud & Identity Security   " + Ui.GRAY
                + "(Leaked IAM Keys, Public S3, OAuth Phish, Container Escape, KMS)" + Ui.RESET +
                "\n  " + Ui.GRAY + "[0]" + Ui.RESET + "  Cancel\n");

        String pick = Ui.input("Choose branch [1-3] (or 0 to go back): ");
        String newTrack = null;
        if (pick.equals("1")) {
            newTrack = "SOC_DEFENSE";
        } else if (pick.equals("2")) {
            newTrack = "WEB_APPSEC";
        } else if (pick.equals("3")) {
            newTrack = "CLOUD_IAM";
        } else {
            return;
        }
        Player loaded = playerDAO.loadPlayerForTrack(player.getUsername(), newTrack);
        this.player = loaded;
        this.commandHandler = new CommandHandler(player, playerDAO, gameDAO);
        logger.info(player.getUsername() + " switched to branch: " + newTrack);
        Ui.success("Switched to " + getTrackDisplayName(newTrack));
        Ui.sleep(700);
    }

    void confirmAndResetBranch() {
        String confirm = Ui.input("Reset all 5 cases in " + getTrackDisplayName(player.getTrackCode()) + "? [y/n]: ")
                .toLowerCase();
        if (confirm.equals("y") || confirm.equals("yes")) {
            gameDAO.resetTrack(player.getPlayerId(), player.getTrackCode());
            this.player = playerDAO.loadPlayerForTrack(player.getUsername(), player.getTrackCode());
            this.commandHandler = new CommandHandler(player, playerDAO, gameDAO);
            logger.warning(player.getUsername() + " reset branch: " + player.getTrackCode());
            Ui.success("Branch reset! Ready to start fresh.");
            Ui.sleep(900);
        } else {
            Ui.info("Reset cancelled.");
            Ui.sleep(600);
        }
    }

    void logout() {
        playerDAO.saveProgress(player);
        logger.info(player.getUsername() + " logged out.");
        Ui.success("Progress saved. Logged out.");
        Ui.sleep(700);
    }

    void runMissionFlow() {
        boolean keepPlaying = true;
        while (keepPlaying && !isCampaignComplete()) {
            int beforeId = player.getCurrentMissionId();
            playSingleMission(beforeId);

            String status = gameDAO.getMissionStatus(player.getPlayerId(), beforeId);
            if (!"COMPLETED".equals(status)) {
                keepPlaying = false;
            } else if (isCampaignComplete()) {
                String branchBadgeCode = "BRANCH_" + player.getTrackCode();
                if (GameDAO.awardBadgeByCode(player.getPlayerId(), branchBadgeCode)) {
                    Ui.success("New Branch Badge Unlocked!");
                }
                logger.info(player.getUsername() + " completed branch " + player.getTrackCode());
                EndingEvaluator.evaluateAndShow(player, gameDAO, textMap);
                keepPlaying = false;
            } else {
                int nextId = player.getCurrentMissionId();
                System.out.println();
                while (true) {
                    String ans = Ui.input("Continue to Case #" + String.format("%02d", nextId) + "? [y/n]: ")
                            .toLowerCase();
                    if (ans.equals("y") || ans.equals("yes")) {
                        break;
                    } else if (ans.equals("n") || ans.equals("no")) {
                        keepPlaying = false;
                        break;
                    } else {
                        Ui.error("Please enter 'y' or 'n'.");
                    }
                }
            }
        }
    }

    void playSingleMission(int missionId) {
        Mission mission = Mission.load(missionId, gameDAO, textMap);
        if (gameDAO.getMissionStatus(player.getPlayerId(), missionId) == null) {
            gameDAO.startMission(player.getPlayerId(), missionId);
        } else {
            gameDAO.addAttempt(player.getPlayerId(), missionId);
        }
        Ui.clear();
        Ui.bootSequence("Decrypting Case File #" + String.format("%02d", mission.getMissionId()) + "...",
                "Loading Asterion Incident Telemetry...");
        Ui.missionBanner(mission.getMissionId(), mission.getTitle());
        Ui.storyBlock(mission.getIntroText(), 18);
        System.out.println("\n");

        Ui.info("Evidence Items Found in Case File:\n");
        ArrayList<Evidence> evidenceList = mission.getEvidenceList();
        ArrayList<Integer> collectedIds = gameDAO.getCollectedEvidenceIds(player.getPlayerId(), missionId);

        for (int i = 0; i < evidenceList.size(); i++) {
            Evidence ev = evidenceList.get(i);
            String tag = collectedIds.contains(ev.getEvidenceId()) ? Ui.GREEN + "[COLLECTED]" + Ui.RESET
                    : Ui.GRAY + "[NOT CHECKED]" + Ui.RESET;
            System.out.println("    " + Ui.YELLOW + "[" + (i + 1) + "]" + Ui.RESET + "  " + ev.getName() + "  " + tag);
        }

        String witnessName = mission.getText("M" + missionId + "_WITNESS_NAME");
        System.out.println("\n  " + Ui.MAGENTA + "[*] Witness Available:" + Ui.RESET + " " + witnessName);
        System.out.println();
        boolean inMission = true;
        long missionStartMs = System.currentTimeMillis();

        while (inMission) {
            int collectedNow = gameDAO.getCollectedEvidenceIds(player.getPlayerId(), missionId).size();
            int elapsedNow = (int) ((System.currentTimeMillis() - missionStartMs) / 1000L);
            Ui.liveBoard(missionId, player.getSecurityScore(), player.getThreatLevel(), player.getTrustScore(),
                    collectedNow, evidenceList.size(), elapsedNow);
            String input = Ui.ask(player.getUsername(), "mission-" + missionId);
            inMission = commandHandler.handle(input, mission);
        }
        int elapsedSeconds = (int) Math.max(1, (System.currentTimeMillis() - missionStartMs) / 1000L);
        player.addTimeSeconds(elapsedSeconds);
        if ("COMPLETED".equals(gameDAO.getMissionStatus(player.getPlayerId(), missionId))) {
            int cluesFound = gameDAO.getCollectedEvidenceIds(player.getPlayerId(), missionId).size();
            int hintsUsed = gameDAO.getHintsUsed(player.getPlayerId(), missionId);
            EndingEvaluator.showMissionPaceFeedback(player, elapsedSeconds, cluesFound, evidenceList.size(), hintsUsed);
        }
        playerDAO.saveProgress(player);
    }

    void playSideQuest() {
        String track = player.getTrackCode();
        String prefix = "WEB_APPSEC".equals(track) ? "WEB_SQ_" : "CLOUD_IAM".equals(track) ? "CLOUD_SQ_" : "SOC_SQ_";
        ArrayList<Integer> ids = new ArrayList<>(List.of(1, 2, 3));
        Collections.shuffle(ids);
        String key = prefix + ids.get(0) + "_";
        String title = textMap.getOrDefault(key + "TITLE", "SIDE QUEST");
        String desc = textMap.getOrDefault(key + "DESC", "[Missing side quest text]");
        String optA = textMap.getOrDefault(key + "A", "");
        String optB = textMap.getOrDefault(key + "B", "");
        String optC = textMap.getOrDefault(key + "C", "");
        String ans = textMap.getOrDefault(key + "ANS", "").trim().toLowerCase();
        String note = textMap.getOrDefault(key + "NOTE", "");
        Ui.clear();
        Ui.title("SIDE QUEST — " + title);
        Ui.info("Branch: " + getTrackDisplayName(track));
        System.out.println();
        Ui.itemBlock("[INCIDENT]", Ui.CYAN, desc);
        System.out.println();

        if (!optA.isEmpty() || !optB.isEmpty() || !optC.isEmpty()) {
            System.out.println("  " + Ui.YELLOW + "[a]" + Ui.RESET + "  " + optA);
            System.out.println("  " + Ui.YELLOW + "[b]" + Ui.RESET + "  " + optB);
            System.out.println("  " + Ui.YELLOW + "[c]" + Ui.RESET + "  " + optC);
        }
        System.out.println("  " + Ui.GRAY + "[0]" + Ui.RESET + "  Cancel & return to Dashboard");
        System.out.println();
        String reply;
        while (true) {
            reply = Ui.input("Your response [a/b/c] (or 0 to cancel): ").trim().toLowerCase();
            if (reply.equals("0")) {
                Ui.info("Side quest cancelled.");
                Ui.sleep(500);
                return;
            }
            if (reply.equals("a") || reply.equals("b") || reply.equals("c")) {
                break;
            }
            Ui.error("Invalid input '" + reply + "'. Please enter a, b, c, or 0.");
        }

        System.out.println();
        if (reply.equals(ans)) {
            int beforeSec = player.getSecurityScore();
            int beforeTrust = player.getTrustScore();
            int beforeThreat = player.getThreatLevel();
            player.applyChanges(5, -5, 5);

            int dSec = player.getSecurityScore() - beforeSec;
            int dTrust = player.getTrustScore() - beforeTrust;
            int dThreat = beforeThreat - player.getThreatLevel();

            Ui.success("Side Quest Cleared!");
            if (!note.isEmpty()) {
                Ui.itemBlock("[EXPLANATION]", Ui.NEON, note);
            }
            if (dSec == 0 && dTrust == 0 && dThreat == 0) {
                int nextLoader = player.getLoaderScore() + 1;
                System.out.println(Ui.GREEN + "[+] Stats already MAXED (100/100/0)! " + Ui.CYAN
                        + "+1 Badge Loader Charge" + Ui.RESET);

                if (nextLoader >= BADGE_LOADER_MAX) {
                    player.setLoaderScore(0);
                    String[] sqBadges = { "SQ_SPECIALIST", "SQ_SPECIALIST_2", "SQ_SPECIALIST_3", "SQ_LEGEND" };
                    String awardedName = null;
                    for (String code : sqBadges) {
                        if (GameDAO.awardBadgeByCode(player.getPlayerId(), code)) {
                            awardedName = code;
                            break;
                        }
                    }
                    if (awardedName != null) {
                        System.out.println(Ui.NEON + Ui.BOLD
                                + "[*] LOADER FULL! New Badge Unlocked: " + awardedName + Ui.RESET);
                    } else {
                        System.out.println(Ui.NEON + Ui.BOLD
                                + "[*] LOADER FULL! You've unlocked all Side Quest badges!" + Ui.RESET);
                    }
                } else {
                    player.setLoaderScore(nextLoader);
                }
                System.out.println("  Badge Loader : " + Ui.loaderBar(player.getLoaderScore(), BADGE_LOADER_MAX));
            } else {
                String reward = (dSec > 0 ? "+" + dSec + " Security  " : "")
                        + (dTrust > 0 ? "+" + dTrust + " Trust  " : "")
                        + (dThreat > 0 ? "-" + dThreat + " Threat" : "");
                Ui.success("Reward: " + reward.trim());
            }
            playerDAO.saveProgress(player);
        } else {
            int beforeSec = player.getSecurityScore();
            int beforeThreat = player.getThreatLevel();

            player.applyChanges(-5, 5, 0);

            int dSec = player.getSecurityScore() - beforeSec;
            int dThreat = player.getThreatLevel() - beforeThreat;

            Ui.error("Wrong call! The best response was [" + ans + "].");
            if (!note.isEmpty()) {
                Ui.itemBlock("[EXPLANATION]", Ui.YELLOW, note);
            }
            String penalty = (dSec != 0 ? dSec + " Security  " : "")
                    + (dThreat > 0 ? "+" + dThreat + " Threat" : "");
            if (!penalty.isEmpty()) {
                Ui.warn("Penalty: " + penalty.trim());
            }
            playerDAO.saveProgress(player);
        }

        System.out.println();
        Ui.pause();
    }

    boolean isCampaignComplete() {
        int currentId = player.getCurrentMissionId();
        return gameDAO.getNextMissionId(player.getTrackCode(), currentId) == -1
                && "COMPLETED".equals(gameDAO.getMissionStatus(player.getPlayerId(), currentId));
    }

    void showDashboard() {
        String missionTitle = isCampaignComplete() ? Ui.NEON + "ALL 5 CASES COMPLETED" + Ui.RESET
                : gameDAO.getMissionTitle(player.getCurrentMissionId());

        int collected = gameDAO.countEvidenceByTrack(player.getPlayerId(), player.getTrackCode());
        int total = gameDAO.getTotalEvidenceByTrack(player.getTrackCode());

        Ui.clear();
        Ui.title("Agent Dashboard");
        line("Agent Name", player.getUsername());
        line("Active Branch", Ui.CYAN + getTrackDisplayName(player.getTrackCode()) + Ui.RESET);
        line("Current Case", missionTitle);
        line("Security Score", Ui.meter(player.getSecurityScore(), 100));
        line("Threat Level", Ui.threatLabel(player.getThreatLevel()));
        line("Trust Score", Ui.meter(player.getTrustScore(), 100));
        line("Evidence", collected + " / " + total);
        line("Time Taken", EndingEvaluator.formatDuration(player.getTimeTakenSeconds()));
        line("Hints Used", String.valueOf(player.getTotalHints()));
        line("Badge Loader", Ui.loaderBar(player.getLoaderScore(), BADGE_LOADER_MAX));
        System.out.println();
    }

    void line(String label, String value) {
        System.out.println("  " + Ui.kv(String.format("%-16s", label), value));
    }

    void openLeaderboardMenu() {
        Ui.clear();
        Ui.title("Asterion Leaderboards");
        System.out.println("  " + Ui.CYAN + "[1]" + Ui.RESET + "  Branch Leaderboard  " + Ui.GRAY + "("
                + getTrackDisplayName(player.getTrackCode()) + ")" + Ui.RESET);
        System.out.println("  " + Ui.CYAN + "[2]" + Ui.RESET + "  Global Leaderboard  " + Ui.GRAY
                + "(Combined Rating Across All 3 Branches)" + Ui.RESET);
        System.out.println("  " + Ui.GRAY + "[0]" + Ui.RESET + "  Back to Dashboard\n");
        String pick = Ui.input("Choose leaderboard [1-2] (or 0 to cancel): ");
        if (pick.equals("1")) {
            EndingEvaluator.showLeaderboard(player.getUsername(), player.getTrackCode(), gameDAO);
        } else if (pick.equals("2")) {
            EndingEvaluator.showGlobalLeaderboard(player.getUsername(), gameDAO);
        }
    }

    public void adminViewAuditLogs() {
        Ui.clear();
        Ui.title("Recent Audit Logs");
        File logsDir = new File("logs");
        File[] files = logsDir.listFiles((dir, name) -> name.startsWith("cyber_shadow-") && name.endsWith(".log"));
        if (files == null || files.length == 0) {
            Ui.warn("No log file found");
            Ui.pause();
            return;
        }
        File latest = files[0];
        for (File file : files) {
            if (file.lastModified() > latest.lastModified()) {
                latest = file;
            }
        }
        Ui.info("Source: " + latest.getPath());
        System.out.println();
        try (BufferedReader br = new BufferedReader(new FileReader(latest))) {
            ArrayDeque<String> recent = new ArrayDeque<>();
            String line;
            while ((line = br.readLine()) != null) {
                if (recent.size() == 20) {
                    recent.removeFirst();
                }
                recent.addLast(line);
            }
            for (String entry : recent) {
                String color = entry.contains("[SEVERE]") ? Ui.RED : entry.contains("[WARNING]") ? Ui.YELLOW : Ui.WHITE;
                System.out.println("  " + color + entry + Ui.RESET);
            }
        } catch (java.io.IOException e) {
            Ui.error("Could not read log file: " + e.getMessage());
        }
        System.out.println();
        Ui.pause();
    }

}
