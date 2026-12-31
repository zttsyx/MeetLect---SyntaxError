package model;
import database.Database;
import java.util.*;

public class Revision {
    // only the student and lecturer of a finished, approved consultation may use revisions
    private static void check(int requestID, String username) throws Exception {
        if (Database.query("SELECT 1 FROM consultationrequest r JOIN consultationslot s USING(slotID) WHERE r.requestID=? AND ? IN (r.student_username,r.lecturer_username) AND r.requestStatus='Approved' AND TIMESTAMP(s.date,s.time) + INTERVAL s.duration MINUTE < NOW()", requestID, username).isEmpty())
            throw new IllegalStateException("Revisions open after the consultation is done.");
    }
    public static List<Map<String, Object>> list(int requestID, String username) throws Exception {
        check(requestID, username);
        return Database.query("SELECT v.content, v.createdAt, u.fullName FROM consultationrevision v JOIN user u USING(username) WHERE v.requestID=? ORDER BY v.revisionID", requestID);
    }
    public static void add(int requestID, String username, String content) throws Exception {
        check(requestID, username);
        if (content.isBlank() || content.length() > 1000) throw new IllegalStateException("Write 1 to 1000 characters.");
        Database.update("INSERT INTO consultationrevision(requestID,username,content) VALUES(?,?,?)", requestID, username, content);
    }
}
