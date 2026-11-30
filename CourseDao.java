import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CourseDao {
    public void add(Course course) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            if (hasColumn(connection, "courses", "course_id")) {
                String sql = "INSERT INTO courses "
                        + "(course_id, course_name, course_code, credits, department) "
                        + "VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, course.getCourseId());
                    statement.setString(2, course.getCourseName());
                    statement.setString(3, course.getCourseCode());
                    statement.setInt(4, course.getCredits());
                    statement.setString(5, course.getDepartment());
                    statement.executeUpdate();
                }
            } else {
                String sql = "INSERT INTO courses "
                        + "(course_code, title, department, credits) VALUES (?, ?, ?, ?)";
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, course.getCourseCode());
                    statement.setString(2, course.getCourseName());
                    statement.setString(3, course.getDepartment());
                    statement.setInt(4, course.getCredits());
                    statement.executeUpdate();
                }
            }
        } catch (SQLException exception) {
            throw DatabaseException.forOperation("adding the course", exception);
        }
    }

    public List<Course> findAll() {
        List<Course> courses = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection()) {
            String sql = selectSql(connection) + " ORDER BY course_id";
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    courses.add(mapCourse(results));
                }
            }
            return courses;
        } catch (SQLException exception) {
            throw DatabaseException.forOperation("listing courses", exception);
        }
    }

    public Course findById(String courseId) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            String identifier = hasColumn(connection, "courses", "course_id")
                    ? "course_id" : "course_code";
            String sql = selectSql(connection) + " WHERE " + identifier + " = ?";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, courseId);
                try (ResultSet results = statement.executeQuery()) {
                    return results.next() ? mapCourse(results) : null;
                }
            }
        } catch (SQLException exception) {
            throw DatabaseException.forOperation("searching for the course", exception);
        }
    }

    public boolean update(String currentId, Course course) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            if (hasColumn(connection, "courses", "course_id")) {
                String sql = "UPDATE courses SET course_id = ?, course_name = ?, "
                        + "course_code = ?, credits = ?, department = ? WHERE course_id = ?";
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, course.getCourseId());
                    statement.setString(2, course.getCourseName());
                    statement.setString(3, course.getCourseCode());
                    statement.setInt(4, course.getCredits());
                    statement.setString(5, course.getDepartment());
                    statement.setString(6, currentId);
                    return statement.executeUpdate() > 0;
                }
            }

            String sql = "UPDATE courses SET course_code = ?, title = ?, department = ?, "
                    + "credits = ? WHERE course_code = ?";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, course.getCourseCode());
                statement.setString(2, course.getCourseName());
                statement.setString(3, course.getDepartment());
                statement.setInt(4, course.getCredits());
                statement.setString(5, currentId);
                return statement.executeUpdate() > 0;
            }
        } catch (SQLException exception) {
            throw DatabaseException.forOperation("updating the course", exception);
        }
    }

    public boolean delete(String courseId) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            String identifier = hasColumn(connection, "courses", "course_id")
                    ? "course_id" : "course_code";
            String sql = "DELETE FROM courses WHERE " + identifier + " = ?";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, courseId);
                return statement.executeUpdate() > 0;
            }
        } catch (SQLException exception) {
            throw DatabaseException.forOperation("deleting the course", exception);
        }
    }

    static boolean hasColumn(
            Connection connection, String tableName, String columnName)
            throws SQLException {
        try (ResultSet columns = connection.getMetaData()
                .getColumns(connection.getCatalog(), null, tableName, columnName)) {
            return columns.next();
        }
    }

    static String selectSql(Connection connection) throws SQLException {
        if (hasColumn(connection, "courses", "course_id")) {
            return "SELECT course_id, course_name, course_code, credits, department FROM courses";
        }
        return "SELECT course_code AS course_id, title AS course_name, "
                + "course_code, credits, department FROM courses";
    }

    private Course mapCourse(ResultSet results) throws SQLException {
        return new Course(
                results.getString("course_id"),
                results.getString("course_name"),
                results.getString("course_code"),
                results.getInt("credits"),
                results.getString("department"));
    }
}
