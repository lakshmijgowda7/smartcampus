import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class StudentDao {

    public void add(Student student) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            boolean hasSection = tableHasColumn(connection, "students", "section");
            String sql = hasSection
                    ? "INSERT INTO students "
                            + "(usn, full_name, email, department, section, semester) "
                            + "VALUES (?, ?, ?, ?, ?, ?)"
                    : "INSERT INTO students "
                            + "(usn, full_name, email, department, semester) "
                            + "VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, student.getStudentId());
                statement.setString(2, student.getStudentName());
                statement.setString(3, student.getEmail());
                statement.setString(4, student.getBranch());
                if (hasSection) {
                    statement.setString(5,
                            student.getSection() == null ? null : student.getSection());
                    statement.setInt(6, student.getSemester());
                } else {
                    statement.setInt(5, student.getSemester());
                }
                statement.executeUpdate();
            }
        } catch (SQLException exception) {
            throw DatabaseException.forOperation("adding the student", exception);
        }
    }

    public List<Student> findAll() {
        List<Student> students = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection()) {
            String sql = buildSelectSql(connection) + " ORDER BY usn";
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    students.add(mapStudent(results, tableHasColumn(
                            connection, "students", "section")));
                }
            }
            return students;
        } catch (SQLException exception) {
            throw DatabaseException.forOperation("listing students", exception);
        }
    }

    public Student findById(String studentId) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            String sql = buildSelectSql(connection) + " WHERE usn = ?";
            boolean hasSection = tableHasColumn(connection, "students", "section");
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, studentId);
                try (ResultSet results = statement.executeQuery()) {
                    return results.next() ? mapStudent(results, hasSection) : null;
                }
            }
        } catch (SQLException exception) {
            throw DatabaseException.forOperation("searching for the student", exception);
        }
    }

    public Student findByEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return null;
        }
        try (Connection connection = DatabaseConnection.getConnection()) {
            boolean hasSection = tableHasColumn(connection, "students", "section");
            String sql = buildSelectSql(connection)
                    + " WHERE LOWER(email) = LOWER(?)";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, email.trim());
                try (ResultSet results = statement.executeQuery()) {
                    return results.next() ? mapStudent(results, hasSection) : null;
                }
            }
        } catch (SQLException exception) {
            throw DatabaseException.forOperation(
                    "searching for the student profile", exception);
        }
    }

    public boolean update(String currentId, Student student) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            boolean hasSection = tableHasColumn(connection, "students", "section");
            String sql = hasSection
                    ? "UPDATE students SET usn = ?, full_name = ?, email = ?, "
                            + "department = ?, section = ?, semester = ? WHERE usn = ?"
                    : "UPDATE students SET usn = ?, full_name = ?, email = ?, "
                            + "department = ?, semester = ? WHERE usn = ?";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, student.getStudentId());
                statement.setString(2, student.getStudentName());
                statement.setString(3, student.getEmail());
                statement.setString(4, student.getBranch());
                if (hasSection) {
                    statement.setString(5,
                            student.getSection() == null ? null : student.getSection());
                    statement.setInt(6, student.getSemester());
                    statement.setString(7, currentId);
                } else {
                    statement.setInt(5, student.getSemester());
                    statement.setString(6, currentId);
                }
                return statement.executeUpdate() > 0;
            }
        } catch (SQLException exception) {
            throw DatabaseException.forOperation("updating the student", exception);
        }
    }

    public boolean updateProfileByEmail(String email, Student student) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            boolean hasSection = tableHasColumn(connection, "students", "section");
            String sql = hasSection
                    ? "UPDATE students SET full_name = ?, department = ?, section = ?, "
                            + "semester = ? WHERE LOWER(email) = LOWER(?)"
                    : "UPDATE students SET full_name = ?, department = ?, semester = ? "
                            + "WHERE LOWER(email) = LOWER(?)";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, student.getStudentName());
                statement.setString(2, student.getBranch());
                if (hasSection) {
                    statement.setString(3, student.getSection());
                    statement.setInt(4, student.getSemester());
                    statement.setString(5, email.trim());
                } else {
                    statement.setInt(3, student.getSemester());
                    statement.setString(4, email.trim());
                }
                return statement.executeUpdate() > 0;
            }
        } catch (SQLException exception) {
            throw DatabaseException.forOperation(
                    "updating the student profile", exception);
        }
    }

    public boolean delete(String studentId) {
        String sql = "DELETE FROM students WHERE usn = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, studentId);
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw DatabaseException.forOperation("deleting the student", exception);
        }
    }

    private String buildSelectSql(Connection connection) throws SQLException {
        boolean hasSection = tableHasColumn(connection, "students", "section");
        return "SELECT usn, full_name, email, department"
                + (hasSection ? ", section" : "")
                + ", semester FROM students";
    }

    private boolean tableHasColumn(
            Connection connection, String tableName, String columnName)
            throws SQLException {
        try (ResultSet columns = connection.getMetaData()
                .getColumns(connection.getCatalog(), null, tableName, columnName)) {
            return columns.next();
        }
    }

    private Student mapStudent(ResultSet results, boolean hasSection)
            throws SQLException {
        return new Student(
                results.getString("usn"),
                results.getString("full_name"),
                results.getString("email"),
                results.getString("department"),
                hasSection ? results.getString("section") : null,
                results.getInt("semester")
        );
    }
}
