package model;
import database.Database;
import java.util.*;

public class Student extends User {
    private String matric, programme;

    public Student(String u, String p) { 
        super(u, p); 
    }

    public List<Map<String, Object>> viewAvailableSlot() throws Exception {
        return Database.query("SELECT s.*, u.fullName, l.department FROM consultationslot s JOIN user u ON u.username=s.lecturer_username JOIN lecturer l ON l.username=s.lecturer_username WHERE s.availabilityStatus AND TIMESTAMP(s.date,s.time)>NOW() ORDER BY s.date,s.time");
    }

    public Map<String, Object> viewSlotDetails(int slotID) throws Exception {
        for (Map<String, Object> s : viewAvailableSlot()) 
            if (((Number) s.get("slotID")).intValue() == slotID) 
                return s;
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
        return Database.query("SELECT r.*, s.date, s.time, s.duration, s.venue, u.fullName FROM consultationrequest r JOIN consultationslot s USING(slotID) JOIN user u ON u.username=r.lecturer_username WHERE r.student_username=?", username);
    }

    public void cancelRequest(int requestID) throws Exception {
        new ConsultationRequest(requestID).cancel(username);
    }
}
