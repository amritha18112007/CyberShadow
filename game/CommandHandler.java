package game;

import java.util.ArrayList;
import java.util.logging.Logger;
import java.util.Collections;

import db.GameDAO;
import db.PlayerDAO;
import model.DecisionOption;
import model.Evidence;
import model.Player;
import utils.Ui;

public class CommandHandler {

    public static final Logger logger = Logger.getLogger(CommandHandler.class.getName());
    final Player player;
    final PlayerDAO playerDAO;
    final GameDAO gameDAO;

    public CommandHandler(Player player, PlayerDAO playerDAO, GameDAO gameDAO) {
        this.player = player;
        this.playerDAO = playerDAO;
        this.gameDAO = gameDAO;
    }

    public boolean handle(String rawInput, Mission mission) {
        if (rawInput.isEmpty()) {
            return true;
        }
        String[] parts = rawInput.split(" ", 2);
        String cmd = parts[0].toLowerCase();
        String arg = (parts.length > 1) ? parts[1].trim() : "";

        switch (cmd) {
            case "help":
            case "?":
                showHelp();
                return true;
            case "look":
            case "obj":
                showCaseOverview(mission);
                return true;
            case "status":
                showStatus();
                return true;
            case "inspect":
                handleInspect(arg, mission);
                return true;
            case "ask":
                handleAsk(arg, mission);
                return true;
            case "notes":
            case "clues":
                showNotes(mission);
                return true;
            case "vocab":
            case "terms":
                showVocab(mission);
                return true;
            case "hint":
                handleHint(mission);
                return true;
            case "decide":
                return handleDecide(arg, mission);
            case "quit":
            case "exit":
                playerDAO.saveProgress(player);
                logger.info(player.getUsername() + " exited Mission " + mission.getMissionId() + " to dashboard.");
                Ui.info("Progress saved. Returning to Agent Dashboard...");
                Ui.sleep(600);
                return false;
            default:
                Ui.error("Unknown command '" + cmd + "'. Type 'help' to see all commands.");
                return true;
        }
    }

    // Prints all available investigation commands
    public void showHelp() {
        System.out.println();
        Ui.info("Available Investigation Commands:");
        System.out.println(
                "  " + Ui.NEON + "inspect [no|name]" + Ui.RESET
                        + "  Check clues one by one (e.g., inspect or inspect 1)\n" +
                        "  " + Ui.NEON + "ask <person>" + Ui.RESET
                        + "       Talk to the witness in this case (e.g., ask mira)\n" +
                        "  " + Ui.NEON + "vocab" + Ui.RESET
                        + "              See simple meanings of tech words in this case\n" +
                        "  " + Ui.NEON + "notes" + Ui.RESET + "              Read all clues you have collected so far\n"
                        +
                        "  " + Ui.NEON + "hint" + Ui.RESET + "               Get a helpful tip (-5 Security Score)\n" +
                        "  " + Ui.NEON + "decide [no]" + Ui.RESET + "        See choices or submit your final answer\n"
                        +
                        "  " + Ui.NEON + "look" + Ui.RESET + "               Read the case story and clue list again\n"
                        +
                        "  " + Ui.NEON + "status" + Ui.RESET
                        + "             Check your Security, Threat, and Trust scores\n" +
                        "  " + Ui.NEON + "help" + Ui.RESET + "               Show this command list\n" +
                        "  " + Ui.NEON + "quit" + Ui.RESET
                        + "               Save progress and go back to the dashboard");
        System.out.println();
        Ui.divider();
    }

