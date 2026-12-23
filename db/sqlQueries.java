
package db;

public class sqlQueries {
    static final String CHECK_USERNAME = "SELECT 1 FROM players WHERE username = ?";

    static final String FIRST_MISSION_BY_TRACK = "SELECT MIN(mission_id) FROM missions WHERE track_code = ?";

    static final String INSERT_PLAYER = "INSERT INTO players (username, password_hash, salt, security_question_id, security_answer_hash) VALUES (?, ?, ?, ?, ?)";

    static final String GET_CREDENTIALS = "SELECT password_hash, salt, role FROM players WHERE username = ?";

    static final String GET_SECURITY_RECOVERY = "SELECT player_id, salt, security_question_id, security_answer_hash FROM players WHERE username = ?";

    static final String UPDATE_SECURITY_QUESTION = "UPDATE players SET security_question_id = ?, security_answer_hash = ? WHERE player_id = ?";

    static final String UPDATE_PASSWORD_ONLY = "UPDATE players SET password_hash = ? WHERE player_id = ?";

    static final String INSERT_PROGRESS = "INSERT INTO progress (player_id, track_code, current_mission_id) VALUES (?, ?, ?)";

    static final String SAVE_PROGRESS = "UPDATE progress SET current_mission_id = ?, security_score = ?, threat_level = ?, trust_score = ?, time_taken_seconds = ? WHERE player_id = ? AND track_code = ?";

    static final String SAVE_ENDING = "UPDATE progress SET ending = ? WHERE player_id = ? AND track_code = ?";

    static final String MISSION_TITLE = "SELECT title FROM missions WHERE mission_id = ?";

    static final String MISSION_DESC_KEY = "SELECT desc_key FROM missions WHERE mission_id = ?";

    static final String NEXT_MISSION_BY_TRACK = "SELECT MIN(mission_id) FROM missions WHERE track_code = ? AND mission_id > ?";

    static final String START_MISSION = "INSERT IGNORE INTO mission_stats (player_id, mission_id, status) VALUES (?, ?, 'IN_PROGRESS')";

    static final String COMPLETE_MISSION = "UPDATE mission_stats SET status = 'COMPLETED' WHERE player_id = ? AND mission_id = ?";

    static final String MISSION_STATUS = "SELECT status FROM mission_stats WHERE player_id = ? AND mission_id = ?";

    static final String ADD_ATTEMPT = "UPDATE mission_stats SET attempts = attempts + 1 WHERE player_id = ? AND mission_id = ?";

    static final String HINT_KEYS = "SELECT desc_key FROM mission_hints WHERE mission_id = ? ORDER BY hint_no";

    static final String ADD_HINT_USED = "UPDATE mission_stats SET hints_used = hints_used + 1 WHERE player_id = ? AND mission_id = ?";

    static final String HINTS_USED_IN_MISSION = "SELECT hints_used FROM mission_stats WHERE player_id = ? AND mission_id = ?";

    static final String EVIDENCE_OF_MISSION = "SELECT evidence_id, mission_id, name, desc_key FROM evidence WHERE mission_id = ? ORDER BY evidence_id";

    static final String COLLECT_EVIDENCE = "INSERT IGNORE INTO evidence_collected (player_id, evidence_id) VALUES (?, ?)";

    static final String COLLECTED_IN_MISSION = "SELECT ec.evidence_id FROM evidence_collected ec JOIN evidence e ON e.evidence_id = ec.evidence_id WHERE ec.player_id = ? AND e.mission_id = ?";

    static final String COUNT_EVIDENCE_BY_TRACK = "SELECT COUNT(*) FROM evidence_collected ec JOIN evidence e ON e.evidence_id = ec.evidence_id JOIN missions m ON m.mission_id = e.mission_id WHERE ec.player_id = ? AND m.track_code = ?";

    static final String TOTAL_EVIDENCE_BY_TRACK = "SELECT COUNT(*) FROM evidence e JOIN missions m ON m.mission_id = e.mission_id WHERE m.track_code = ?";

    static final String OPTIONS_OF_MISSION = "SELECT option_id, mission_id, decision_code, option_no, desc_key, security_change, threat_change, trust_change FROM decision_options WHERE mission_id = ? ORDER BY decision_code, option_no";

    static final String SAVE_DECISION = "INSERT IGNORE INTO decisions (player_id, option_id, decision_code) VALUES (?, ?, ?)";

    static final String HAS_DECIDED = "SELECT 1 FROM decisions WHERE player_id = ? AND decision_code = ?";

    static final String LEADERBOARD_BY_TRACK = "SELECT p.username, pr.security_score, pr.trust_score, pr.threat_level, pr.time_taken_seconds,"
            + "(SELECT COALESCE(SUM(ms.hints_used), 0) FROM mission_stats ms JOIN missions m ON m.mission_id = ms.mission_id WHERE ms.player_id = p.player_id AND m.track_code = pr.track_code) AS total_hints, "
            + "(pr.security_score + pr.trust_score - pr.threat_level) AS rating FROM players p JOIN progress pr ON p.player_id = pr.player_id WHERE pr.track_code = ? ORDER BY rating DESC, pr.time_taken_seconds ASC, total_hints ASC, p.player_id ASC LIMIT 10";

