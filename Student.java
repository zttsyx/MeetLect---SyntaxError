package model;
import database.Database;
import java.util.*;

public class Student extends User {
    public Student(String u, String p) { super(u, p); }

    public List<Map<String, Object>> viewAvailableSlot() throws Exception {
        return Database.query("SELECT s.*, u.fullName, l.department FROM consultationslot s JOIN user u ON u.username=s.lecturer_username JOIN lecturer l ON l.username=s.lecturer_username WHERE s.availabilityStatus AND TIMESTAMP(s.date,s.time)>NOW() ORDER BY s.date,s.time");
    }
    public Map<String, Object> viewSlotDetails(int slotID) throws Exception {
        for (Map<String, Object> s : viewAvailableSlot()) if (((Number) s.get("slotID")).intValue() == slotID) return s;
        throw new IllegalStateException("This consultation slot is no longer available.");
    }
    public int requestConsultation(int slotID, String note) throws Exception {
        Map<String, Object> s = viewSlotDetails(slotID);
        if (!Database.query("SELECT 1 FROM consultationrequest WHERE slotID=? AND student_username=? AND requestStatus IN ('Pending','Approved')", slotID, username).isEmpty())
            throw new IllegalStateException("You already booked this slot.");
        int id = Database.update("INSERT INTO consultationrequest(slotID,student_username,lecturer_username,consultationType,note) VALUES(?,?,?,?,?)",
                slotID, username, s.get("lecturer_username"), s.get("consultationType"), note);
        new ConsultationSlot(slotID).checkAvailability();
        return id;
    }
    public List<Map<String, Object>> viewRequestStatus() throws Exception {
        return Database.query("SELECT r.*, s.date, s.time, s.duration, s.venue, u.fullName, a.attachmentID, a.fileName FROM consultationrequest r JOIN consultationslot s USING(slotID) JOIN user u ON u.username=r.lecturer_username LEFT JOIN attachment a ON a.requestID=r.requestID WHERE r.student_username=?", username);
    }
    public void editFile(int requestID, String name, byte[] data) throws Exception {
        Attachment.check(name, data);
        List<Map<String, Object>> r = Database.query("SELECT r.lecturer_username, s.date FROM consultationrequest r JOIN consultationslot s USING(slotID) WHERE r.requestID=? AND r.student_username=? AND r.requestStatus IN ('Pending','Approved') AND TIMESTAMP(s.date,s.time)>NOW()", requestID, username);
        if (r.isEmpty()) throw new IllegalStateException("The file can no longer be changed.");
        new Attachment(name).replaceFile(requestID, data);
        Notification.send((String) r.get(0).get("lecturer_username"), fullName + " updated the file for the consultation on " + r.get(0).get("date") + ".");
    }
    public void cancelRequest(int requestID) throws Exception {
        new ConsultationRequest(requestID).cancel(username);
    }
}
