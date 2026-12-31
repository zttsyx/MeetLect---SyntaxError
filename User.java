package model;
import database.Database;
import java.nio.file.*;
import java.util.*;

public class User {
    protected String username, password, fullName;
    public User(String username, String password) { this.username = username; this.password = password; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }

    public boolean login() throws Exception {
        List<Map<String, Object>> r = Database.query("SELECT fullName FROM user WHERE username=? AND password=SHA2(?,256)", username, password);
        password = null;
        if (r.isEmpty()) return false;
        fullName = (String) r.get(0).get("fullName");
        return true;
    }
    public Map<String, Object> viewProfile() throws Exception {
        return Database.query("SELECT u.fullName, u.age, u.photo IS NOT NULL AS hasPhoto, s.matric, s.programme, l.department FROM user u LEFT JOIN student s ON s.username=u.username LEFT JOIN lecturer l ON l.username=u.username WHERE u.username=?", username).get(0);
    }
    public void updateProfile(String age, String photoName, byte[] data) throws Exception {
        if (!age.matches("\\d{1,3}") || Integer.parseInt(age) < 16 || Integer.parseInt(age) > 100)
            throw new IllegalStateException("Enter an age from 16 to 100.");
        if (!photoName.isEmpty()) {
            String name = photoName.toLowerCase();
            if (!name.matches(".*\\.(png|jpg|jpeg)") || data.length > 2_000_000)
                throw new IllegalStateException("The picture must be PNG or JPG, up to 2MB.");
            String path = "uploads/profile_" + username + (name.endsWith(".png") ? ".png" : ".jpg");
            Files.createDirectories(Path.of("uploads"));
            Files.write(Path.of(path), data);
            Database.update("UPDATE user SET photo=? WHERE username=?", path, username);
        }
        Database.update("UPDATE user SET age=? WHERE username=?", age, username);
    }
    public Path viewPhoto() throws Exception {
        Object path = Database.query("SELECT photo FROM user WHERE username=?", username).get(0).get("photo");
        if (path == null) throw new IllegalStateException("No picture yet.");
        return Path.of((String) path);
    }
    public void logout() { username = null; fullName = null; }
}
