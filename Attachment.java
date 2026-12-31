package model;
import database.Database;
import java.nio.file.*;
import java.util.*;

public class Attachment {
    private int attachmentID;
    private String fileName, filePath;
    public Attachment(String fileName) { this.fileName = fileName.replaceAll("[^A-Za-z0-9._ -]", "_"); }
    public Attachment(int attachmentID) { this.attachmentID = attachmentID; }

    public static void check(String name, byte[] data) {
        if (!name.toLowerCase().matches(".*\\.(pdf|doc|docx|png|jpg)") || data.length > 15_000_000)
            throw new IllegalStateException("Only PDF, DOC, DOCX, PNG or JPG up to 15MB.");
    }
    public void uploadFile(int requestID, byte[] data) throws Exception {
        Files.createDirectories(Path.of("uploads"));
        filePath = "uploads/" + requestID + "_" + fileName;
        Files.write(Path.of(filePath), data);
        Database.update("INSERT INTO attachment(requestID,fileName,filePath) VALUES(?,?,?)", requestID, fileName, filePath);
    }
    public void replaceFile(int requestID, byte[] data) throws Exception {
        List<Map<String, Object>> old = Database.query("SELECT attachmentID, filePath FROM attachment WHERE requestID=?", requestID);
        uploadFile(requestID, data);
        for (Map<String, Object> o : old) {
            Database.update("DELETE FROM attachment WHERE attachmentID=?", o.get("attachmentID"));
            if (!filePath.equals(o.get("filePath"))) Files.deleteIfExists(Path.of((String) o.get("filePath")));
        }
    }
    public Path viewFile(String username) throws Exception {
        List<Map<String, Object>> r = Database.query("SELECT a.fileName, a.filePath FROM attachment a JOIN consultationrequest q USING(requestID) WHERE a.attachmentID=? AND ? IN (q.student_username,q.lecturer_username)", attachmentID, username);
        if (r.isEmpty()) throw new IllegalStateException("File is unavailable.");
        return Path.of((String) r.get(0).get("filePath"));
    }
}
