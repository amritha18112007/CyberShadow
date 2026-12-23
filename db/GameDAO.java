package db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.logging.Logger;

import model.DecisionOption;
import model.Evidence;

public class GameDAO {

    public static Connection con = DBCon.getConnection();
    public static final Logger logger = Logger.getLogger(GameDAO.class.getName());

    public String getMissionTitle(int missionId) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.MISSION_TITLE)) {
            ps.setInt(1, missionId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getString("title");
            }
        } catch (SQLException e) {
            logger.severe("getMissionTitle failed: " + e.getMessage());
        }
        return null;
    }

    public String getMissionDescKey(int missionId) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.MISSION_DESC_KEY)) {
            ps.setInt(1, missionId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getString("desc_key");
            }
        } catch (SQLException e) {
            logger.severe("getMissionDescKey failed: " + e.getMessage());
        }
        return null;
    }

    public int getFirstMissionId(String trackCode) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.FIRST_MISSION_BY_TRACK)) {
            ps.setString(1, trackCode);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                int id = rs.getInt(1);
                return rs.wasNull() ? -1 : id;
            }
        } catch (SQLException e) {
            logger.severe("getFirstMissionId failed: " + e.getMessage());
        }
        return -1;
    }

    public int getNextMissionId(String trackCode, int currentMissionId) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.NEXT_MISSION_BY_TRACK)) {
            ps.setString(1, trackCode);
            ps.setInt(2, currentMissionId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                int nextId = rs.getInt(1);
                return rs.wasNull() ? -1 : nextId;
            }
        } catch (SQLException e) {
            logger.severe("getNextMissionId failed: " + e.getMessage());
        }
        return -1;
    }

    public ArrayList<String> getHintKeys(int missionId) {
        ArrayList<String> keys = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.HINT_KEYS)) {
            ps.setInt(1, missionId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                keys.add(rs.getString("desc_key"));
            }
        } catch (SQLException e) {
            logger.severe("getHintKeys failed: " + e.getMessage());
        }
        return keys;
    }

    public ArrayList<Evidence> getEvidenceForMission(int missionId) {
        ArrayList<Evidence> list = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.EVIDENCE_OF_MISSION)) {
            ps.setInt(1, missionId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Evidence(
                        rs.getInt("evidence_id"),
                        missionId,
                        rs.getString("name"),
                        rs.getString("desc_key")));
            }
        } catch (SQLException e) {
            logger.severe("getEvidenceForMission failed: " + e.getMessage());
        }
        return list;
    }

    public ArrayList<DecisionOption> getDecisionOptions(int missionId) {
        ArrayList<DecisionOption> list = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.OPTIONS_OF_MISSION)) {
            ps.setInt(1, missionId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new DecisionOption(
                        rs.getInt("option_id"),
                        missionId,
                        rs.getString("decision_code"),
                        rs.getInt("option_no"),
                        rs.getString("desc_key"),
                        rs.getInt("security_change"),
                        rs.getInt("threat_change"),
                        rs.getInt("trust_change")));
            }
        } catch (SQLException e) {
            logger.severe("getDecisionOptions failed: " + e.getMessage());
        }
        return list;
    }

    public boolean collectEvidence(int playerId, int evidenceId) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.COLLECT_EVIDENCE)) {
            ps.setInt(1, playerId);
            ps.setInt(2, evidenceId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            logger.severe("collectEvidence failed: " + e.getMessage());
        }
        return false;
    }

    public ArrayList<Integer> getCollectedEvidenceIds(int playerId, int missionId) {
        ArrayList<Integer> ids = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.COLLECTED_IN_MISSION)) {
            ps.setInt(1, playerId);
            ps.setInt(2, missionId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                ids.add(rs.getInt("evidence_id"));
            }
        } catch (SQLException e) {
            logger.severe("getCollectedEvidenceIds failed: " + e.getMessage());
        }
        return ids;
    }

    public int countEvidenceByTrack(int playerId, String trackCode) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.COUNT_EVIDENCE_BY_TRACK)) {
            ps.setInt(1, playerId);
            ps.setString(2, trackCode);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            logger.severe("countEvidenceByTrack failed: " + e.getMessage());
        }
        return 0;
    }

    public int getTotalEvidenceByTrack(String trackCode) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.TOTAL_EVIDENCE_BY_TRACK)) {
            ps.setString(1, trackCode);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            logger.severe("getTotalEvidenceByTrack failed: " + e.getMessage());
        }
        return 15;
    }

    public boolean hasDecided(int playerId, String decisionCode) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.HAS_DECIDED)) {
            ps.setInt(1, playerId);
            ps.setString(2, decisionCode);
            ResultSet rs = ps.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            logger.severe("hasDecided failed: " + e.getMessage());
        }
        return false;
    }

    public void saveDecision(int playerId, DecisionOption opt) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.SAVE_DECISION)) {
            ps.setInt(1, playerId);
            ps.setInt(2, opt.getOptionId());
            ps.setString(3, opt.getDecisionCode());
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.severe("saveDecision failed: " + e.getMessage());
        }
    }

    public String getMissionStatus(int playerId, int missionId) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.MISSION_STATUS)) {
            ps.setInt(1, playerId);
            ps.setInt(2, missionId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getString("status");
            }
        } catch (SQLException e) {
            logger.severe("getMissionStatus failed: " + e.getMessage());
        }
        return null;
    }

    public void startMission(int playerId, int missionId) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.START_MISSION)) {
            ps.setInt(1, playerId);
            ps.setInt(2, missionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.severe("startMission failed: " + e.getMessage());
        }
    }

    public void addAttempt(int playerId, int missionId) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.ADD_ATTEMPT)) {
            ps.setInt(1, playerId);
            ps.setInt(2, missionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.severe("addAttempt failed: " + e.getMessage());
        }
    }

    public void completeMission(int playerId, int missionId) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.COMPLETE_MISSION)) {
            ps.setInt(1, playerId);
            ps.setInt(2, missionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.severe("completeMission failed: " + e.getMessage());
        }
    }

    public int getHintsUsed(int playerId, int missionId) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.HINTS_USED_IN_MISSION)) {
            ps.setInt(1, playerId);
            ps.setInt(2, missionId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt("hints_used");
            }
        } catch (SQLException e) {
            logger.severe("getHintsUsed failed: " + e.getMessage());
        }
        return 0;
    }

    public void addHintUsed(int playerId, int missionId) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.ADD_HINT_USED)) {
            ps.setInt(1, playerId);
            ps.setInt(2, missionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.severe("addHintUsed failed: " + e.getMessage());
        }
    }

    public void saveEnding(int playerId, String trackCode, String endingKey) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.SAVE_ENDING)) {
            ps.setString(1, endingKey);
            ps.setInt(2, playerId);
            ps.setString(3, trackCode);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.severe("saveEnding failed: " + e.getMessage());
        }
    }

    public ArrayList<String[]> getLeaderboard(String trackCode) {
        ArrayList<String[]> rows = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.LEADERBOARD_BY_TRACK)) {
            ps.setString(1, trackCode);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                rows.add(new String[] {
                        rs.getString("username"),
                        String.valueOf(rs.getInt("security_score")),
                        String.valueOf(rs.getInt("trust_score")),
                        String.valueOf(rs.getInt("threat_level")),
                        String.valueOf(rs.getInt("total_hints")),
                        String.valueOf(rs.getInt("time_taken_seconds")),
                        String.valueOf(rs.getInt("rating"))
                });
            }
        } catch (SQLException e) {
            logger.severe("getLeaderboard failed: " + e.getMessage());
        }
        return rows;
    }

    public ArrayList<String[]> getGlobalLeaderboard() {
        ArrayList<String[]> rows = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.GLOBAL_LEADERBOARD);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new String[] {
                        rs.getString("username"),
                        String.valueOf(rs.getInt("branches_completed")),
                        String.valueOf(rs.getInt("total_security")),
                        String.valueOf(rs.getInt("total_trust")),
                        String.valueOf(rs.getInt("total_threat")),
                        String.valueOf(rs.getInt("total_hints")),
                        String.valueOf(rs.getInt("total_time")),
                        String.valueOf(rs.getInt("total_rating"))
                });
            }
        } catch (SQLException e) {
            logger.severe("getGlobalLeaderboard failed: " + e.getMessage());
        }
        return rows;
    }

    public void resetTrack(int playerId, String trackCode) {
        int firstId = getFirstMissionId(trackCode);
        try (PreparedStatement ps1 = con.prepareStatement(sqlQueries.DEL_EVIDENCE_BY_TRACK);
                PreparedStatement ps2 = con.prepareStatement(sqlQueries.DEL_DECISIONS_BY_TRACK);
                PreparedStatement ps3 = con.prepareStatement(sqlQueries.DEL_STATS_BY_TRACK);
                PreparedStatement ps4 = con.prepareStatement(sqlQueries.RESET_PROG_BY_TRACK);
                PreparedStatement ps5 = con.prepareStatement(sqlQueries.DEL_BRANCH_BADGE)) {

            ps1.setInt(1, playerId);
            ps1.setString(2, trackCode);
            ps1.executeUpdate();

            ps2.setInt(1, playerId);
            ps2.setString(2, trackCode);
            ps2.executeUpdate();

            ps3.setInt(1, playerId);
            ps3.setString(2, trackCode);
            ps3.executeUpdate();

            ps4.setInt(1, firstId);
            ps4.setInt(2, playerId);
            ps4.setString(3, trackCode);
            ps4.executeUpdate();

            ps5.setInt(1, playerId);
            ps5.setString(2, trackCode);
            ps5.executeUpdate();
        } catch (SQLException e) {
            logger.severe("resetTrack failed: " + e.getMessage());
        }
    }

    public static boolean awardBadgeByCode(int playerId, String badgeCode) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.AWARD_BADGE_BY_CODE)) {
            ps.setInt(1, playerId);
            ps.setString(2, badgeCode);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            logger.severe("awardBadgeByCode failed: " + e.getMessage());
        }
        return false;
    }

    public ArrayList<String> getPlayerBadgeNames(int playerId) {
        ArrayList<String> badges = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.GET_PLAYER_BADGES)) {
            ps.setInt(1, playerId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                badges.add(rs.getString("badge_name"));
            }
        } catch (SQLException e) {
            logger.severe("getPlayerBadgeNames failed: " + e.getMessage());
        }
        return badges;
    }
}