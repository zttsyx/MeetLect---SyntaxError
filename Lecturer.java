package model;
import database.Database;
import java.time.*;
import java.util.*;

public class Lecturer extends User {
    private String department;
    public Lecturer(String u, String p) { 
        super(u, p); 
    }

    public void createConsultationSlot(String date, String start, String end, int capacity, String type, String venue) throws Exception {
        LocalDateTime from = LocalDateTime.of(LocalDate.parse(date), LocalTime.parse(start));
        int minutes = (int) Duration.between(LocalTime.parse(start), LocalTime.parse(end)).toMinutes();

        if (from.isBefore(LocalDateTime.now()) || minutes <= 0 || capacity < 1 || !(type.equals("Online") || type.equals("Face-to-Face")) || (type.equals("Face-to-Face") && venue.isBlank()))
            throw new IllegalStateException("Check the date, time, capacity and location.");

        if (!Database.query("SELECT 1 FROM consultationslot WHERE lecturer_username=? AND date=? AND time<? AND ADDTIME(time,SEC_TO_TIME(duration*60))>?", username, date, end, start).isEmpty())
            throw new IllegalStateException("This time overlaps another slot.");

        Database.update("INSERT INTO consultationslot(lecturer_username,date,time,venue,duration,consultationType,capacity) VALUES(?,?,?,?,?,?,?)",
                username, date, start, type.equals("Online") ? "Online" : venue, minutes, type, capacity);
    }

    public List<Map<String, Object>> viewSlots() throws Exception {
        return Database.query("SELECT * FROM consultationslot WHERE lecturer_username=? ORDER BY date,time", username);
    }

    public List<Map<String, Object>> viewPendingRequest() throws Exception {
        return Database.query("SELECT r.*, s.date, s.time, s.duration, s.venue, u.fullName, t.matric, t.programme, a.attachmentID, a.fileName FROM consultationrequest r JOIN consultationslot s USING(slotID) JOIN user u ON u.username=r.student_username JOIN student t ON t.username=r.student_username LEFT JOIN attachment a ON a.requestID=r.requestID WHERE r.lecturer_username=? AND r.requestStatus='Pending' ORDER BY s.date,s.time", username);
    }
    
    public void approveRequest(int requestID) throws Exception { new ConsultationRequest(requestID).approve(username); }
    public void rejectRequest(int requestID) throws Exception { new ConsultationRequest(requestID).reject(username); }
}
