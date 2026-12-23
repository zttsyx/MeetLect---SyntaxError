package model;
import database.Database;

public class ConsultationSlot {
    private int slotID;

    public ConsultationSlot(int slotID) { 
        this.slotID = slotID; 
    }

    // a slot stays available while active bookings are fewer than its capacity
    public void checkAvailability() throws Exception {
        Database.update("UPDATE consultationslot SET availabilityStatus = capacity > (SELECT COUNT(*) FROM consultationrequest WHERE slotID=? AND requestStatus IN ('Pending','Approved')) WHERE slotID=?", slotID, slotID);
    }
}