    // Displays the mission story and evidence status
    public void showCaseOverview(Mission mission) {
        System.out.println();
        Ui.storyBlock(mission.getIntroText(), 1);
        System.out.println();
        System.out.println();
        Ui.info("Evidence Items:\n");
        ArrayList<Evidence> evidenceList = mission.getEvidenceList();
        ArrayList<Integer> collectedIds = gameDAO.getCollectedEvidenceIds(player.getPlayerId(), mission.getMissionId());

        for (int i = 0; i < evidenceList.size(); i++) {
            Evidence ev = evidenceList.get(i);
            boolean done = collectedIds.contains(ev.getEvidenceId());
            String tag = done ? Ui.GREEN + "[COLLECTED]" + Ui.RESET : Ui.GRAY + "[NOT CHECKED]" + Ui.RESET;
            System.out.println("    " + Ui.YELLOW + "[" + (i + 1) + "]" + Ui.RESET + "  " + ev.getName() + "  " + tag);
        }
        System.out.println();
        String witnessName = mission.getText("M" + mission.getMissionId() + "_WITNESS_NAME");
        if (!witnessName.startsWith("[Missing")) {
            System.out.println("  " + Ui.CYAN + "Witness Available:" + Ui.RESET + " " + witnessName + "\n");
        }
    }

    // Prints live agent scores
    void showStatus() {
        System.out.println(
        "\n  " + Ui.kv("Security Score", Ui.meter(player.getSecurityScore(), 100)) +
        "\n  " + Ui.kv("Threat Level  ", Ui.threatLabel(player.getThreatLevel())) +
        "\n  " + Ui.kv("Trust Score   ", Ui.meter(player.getTrustScore(), 100)) +
        "\n  " + Ui.kv("Hints Used    ", String.valueOf(player.getTotalHints())) + "\n");
        System.out.println();
    }

    // Inspects an evidence item
    void handleInspect(String arg, Mission mission) {
        ArrayList<Evidence> evidenceList = mission.getEvidenceList();
        if (evidenceList.isEmpty()) {
            Ui.warn("No evidence items in this case.");
            return;
        }

        Evidence current = null;
        if (arg.isEmpty()) {
            ArrayList<Integer> collectedIds = gameDAO.getCollectedEvidenceIds(player.getPlayerId(), mission.getMissionId());
            for (Evidence ev : evidenceList) {
                if (!collectedIds.contains(ev.getEvidenceId())) {
                    current = ev;
                    break;
                }
            }
            if (current == null) {
                current = evidenceList.get(0);
            }
        } else {
            current = mission.findEvidence(arg);
            if (current == null) {
                Ui.error("No evidence matching '" + arg + "' found in this case.");
                return;
            }
        }

        while (current != null) {
            int index = evidenceList.indexOf(current);
            System.out.println();
            Ui.itemBlock("[EVIDENCE " + (index + 1) + "/" + evidenceList.size() + "]", Ui.CYAN,
            "[" + current.getName() + "]: " + mission.getText(current.getDescKey()));
            System.out.println();

            boolean newlyCollected = gameDAO.collectEvidence(player.getPlayerId(), current.getEvidenceId());
            int collectedCount = gameDAO.getCollectedEvidenceIds(player.getPlayerId(), mission.getMissionId()).size();

            if (newlyCollected) {
                player.applyChanges(5, 0, 0);
                playerDAO.saveProgress(player);
                logger.info(player.getUsername() + " inspected '" + current.getName() + "' (Mission "+ mission.getMissionId() + ")");
                Ui.success("Clue collected (" + collectedCount + "/" + evidenceList.size() + ")  |  "+ Ui.delta("Security", 5));
            }
            System.out.println();
            if (index + 1 >= evidenceList.size()) {
                break;
            }
            Evidence nextEv = evidenceList.get(index + 1);
            String ans = "";
            while (true) {
                ans = Ui.input("Check next clue [" + (index + 2) + ": " + nextEv.getName() + "]? [y/n]: ").toLowerCase();
                if (ans.equals("y") || ans.equals("yes") || ans.equals("n") || ans.equals("no")) {
                    break;
                }
                Ui.error("Please enter 'y' or 'n'.");
            }

            if (ans.equals("y") || ans.equals("yes")) {
                current = nextEv;
            } else {
                System.out.println();
                break;
            }
        }
    }

