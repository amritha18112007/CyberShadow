package game;

import java.util.ArrayList;
import java.util.Map;

import db.GameDAO;
import model.DecisionOption;
import model.Evidence;

public class Mission {

    int missionId;
    String title;
    String introText;
    ArrayList<Evidence> evidenceList;
    ArrayList<String> hintTexts;
    ArrayList<DecisionOption> options;
    Map<String, String> textMap;

    public static Mission load(int missionId, GameDAO gameDAO, Map<String, String> textMap) {
        String title = gameDAO.getMissionTitle(missionId);
        String descKey = gameDAO.getMissionDescKey(missionId);
        String introText = textMap.getOrDefault(descKey, "[Missing intro for " + descKey + "]");

        ArrayList<Evidence> evidenceList = gameDAO.getEvidenceForMission(missionId);
        ArrayList<String> hintKeys = gameDAO.getHintKeys(missionId);
        ArrayList<String> hintTexts = new ArrayList<>();
        for (String key : hintKeys) {
            hintTexts.add(textMap.getOrDefault(key, "[Missing hint: " + key + "]"));
        }

        ArrayList<DecisionOption> options = gameDAO.getDecisionOptions(missionId);

        return new Mission(missionId, title, introText, evidenceList, hintTexts, options, textMap);
    }

    public Mission(int missionId, String title, String introText, ArrayList<Evidence> evidenceList, ArrayList<String> hintTexts,
            ArrayList<DecisionOption> options, Map<String, String> textMap) {
        this.missionId = missionId;
        this.title = title;
        this.introText = introText;
        this.evidenceList = evidenceList;
        this.hintTexts = hintTexts;
        this.options = options;
        this.textMap = textMap;
    }

    public int getMissionId() {
        return missionId;
    }

    public String getTitle() {
        return title;
    }

    public String getIntroText() {
        return introText;
    }

    public ArrayList<Evidence> getEvidenceList() {
        return evidenceList;
    }

    public ArrayList<DecisionOption> getOptions() {
        return options;
    }

    public String getText(String descKey) {
        return textMap.getOrDefault(descKey, "[Missing description: " + descKey + "]");
    }

    public Evidence findEvidence(String input) {
        String clean = input.trim().toLowerCase();
        for (int i = 0; i < evidenceList.size(); i++) {
            Evidence ev = evidenceList.get(i);
            if (clean.equals(String.valueOf(i + 1)) ||
                    ev.getName().toLowerCase().contains(clean)) {
                return ev;
            }
        }
        return null;
    }

    public String getHint(int hintsUsed) {
        if (hintTexts == null || hintTexts.isEmpty()) {
            return "No hints available for this mission.";
        }
        if (hintsUsed < hintTexts.size()) {
            return hintTexts.get(hintsUsed);
        }
        return hintTexts.get(hintTexts.size() - 1);
    }
}