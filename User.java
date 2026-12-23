package model;
import database.Database;
import java.util.*;

public class User {
    protected String username, password, fullName;

    public User(String username, String password) { 
        this.username = username; this.password = password; 
    }

    public String getUsername() { 
        return username; 
    }

    public String getFullName() { 
        return fullName; 
    }

    public boolean login() throws Exception {
        List<Map<String, Object>> r = Database.query("SELECT fullName FROM user WHERE username=? AND password=SHA2(?,256)", username, password);
        password = null;
        if (r.isEmpty()) return false;
        fullName = (String) r.get(0).get("fullName");
        return true;
    }

    public void logout() { 
        username = null; fullName = null; 
    }
}