    // Loops through witness questions
    void handleAsk(String arg, Mission mission) {
        int mId = mission.getMissionId();
        String witnessName = mission.getText("M" + mId + "_WITNESS_NAME");
        if (witnessName.startsWith("[Missing")) {
            Ui.warn("There is no witness to talk to in this case.");
            return;
        }
        if (arg.isEmpty()) {
            Ui.info("Witness in this case: " + Ui.BOLD + witnessName + Ui.RESET);
            Ui.warn("Type 'ask " + witnessName.split(" ")[0].toLowerCase() + "' to start talking.");
            return;
        }
        if (!witnessName.split(" ")[0].toLowerCase().equals(arg.toLowerCase())) {
            Ui.error("No witness named '" + arg + "' here. Available: " + witnessName);
            return;
        }

        boolean[] asked = new boolean[4];
        System.out.println();
        Ui.info("Talking to " + Ui.BOLD + witnessName + Ui.RESET);

        while (true) {
            if (asked[1] && asked[2] && asked[3]) {
                Ui.success("You asked all 3 questions. Interview finished.");
                System.out.println();
                break;
            }

            System.out.println(
            "    " + Ui.YELLOW + "[1]" + Ui.RESET + "  Ask about [timing] (when it happened)" +
            (asked[1] ? "  " + Ui.GREEN + "[ASKED]\n" + Ui.RESET : "\n") +
            "    " + Ui.YELLOW + "[2]" + Ui.RESET + "  Ask about [devices] (laptop or server used)" +
            (asked[2] ? "  " + Ui.GREEN + "[ASKED]\n" + Ui.RESET : "\n") +
            "    " + Ui.YELLOW + "[3]" + Ui.RESET + "  Ask about [extra details] around the incident" +
            (asked[3] ? "  " + Ui.GREEN + "[ASKED]\n" + Ui.RESET : "\n"));

            String topic = Ui.input("Choose a question [1-3] (or 0 to stop): ").toLowerCase();
            if (topic.equals("0") || topic.equals("exit") || topic.equals("quit")) {
                Ui.info("Interview ended.");
                System.out.println();
                break;
            }

            int qNum = 0;
            if (topic.equals("1") || topic.contains("time") || topic.contains("timing") || topic.contains("when")) {
                qNum = 1;
            } else if (topic.equals("2") || topic.contains("device") || topic.contains("laptop")
                    || topic.contains("server")) {
                qNum = 2;
            } else if (topic.equals("3") || topic.contains("email") || topic.contains("detail")
                    || topic.contains("extra")) {
                qNum = 3;
            } else {
                Ui.error("Please enter 1, 2, 3, or 0.");
                System.out.println();
                continue;
            }

            String key = "M" + mId + "_WITNESS_" + qNum;
            asked[qNum] = true;
            System.out.println();
            Ui.itemBlock("[ANSWER]", Ui.MAGENTA, mission.getText(key));
            logger.info(player.getUsername() + " questioned witness '" + witnessName + "' (" + key + ")");
            System.out.println();
        }
    }

    // Displays all collected clues in the current case
    void showNotes(Mission mission) {
        System.out.println();
        ArrayList<Evidence> evidenceList = mission.getEvidenceList();
        ArrayList<Integer> collectedIds = gameDAO.getCollectedEvidenceIds(player.getPlayerId(), mission.getMissionId());

        if (collectedIds.isEmpty()) {
            Ui.warn("You haven't checked any clues yet. Type 'inspect' first.");
            System.out.println();
            return;
        }

        Ui.info("Case Notes (" + collectedIds.size() + "/" + evidenceList.size() + " Clues Saved):");
        System.out.println();
        for (int i = 0; i < evidenceList.size(); i++) {
            Evidence ev = evidenceList.get(i);
            if (collectedIds.contains(ev.getEvidenceId())) {
                Ui.itemBlock("[" + (i + 1) + "]", Ui.CYAN,"[" + ev.getName() + "]: " + mission.getText(ev.getDescKey()));
                System.out.println();
            }
        }
    }

    // Displays simple meanings for technical word
    void showVocab(Mission mission) {
        int mId = mission.getMissionId();
        System.out.println();
        Ui.info("Tech Words — Case #" + String.format("%02d", mId) + " (" + mission.getTitle() + "):");
        System.out.println();
        boolean foundAny = false;
        for (int i = 1; i <= 5; i++) {
            String key = "M" + mId + "_VOCAB_" + i;
            String entry = mission.getText(key);
            if (!entry.startsWith("[Missing")) {
                Ui.itemBlock("[WORD " + i + "]", Ui.NEON, entry);
                System.out.println();
                foundAny = true;
            }
        }
        if (!foundAny) {
            Ui.warn("No tech words added for this case.");
            System.out.println();
        }
    }

