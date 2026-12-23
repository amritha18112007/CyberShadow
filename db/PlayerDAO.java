package db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;

import model.Player;

public class PlayerDAO {
    public static Connection con = DBCon.getConnection();

    public boolean usernameExists(String username) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.CHECK_USERNAME)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            showError(e);
            return false;
        }
    }

    public boolean register(String username, String passwordHash, String salt, Integer securityQuestionId,String securityAnswerHash) {
        try {
            con.setAutoCommit(false);
            try {
                int firstMissionId = getFirstMissionId("SOC_DEFENSE");
                int playerId;
                try (PreparedStatement ps = con.prepareStatement(sqlQueries.INSERT_PLAYER,Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, username);
                    ps.setString(2, passwordHash);
                    ps.setString(3, salt);
                    if (securityQuestionId != null) {
                        ps.setInt(4, securityQuestionId);
                    } else {
                        ps.setNull(4, Types.INTEGER);
                    }
                    ps.setString(5, securityAnswerHash);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        playerId = keys.getInt(1);
                    }
                }
                try (PreparedStatement ps = con.prepareStatement(sqlQueries.INSERT_PROGRESS)) {
                    ps.setInt(1, playerId);
                    ps.setString(2, "SOC_DEFENSE");
                    ps.setInt(3, firstMissionId);
                    ps.executeUpdate();
                }
                con.commit();
                return true;
            } catch (SQLIntegrityConstraintViolationException e) {
                con.rollback();
                return false;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (SQLException e) {
            showError(e);
            return false;
        }
    }

    public String[] getCredentials(String username) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.GET_CREDENTIALS)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new String[] {rs.getString("password_hash"),rs.getString("salt"),rs.getString("role")};
                }
            }
        } catch (SQLException e) {
            showError(e);
        }
        return null;
    }

    public String[] getSecurityRecoveryInfo(String username) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.GET_SECURITY_RECOVERY)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int qId = rs.getInt("security_question_id");
                    String qIdStr = rs.wasNull() ? null : String.valueOf(qId);
                    return new String[] {String.valueOf(rs.getInt("player_id")),rs.getString("salt"),qIdStr,rs.getString("security_answer_hash")
                    };
                }
            }
        } catch (SQLException e) {
            showError(e);
        }
        return null;
    }

    public boolean updateSecurityQuestionId(int playerId, int questionId, String answerHash) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.UPDATE_SECURITY_QUESTION)) {
            ps.setInt(1, questionId);
            ps.setString(2, answerHash);
            ps.setInt(3, playerId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            showError(e);
            return false;
        }
    }

    public boolean updatePasswordOnly(int playerId, String newPasswordHash) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.UPDATE_PASSWORD_ONLY)) {
            ps.setString(1, newPasswordHash);
            ps.setInt(2, playerId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            showError(e);
            return false;
        }
    }

    public Player loadPlayer(String username) {
        return loadPlayerForTrack(username, "SOC_DEFENSE");
    }

    public Player loadPlayerForTrack(String username, String trackCode) {
        try {
            Player p = fetchTrackRow(username, trackCode);
            if (p != null) {
                return p;
            }
            Player base = fetchTrackRow(username, "SOC_DEFENSE");
            if (base == null) {
                return null;
            }
            int firstId = getFirstMissionId(trackCode);
            if (firstId == -1) {
                return null;
            }
            try (PreparedStatement ps = con.prepareStatement(sqlQueries.INSERT_PROGRESS)) {
                ps.setInt(1, base.getPlayerId());
                ps.setString(2, trackCode);
                ps.setInt(3, firstId);
                ps.executeUpdate();
            }
            return fetchTrackRow(username, trackCode);
        } catch (SQLException e) {
            showError(e);
        }
        return null;
    }

    public Player fetchTrackRow(String username, String trackCode) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.LOAD_PLAYER_TRACK)) {
            ps.setString(1, username);
            ps.setString(2, trackCode);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Player p = new Player();
                    p.setPlayerId(rs.getInt("player_id"));
                    p.setUsername(rs.getString("username"));
                    p.setRole(rs.getString("role"));
                    int qId = rs.getInt("security_question_id");
                    p.setSecurityQuestionId(rs.wasNull() ? null : qId);
                    p.setTrackCode(rs.getString("track_code"));
                    p.setCurrentMissionId(rs.getInt("current_mission_id"));
                    p.setSecurityScore(rs.getInt("security_score"));
                    p.setThreatLevel(rs.getInt("threat_level"));
                    p.setTrustScore(rs.getInt("trust_score"));
                    p.setTimeTakenSeconds(rs.getInt("time_taken_seconds"));
                    p.setTotalHints(rs.getInt("total_hints"));
                    p.setLoaderScore(rs.getInt("loader_score"));
                    return p;
                }
            }
        }
        return null;
    }

    public boolean saveProgress(Player p) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.SAVE_PROGRESS);
        PreparedStatement ps2 = con.prepareStatement(sqlQueries.SAVE_LOADER_SCORE)) {
            ps.setInt(1, p.getCurrentMissionId());
            ps.setInt(2, p.getSecurityScore());
            ps.setInt(3, p.getThreatLevel());
            ps.setInt(4, p.getTrustScore());
            ps.setInt(5, p.getTimeTakenSeconds());
            ps.setInt(6, p.getPlayerId());
            ps.setString(7, p.getTrackCode());
            boolean updated = ps.executeUpdate() == 1;

            ps2.setInt(1, p.getLoaderScore());
            ps2.setInt(2, p.getPlayerId());
            ps2.executeUpdate();

            return updated;
        } catch (SQLException e) {
            showError(e);
            return false;
        }
    }

    public ArrayList<String[]> listAllPlayers() {
        ArrayList<String[]> list = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.ADMIN_LIST_PLAYERS);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new String[] {String.valueOf(rs.getInt("player_id")),rs.getString("username"),
                rs.getString("role"),rs.getString("created_at")});
            }
        } catch (SQLException e) {
            showError(e);
        }
        return list;
    }

    public boolean deletePlayer(int playerId) {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.ADMIN_DELETE_PLAYER)) {
            ps.setInt(1, playerId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            showError(e);
            return false;
        }
    }

    public boolean resetPlayerProgress(int playerId) {
    try {
        con.setAutoCommit(false);
        try {
            String checkSql = sqlQueries.checkSql;
            String role = null;
            try (PreparedStatement ps = con.prepareStatement(checkSql)) {
                ps.setInt(1, playerId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        con.rollback();
                        return false;
                    }
                    role = rs.getString("role");
                }
            }
            if ("ADMIN".equalsIgnoreCase(role)) {
                con.rollback();
                return false;
            }
            String[] childDeletes=sqlQueries.CHILD_DELETES;
            for (String sql : childDeletes) {
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, playerId);
                    ps.executeUpdate();
                }
            }
            int firstMissionId = getFirstMissionId("SOC_DEFENSE");
            if (firstMissionId == -1) {
                con.rollback();
                return false;
            }
            try (PreparedStatement ps = con.prepareStatement(sqlQueries.INSERT_PROGRESS)) {
                ps.setInt(1, playerId);
                ps.setString(2, "SOC_DEFENSE");
                ps.setInt(3, firstMissionId);
                ps.executeUpdate();
            }
            con.commit();
            return true;
        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
        }
    } catch (SQLException e) {
        showError(e);
        return false;
    }
}

    public boolean resetPlayerTrack(int playerId, String trackCode) {
        try {
            con.setAutoCommit(false);
            try {
                int firstMissionId = getFirstMissionId(trackCode);
                if (firstMissionId == -1) {
                    con.rollback();
                    return false;
                }
                String[] queries = {
                        sqlQueries.DEL_EVIDENCE_BY_TRACK,
                        sqlQueries.DEL_DECISIONS_BY_TRACK,
                        sqlQueries.DEL_STATS_BY_TRACK,
                        sqlQueries.DEL_BRANCH_BADGE
                };
                for (String sql : queries) {
                    try (PreparedStatement ps = con.prepareStatement(sql)) {
                        ps.setInt(1, playerId);
                        ps.setString(2, trackCode);
                        ps.executeUpdate();
                    }
                }
                try (PreparedStatement ps = con.prepareStatement(sqlQueries.RESET_PROG_BY_TRACK)) {
                    ps.setInt(1, firstMissionId);
                    ps.setInt(2, playerId);
                    ps.setString(3, trackCode);
                    ps.executeUpdate();
                }
                con.commit();
                return true;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (SQLException e) {
            showError(e);
            return false;
        }
    }

    public int getTotalPlayerCount() {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.ADMIN_TOTAL_PLAYERS);
                ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            showError(e);
        }
        return 0;
    }

    public ArrayList<String[]> getRecoveryAdoptionStats() {
        ArrayList<String[]> stats = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.ADMIN_RECOVERY_STATS);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                stats.add(new String[] { rs.getString("status"), String.valueOf(rs.getInt("cnt")) });
            }
        } catch (SQLException e) {
            showError(e);
        }
        return stats;
    }

    public ArrayList<String[]> getPlayersByTrackStats() {
        ArrayList<String[]> stats = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.ADMIN_TRACK_STATS);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                stats.add(new String[] {
                        rs.getString("track_code"),
                        String.valueOf(rs.getInt("player_count"))
                });
            }
        } catch (SQLException e) {
            showError(e);
        }
        return stats;
    }

    public int getFirstMissionId(String trackCode) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sqlQueries.FIRST_MISSION_BY_TRACK)) {
            ps.setString(1, trackCode);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    return rs.wasNull() ? -1 : id;
                }
            }
        }
        return -1;
    }

    public void showError(SQLException e) {
        System.out.println("Database error: " + e.getMessage());
    }
}