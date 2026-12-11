package com.clinic.management.receptionist.workspace.repository;

import com.clinic.management.receptionist.workspace.dto.PatientForm;
import com.clinic.management.receptionist.workspace.dto.PatientInfo;
import com.clinic.management.receptionist.workspace.security.BranchScope;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Reads and writes the shared `patients` table directly (SQL), so the receptionist module does not depend on
 * whichever Patient entity / package the Patient module uses. Columns follow the report's PATIENTS table:
 * user_account_id stays NULL for walk-in patients, email_notifications_enabled defaults to true.
 */
@Repository
public class PatientJdbcRepository {

    private static final String COLUMNS = "patient_id AS id, full_name, email, phone, date_of_birth, gender, address";

    private static final RowMapper<PatientInfo> MAPPER = (rs, i) -> new PatientInfo(
            rs.getLong("id"), rs.getString("full_name"), rs.getString("email"), rs.getString("phone"),
            rs.getObject("date_of_birth", LocalDate.class), rs.getString("gender"), rs.getString("address"));

    private final JdbcTemplate jdbc;
    private final BranchScope scope;

    public PatientJdbcRepository(JdbcTemplate jdbc, BranchScope scope) {
        this.jdbc = jdbc;
        this.scope = scope;
    }

    /**
     * Walk-in patients (no user account) are only visible to the branch that registered them, or to a branch
     * where they have an appointment. Online patients (with an account) and old walk-ins without a branch
     * record stay visible everywhere.
     */
    private static final String VISIBLE = " AND (user_account_id IS NOT NULL"
            + " OR NOT EXISTS (SELECT 1 FROM rcpt_walkin_patients w WHERE w.patient_id = patients.patient_id)"
            + " OR EXISTS (SELECT 1 FROM rcpt_walkin_patients w WHERE w.patient_id = patients.patient_id AND w.branch_id = ?)"
            + " OR EXISTS (SELECT 1 FROM appointments ap WHERE ap.patient_id = patients.patient_id AND ap.branch_id = ?))";

    public List<PatientInfo> search(String keyword) {
        String k = keyword == null ? "" : keyword.trim().toLowerCase();
        String like = "%" + k + "%";
        Long b = scope.current();
        String match = "(? = '' OR CAST(patient_id AS CHAR) = ? OR LOWER(full_name) LIKE ? OR LOWER(email) LIKE ? OR phone LIKE ?)";
        if (b == null) {
            return jdbc.query("SELECT " + COLUMNS + " FROM patients WHERE " + match + " ORDER BY patient_id",
                    MAPPER, k, k, like, like, like);
        }
        return jdbc.query("SELECT " + COLUMNS + " FROM patients WHERE " + match + VISIBLE + " ORDER BY patient_id",
                MAPPER, k, k, like, like, like, b, b);
    }

    public Optional<PatientInfo> findById(Long id) {
        Long b = scope.current();
        if (b == null) {
            return jdbc.query("SELECT " + COLUMNS + " FROM patients WHERE patient_id = ?", MAPPER, id).stream().findFirst();
        }
        return jdbc.query("SELECT " + COLUMNS + " FROM patients WHERE patient_id = ?" + VISIBLE, MAPPER, id, b, b)
                .stream().findFirst();
    }

    public boolean emailTaken(String email, Long ownId) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM patients WHERE LOWER(email) = LOWER(?) AND patient_id <> ?",
                Integer.class, email, ownId == null ? -1L : ownId);
        return n != null && n > 0;
    }

    public boolean phoneTaken(String phone, Long ownId) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM patients WHERE phone = ? AND patient_id <> ?",
                Integer.class, phone, ownId == null ? -1L : ownId);
        return n != null && n > 0;
    }

    /** Inserts a walk-in patient (no user account) and returns the new id. */
    public Long insert(PatientForm f) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO patients (user_account_id, full_name, email, phone, date_of_birth, gender, address, "
                            + "email_notifications_enabled, created_at) VALUES (NULL, ?, ?, ?, ?, ?, ?, TRUE, NOW())",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, f.getFullName().trim());
            ps.setString(2, f.getEmail().trim());
            ps.setString(3, f.getPhone().trim());
            ps.setObject(4, f.getDateOfBirth(), Types.DATE);
            ps.setString(5, f.getGender());
            if (f.getAddress() == null || f.getAddress().isBlank()) {
                ps.setNull(6, Types.VARCHAR);
            } else {
                ps.setString(6, f.getAddress().trim());
            }
            return ps;
        }, keys);
        Number key = keys.getKey();
        Long id = key == null ? null : key.longValue();
        if (id != null && scope.current() != null) {
            jdbc.update("INSERT INTO rcpt_walkin_patients (patient_id, branch_id) VALUES (?, ?)", id, scope.current());
        }
        return id;
    }

    public void update(Long id, PatientForm f) {
        jdbc.update("UPDATE patients SET full_name = ?, email = ?, phone = ?, date_of_birth = ?, gender = ?, "
                        + "address = ? WHERE patient_id = ?",
                f.getFullName().trim(), f.getEmail().trim(), f.getPhone().trim(), f.getDateOfBirth(), f.getGender(),
                f.getAddress() == null || f.getAddress().isBlank() ? null : f.getAddress().trim(), id);
    }
}