    // Displays the next hint
    void handleHint(Mission mission) {
        ArrayList<String> hintKeys = gameDAO.getHintKeys(mission.getMissionId());
        int usedInMission = gameDAO.getHintsUsed(player.getPlayerId(), mission.getMissionId());

        if (hintKeys.isEmpty()) {
            System.out.println();
            Ui.info("No hints are available for this case.");
            System.out.println();
            return;
        }

        if (usedInMission >= hintKeys.size()) {
            System.out.println();
            Ui.warn("No more hints left for this case! (" + usedInMission + "/" + hintKeys.size() + " used)");
            System.out.println();
            return;
        }

        String hintText = mission.getText(hintKeys.get(usedInMission));
        gameDAO.addHintUsed(player.getPlayerId(), mission.getMissionId());
        player.addHint();
        player.applyChanges(-5, 0, 0);
        playerDAO.saveProgress(player);
        logger.info(player.getUsername() + " requested Hint #" + (usedInMission + 1) + " in Mission "+ mission.getMissionId());
        System.out.println();
        Ui.itemBlock("[HINT " + (usedInMission + 1) + "/" + hintKeys.size() + "]", Ui.YELLOW, hintText);
        Ui.warn("Security Score -5 (Current: " + player.getSecurityScore() + "/100)");
        System.out.println();
    }

