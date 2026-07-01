package ru.promo.otp.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import ru.promo.otp.model.OtpConfig;

@Repository
public class OtpConfigDao {
    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<OtpConfig> rowMapper = (rs, rowNum) -> new OtpConfig(
            rs.getInt("id"),
            rs.getInt("code_length"),
            rs.getInt("ttl_seconds"),
            rs.getTimestamp("updated_at").toLocalDateTime()
    );

    public OtpConfigDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public OtpConfig getConfig() {
        return jdbcTemplate.queryForObject("SELECT * FROM otp_config WHERE id = 1", rowMapper);
    }

    public OtpConfig updateConfig(int codeLength, int ttlSeconds) {
        String sql = """
                INSERT INTO otp_config(id, code_length, ttl_seconds, updated_at)
                VALUES (1, ?, ?, now())
                ON CONFLICT (id)
                DO UPDATE SET code_length = excluded.code_length,
                              ttl_seconds = excluded.ttl_seconds,
                              updated_at = now()
                """;
        jdbcTemplate.update(sql, codeLength, ttlSeconds);
        return getConfig();
    }
}
