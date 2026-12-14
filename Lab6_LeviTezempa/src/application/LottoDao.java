package application;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class LottoDao {
    private static final String URL = "jdbc:mysql://localhost:3306/lotto_db";
    private static final String USER = "root";
    private static final String PASSWORD = "#";

    public int insertDraw(int min, int max, int quantity, String generatedNumbers) throws SQLException {
        String sql = "INSERT INTO lotto_results (minimum_number, maximum_number, quantity, generated_numbers) VALUES (?, ?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, min);
            ps.setInt(2, max);
            ps.setInt(3, quantity);
            ps.setString(4, generatedNumbers);

            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Failed to retrieve generated run ID.");
    }
}