    static final String GLOBAL_LEADERBOARD = "SELECT p.username,(SELECT COUNT(*) FROM progress pr2 WHERE pr2.player_id = p.player_id AND pr2.ending IS NOT NULL) AS branches_completed, "
            + "COALESCE(SUM(pr.security_score), 0) AS total_security,COALESCE(SUM(pr.trust_score), 0) AS total_trust,COALESCE(SUM(pr.threat_level), 0) AS total_threat, COALESCE(SUM(pr.time_taken_seconds), 0) AS total_time,(SELECT COALESCE(SUM(ms.hints_used), 0) FROM mission_stats ms WHERE ms.player_id = p.player_id) AS total_hints, "
            + "COALESCE(SUM(pr.security_score + pr.trust_score - pr.threat_level), 0) AS total_rating FROM players p JOIN progress pr ON p.player_id = pr.player_id GROUP BY p.player_id, p.username "
            + "ORDER BY total_rating DESC, total_time ASC, total_hints ASC, p.player_id ASC LIMIT 10";

    static final String DEL_EVIDENCE_BY_TRACK = "DELETE ec FROM evidence_collected ec JOIN evidence e ON e.evidence_id = ec.evidence_id JOIN missions m ON m.mission_id = e.mission_id WHERE ec.player_id = ? AND m.track_code = ?";

    static final String DEL_DECISIONS_BY_TRACK = "DELETE d FROM decisions d JOIN decision_options o ON o.option_id = d.option_id JOIN missions m ON m.mission_id = o.mission_id WHERE d.player_id = ? AND m.track_code = ?";

    static final String DEL_STATS_BY_TRACK = "DELETE ms FROM mission_stats ms JOIN missions m ON m.mission_id = ms.mission_id WHERE ms.player_id = ? AND m.track_code = ?";

    static final String RESET_PROG_BY_TRACK = "UPDATE progress SET current_mission_id = ?, security_score = 50, threat_level = 0, trust_score = 50, time_taken_seconds = 0, ending = NULL WHERE player_id = ? AND track_code = ?";

    static final String AWARD_BADGE_BY_CODE = "INSERT IGNORE INTO player_badges (player_id, badge_id) SELECT ?, badge_id FROM badges WHERE badge_code = ?";

    static final String GET_PLAYER_BADGES = "SELECT b.badge_id, b.badge_code, b.badge_name, b.track_code, pb.earned_at FROM player_badges pb JOIN badges b ON b.badge_id = pb.badge_id WHERE pb.player_id = ? ORDER BY pb.earned_at ASC";

    static final String DEL_BRANCH_BADGE = "DELETE pb FROM player_badges pb JOIN badges b ON b.badge_id = pb.badge_id WHERE pb.player_id = ? AND b.track_code = ?";

    static final String LOAD_PLAYER_TRACK = "SELECT p.player_id, p.username, p.loader_score, pr.track_code, pr.current_mission_id, p.role, p.security_question_id, "
            + "pr.security_score, pr.threat_level, pr.trust_score, pr.time_taken_seconds,(SELECT COALESCE(SUM(ms.hints_used), 0) FROM mission_stats ms JOIN missions m ON m.mission_id = ms.mission_id "
            + "WHERE ms.player_id = p.player_id AND m.track_code = pr.track_code) AS total_hints FROM players p JOIN progress pr ON pr.player_id = p.player_id WHERE p.username = ? AND pr.track_code = ?";

    static final String SAVE_LOADER_SCORE = "UPDATE players SET loader_score = ? WHERE player_id = ?";

    static final String ADMIN_LIST_PLAYERS = "SELECT player_id, username, role, created_at FROM players ORDER BY player_id";

    static final String ADMIN_DELETE_PLAYER = "DELETE FROM players WHERE player_id = ? AND role != 'ADMIN'";

    static final String ADMIN_TOTAL_PLAYERS = "SELECT COUNT(*) FROM players WHERE role = 'PLAYER'";

    static final String ADMIN_RECOVERY_STATS = "SELECT CASE WHEN security_question_id IS NULL THEN 'Not Set' ELSE 'Configured' END AS status, COUNT(*) AS cnt "
            + "FROM players WHERE role = 'PLAYER' GROUP BY status ORDER BY status";

    static final String ADMIN_TRACK_STATS ="SELECT pr.track_code, COUNT(DISTINCT pr.player_id) AS player_count FROM progress pr JOIN players p ON p.player_id = pr.player_id "
    + "WHERE p.role = 'PLAYER' GROUP BY pr.track_code";

    static final String checkSql = "SELECT role FROM players WHERE player_id = ?";

    static final String[] CHILD_DELETES = {
            "DELETE FROM evidence_collected WHERE player_id = ?",
            "DELETE FROM decisions WHERE player_id = ?",
            "DELETE FROM mission_stats WHERE player_id = ?",
            "DELETE FROM player_badges WHERE player_id = ?",
            "DELETE FROM progress WHERE player_id = ?" };
}
