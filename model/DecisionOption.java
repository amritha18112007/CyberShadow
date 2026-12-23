package model;

public class DecisionOption {

    int optionId;
    int missionId;
    String decisionCode;
    int optionNo;
    String descKey;
    int securityChange;
    int threatChange;
    int trustChange;

    public DecisionOption(int optionId, int missionId, String decisionCode, int optionNo,
            String descKey, int securityChange, int threatChange, int trustChange) {
        this.optionId = optionId;
        this.missionId = missionId;
        this.decisionCode = decisionCode;
        this.optionNo = optionNo;
        this.descKey = descKey;
        this.securityChange = securityChange;
        this.threatChange = threatChange;
        this.trustChange = trustChange;
    }

    public int getOptionId() {
        return optionId;
    }

    public int getMissionId() {
        return missionId;
    }

    public String getDecisionCode() {
        return decisionCode;
    }

    public int getOptionNo() {
        return optionNo;
    }

    public String getDescKey() {
        return descKey;
    }

    public int getSecurityChange() {
        return securityChange;
    }

    public int getThreatChange() {
        return threatChange;
    }

    public int getTrustChange() {
        return trustChange;
    }
}