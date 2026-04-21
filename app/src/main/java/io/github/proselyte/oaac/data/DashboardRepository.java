package io.github.proselyte.oaac.data;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@Repository
public class DashboardRepository {

    private final JdbcTemplate jdbcTemplate;

    public DashboardRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public DashboardRow findById(String id) {
        List<DashboardRow> rows = jdbcTemplate.query(
            """
                select id, title, owner_name, risk_level, service_tier, updated_at
                from dashboard_cards
                where id = ?
                """,
            this::mapRow,
            id
        );

        return rows.stream()
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Dashboard not found: " + id));
    }

    public AdminStatusSnapshot fetchAdminStatus() {
        Long dashboardCount = jdbcTemplate.queryForObject(
            "select count(*) from dashboard_cards",
            Long.class
        );

        OffsetDateTime databaseTime = jdbcTemplate.queryForObject(
            "select current_timestamp",
            OffsetDateTime.class
        );

        return new AdminStatusSnapshot(dashboardCount == null ? 0 : dashboardCount, databaseTime);
    }

    public boolean ping() {
        try {
            Integer value = jdbcTemplate.queryForObject("select 1", Integer.class);
            return value != null && value == 1;
        } catch (EmptyResultDataAccessException exception) {
            return false;
        }
    }

    private DashboardRow mapRow(ResultSet resultSet, int rowNum) throws SQLException {
        return new DashboardRow(
            resultSet.getString("id"),
            resultSet.getString("title"),
            resultSet.getString("owner_name"),
            resultSet.getString("risk_level"),
            resultSet.getString("service_tier"),
            resultSet.getObject("updated_at", OffsetDateTime.class)
        );
    }
}

