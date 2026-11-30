package com.fpt.web;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.BindException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

public class MiniWebServer {
    private static HttpServer server;
    private static final WebController controller = new WebController();
    private static final AtomicBoolean isRunning = new AtomicBoolean(false);

    // Chạy hàm main này nếu muốn mở web thủ công trên Chrome để xem giao diện
    public static void main(String[] args) throws IOException {
        startServer();
        System.out.println("Web dang chay tai: http://localhost:8080/register");
    }

    public static synchronized void startServer() throws IOException {
        if (isRunning.get()) {
            return;
        }
        try {
            server = HttpServer.create(new InetSocketAddress(8080), 0);
            server.createContext("/register", MiniWebServer::handleRegister);
            server.createContext("/login", MiniWebServer::handleLogin);
            server.createContext("/dashboard", MiniWebServer::handleDashboard);
            server.createContext("/admin/services", MiniWebServer::handleServices);
            server.setExecutor(null);
            server.start();
            isRunning.set(true);
        } catch (BindException e) {
            // Tối ưu: Nếu cổng 8080 đã bật sẵn từ trước thì tái sử dụng, không báo lỗi
            isRunning.set(true);
        }
    }

    public static synchronized void stopServer() {
        if (server != null && isRunning.get()) {
            server.stop(0);
            isRunning.set(false);
        }
    }

