import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class FacultyDao {
    public void add(Faculty faculty) {
        String sql = "INSERT INTO faculty "
                + "(employee_id, full_name, department, email, designation, phone) "
                + "VALUES (?, ?, ?, ?, 'Faculty', ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, faculty.getFacultyId());
            statement.setString(2, faculty.getFacultyName());
            statement.setString(3, faculty.getDepartment());
            statement.setString(4, faculty.getEmail());
            statement.setString(5, faculty.getPhoneNumber());
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw DatabaseException.forOperation("adding the faculty member", exception);
        }
    }

    public List<Faculty> findAll() {
        String sql = "SELECT employee_id, full_name, department, email, phone "
                + "FROM faculty ORDER BY employee_id";
        ArrayList<Faculty> facultyMembers = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                facultyMembers.add(mapFaculty(results));
            }
            return facultyMembers;
        } catch (SQLException exception) {
            throw DatabaseException.forOperation("listing faculty", exception);
        }
    }

    public Faculty findById(String facultyId) {
        String sql = "SELECT employee_id, full_name, department, email, phone "
                + "FROM faculty WHERE employee_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, facultyId);
            try (ResultSet results = statement.executeQuery()) {
                return results.next() ? mapFaculty(results) : null;
            }
        } catch (SQLException exception) {
            throw DatabaseException.forOperation(
                    "searching for the faculty member", exception);
        }
    }

    public Faculty findByEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return null;
        }
        String sql = "SELECT employee_id, full_name, department, email, phone "
                + "FROM faculty WHERE LOWER(email) = LOWER(?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email.trim());
            try (ResultSet results = statement.executeQuery()) {
                return results.next() ? mapFaculty(results) : null;
            }
        } catch (SQLException exception) {
            throw DatabaseException.forOperation(
                    "searching for the faculty profile", exception);
        }
    }

    public boolean update(String currentId, Faculty faculty) {
        String sql = "UPDATE faculty "
                + "SET employee_id = ?, full_name = ?, department = ?, email = ?, phone = ? "
                + "WHERE employee_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, faculty.getFacultyId());
            statement.setString(2, faculty.getFacultyName());
            statement.setString(3, faculty.getDepartment());
            statement.setString(4, faculty.getEmail());
            statement.setString(5, faculty.getPhoneNumber());
            statement.setString(6, currentId);
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw DatabaseException.forOperation(
                    "updating the faculty member", exception);
        }
    }

    public boolean updateProfileByEmail(String email, Faculty faculty) {
        String sql = "UPDATE faculty SET full_name = ?, department = ?, phone = ? "
                + "WHERE LOWER(email) = LOWER(?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, faculty.getFacultyName());
            statement.setString(2, faculty.getDepartment());
            statement.setString(3, faculty.getPhoneNumber());
            statement.setString(4, email.trim());
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw DatabaseException.forOperation(
                    "updating the faculty profile", exception);
        }
    }

    public boolean delete(String facultyId) {
        String sql = "DELETE FROM faculty WHERE employee_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, facultyId);
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw DatabaseException.forOperation(
                    "deleting the faculty member", exception);
        }
    }

    private Faculty mapFaculty(ResultSet results) throws SQLException {
        String phone = results.getString("phone");
        if (phone == null || phone.trim().isEmpty()) {
            phone = "+1000000";
        }
        return new Faculty(
                results.getString("employee_id"),
                results.getString("full_name"),
                results.getString("department"),
                results.getString("email"),
                phone);
    }
}
