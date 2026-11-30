import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class CourseAssignmentDao {
    public void assignFaculty(String courseId, String facultyId) {
        String courseKey = resolveCourseKey(courseId);
        requireRecord("faculty", "employee_id", facultyId, "Faculty member");
        insertAssignment(
                "INSERT INTO course_faculty_assignments (course_id, faculty_id) VALUES (?, ?)",
                courseKey,
                facultyId,
                "assigning faculty to the course");
    }

    public void enrollStudent(String courseId, String studentUsn) {
        String courseKey = resolveCourseKey(courseId);
        requireRecord("students", "usn", studentUsn, "Student");
        insertAssignment(
                "INSERT INTO course_student_enrollments (course_id, student_usn) VALUES (?, ?)",
                courseKey,
                studentUsn,
                "enrolling the student in the course");
    }

    public boolean removeFaculty(String courseId, String facultyId) {
        return removeAssignment(
                "DELETE FROM course_faculty_assignments WHERE course_id = ? AND faculty_id = ?",
                courseId,
                facultyId,
                "removing faculty from the course");
    }

    public boolean removeStudent(String courseId, String studentUsn) {
        return removeAssignment(
                "DELETE FROM course_student_enrollments WHERE course_id = ? AND student_usn = ?",
                courseId,
                studentUsn,
                "removing the student from the course");
    }

    public List<Course> findCoursesForStudent(String email) {
        return findCoursesForEmail(email, false, "listing the student's courses");
    }

    public List<Course> findCoursesForFaculty(String email) {
        return findCoursesForEmail(email, true, "listing the faculty member's courses");
    }

    public List<String> findAllAssignments() {
        List<String> assignments = new ArrayList<>();
        String facultySql = "SELECT course_id, faculty_id "
                + "FROM course_faculty_assignments ORDER BY course_id, faculty_id";
        String studentSql = "SELECT course_id, student_usn "
                + "FROM course_student_enrollments ORDER BY course_id, student_usn";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement facultyStatement = connection.prepareStatement(facultySql);
             ResultSet facultyResults = facultyStatement.executeQuery()) {
            while (facultyResults.next()) {
                assignments.add("Course " + facultyResults.getString("course_id")
                        + " | Faculty " + facultyResults.getString("faculty_id"));
            }
            try (PreparedStatement studentStatement = connection.prepareStatement(studentSql);
                 ResultSet studentResults = studentStatement.executeQuery()) {
                while (studentResults.next()) {
                    assignments.add("Course " + studentResults.getString("course_id")
                            + " | Student " + studentResults.getString("student_usn"));
                }
            }
            return assignments;
        } catch (SQLException exception) {
            throw DatabaseException.forOperation("listing course assignments", exception);
        }
    }

    private void requireRecord(
            String table, String identifierColumn, String identifier, String label) {
        if (identifier == null || identifier.trim().isEmpty()) {
            throw new IllegalArgumentException(label + " ID cannot be empty.");
        }
        String sql = "SELECT 1 FROM " + table + " WHERE " + identifierColumn + " = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, identifier.trim());
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new DatabaseException(label + " was not found.");
                }
            }
        } catch (SQLException exception) {
            throw DatabaseException.forOperation(
                    "checking the " + label.toLowerCase() + " for a course assignment",
                    exception);
        }
    }

    private String resolveCourseKey(String courseIdentifier) {
        if (courseIdentifier == null || courseIdentifier.trim().isEmpty()) {
            throw new IllegalArgumentException("Course ID cannot be empty.");
        }
        try (Connection connection = DatabaseConnection.getConnection()) {
            String keyColumn = CourseDao.hasColumn(connection, "courses", "course_id")
                    ? "course_id" : "course_code";
            String sql = "SELECT " + keyColumn + " FROM courses WHERE " + keyColumn + " = ?";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, courseIdentifier.trim());
                try (ResultSet result = statement.executeQuery()) {
                    if (result.next()) {
                        return result.getString(1);
                    }
                }
            }
            throw new DatabaseException("Course was not found.");
        } catch (SQLException exception) {
            throw DatabaseException.forOperation(
                    "checking the course for an assignment", exception);
        }
    }

    private void insertAssignment(
            String sql, String courseId, String personId, String operation) {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, courseId.trim());
            statement.setString(2, personId.trim());
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw DatabaseException.forOperation(operation, exception);
        }
    }

    private List<Course> findCoursesForEmail(
            String email, boolean faculty, String operation) {
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("An account email is required.");
        }
        List<Course> courses = new ArrayList<>();
        String profileTable = faculty ? "faculty" : "students";
        String profileId = faculty ? "employee_id" : "usn";
        String assignmentTable = faculty
                ? "course_faculty_assignments" : "course_student_enrollments";
        try (Connection connection = DatabaseConnection.getConnection()) {
            boolean modernSchema =
                    CourseDao.hasColumn(connection, "courses", "course_id");
            String courseKey = modernSchema ? "course_id" : "course_code";
            String courseName = modernSchema ? "course_name" : "title";
            String personAlias = faculty ? "a.faculty_id" : "a.student_usn";
            String sql = "SELECT c." + courseKey + " AS course_id, c." + courseName
                    + " AS course_name, c.course_code, c.credits, c.department "
                    + "FROM " + assignmentTable + " a "
                    + "JOIN courses c ON c." + courseKey + " = a.course_id "
                    + "JOIN " + profileTable + " p ON p." + profileId
                    + " = " + personAlias
                    + " WHERE LOWER(p.email) = LOWER(?) ORDER BY c.course_code";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, email.trim());
                try (ResultSet results = statement.executeQuery()) {
                    while (results.next()) {
                        courses.add(new Course(
                                results.getString("course_id"),
                                results.getString("course_name"),
                                results.getString("course_code"),
                                results.getInt("credits"),
                                results.getString("department")));
                    }
                }
            }
            return courses;
        } catch (SQLException exception) {
            throw DatabaseException.forOperation(operation, exception);
        }
    }

    private boolean removeAssignment(
            String sql, String courseId, String personId, String operation) {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, courseId.trim());
            statement.setString(2, personId.trim());
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw DatabaseException.forOperation(operation, exception);
        }
    }
}