    private static void handleRegister(HttpExchange exchange) throws IOException {
        if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            Map<String, String> params = parseFormData(exchange.getRequestBody());
            if (controller.registerUser(params.get("email"), params.get("password"))) {
                redirect(exchange, "/login");
                return;
            }
            sendHtml(exchange, renderAuthPage("Đăng ký tài khoản", "/register", "Email không hợp lệ hoặc mật khẩu dưới 6 ký tự!"));
            return;
        }
        sendHtml(exchange, renderAuthPage("Đăng ký tài khoản", "/register", ""));
    }

    private static void handleLogin(HttpExchange exchange) throws IOException {
        if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            Map<String, String> params = parseFormData(exchange.getRequestBody());
            if (controller.authenticate(params.get("email"), params.get("password"))) {
                redirect(exchange, "/dashboard");
                return;
            }
            sendHtml(exchange, renderAuthPage("Đăng nhập hệ thống", "/login", "Sai thông tin tài khoản hoặc mật khẩu!"));
            return;
        }
        sendHtml(exchange, renderAuthPage("Đăng nhập hệ thống", "/login", ""));
    }

    private static void handleDashboard(HttpExchange exchange) throws IOException {
        String html = "<!DOCTYPE html><html><head><meta charset='UTF-8'><title>Dashboard</title></head>"
                + "<body style='font-family:sans-serif;max-width:600px;margin:40px auto;'>"
                + "<h2>Chào mừng đến với Hệ thống Quản lý Dịch vụ</h2>"
                + "<p>Đăng nhập thành công!</p>"
                + "<a href='/admin/services' style='padding:10px 15px;background:#2563eb;color:#fff;text-decoration:none;border-radius:4px;'>Quản lý Dịch vụ (CRUD)</a>"
                + "</body></html>";
        sendHtml(exchange, html);
    }

    private static void handleServices(HttpExchange exchange) throws IOException {
        String query = exchange.getRequestURI().getQuery();
        Map<String, String> queryParams = parseQueryString(query);

        // Xử lý Xóa (Delete)
        if (queryParams.containsKey("deleteId")) {
            int deleteId = Integer.parseInt(queryParams.get("deleteId"));
            controller.deleteService(deleteId);
            redirect(exchange, "/admin/services");
            return;
        }

        // Xử lý Thêm mới (Create) hoặc Cập nhật (Update)
        String errorMsg = "";
        if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            Map<String, String> params = parseFormData(exchange.getRequestBody());
            String idStr = params.get("id");
            String name = params.get("name");
            double price = 0;
            try {
                price = Double.parseDouble(params.get("price"));
            } catch (Exception ignored) {
            }

            boolean success;
            if (idStr != null && !idStr.isEmpty()) {
                success = controller.updateService(Integer.parseInt(idStr), name, price);
            } else {
                success = controller.addService(name, price);
            }

            if (success) {
                redirect(exchange, "/admin/services");
                return;
            } else {
                errorMsg = "Tên dịch vụ không được để trống và giá phải lớn hơn 0!";
            }
        }

        // Kiểm tra nếu đang bấm nút Sửa (Edit)
        ServiceItem editingItem = null;
        if (queryParams.containsKey("editId")) {
            editingItem = controller.getServiceById(Integer.parseInt(queryParams.get("editId")));
        }

        sendHtml(exchange, renderCrudPage(editingItem, errorMsg));
    }

    private static String renderAuthPage(String title, String action, String error) {
        String errorBlock = error.isEmpty() ? "" : "<p id='error-msg' style='color:red;'>" + escapeHtml(error) + "</p>";
        return "<!DOCTYPE html><html><head><meta charset='UTF-8'><title>" + title + "</title></head>"
                + "<body style='font-family:sans-serif;max-width:400px;margin:50px auto;'>"
                + "<h2>" + title + "</h2>" + errorBlock
                + "<form method='POST' action='" + action + "'>"
                + "<div><label>Email:</label><br><input id='email' name='email' style='width:100%;padding:8px;margin:5px 0 15px;'></div>"
                + "<div><label>Mật khẩu:</label><br><input id='password' name='password' type='password' style='width:100%;padding:8px;margin:5px 0 15px;'></div>"
                + "<button id='btn-submit' type='submit' style='padding:10px 20px;background:#16a34a;color:#fff;border:none;cursor:pointer;'>Xác nhận</button>"
                + "</form><br><a href='/register'>Đăng ký</a> | <a href='/login'>Đăng nhập</a>"
                + "</body></html>";
    }

    private static String renderCrudPage(ServiceItem editingItem, String error) {
        String idVal = editingItem != null ? String.valueOf(editingItem.getId()) : "";
        String nameVal = editingItem != null ? escapeHtml(editingItem.getName()) : "";
        String priceVal = editingItem != null ? String.valueOf((long) editingItem.getPrice()) : "";
        String errorBlock = error.isEmpty() ? "" : "<p id='error-msg' style='color:red;'>" + escapeHtml(error) + "</p>";

        StringBuilder rows = new StringBuilder();
        for (ServiceItem item : controller.getAllServices()) {
            rows.append("<tr>")
                .append("<td>").append(item.getId()).append("</td>")
                .append("<td>").append(escapeHtml(item.getName())).append("</td>")
                .append("<td>").append((long) item.getPrice()).append(" VNĐ</td>")
                .append("<td>")
                .append("<a class='btn-edit' href='/admin/services?editId=").append(item.getId()).append("'>Sửa</a> | ")
                .append("<a class='btn-delete' href='/admin/services?deleteId=").append(item.getId()).append("'>Xóa</a>")
                .append("</td></tr>");
        }

        return "<!DOCTYPE html><html><head><meta charset='UTF-8'><title>Quản lý Dịch vụ</title></head>"
                + "<body style='font-family:sans-serif;max-width:700px;margin:40px auto;'>"
                + "<h2>Quản lý Danh sách Dịch vụ (CRUD)</h2>" + errorBlock
                + "<form method='POST' action='/admin/services' style='margin-bottom:25px;padding:15px;border:1px solid #ccc;'>"
                + "<input type='hidden' id='item-id' name='id' value='" + idVal + "'>"
                + "Tên dịch vụ: <input id='item-name' name='name' value='" + nameVal + "' style='padding:6px;margin-right:10px;'>"
                + "Giá (VNĐ): <input id='item-price' name='price' value='" + priceVal + "' style='padding:6px;margin-right:10px;'>"
                + "<button id='btn-save' type='submit' style='padding:7px 15px;background:#2563eb;color:#fff;border:none;'>Lưu dịch vụ</button>"
                + "</form>"
                + "<table border='1' cellpadding='8' cellspacing='0' width='100%'>"
                + "<thead><tr><th>ID</th><th>Tên dịch vụ</th><th>Giá</th><th>Thao tác</th></tr></thead>"
                + "<tbody>" + rows + "</tbody></table>"
                + "</body></html>";
    }

    private static Map<String, String> parseFormData(InputStream is) throws IOException {
        String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
        return parseQueryString(body);
    }

    private static Map<String, String> parseQueryString(String query) {
        Map<String, String> result = new HashMap<>();
        if (query == null || query.isEmpty()) return result;
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=", 2);
            String key = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
            String val = kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "";
            result.put(key, val);
        }
        return result;
    }

    private static void redirect(HttpExchange exchange, String location) throws IOException {
        exchange.getResponseHeaders().set("Location", location);
        exchange.sendResponseHeaders(302, -1);
        exchange.close();
    }

    private static void sendHtml(HttpExchange exchange, String html) throws IOException {
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    // Tối ưu: Chống lỗi vỡ HTML / XSS khi hiển thị dữ liệu đầu vào
    private static String escapeHtml(String input) {
        if (input == null) return "";
        return input.replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                    .replace("\"", "&quot;")
                    .replace("'", "&#39;");
    }
}