package ru.promo.otp.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import ru.promo.otp.model.OtpCode;
import ru.promo.otp.model.OtpStatus;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

@Repository
public class OtpCodeDao {
    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<OtpCode> rowMapper = (rs, rowNum) -> new OtpCode(
            rs.getLong("id"),
            rs.getLong("user_id"),
            rs.getString("operation_id"),
            rs.getString("code"),
            OtpStatus.valueOf(rs.getString("status")),
            rs.getTimestamp("expires_at").toLocalDateTime(),
            rs.getTimestamp("created_at").toLocalDateTime(),
            rs.getTimestamp("used_at") == null ? null : rs.getTimestamp("used_at").toLocalDateTime()
    );

    public OtpCodeDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public OtpCode create(OtpCode otpCode) {
        String sql = """
                INSERT INTO otp_codes(user_id, operation_id, code, status, expires_at)
                VALUES (?, ?, ?, ?, ?)
                """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id"});
            ps.setLong(1, otpCode.getUserId());
            ps.setString(2, otpCode.getOperationId());
            ps.setString(3, otpCode.getCode());
            ps.setString(4, otpCode.getStatus().name());
            ps.setTimestamp(5, Timestamp.valueOf(otpCode.getExpiresAt()));
            return ps;
        }, keyHolder);
        otpCode.setId(Objects.requireNonNull(keyHolder.getKey()).longValue());
        return findById(otpCode.getId()).orElse(otpCode);
    }

    public Optional<OtpCode> findById(Long id) {
        return jdbcTemplate.query("SELECT * FROM otp_codes WHERE id = ?", rowMapper, id).stream().findFirst();
    }

    public Optional<OtpCode> findLatestByUserOperationAndCode(Long userId, String operationId, String code) {
        String sql = """
                SELECT * FROM otp_codes
                WHERE user_id = ? AND operation_id = ? AND code = ?
                ORDER BY created_at DESC
                LIMIT 1
                """;
        return jdbcTemplate.query(sql, rowMapper, userId, operationId, code).stream().findFirst();
    }

    public void markUsed(Long id) {
        jdbcTemplate.update(
                "UPDATE otp_codes SET status = 'USED', used_at = now() WHERE id = ?",
                id
        );
    }

    public void markExpired(Long id) {
        jdbcTemplate.update(
                "UPDATE otp_codes SET status = 'EXPIRED' WHERE id = ? AND status = 'ACTIVE'",
                id
        );
    }

    public int expireOldCodes() {
        return jdbcTemplate.update(
                "UPDATE otp_codes SET status = 'EXPIRED' WHERE status = 'ACTIVE' AND expires_at < ?",
                Timestamp.valueOf(LocalDateTime.now())
        );
    }
}
