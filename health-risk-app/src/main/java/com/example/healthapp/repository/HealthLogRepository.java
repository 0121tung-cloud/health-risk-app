package com.example.healthapp.repository;

import com.example.healthapp.model.HealthLog;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

/**
 * 這一層是整個系統裡「唯一」會直接寫 SQL、直接碰資料庫的地方。
 * Controller 和 Service 都不應該自己寫 SQL，而是呼叫這裡的方法。
 * 這樣的分層讓「資料怎麼存」和「商業邏輯怎麼跑」彼此獨立，互不干擾。
 */
@Repository
public class HealthLogRepository {

    private final JdbcTemplate jdbcTemplate;

    public HealthLogRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** 把資料庫一個 row 轉成一個 HealthLog 物件 */
    private HealthLog mapRow(java.sql.ResultSet rs, int rowNum) throws java.sql.SQLException {
        return new HealthLog(
                rs.getLong("id"),
                rs.getString("log_date"),
                rs.getDouble("sleep_hours"),
                rs.getInt("steps"),
                rs.getInt("mood_score"),
                rs.getString("risk_level")
        );
    }

    /** 依日期排序，回傳全部的健康日誌（由舊到新，方便畫趨勢圖） */
    public List<HealthLog> findAll() {
        String sql = "SELECT * FROM health_logs ORDER BY log_date ASC, id ASC";
        return jdbcTemplate.query(sql, this::mapRow);
    }

    public Optional<HealthLog> findById(long id) {
        String sql = "SELECT * FROM health_logs WHERE id = ?";
        List<HealthLog> result = jdbcTemplate.query(sql, this::mapRow, id);
        return result.stream().findFirst();
    }

    /** 取得「日期最新」的一筆紀錄，用於 GET /health-logs/risk */
    public Optional<HealthLog> findLatest() {
        String sql = "SELECT * FROM health_logs ORDER BY log_date DESC, id DESC LIMIT 1";
        List<HealthLog> result = jdbcTemplate.query(sql, this::mapRow);
        return result.stream().findFirst();
    }

    /** 新增一筆紀錄，回傳資料庫自動產生的 id */
    public long insert(HealthLog log) {
        String sql = "INSERT INTO health_logs (log_date, sleep_hours, steps, mood_score, risk_level) VALUES (?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, log.getLogDate());
            ps.setDouble(2, log.getSleepHours());
            ps.setInt(3, log.getSteps());
            ps.setInt(4, log.getMoodScore());
            ps.setString(5, log.getRiskLevel());
            return ps;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    /** 修改一筆既有紀錄 */
    public int update(HealthLog log) {
        String sql = "UPDATE health_logs SET log_date = ?, sleep_hours = ?, steps = ?, mood_score = ?, risk_level = ? WHERE id = ?";
        return jdbcTemplate.update(sql,
                log.getLogDate(), log.getSleepHours(), log.getSteps(), log.getMoodScore(),
                log.getRiskLevel(), log.getId());
    }

    public int deleteById(long id) {
        String sql = "DELETE FROM health_logs WHERE id = ?";
        return jdbcTemplate.update(sql, id);
    }

    public long count() {
        String sql = "SELECT COUNT(*) FROM health_logs";
        Long result = jdbcTemplate.queryForObject(sql, Long.class);
        return result == null ? 0 : result;
    }
}
