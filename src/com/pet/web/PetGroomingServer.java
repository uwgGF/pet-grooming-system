package com.pet.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import com.pet.datastore.DataStore;
import com.pet.entity.*;
import com.pet.service.*;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Web服务器 - 使用Java内置HttpServer
 * 提供REST API + 静态HTML页面
 */
public class PetGroomingServer {

    private final UserService userService = new UserService();
    private final ServiceTypeService typeService = new ServiceTypeService();
    private final TechnicianService techService = new TechnicianService();
    private final AppointOrderService orderService = new AppointOrderService();
    private final StatisticsService statsService = new StatisticsService();

    private HttpServer server;

    public void start(int port) throws IOException {
        DataStore.initDatabase();
        server = HttpServer.create(new InetSocketAddress(port), 0);

        // 静态页面
        server.createContext("/", new PageHandler());
        // API接口
        server.createContext("/api/login", new LoginHandler());
        server.createContext("/api/register", new RegisterHandler());
        server.createContext("/api/profile", new ProfileHandler());
        server.createContext("/api/changepassword", new ChangePasswordHandler());
        server.createContext("/api/items", new ItemsHandler());
        server.createContext("/api/technicians", new TechniciansHandler());
        server.createContext("/api/orders", new OrdersHandler());
        server.createContext("/api/admin/orders", new AdminOrdersHandler());
        server.createContext("/api/admin/users", new AdminUsersHandler());
        server.createContext("/api/admin/types", new AdminTypesHandler());
        server.createContext("/api/admin/items", new AdminItemsHandler());
        server.createContext("/api/admin/technicians", new AdminTechHandler());
        server.createContext("/api/admin/stats", new AdminStatsHandler());

        server.setExecutor(null);
        server.start();
        System.out.println("========================================");
        System.out.println("  线上宠物洗护预约服务系统 - Web版");
        System.out.println("  访问地址: http://localhost:" + port);
        System.out.println("  局域网访问: http://你的IP:" + port);
        System.out.println("========================================");
    }

    public void stop() {
        if (server != null) server.stop(0);
    }

    // ==================== 工具方法 ====================

    static String readBody(HttpExchange exchange) throws IOException {
        InputStream is = exchange.getRequestBody();
        return new String(is.readAllBytes(), StandardCharsets.UTF_8);
    }

