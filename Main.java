import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import model.*;

public class Main {
    static Map<String, User> sessions = new HashMap<>();
    static Map<String, Long> lastUsed = new HashMap<>();

    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 8080), 0);
        server.createContext("/", Main::handle);
        server.start();
        System.out.println("MeetLect running at http://localhost:8080");
    }

    static void handle(HttpExchange x) throws IOException {
        String path = x.getRequestURI().getPath();
        try {
            if (path.equals("/")) file(x, Path.of("web/index.html"), "text/html; charset=utf-8");
            else if (path.equals("/logo/logo.png") || path.equals("/logo/login.png")) file(x, Path.of(path.substring(1)), "image/png");
            else api(x, path);
        } catch (IllegalStateException e) {
            send(x, 400, Map.of("error", e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            send(x, 500, Map.of("error", "Something went wrong. Please try again."));
        }
    }

    static void api(HttpExchange x, String path) throws Exception {
        boolean post = x.getRequestMethod().equals("POST");
        Map<String, String> f = new HashMap<>();
        String body = new String(x.getRequestBody().readNBytes(61_000_000), StandardCharsets.UTF_8);
        for (String pair : (post ? body : "" + x.getRequestURI().getRawQuery()).split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) f.put(kv[0], URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
        }
        String cookie = x.getRequestHeaders().getFirst("Cookie");
        String token = cookie == null ? "" : cookie.replaceAll(".*sid=([^;]*).*", "$1");
        User user = sessions.get(token);
        if (user != null && System.currentTimeMillis() - lastUsed.get(token) > 15 * 60_000) { sessions.remove(token); user = null; }

        if (post && path.equals("/login")) {
            User u = "Lecturer".equals(f.get("role")) ? new Lecturer(f.get("username"), f.get("password")) : new Student(f.get("username"), f.get("password"));
            String table = u instanceof Lecturer ? "lecturer" : "student";
            if (!u.login() || database.Database.query("SELECT 1 FROM " + table + " WHERE username=?", u.getUsername()).isEmpty())
                throw new IllegalStateException("Invalid Username or Password. Please try again.");
            String id = UUID.randomUUID().toString();
            sessions.put(id, u);
            lastUsed.put(id, System.currentTimeMillis());
            x.getResponseHeaders().add("Set-Cookie", "sid=" + id + "; HttpOnly; SameSite=Strict; Path=/");
            send(x, 200, Map.of("role", f.get("role"), "name", u.getFullName()));
            return;
        }
        if (user == null) { send(x, 401, Map.of("error", "Please log in.")); return; }
        if (!path.equals("/notifications")) lastUsed.put(token, System.currentTimeMillis());
        Object result = Map.of("ok", true);

        if (post && path.equals("/logout")) { user.logout(); sessions.remove(token); }
        else if (path.equals("/schedule")) result = Schedule.view(user.getUsername());
        else if (path.equals("/notifications")) { Notification.remind(user.getUsername()); result = Notification.unread(user.getUsername()); }
        else if (path.equals("/history")) result = Notification.history(user.getUsername());
        else if (post && path.equals("/profile")) user.updateProfile(f.getOrDefault("age", ""), f.getOrDefault("fileName", ""), Base64.getDecoder().decode(f.getOrDefault("fileData", "")));
        else if (path.equals("/profile")) result = user.viewProfile();
        else if (path.equals("/photo")) {
            Path p = user.viewPhoto();
            file(x, p, p.toString().endsWith(".png") ? "image/png" : "image/jpeg");
            return;
        }
        else if (path.equals("/revisions")) result = Revision.list(Integer.parseInt(f.get("id")), user.getUsername());
        else if (post && path.equals("/revision")) Revision.add(Integer.parseInt(f.get("id")), user.getUsername(), f.getOrDefault("content", ""));
        else if (path.equals("/file")) {
            Path p = new Attachment(Integer.parseInt(f.get("id"))).viewFile(user.getUsername());
            x.getResponseHeaders().add("Content-Disposition", "attachment; filename=\"" + p.getFileName() + "\"");
            file(x, p, "application/octet-stream");
            return;
        } else if (user instanceof Student s) {
            if (path.equals("/slots")) result = s.viewAvailableSlot();
            else if (path.equals("/myrequests")) result = s.viewRequestStatus();
            else if (post && path.equals("/cancel")) s.cancelRequest(Integer.parseInt(f.get("id")));
            else if (post && path.equals("/editfile")) s.editFile(Integer.parseInt(f.get("id")), f.getOrDefault("fileName", ""), Base64.getDecoder().decode(f.getOrDefault("fileData", "")));
            else if (post && path.equals("/book")) {
                String name = f.getOrDefault("fileName", "");
                byte[] data = Base64.getDecoder().decode(f.getOrDefault("fileData", ""));
                if (!name.isEmpty()) Attachment.check(name, data);
                int id = s.requestConsultation(Integer.parseInt(f.get("slotID")), f.get("note"));
                if (!name.isEmpty()) new Attachment(name).uploadFile(id, data);
            } else throw new IllegalStateException("Not allowed.");
        } else if (user instanceof Lecturer l) {
            if (path.equals("/myslots")) result = l.viewSlots();
            else if (path.equals("/pending")) result = l.viewPendingRequest();
            else if (post && path.equals("/create")) l.createConsultationSlot(f.get("date"), f.get("start"), f.get("end"), Integer.parseInt(f.get("capacity")), f.get("type"), f.getOrDefault("venue", ""));
            else if (post && path.equals("/approve")) l.approveRequest(Integer.parseInt(f.get("id")));
            else if (post && path.equals("/reject")) l.rejectRequest(Integer.parseInt(f.get("id")));
            else throw new IllegalStateException("Not allowed.");
        }
        send(x, 200, result);
    }

    static String json(Object o) {
        if (o == null || o instanceof Number || o instanceof Boolean) return String.valueOf(o);
        List<String> parts = new ArrayList<>();
        if (o instanceof List<?> list) { for (Object i : list) parts.add(json(i)); return "[" + String.join(",", parts) + "]"; }
        if (o instanceof Map<?, ?> m) { m.forEach((k, v) -> parts.add(json(k) + ":" + json(v))); return "{" + String.join(",", parts) + "}"; }
        return "\"" + o.toString().replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "").replace("\t", " ") + "\"";
    }
    static void send(HttpExchange x, int code, Object o) throws IOException { write(x, code, "application/json; charset=utf-8", json(o).getBytes(StandardCharsets.UTF_8)); }
    static void file(HttpExchange x, Path p, String type) throws IOException { write(x, 200, type, Files.readAllBytes(p)); }
    static void write(HttpExchange x, int code, String type, byte[] b) throws IOException {
        x.getResponseHeaders().set("Content-Type", type);
        x.sendResponseHeaders(code, b.length);
        try (OutputStream out = x.getResponseBody()) { out.write(b); }
    }
}
