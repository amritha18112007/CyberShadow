package model;

public class Evidence {
    private int evidenceId;
    private int missionId;
    private String name;
    private String descKey;

    public Evidence(int evidenceId, int missionId, String name, String descKey) {
        this.evidenceId = evidenceId;
        this.missionId = missionId;
        this.name = name;
        this.descKey = descKey;
    }

    public int getEvidenceId() {
        return evidenceId;
    }

    public int getMissionId() {
        return missionId;
    }

    public String getName() {
        return name;
    }

    public String getDescKey() {
        return descKey;
    }
}