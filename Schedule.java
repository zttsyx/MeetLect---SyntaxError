package model;
import database.Database;
import java.util.*;

public class Schedule {
    public static List<Map<String, Object>> view(String username) throws Exception {
        return Database.query("SELECT r.*, s.date, s.time, s.duration, s.venue, l.fullName AS lecturerName, u.fullName AS studentName, a.attachmentID, a.fileName FROM consultationrequest r JOIN consultationslot s USING(slotID) JOIN user l ON l.username=r.lecturer_username JOIN user u ON u.username=r.student_username LEFT JOIN attachment a ON a.requestID=r.requestID WHERE ? IN (r.student_username,r.lecturer_username) AND r.requestStatus IN ('Pending','Approved') ORDER BY s.date,s.time", username);
    }
}
