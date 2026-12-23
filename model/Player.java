package model;

public class Player {
    private int playerId;
    private String username;
    private String role = "PLAYER";
    private Integer securityQuestionId;
    private String trackCode = "SOC_DEFENSE";
    private int currentMissionId;
    private int securityScore;
    private int threatLevel;
    private int trustScore;
    private int totalHints;
    private int timeTakenSeconds;
    private int loaderScore;

    public int getLoaderScore() {
        return loaderScore;
    }

    public void setLoaderScore(int loaderScore) {
        this.loaderScore = loaderScore;
    }

    public int getPlayerId() {
        return playerId;
    }

    public void setPlayerId(int playerId) {
        this.playerId = playerId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(this.role);
    }

    public Integer getSecurityQuestionId() {
        return securityQuestionId;
    }

    public void setSecurityQuestionId(Integer securityQuestionId) {
        this.securityQuestionId = securityQuestionId;
    }

    public boolean hasSecurityQuestion() {
        return securityQuestionId != null && securityQuestionId >= 1;
    }

    public String getTrackCode() {
        return trackCode;
    }

    public void setTrackCode(String trackCode) {
        this.trackCode = trackCode;
    }

    public int getCurrentMissionId() {
        return currentMissionId;
    }

    public void setCurrentMissionId(int currentMissionId) {
        this.currentMissionId = currentMissionId;
    }

    public int getSecurityScore() {
        return securityScore;
    }

    public void setSecurityScore(int securityScore) {
        this.securityScore = securityScore;
    }

    public int getThreatLevel() {
        return threatLevel;
    }

    public void setThreatLevel(int threatLevel) {
        this.threatLevel = threatLevel;
    }

    public int getTrustScore() {
        return trustScore;
    }

    public void setTrustScore(int trustScore) {
        this.trustScore = trustScore;
    }

    public int getTotalHints() {
        return totalHints;
    }

    public void setTotalHints(int totalHints) {
        this.totalHints = totalHints;
    }

    public int getTimeTakenSeconds() {
        return timeTakenSeconds;
    }

    public void setTimeTakenSeconds(int timeTakenSeconds) {
        this.timeTakenSeconds = Math.max(0, timeTakenSeconds);
    }

    public void addTimeSeconds(int seconds) {
        if (seconds > 0) {
            this.timeTakenSeconds += seconds;
        }
    }

    public void applyChanges(int secDelta, int threatDelta, int trustDelta) {
        this.securityScore = clamp(this.securityScore + secDelta);
        this.threatLevel = clamp(this.threatLevel + threatDelta);
        this.trustScore = clamp(this.trustScore + trustDelta);
    }

    public void addHint() {
        this.totalHints++;
    }

    private int clamp(int val) {
        return Math.max(0, Math.min(100, val));
    }
}