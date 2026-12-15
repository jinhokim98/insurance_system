package com.example.insurancesystem.manager;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.support.GeneratedKeyHolder;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

@Repository
public class ManagerRepositoryImpl implements ManagerRepository {
	private final JdbcTemplate jdbcTemplate;

	public ManagerRepositoryImpl(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Override
	public Optional<Manager> findById(long managerId) {
		String sql = """
				SELECT id, department, title, clearance_level FROM manager WHERE id = ?;
				""";

		List<Manager> managers = jdbcTemplate.query(sql,
				this::mapManager, managerId);

		return managers.stream().findFirst();
	}

	@Override
	public Optional<Manager> findByTitle(ManagerTitle title) {
		String sql = """
				SELECT id, department, title, clearance_level
				FROM manager
				WHERE title = ?
				ORDER BY id
				LIMIT 1
				""";

		return jdbcTemplate.query(sql,
				this::mapManager,
				title.name()
		).stream().findFirst();
	}

	@Override
	public Manager createManager(String department, ManagerTitle title) {
		String sql = """
				INSERT INTO manager(department, title) VALUES(?, ?);
				""";

		GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
		int rows = jdbcTemplate.update(connection -> {
			PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
			statement.setString(1, department);
			statement.setString(2, title.toString());
			return statement;
		}, keyHolder);

		Number generatedId = keyHolder.getKey();
		if (rows != 1 || generatedId == null) {
			throw new IllegalStateException("생성된 매니저 id를 확인할 수 없습니다.");
		}

		return new Manager(generatedId.longValue(), department, title);
	}

	@Override
	public Optional<Manager> findSpareMember() {
		// 매니저를 어떻게 관리해야 담당한게 적은 유저를 알 수 있을까?
		// 사내 접수 내역 조회 -> 접수된 것 안에서 매니저 별로 담당 수를 집계 후 적은 순으로 정렬하여 내보내줌.
		String sql = """
				SELECT m.id, m.department, m.title, m.clearance_level
				FROM manager m
				LEFT JOIN receipt r
					ON r.manager_id = m.id
					AND r.receipt_status = 'REVIEW_START'
				WHERE m.title <> 'SYSTEM_ADMIN'
				GROUP BY m.id, m.department
				ORDER BY COUNT(r.id) ASC, m.id ASC
				LIMIT 1
				""";

		return jdbcTemplate.query(sql,
				this::mapManager
		).stream().findFirst();
	}

	@Override
	public List<Manager> findPage(long afterId, int limit) {
		String sql = """
				SELECT id, department, title, clearance_level
				FROM manager
				WHERE id > ?
				ORDER BY id
				LIMIT ?
				""";
		return jdbcTemplate.query(sql, this::mapManager, afterId, limit);
	}

	@Override
	public boolean updateAssignment(long managerId, String department, ManagerClearanceLevel clearanceLevel, ManagerTitle title) {
		String sql = """
				UPDATE manager
				SET department = ?, clearance_level = ?, title = ?
				WHERE id = ?
				""";
		int updatedRows = jdbcTemplate.update(sql, department, clearanceLevel.name(), title.name(), managerId);
		return updatedRows > 0 || findById(managerId).isPresent();
	}

	private Manager mapManager(ResultSet row, int rowNumber) throws SQLException {
		return new Manager(
				row.getLong("id"),
				row.getString("department"),
				ManagerTitle.valueOf(row.getString("title")),
				ManagerClearanceLevel.valueOf(row.getString("clearance_level"))
		);
	}
}
