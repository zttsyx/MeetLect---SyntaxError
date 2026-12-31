package model;
import database.Database;
import java.util.*;

public class Notification {
    public static void send(String username, String message) throws Exception {
        Database.update("INSERT INTO notification(username,message) VALUES(?,?)", username, message);
    }
    // saves each 1-day and 1-hour reminder once, so it also appears in the history
    public static void remind(String username) throws Exception {
        for (Map<String, Object> c : Database.query("SELECT TIMESTAMPDIFF(MINUTE,NOW(),TIMESTAMP(s.date,s.time)) AS mins, s.date, s.time, u.fullName FROM consultationrequest r JOIN consultationslot s USING(slotID) JOIN user u ON u.username=IF(r.student_username=?, r.lecturer_username, r.student_username) WHERE ? IN (r.student_username,r.lecturer_username) AND r.requestStatus='Approved' AND TIMESTAMP(s.date,s.time) BETWEEN NOW() AND NOW() + INTERVAL 1 DAY", username, username)) {
            String when = ((Number) c.get("mins")).intValue() <= 60 ? "1 hour" : "1 day";
            String message = "Reminder: consultation with " + c.get("fullName") + " on " + c.get("date") + " at " + c.get("time") + " starts within " + when + ".";
            if (Database.query("SELECT 1 FROM notification WHERE username=? AND message=?", username, message).isEmpty()) send(username, message);
        }
    }
    public static List<Map<String, Object>> unread(String username) throws Exception {
        List<Map<String, Object>> list = Database.query("SELECT notificationID, message FROM notification WHERE username=? AND isRead=FALSE", username);
        for (Map<String, Object> n : list) Database.update("UPDATE notification SET isRead=TRUE WHERE notificationID=?", n.get("notificationID"));
        return list;
    }
    public static List<Map<String, Object>> history(String username) throws Exception {
        return Database.query("SELECT message, createdAt FROM notification WHERE username=? ORDER BY notificationID DESC", username);
    }
}
