package model;
import database.Database;
import java.util.*;

public class ConsultationRequest {
    private int requestID;

    public ConsultationRequest(int requestID) { 
        this.requestID = requestID; 
    }

    public Map<String, Object> viewRequestDetails() throws Exception {
        List<Map<String, Object>> r = Database.query("SELECT * FROM consultationrequest WHERE requestID=?", requestID);
        if (r.isEmpty()) throw new IllegalStateException("Request not found.");
        return r.get(0);
    }
    public void approve(String lecturer) throws Exception { change("Approved", "lecturer_username", lecturer); }
    public void reject(String lecturer) throws Exception { change("Rejected", "lecturer_username", lecturer); }
    public void cancel(String student) throws Exception { change("Cancelled", "student_username", student); }

    // only the owner can change a request, and only while it is Pending
    private void change(String status, String ownerColumn, String owner) throws Exception {
        if (Database.update("UPDATE consultationrequest SET requestStatus=? WHERE requestID=? AND requestStatus='Pending' AND " + ownerColumn + "=?", status, requestID, owner) == 0)
            throw new IllegalStateException("This request can no longer be changed.");
        new ConsultationSlot(((Number) viewRequestDetails().get("slotID")).intValue()).checkAvailability();
    }
}
