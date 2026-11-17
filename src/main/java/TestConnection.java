import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.Properties;

public class TestConnection {
    public static void main(String[] args) {
        Properties props = new Properties();
        try (InputStream in = TestConnection.class
                .getClassLoader().getResourceAsStream("config.properties")) {
            props.load(in);
        } catch (Exception e) {
            System.out.println("Nu pot citi config: " + e.getMessage());
            return;
        }

        String url = props.getProperty("db.url");
        String user = props.getProperty("db.user");
        String password = props.getProperty("db.password");

        try (Connection con = DriverManager.getConnection(url, user, password)) {
            System.out.println("conectat");
        } catch (java.sql.SQLException e) {
            System.out.println("Eroare: " + e.getMessage());
        }
    }
}