    boolean handleDecide(String arg, Mission mission) {
        ArrayList<DecisionOption> rawOptions = mission.getOptions();
        if (rawOptions.isEmpty()) {
            Ui.error("No choices found for this case.");
            return true;
        }
        String decisionCode = rawOptions.get(0).getDecisionCode();
        if (gameDAO.hasDecided(player.getPlayerId(), decisionCode)) {
            int nextMissionId = gameDAO.getNextMissionId(player.getTrackCode(), mission.getMissionId());
            if (nextMissionId != -1 && player.getCurrentMissionId() <= mission.getMissionId()) {
                player.setCurrentMissionId(nextMissionId);
                playerDAO.saveProgress(player);
            }
            Ui.info("You already made your choice for this case. Moving forward...");
            return false;
        }

        // Shuffle a copy of the 4 choices
        ArrayList<DecisionOption> shuffled = new ArrayList<>(rawOptions);
        Collections.shuffle(shuffled);

        ArrayList<Integer> collectedIds = gameDAO.getCollectedEvidenceIds(player.getPlayerId(), mission.getMissionId());
        if (collectedIds.size() < mission.getEvidenceList().size() && arg.isEmpty()) {
            Ui.warn("You have only checked " + collectedIds.size() + " of " + mission.getEvidenceList().size()+ " clues.");
        }
        runFinalMiniChallenge(mission);
        System.out.println();
        Ui.info("Choose What Action to Take (4 Options):");
        System.out.println();
        for (int i = 0; i < shuffled.size(); i++) {
            DecisionOption opt = shuffled.get(i);
            Ui.itemBlock("[" + (i + 1) + "]", Ui.NEON, mission.getText(opt.getDescKey()));
            System.out.println();
        }

        String choiceStr = Ui.input("Enter choice [1-" + shuffled.size() + "] (or 0 to keep checking clues): ");
        if (choiceStr.equals("0") || choiceStr.isEmpty()) {
            Ui.info("Going back to investigation...");
            return true;
        }

        int pickedIndex = -1;
        try {
            pickedIndex = Integer.parseInt(choiceStr) - 1;
        } catch (NumberFormatException e) {
        }

        if (pickedIndex < 0 || pickedIndex >= shuffled.size()) {
            Ui.error("Invalid choice '" + choiceStr + "'. Enter a number between 1 and " + shuffled.size() + ".");
            return true;
        }

        DecisionOption chosen = shuffled.get(pickedIndex);
        gameDAO.saveDecision(player.getPlayerId(), chosen);
        player.applyChanges(chosen.getSecurityChange(), chosen.getThreatChange(), chosen.getTrustChange());
        gameDAO.completeMission(player.getPlayerId(), mission.getMissionId());
        logger.info(player.getUsername() + " chose Option " + chosen.getOptionNo() + " in Mission "+ mission.getMissionId());

        System.out.println();
        if (chosen.getSecurityChange() >= 15) {
            Ui.success("Best Response! Complete containment and root-cause fix.");
        } else if (chosen.getSecurityChange() >= 0) {
            Ui.warn("Partially Right — helped contain part of the issue, but left a gap.");
        } else {
            Ui.error("Wrong Call — the attacker kept access and damage increased.");
        }

        Ui.success("Score Change: "
                + Ui.delta("Security", chosen.getSecurityChange()) + "  "
                + Ui.delta("Threat", -chosen.getThreatChange()) + "  "
                + Ui.delta("Trust", chosen.getTrustChange()));
        showStatus();

        // post-mission debrief
        ArrayList<Evidence> missedList = new ArrayList<>();
        for (Evidence ev : mission.getEvidenceList()) {
            if (!collectedIds.contains(ev.getEvidenceId())) {
                missedList.add(ev);
            }
        }
        if (!missedList.isEmpty()) {
            Ui.divider();
            System.out.println();
            System.out.println("  " + Ui.YELLOW + Ui.BOLD + "What You Missed in This Case:" + Ui.RESET);
            System.out.println();
            for (Evidence ev : missedList) {
                Ui.itemBlock("[MISSED]", Ui.YELLOW, "[" + ev.getName() + "]: " + mission.getText(ev.getDescKey()));
                System.out.println();
            }
        }

        String realWorldImpact = mission.getText("M" + mission.getMissionId() + "_IMPACT");
        if (!realWorldImpact.startsWith("[Missing")) {
            Ui.itemBlock("[REAL-WORLD LESSON]", Ui.CYAN, realWorldImpact);
            System.out.println();
        }

        int nextMissionId = gameDAO.getNextMissionId(player.getTrackCode(), mission.getMissionId());
        if (nextMissionId != -1) {
            player.setCurrentMissionId(nextMissionId);
            playerDAO.saveProgress(player);
            Ui.success("Case #" + String.format("%02d", mission.getMissionId()) + " Complete! Next case unlocked.");
        } else {
            playerDAO.saveProgress(player);
            Ui.success("Final Case Complete! Preparing your final report...");
            Ui.sleep(1000);
        }
        return false;
    }

    public void runFinalMiniChallenge(Mission mission) {
        int mId = mission.getMissionId();
        if (mId != 5 && mId != 10 && mId != 15) {
            return;
        }
        String prefix = "M" + mId + "_CHECK_";
        String prompt = mission.getText(prefix + "PROMPT");
        String hint = mission.getText(prefix + "HINT");
        String answer = mission.getText(prefix + "ANS").trim().toLowerCase();

        System.out.println();
        Ui.divider();
        System.out.println("  " + Ui.CYAN + Ui.BOLD + ">> QUICK SECURITY CHECK (FINAL CASE)" + Ui.RESET);
        Ui.itemBlock("[CHECK]", Ui.YELLOW, prompt);
        System.out.println();

        for (int attempt = 1; attempt <= 3; attempt++) {
            String reply = Ui.input("Your answer [a/b/c] (attempt " + attempt + "/3): ").toLowerCase();
            if (reply.equals(answer)) {
                player.applyChanges(5, 0, 0);
                playerDAO.saveProgress(player);
                System.out.println(("Correct! Bonus " + Ui.delta("Security", 5)));
                System.out.println();
                return;
            }
            if (attempt < 3) {
                Ui.warn("Not quite. Hint: " + hint);
            }
        }

        player.applyChanges(0, 5, 0);
        playerDAO.saveProgress(player);
        Ui.error("Out of tries (correct answer was '" + answer + "'). " + Ui.delta("Threat", -5));
        System.out.println();
    }
}