    static Map<String, String> parseJson(String json) {
        Map<String, String> map = new HashMap<>();
        json = json.trim();
        if (json.startsWith("{")) json = json.substring(1);
        if (json.endsWith("}")) json = json.substring(0, json.length() - 1);
        // Properly split by commas, respecting quoted strings
        List<String> parts = new ArrayList<>();
        boolean inQuotes = false;
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '"' && (i == 0 || json.charAt(i - 1) != '\\')) {
                inQuotes = !inQuotes;
                current.append(c);
            } else if (c == ',' && !inQuotes) {
                parts.add(current.toString());
                current = new StringBuilder();
            } else {
                current.append(c);
            }
        }
        if (current.length() > 0) parts.add(current.toString());
        for (String pair : parts) {
            String[] kv = pair.split(":", 2);
            if (kv.length == 2) {
                String key = kv[0].trim().replace("\"", "");
                String val = kv[1].trim().replace("\"", "");
                map.put(key, val);
            }
        }
        return map;
    }

    static void sendJson(HttpExchange exchange, int code, Object data) throws IOException {
        String json;
        if (data instanceof String) {
            json = (String) data;
        } else if (data instanceof Map) {
            json = mapToJson((Map<?, ?>) data);
        } else if (data instanceof List) {
            json = listToJson((List<?>) data);
        } else {
            json = String.valueOf(data);
        }
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(code, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.getResponseBody().close();
    }

    static String mapToJson(Map<?, ?> map) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<?, ?> e : map.entrySet()) {
            if (!first) sb.append(",");
            sb.append("\"").append(e.getKey()).append("\":");
            Object v = e.getValue();
            if (v instanceof Number) sb.append(v);
            else if (v instanceof Boolean) sb.append(v);
            else if (v instanceof Map) sb.append(mapToJson((Map<?, ?>) v));
            else if (v instanceof List) sb.append(listToJson((List<?>) v));
            else sb.append("\"").append(escapeJson(String.valueOf(v))).append("\"");
            first = false;
        }
        sb.append("}");
        return sb.toString();
    }

    static String listToJson(List<?> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            Object item = list.get(i);
            if (item instanceof Map) sb.append(mapToJson((Map<?, ?>) item));
            else if (item instanceof List) sb.append(listToJson((List<?>) item));
            else if (item instanceof String) sb.append("\"").append(escapeJson((String) item)).append("\"");
            else if (item instanceof Number || item instanceof Boolean) sb.append(item);
            else sb.append("\"").append(escapeJson(String.valueOf(item))).append("\"");
        }
        sb.append("]");
        return sb.toString();
    }

    static String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }

    /** 校验管理员身份（从POST body中获取adminUserId并验证角色） */
    static boolean checkAdmin(HttpExchange exchange, Map<String, String> body) throws IOException {
        String adminIdStr = body.get("adminUserId");
        if (adminIdStr == null || adminIdStr.isEmpty()) {
            sendJson(exchange, 403, "{\"success\":false,\"error\":\"需要管理员权限\"}");
            return false;
        }
        User admin = DataStore.getUserById(Integer.parseInt(adminIdStr));
        if (admin == null || !"ADMIN".equals(admin.getRole())) {
            sendJson(exchange, 403, "{\"success\":false,\"error\":\"需要管理员权限\"}");
            return false;
        }
        return true;
    }

    /** 校验管理员身份（GET请求，从query parameter获取） */
    static boolean checkAdminGet(HttpExchange exchange) throws IOException {
        String adminIdStr = getParam(exchange, "adminUserId");
        if (adminIdStr == null || adminIdStr.isEmpty()) {
            sendJson(exchange, 403, "{\"success\":false,\"error\":\"需要管理员权限\"}");
            return false;
        }
        User admin = DataStore.getUserById(Integer.parseInt(adminIdStr));
        if (admin == null || !"ADMIN".equals(admin.getRole())) {
            sendJson(exchange, 403, "{\"success\":false,\"error\":\"需要管理员权限\"}");
            return false;
        }
        return true;
    }

    static String getParam(HttpExchange exchange, String name) {
        String query = exchange.getRequestURI().getQuery();
        if (query == null) return null;
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2 && kv[0].equals(name)) {
                try { return java.net.URLDecoder.decode(kv[1], "UTF-8"); } catch (Exception e) { return kv[1]; }
            }
        }
        return null;
    }

    // ==================== 页面处理器 ====================

    class PageHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/") || path.equals("/index.html")) {
                sendHtml(exchange, getHomePage());
            } else {
                sendHtml(exchange, "<h1>404 - 页面不存在</h1>");
            }
        }
    }

    static void sendHtml(HttpExchange exchange, String html) throws IOException {
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(200, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.getResponseBody().close();
    }

    // ==================== API处理器 ====================

    class LoginHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equals(exchange.getRequestMethod())) { sendJson(exchange, 405, "{\"error\":\"仅支持POST\"}"); return; }
            Map<String, String> body = parseJson(readBody(exchange));
            User user = userService.login(body.get("username"), body.get("password"));
            if (user != null) {
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("success", true);
                result.put("userId", user.getUserId());
                result.put("username", user.getUsername());
                result.put("realName", user.getRealName());
                result.put("role", user.getRole());
                result.put("roleName", UserService.getRoleName(user.getRole()));
                // 如果是技师，返回techId
                if ("TECHNICIAN".equals(user.getRole())) {
                    Technician tech = DataStore.getTechnicianByUserId(user.getUserId());
                    if (tech != null) result.put("techId", tech.getTechId());
                }
                sendJson(exchange, 200, mapToJson(result));
            } else {
                sendJson(exchange, 401, "{\"success\":false,\"error\":\"登录失败\"}");
            }
        }
    }

    class RegisterHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equals(exchange.getRequestMethod())) { sendJson(exchange, 405, "{\"error\":\"仅支持POST\"}"); return; }
            Map<String, String> body = parseJson(readBody(exchange));
            User user = userService.register(body.get("username"), body.get("password"),
                    body.get("realName"), body.get("phone"), "OWNER"); // 公开注册仅限宠主角色
            if (user != null) {
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("success", true);
                result.put("userId", user.getUserId());
                sendJson(exchange, 200, mapToJson(result));
            } else {
                sendJson(exchange, 400, "{\"success\":false,\"error\":\"注册失败\"}");
            }
        }
    }

    class ProfileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String userIdStr = getParam(exchange, "userId");
            if (userIdStr == null) { sendJson(exchange, 400, "{\"error\":\"缺少userId\"}"); return; }
            int userId = Integer.parseInt(userIdStr);
            User user = DataStore.getUserById(userId);
            if (user == null) { sendJson(exchange, 404, "{\"error\":\"用户不存在\"}"); return; }
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("userId", user.getUserId());
            result.put("username", user.getUsername());
            result.put("realName", user.getRealName());
            result.put("phone", user.getPhone());
            result.put("role", user.getRole());
            result.put("roleName", UserService.getRoleName(user.getRole()));
            result.put("status", user.getStatus());
            sendJson(exchange, 200, mapToJson(result));
        }
    }

    class ChangePasswordHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equals(exchange.getRequestMethod())) { sendJson(exchange, 405, "{\"error\":\"仅支持POST\"}"); return; }
            Map<String, String> body = parseJson(readBody(exchange));
            String action = body.getOrDefault("action", "change");
            String newPassword = body.get("newPassword");
            if (newPassword == null || newPassword.trim().isEmpty()) {
                sendJson(exchange, 400, "{\"success\":false,\"error\":\"新密码不能为空\"}");
                return;
            }
            if ("adminReset".equals(action)) {
                // 管理员重置任意用户密码
                String adminIdStr = body.get("adminUserId");
                String targetUserIdStr = body.get("targetUserId");
                if (adminIdStr == null || targetUserIdStr == null) {
                    sendJson(exchange, 400, "{\"success\":false,\"error\":\"缺少必要参数\"}");
                    return;
                }
                User admin = DataStore.getUserById(Integer.parseInt(adminIdStr));
                if (admin == null || !"ADMIN".equals(admin.getRole())) {
                    sendJson(exchange, 403, "{\"success\":false,\"error\":\"需要管理员权限\"}");
                    return;
                }
                int targetUserId = Integer.parseInt(targetUserIdStr);
                User target = DataStore.getUserById(targetUserId);
                if (target == null) {
                    sendJson(exchange, 404, "{\"success\":false,\"error\":\"目标用户不存在\"}");
                    return;
                }
                target.setPassword(newPassword.trim());
                DataStore.updateUser(target);
                sendJson(exchange, 200, "{\"success\":true}");
            } else {
                // 用户修改自己的密码
                String userIdStr = body.get("userId");
                String oldPassword = body.get("oldPassword");
                if (userIdStr == null || oldPassword == null) {
                    sendJson(exchange, 400, "{\"success\":false,\"error\":\"缺少必要参数\"}");
                    return;
                }
                int userId = Integer.parseInt(userIdStr);
                User user = DataStore.getUserById(userId);
                if (user == null) {
                    sendJson(exchange, 404, "{\"success\":false,\"error\":\"用户不存在\"}");
                    return;
                }
                if (!user.getPassword().equals(oldPassword)) {
                    sendJson(exchange, 400, "{\"success\":false,\"error\":\"原密码输入错误\"}");
                    return;
                }
                user.setPassword(newPassword.trim());
                DataStore.updateUser(user);
                sendJson(exchange, 200, "{\"success\":true}");
            }
        }
    }

    class ItemsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            List<ServiceItem> items = DataStore.getOnSaleItems();
            List<Map<String, Object>> list = new ArrayList<>();
            for (ServiceItem item : items) {
                ServiceType type = DataStore.getServiceTypeById(item.getTypeId());
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("itemId", item.getItemId());
                m.put("typeName", type != null ? type.getTypeName() : "未知");
                m.put("itemName", item.getItemName());
                m.put("price", item.getPrice());
                m.put("serviceTime", item.getServiceTime());
                list.add(m);
            }
            sendJson(exchange, 200, listToJson(list));
        }
    }

    class TechniciansHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            List<Technician> techs = DataStore.getOnDutyTechnicians();
            List<Map<String, Object>> list = new ArrayList<>();
            for (Technician tech : techs) {
                User user = DataStore.getUserById(tech.getUserId());
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("techId", tech.getTechId());
                m.put("name", user != null ? user.getRealName() : "未知");
                m.put("goodAt", tech.getGoodAt());
                list.add(m);
            }
            sendJson(exchange, 200, listToJson(list));
        }
    }

    class OrdersHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String method = exchange.getRequestMethod();
            if ("GET".equals(method)) {
                // 查询前先自动更新过期订单状态
                AppointOrderService.autoUpdateExpiredOrders();
                String userIdStr = getParam(exchange, "userId");
                String techIdStr = getParam(exchange, "techId");
                List<AppointOrder> orders;
                if (userIdStr != null) {
                    orders = DataStore.getOrdersByUserId(Integer.parseInt(userIdStr));
                } else if (techIdStr != null) {
                    String status = getParam(exchange, "status");
                    if (status != null) orders = DataStore.getOrdersByTechIdAndStatus(Integer.parseInt(techIdStr), status);
                    else orders = DataStore.getOrdersByTechId(Integer.parseInt(techIdStr));
                } else {
                    orders = DataStore.getAllAppointOrders();
                }
                sendJson(exchange, 200, listToJson(ordersToMaps(orders)));
            } else if ("POST".equals(method)) {
                Map<String, String> body = parseJson(readBody(exchange));
                String action = body.get("action");
                if ("create".equals(action)) {
                    AppointOrder order = orderService.createOrder(
                            Integer.parseInt(body.get("userId")),
                            Integer.parseInt(body.get("techId")),
                            Integer.parseInt(body.get("itemId")),
                            body.get("appointDate"), body.get("timeSlot"));
                    if (order != null) {
                        sendJson(exchange, 200, "{\"success\":true,\"orderId\":" + order.getOrderId() + "}");
                    } else {
                        sendJson(exchange, 400, "{\"success\":false,\"error\":\"预约失败\"}");
                    }
                } else if ("cancel".equals(action)) {
                    int userId = Integer.parseInt(body.get("userId"));
                    int orderId = Integer.parseInt(body.get("orderId"));
                    // 校验订单属于该用户
                    AppointOrder order = DataStore.getAppointOrderById(orderId);
                    if (order == null || order.getUserId() != userId) {
                        sendJson(exchange, 403, "{\"success\":false,\"error\":\"无权操作此订单\"}");
                        return;
                    }
                    orderService.cancelOrder(userId, orderId);
                    sendJson(exchange, 200, "{\"success\":true}");
                } else if ("accept".equals(action)) {
                    int techId = Integer.parseInt(body.get("techId"));
                    int orderId = Integer.parseInt(body.get("orderId"));
                    // 校验订单属于该技师
                    AppointOrder order = DataStore.getAppointOrderById(orderId);
                    if (order == null || order.getTechId() != techId) {
                        sendJson(exchange, 403, "{\"success\":false,\"error\":\"无权操作此订单\"}");
                        return;
                    }
                    orderService.acceptOrder(techId, orderId);
                    sendJson(exchange, 200, "{\"success\":true}");
                } else if ("complete".equals(action)) {
                    int techId = Integer.parseInt(body.get("techId"));
                    int orderId = Integer.parseInt(body.get("orderId"));
                    // 校验订单属于该技师
                    AppointOrder order = DataStore.getAppointOrderById(orderId);
                    if (order == null || order.getTechId() != techId) {
                        sendJson(exchange, 403, "{\"success\":false,\"error\":\"无权操作此订单\"}");
                        return;
                    }
                    orderService.completeOrder(techId, orderId);
                    sendJson(exchange, 200, "{\"success\":true}");
                }
            }
        }
    }

    class AdminUsersHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String method = exchange.getRequestMethod();
            if ("GET".equals(method)) {
                if (!checkAdminGet(exchange)) return;
                List<User> users = DataStore.getAllUsers();
                List<Map<String, Object>> list = new ArrayList<>();
                for (User u : users) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("userId", u.getUserId());
                    m.put("username", u.getUsername());
                    m.put("realName", u.getRealName());
                    m.put("phone", u.getPhone());
                    m.put("role", u.getRole());
                    m.put("roleName", UserService.getRoleName(u.getRole()));
                    m.put("status", u.getStatus());
                    if ("TECHNICIAN".equals(u.getRole())) {
                        Technician tech = DataStore.getTechnicianByUserId(u.getUserId());
                        m.put("hasTechProfile", tech != null);
                        m.put("techId", tech != null ? tech.getTechId() : 0);
                    }
                    list.add(m);
                }
                sendJson(exchange, 200, listToJson(list));
            } else if ("POST".equals(method)) {
                Map<String, String> body = parseJson(readBody(exchange));
                if (!checkAdmin(exchange, body)) return;
                String action = body.get("action");
                if ("add".equals(action)) {
                    String username = body.get("username");
                    String password = body.get("password");
                    String realName = body.get("realName");
                    String phone = body.get("phone");
                    String role = body.getOrDefault("role", "OWNER");
                    if (username == null || username.trim().isEmpty() || password == null || password.trim().isEmpty()) {
                        sendJson(exchange, 400, "{\"success\":false,\"error\":\"账号和密码不能为空\"}");
                        return;
                    }
                    if (DataStore.getUserByUsername(username.trim()) != null) {
                        sendJson(exchange, 400, "{\"success\":false,\"error\":\"该账号已存在\"}");
                        return;
                    }
                    User user = new User(0, username.trim(), password.trim(),
                            realName != null ? realName.trim() : "", phone != null ? phone.trim() : "", role, "ACTIVE");
                    DataStore.addUser(user);
                    Map<String, Object> result = new LinkedHashMap<>();
                    result.put("success", true);
                    result.put("userId", user.getUserId());
                    sendJson(exchange, 200, mapToJson(result));
                } else if ("delete".equals(action)) {
                    String userIdStr = body.get("userId");
                    if (userIdStr == null) {
                        sendJson(exchange, 400, "{\"success\":false,\"error\":\"缺少userId\"}");
                        return;
                    }
                    int userId = Integer.parseInt(userIdStr);
                    User target = DataStore.getUserById(userId);
                    if (target == null) {
                        sendJson(exchange, 404, "{\"success\":false,\"error\":\"用户不存在\"}");
                        return;
                    }
                    if ("ADMIN".equals(target.getRole())) {
                        sendJson(exchange, 403, "{\"success\":false,\"error\":\"不能删除管理员账号\"}");
                        return;
                    }
                    // 清理关联的技师档案，避免孤儿记录
                    if ("TECHNICIAN".equals(target.getRole())) {
                        Technician techProfile = DataStore.getTechnicianByUserId(userId);
                        if (techProfile != null) DataStore.deleteTechnician(techProfile.getTechId());
                    }
                    DataStore.deleteUser(userId);
                    sendJson(exchange, 200, "{\"success\":true}");
                } else if ("toggle".equals(action)) {
                    String userIdStr = body.get("userId");
                    if (userIdStr == null) {
                        sendJson(exchange, 400, "{\"success\":false,\"error\":\"缺少userId\"}");
                        return;
                    }
                    int userId = Integer.parseInt(userIdStr);
                    User target = DataStore.getUserById(userId);
                    if (target == null) {
                        sendJson(exchange, 404, "{\"success\":false,\"error\":\"用户不存在\"}");
                        return;
                    }
                    if ("ADMIN".equals(target.getRole())) {
                        sendJson(exchange, 403, "{\"success\":false,\"error\":\"不能禁用管理员账号\"}");
                        return;
                    }
                    if ("ACTIVE".equals(target.getStatus())) {
                        target.setStatus("DISABLED");
                    } else {
                        target.setStatus("ACTIVE");
                    }
                    DataStore.updateUser(target);
                    sendJson(exchange, 200, "{\"success\":true,\"status\":\"" + target.getStatus() + "\"}");
                } else if ("edit".equals(action)) {
                    String userIdStr = body.get("userId");
                    if (userIdStr == null) {
                        sendJson(exchange, 400, "{\"success\":false,\"error\":\"缺少userId\"}");
                        return;
                    }
                    int userId = Integer.parseInt(userIdStr);
                    User target = DataStore.getUserById(userId);
                    if (target == null) {
                        sendJson(exchange, 404, "{\"success\":false,\"error\":\"用户不存在\"}");
                        return;
                    }
                    String newUsername = body.get("username");
                    String newPassword = body.get("password");
                    String newRealName = body.get("realName");
                    String newPhone = body.get("phone");
                    if (newUsername != null && !newUsername.trim().isEmpty()) {
                        // 检查新用户名是否与其他用户冲突
                        User existing = DataStore.getUserByUsername(newUsername.trim());
                        if (existing != null && existing.getUserId() != userId) {
                            sendJson(exchange, 400, "{\"success\":false,\"error\":\"该账号已存在\"}");
                            return;
                        }
                        target.setUsername(newUsername.trim());
                    }
                    if (newPassword != null && !newPassword.trim().isEmpty()) {
                        target.setPassword(newPassword.trim());
                    }
                    if (newRealName != null && !newRealName.trim().isEmpty()) {
                        target.setRealName(newRealName.trim());
                    }
                    if (newPhone != null && !newPhone.trim().isEmpty()) {
                        target.setPhone(newPhone.trim());
                    }
                    DataStore.updateUser(target);
                    sendJson(exchange, 200, "{\"success\":true}");
                } else if ("createTechProfile".equals(action)) {
                    String userIdStr = body.get("userId");
                    if (userIdStr == null) {
                        sendJson(exchange, 400, "{\"success\":false,\"error\":\"缺少userId\"}");
                        return;
                    }
                    int userId = Integer.parseInt(userIdStr);
                    User target = DataStore.getUserById(userId);
                    if (target == null) {
                        sendJson(exchange, 404, "{\"success\":false,\"error\":\"用户不存在\"}");
                        return;
                    }
                    if (!"TECHNICIAN".equals(target.getRole())) {
                        sendJson(exchange, 400, "{\"success\":false,\"error\":\"该用户不是技师角色\"}");
                        return;
                    }
                    if (DataStore.getTechnicianByUserId(userId) != null) {
                        sendJson(exchange, 400, "{\"success\":false,\"error\":\"该用户已有技师档案\"}");
                        return;
                    }
                    String goodAt = body.get("goodAt");
                    Technician tech = new Technician(0, userId, goodAt != null ? goodAt.trim() : "", "ON_DUTY");
                    DataStore.addTechnician(tech);
                    sendJson(exchange, 200, "{\"success\":true,\"techId\":" + tech.getTechId() + "}");
                } else {
                    sendJson(exchange, 400, "{\"success\":false,\"error\":\"未知操作\"}");
                }
            } else {
                sendJson(exchange, 405, "{\"error\":\"仅支持GET/POST\"}");
            }
        }
    }

    class AdminTypesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String method = exchange.getRequestMethod();
            if ("GET".equals(method)) {
                if (!checkAdminGet(exchange)) return;
                List<ServiceType> types = DataStore.getAllServiceTypes();
                List<Map<String, Object>> list = new ArrayList<>();
                for (ServiceType t : types) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("typeId", t.getTypeId());
                    m.put("typeName", t.getTypeName());
                    m.put("typeDesc", t.getTypeDesc());
                    list.add(m);
                }
                sendJson(exchange, 200, listToJson(list));
            } else if ("POST".equals(method)) {
                Map<String, String> body = parseJson(readBody(exchange));
                if (!checkAdmin(exchange, body)) return;
                String action = body.get("action");
                if ("add".equals(action)) {
                    String typeName = body.get("typeName");
                    String typeDesc = body.get("typeDesc");
                    if (typeName == null || typeName.trim().isEmpty()) {
                        sendJson(exchange, 400, "{\"success\":false,\"error\":\"分类名称不能为空\"}");
                        return;
                    }
                    ServiceType type = new ServiceType(0, typeName.trim(), typeDesc != null ? typeDesc.trim() : "");
                    DataStore.addServiceType(type);
                    sendJson(exchange, 200, "{\"success\":true,\"typeId\":" + type.getTypeId() + "}");
                } else if ("edit".equals(action)) {
                    int typeId = Integer.parseInt(body.get("typeId"));
                    ServiceType type = DataStore.getServiceTypeById(typeId);
                    if (type == null) {
                        sendJson(exchange, 404, "{\"success\":false,\"error\":\"分类不存在\"}");
                        return;
                    }
                    String typeName = body.get("typeName");
                    String typeDesc = body.get("typeDesc");
                    if (typeName != null && !typeName.trim().isEmpty()) type.setTypeName(typeName.trim());
                    if (typeDesc != null) type.setTypeDesc(typeDesc.trim());
                    DataStore.updateServiceType(type);
                    sendJson(exchange, 200, "{\"success\":true}");
                } else if ("delete".equals(action)) {
                    int typeId = Integer.parseInt(body.get("typeId"));
                    // 将该分类下的项目全部下架，避免孤儿数据
                    List<ServiceItem> items = DataStore.getServiceItemsByTypeId(typeId);
                    for (ServiceItem item : items) {
                        item.setOnSale(false);
                        DataStore.updateServiceItem(item);
                    }
                    DataStore.deleteServiceType(typeId);
                    sendJson(exchange, 200, "{\"success\":true}");
                } else {
                    sendJson(exchange, 400, "{\"success\":false,\"error\":\"未知操作\"}");
                }
            } else {
                sendJson(exchange, 405, "{\"error\":\"仅支持GET/POST\"}");
            }
        }
    }

    class AdminItemsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String method = exchange.getRequestMethod();
            if ("GET".equals(method)) {
                if (!checkAdminGet(exchange)) return;
                List<ServiceItem> items = DataStore.getAllServiceItems();
                List<Map<String, Object>> list = new ArrayList<>();
                for (ServiceItem item : items) {
                    ServiceType type = DataStore.getServiceTypeById(item.getTypeId());
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("itemId", item.getItemId());
                    m.put("typeId", item.getTypeId());
                    m.put("typeName", type != null ? type.getTypeName() : "未知");
                    m.put("itemName", item.getItemName());
                    m.put("price", item.getPrice());
                    m.put("serviceTime", item.getServiceTime());
                    m.put("isOnSale", item.isOnSale());
                    list.add(m);
                }
                sendJson(exchange, 200, listToJson(list));
            } else if ("POST".equals(method)) {
                Map<String, String> body = parseJson(readBody(exchange));
                if (!checkAdmin(exchange, body)) return;
                String action = body.get("action");
                if ("add".equals(action)) {
                    String itemName = body.get("itemName");
                    int typeId = Integer.parseInt(body.get("typeId"));
                    double price = Double.parseDouble(body.get("price"));
                    int serviceTime = Integer.parseInt(body.get("serviceTime"));
                    if (itemName == null || itemName.trim().isEmpty()) {
                        sendJson(exchange, 400, "{\"success\":false,\"error\":\"项目名称不能为空\"}");
                        return;
                    }
                    ServiceItem item = new ServiceItem(0, typeId, itemName.trim(), price, serviceTime, true);
                    DataStore.addServiceItem(item);
                    sendJson(exchange, 200, "{\"success\":true,\"itemId\":" + item.getItemId() + "}");
                } else if ("edit".equals(action)) {
                    int itemId = Integer.parseInt(body.get("itemId"));
                    ServiceItem item = DataStore.getServiceItemById(itemId);
                    if (item == null) {
                        sendJson(exchange, 404, "{\"success\":false,\"error\":\"项目不存在\"}");
                        return;
                    }
                    String itemName = body.get("itemName");
                    if (itemName != null && !itemName.trim().isEmpty()) item.setItemName(itemName.trim());
                    if (body.get("typeId") != null) item.setTypeId(Integer.parseInt(body.get("typeId")));
                    if (body.get("price") != null) item.setPrice(Double.parseDouble(body.get("price")));
                    if (body.get("serviceTime") != null) item.setServiceTime(Integer.parseInt(body.get("serviceTime")));
                    DataStore.updateServiceItem(item);
                    sendJson(exchange, 200, "{\"success\":true}");
                } else if ("toggle".equals(action)) {
                    int itemId = Integer.parseInt(body.get("itemId"));
                    ServiceItem item = DataStore.getServiceItemById(itemId);
                    if (item == null) {
                        sendJson(exchange, 404, "{\"success\":false,\"error\":\"项目不存在\"}");
                        return;
                    }
                    item.setOnSale(!item.isOnSale());
                    DataStore.updateServiceItem(item);
                    sendJson(exchange, 200, "{\"success\":true,\"isOnSale\":" + item.isOnSale() + "}");
                } else if ("delete".equals(action)) {
                    int itemId = Integer.parseInt(body.get("itemId"));
                    DataStore.deleteServiceItem(itemId);
                    sendJson(exchange, 200, "{\"success\":true}");
                } else {
                    sendJson(exchange, 400, "{\"success\":false,\"error\":\"未知操作\"}");
                }
            } else {
                sendJson(exchange, 405, "{\"error\":\"仅支持GET/POST\"}");
            }
        }
    }

    class AdminTechHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String method = exchange.getRequestMethod();
            if ("GET".equals(method)) {
                if (!checkAdminGet(exchange)) return;
                List<Technician> techs = DataStore.getAllTechnicians();
                List<Map<String, Object>> list = new ArrayList<>();
                for (Technician tech : techs) {
                    User user = DataStore.getUserById(tech.getUserId());
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("techId", tech.getTechId());
                    m.put("userId", tech.getUserId());
                    m.put("name", user != null ? user.getRealName() : "未知");
                    m.put("goodAt", tech.getGoodAt());
                    m.put("workStatus", tech.getWorkStatus());
                    list.add(m);
                }
                sendJson(exchange, 200, listToJson(list));
            } else if ("POST".equals(method)) {
                Map<String, String> body = parseJson(readBody(exchange));
                if (!checkAdmin(exchange, body)) return;
                String action = body.get("action");
                if ("add".equals(action)) {
                    String username = body.get("username");
                    String password = body.get("password");
                    String realName = body.get("realName");
                    String phone = body.get("phone");
                    String goodAt = body.get("goodAt");
                    if (username == null || username.trim().isEmpty() || password == null || password.trim().isEmpty()) {
                        sendJson(exchange, 400, "{\"success\":false,\"error\":\"账号和密码不能为空\"}");
                        return;
                    }
                    if (DataStore.getUserByUsername(username.trim()) != null) {
                        sendJson(exchange, 400, "{\"success\":false,\"error\":\"该账号已存在\"}");
                        return;
                    }
                    User techUser = new User(0, username.trim(), password.trim(),
                            realName != null ? realName.trim() : "", phone != null ? phone.trim() : "", "TECHNICIAN", "ACTIVE");
                    DataStore.addUser(techUser);
                    Technician tech = new Technician(0, techUser.getUserId(), goodAt != null ? goodAt.trim() : "", "ON_DUTY");
                    DataStore.addTechnician(tech);
                    sendJson(exchange, 200, "{\"success\":true,\"techId\":" + tech.getTechId() + "}");
                } else if ("edit".equals(action)) {
                    int techId = Integer.parseInt(body.get("techId"));
                    Technician tech = DataStore.getTechnicianById(techId);
                    if (tech == null) {
                        sendJson(exchange, 404, "{\"success\":false,\"error\":\"技师不存在\"}");
                        return;
                    }
                    String goodAt = body.get("goodAt");
                    if (goodAt != null) tech.setGoodAt(goodAt.trim());
                    String workStatus = body.get("workStatus");
                    if (workStatus != null) tech.setWorkStatus(workStatus.trim());
                    DataStore.updateTechnician(tech);
                    sendJson(exchange, 200, "{\"success\":true}");
                } else if ("delete".equals(action)) {
                    int techId = Integer.parseInt(body.get("techId"));
                    Technician tech = DataStore.getTechnicianById(techId);
                    if (tech == null) {
                        sendJson(exchange, 404, "{\"success\":false,\"error\":\"技师不存在\"}");
                        return;
                    }
                    // 清理该技师关联的待接单/服务中订单，改为已取消
                    List<AppointOrder> techOrders = DataStore.getOrdersByTechId(techId);
                    for (AppointOrder o : techOrders) {
                        if ("PENDING".equals(o.getOrderStatus()) || "IN_SERVICE".equals(o.getOrderStatus())) {
                            o.setOrderStatus("CANCELLED");
                            DataStore.updateAppointOrder(o);
                        }
                    }
                    DataStore.deleteTechnician(techId);
                    sendJson(exchange, 200, "{\"success\":true}");
                } else {
                    sendJson(exchange, 400, "{\"success\":false,\"error\":\"未知操作\"}");
                }
            } else {
                sendJson(exchange, 405, "{\"error\":\"仅支持GET/POST\"}");
            }
        }
    }

    class AdminStatsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!checkAdminGet(exchange)) return;
            // 统计前先自动更新过期订单状态
            AppointOrderService.autoUpdateExpiredOrders();
            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("totalOrders", DataStore.countTotalOrders());
            stats.put("completedOrders", DataStore.countCompletedOrders());
            stats.put("cancelledOrders", DataStore.countCancelledOrders());
            stats.put("inServiceOrders", DataStore.countInServiceOrders());
            stats.put("pendingOrders", DataStore.countPendingOrders());
            stats.put("totalRevenue", DataStore.getTotalRevenue());

            Map<Integer, Integer> popularity = DataStore.getItemPopularity();
            List<Map<String, Object>> popList = new ArrayList<>();
            for (Map.Entry<Integer, Integer> e : popularity.entrySet()) {
                ServiceItem item = DataStore.getServiceItemById(e.getKey());
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("itemName", item != null ? item.getItemName() : "未知");
                m.put("count", e.getValue());
                popList.add(m);
            }
            stats.put("itemPopularity", popList);

            Map<Integer, Integer> techStats = DataStore.getTechMonthlyStats();
            List<Map<String, Object>> techList = new ArrayList<>();
            for (Map.Entry<Integer, Integer> e : techStats.entrySet()) {
                Technician tech = DataStore.getTechnicianById(e.getKey());
                String name = "未知";
                if (tech != null) { User u = DataStore.getUserById(tech.getUserId()); if (u != null) name = u.getRealName(); }
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("techName", name);
                m.put("count", e.getValue());
                techList.add(m);
            }
            stats.put("techStats", techList);

            // 分类营收：service_log → appoint_order → service_item → service_type 四表 JOIN
            List<Map<String, Object>> revenueList = new ArrayList<>();
            for (Map.Entry<String, Double> e : DataStore.getRevenueByType().entrySet()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("typeName", e.getKey());
                m.put("revenue", e.getValue());
                revenueList.add(m);
            }
            stats.put("categoryRevenue", revenueList);

            sendJson(exchange, 200, mapToJson(stats));
        }
    }

    // ==================== 管理员订单管理 ====================

    class AdminOrdersHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String method = exchange.getRequestMethod();
            if ("GET".equals(method)) {
                if (!checkAdminGet(exchange)) return;
                // 查询前先自动更新过期订单状态
                AppointOrderService.autoUpdateExpiredOrders();
                List<AppointOrder> orders = DataStore.getAllAppointOrders();
                sendJson(exchange, 200, listToJson(ordersToMaps(orders)));
            } else if ("POST".equals(method)) {
                Map<String, String> body = parseJson(readBody(exchange));
                if (!checkAdmin(exchange, body)) return;
                String action = body.get("action");
                if ("updateStatus".equals(action)) {
                    String orderIdStr = body.get("orderId");
                    String newStatus = body.get("newStatus");
                    if (orderIdStr == null || newStatus == null) {
                        sendJson(exchange, 400, "{\"success\":false,\"error\":\"缺少参数\"}");
                        return;
                    }
                    int orderId = Integer.parseInt(orderIdStr);
                    AppointOrder order = DataStore.getAppointOrderById(orderId);
                    if (order == null) {
                        sendJson(exchange, 404, "{\"success\":false,\"error\":\"订单不存在\"}");
                        return;
                    }
                    if (!isValidOrderStatus(newStatus)) {
                        sendJson(exchange, 400, "{\"success\":false,\"error\":\"无效状态\"}");
                        return;
                    }
                    if ("COMPLETED".equals(newStatus) && !"COMPLETED".equals(order.getOrderStatus())) {
                        // 标记完成时，自动生成服务流水（营收统计依赖此流水）
                        order.setOrderStatus(newStatus);
                        DataStore.updateAppointOrder(order);
                        // 检查是否已有流水，避免重复
                        if (DataStore.getLogsByOrderId(orderId).isEmpty()) {
                            ServiceItem item = DataStore.getServiceItemById(order.getItemId());
                            double price = item != null ? item.getPrice() : 0;
                            ServiceLog log = new ServiceLog(0, orderId,
                                java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                                price);
                            DataStore.addServiceLog(log);
                        }
                    } else {
                        order.setOrderStatus(newStatus);
                        DataStore.updateAppointOrder(order);
                    }
                    sendJson(exchange, 200, "{\"success\":true}");
                } else if ("delete".equals(action)) {
                    String orderIdStr = body.get("orderId");
                    if (orderIdStr == null) {
                        sendJson(exchange, 400, "{\"success\":false,\"error\":\"缺少orderId\"}");
                        return;
                    }
                    int orderId = Integer.parseInt(orderIdStr);
                    AppointOrder order = DataStore.getAppointOrderById(orderId);
                    if (order == null) {
                        sendJson(exchange, 404, "{\"success\":false,\"error\":\"订单不存在\"}");
                        return;
                    }
                    DataStore.deleteAppointOrder(orderId);
                    sendJson(exchange, 200, "{\"success\":true}");
                } else {
                    sendJson(exchange, 400, "{\"success\":false,\"error\":\"未知操作\"}");
                }
            } else {
                sendJson(exchange, 405, "{\"error\":\"仅支持GET/POST\"}");
            }
        }

        private boolean isValidOrderStatus(String status) {
            return "PENDING".equals(status) || "IN_SERVICE".equals(status)
                    || "COMPLETED".equals(status) || "CANCELLED".equals(status);
        }
    }

    // ==================== 工具 ====================

    private List<Map<String, Object>> ordersToMaps(List<AppointOrder> orders) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (AppointOrder o : orders) {
            User user = DataStore.getUserById(o.getUserId());
            Technician tech = DataStore.getTechnicianById(o.getTechId());
            ServiceItem item = DataStore.getServiceItemById(o.getItemId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("orderId", o.getOrderId());
            m.put("userName", user != null ? user.getRealName() : "未知");
            String techName = "未知";
            if (tech != null) {
                User techUser = DataStore.getUserById(tech.getUserId());
                if (techUser != null) techName = techUser.getRealName();
            }
            m.put("techName", techName);
            m.put("itemName", item != null ? item.getItemName() : "未知");
            m.put("appointDate", o.getAppointDate());
            m.put("timeSlot", o.getTimeSlot());
            m.put("orderStatus", o.getOrderStatus());
            m.put("statusName", AppointOrderService.getStatusName(o.getOrderStatus()));
            list.add(m);
        }
        return list;
    }

    // ==================== HTML页面 ====================

    private String getHomePage() {
        // 优先从classpath加载，其次从文件系统加载
        try {
            java.io.InputStream is = getClass().getResourceAsStream("index.html");
            if (is != null) {
                String html = new String(is.readAllBytes(), StandardCharsets.UTF_8);
                is.close();
                return html;
            }
            // 回退到文件系统
            java.io.File f = new java.io.File("src/com/pet/web/index.html");
            if (!f.exists()) f = new java.io.File("index.html");
            if (f.exists()) {
                return new String(java.nio.file.Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "<h1>页面加载失败</h1>";
    }
}
