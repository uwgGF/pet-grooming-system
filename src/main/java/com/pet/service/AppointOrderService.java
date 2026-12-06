package com.pet.service;

import com.pet.datastore.DataStore;
import com.pet.support.SlotTime;
import com.pet.support.Validators;
import org.springframework.stereotype.Service;
import com.pet.entity.*;
import com.pet.support.MsgUtils;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import static com.pet.support.MsgUtils.*;

/**
 * 预约订单核心业务逻辑层
 *
 * 订单状态机（新流程）：
 *
 *   CONFIRMED ──到开始时间──▶ IN_SERVICE ──到结束时间──▶ COMPLETED（并自动结算）
 *       │                          │
 *       └──开始前取消──▶ CANCELLED  └──提前完工──▶ COMPLETED（提前结算）
 *
 *   PENDING 只用于兼容改造前的历史数据，新订单不会再产生；
 *   定时任务会把未过期的历史 PENDING 自动接单成 CONFIRMED。
 *
 * 「下单即接单」：宠主选好技师与时段提交后，系统直接派单，
 * 不再需要技师手动点接单；同一技师同一时段只能有一张有效单，
 * 并发时由数据库唯一索引（uk_active_slot）决定谁先占到，后到者收到提示。
 */
@Service
public class AppointOrderService {

    /** 数据访问层由 Spring 注入，业务代码只依赖其方法语义 */
    private final DataStore dataStore;
    private final PaymentService paymentService;

    public AppointOrderService(DataStore dataStore, PaymentService paymentService) {
        this.dataStore = dataStore;
        this.paymentService = paymentService;
    }

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 下单结果：成功带订单，失败带原因。原因会直接透给前端，避免「预约失败」这种无信息量的提示 */
    public record BookingResult(AppointOrder order, String error) {
        public boolean ok() {
            return order != null;
        }
    }

    /** 下单过程中的业务拒绝，内部异常，不对外暴露 */
    private static class BookingException extends RuntimeException {
        BookingException(String message) {
            super(message);
        }
    }

    /**
     * 宠主提交预约申请：校验 → 派单 → 落库
     *
     * 「自动接单」就发生在这里：校验通过后直接以 CONFIRMED 状态插入，
     * 不再有「待接单」环节，技师登录后在「待服务」里就能看到。
     */
    public BookingResult book(int userId, int techId, int itemId, String appointDate, String timeSlot) {
        try {
            return new BookingResult(doBook(userId, techId, itemId, appointDate, timeSlot), null);
        } catch (BookingException e) {
            System.out.println(error("  " + e.getMessage()));
            return new BookingResult(null, e.getMessage());
        }
    }

    /** 兼容旧调用方（控制台入口），失败返回 null */
    public AppointOrder createOrder(int userId, int techId, int itemId, String appointDate, String timeSlot) {
        return book(userId, techId, itemId, appointDate, timeSlot).order();
    }

    private AppointOrder doBook(int userId, int techId, int itemId, String appointDate, String timeSlot) {
        if (dataStore.getUserById(userId) == null) {
            throw new BookingException("用户不存在");
        }
        Technician tech = dataStore.getTechnicianById(techId);
        if (tech == null) {
            throw new BookingException("技师不存在");
        }
        if ("OFF_DUTY".equals(tech.getWorkStatus())) {
            throw new BookingException("该技师当前离岗，无法预约");
        }
        // 列表已经过滤掉非正常账号，这里再挡一次：技师的账号被禁用后，
        // 手里还留着旧页面的人仍可能提交下单请求
        User techUser = dataStore.getUserById(tech.getUserId());
        if (techUser == null || !"ACTIVE".equals(techUser.getStatus())) {
            throw new BookingException("该技师暂不可预约，请选择其他技师");
        }
        ServiceItem item = dataStore.getServiceItemById(itemId);
        if (item == null) {
            throw new BookingException("洗护项目不存在");
        }
        if (!item.isOnSale()) {
            throw new BookingException("该洗护项目已下架，无法预约");
        }
        if (appointDate == null || appointDate.trim().isEmpty()) {
            throw new BookingException("预约日期不能为空");
        }
        if (timeSlot == null || timeSlot.trim().isEmpty()) {
            throw new BookingException("预约时段不能为空");
        }
        // 格式校验必须前置：非法日期直接进 SQL 的 DATE 列会抛数据库异常，
        // 对外表现为 500「服务器内部错误」，实际是用户填错了格式。
        if (!Validators.isIsoDate(appointDate)) {
            throw new BookingException("预约日期格式不正确，应为 yyyy-MM-dd");
        }
        if (!Validators.isValidSlot(timeSlot)) {
            throw new BookingException("预约时段格式不正确，应为 HH:mm-HH:mm 且开始早于结束");
        }
        String date = appointDate.trim();
        String slot = timeSlot.trim();
        if (Validators.isPastDate(date)) {
            throw new BookingException("不能预约已经过去的日期");
        }

        // 时段已结束的单不能接：否则下一轮定时任务会立刻把它判为「服务结束」并扣款
        LocalDateTime slotEnd = SlotTime.end(date, slot);
        if (slotEnd == null) {
            throw new BookingException("预约时段格式不正确，应为 HH:mm-HH:mm");
        }
        if (!slotEnd.isAfter(LocalDateTime.now())) {
            throw new BookingException("该时段已经结束，请选择尚未开始的时段");
        }

        if (dataStore.hasTimeConflict(techId, date, slot)) {
            throw new BookingException("该技师 " + date + " " + slot
                    + " 已有预约（先到先得），请换时段或换技师");
        }

        // 下单即派单：直接以 CONFIRMED 落库，技师无需再手动接单
        AppointOrder order = new AppointOrder(0, userId, techId, itemId, date, slot, "CONFIRMED");
        // 唯一索引兜底：上面的查冲突与下面的插入之间仍有并发窗口，
        // 由数据库决定谁先占到该时段，后到者在这里被拦下。
        if (!dataStore.addAppointOrder(order)) {
            throw new BookingException("该时段刚被更早提交的预约占用（先到先得），请换时段或换技师");
        }
        System.out.println(success("  预约成功！订单ID: " + order.getOrderId()
                + "，已自动派单给技师 " + techId));
        return order;
    }

    /** 宠主查看个人全部预约记录 */
    public void listMyOrders(int userId) {
        List<AppointOrder> orders = dataStore.getOrdersByUserId(userId);
        if (orders.isEmpty()) {
            System.out.println(warn("  您暂无预约记录"));
            return;
        }
        blankLine();
        System.out.println(title("我的预约记录"));
        cardDivider();
        for (AppointOrder o : orders) {
            printOrderDetail(o);
            smallDivider();
        }
    }

    /**
     * 宠主取消预约
     *
     * 新流程下「已接单」也可以取消，但必须在服务开始之前：
     * 服务一旦开始（或已完工），取消就意味着退款与技师工时结算，不属于宠主自助的范围。
     */
    public boolean cancelOrder(int userId, int orderId) {
        AppointOrder order = dataStore.getAppointOrderById(orderId);
        if (order == null) {
            System.out.println(error("  订单不存在"));
            return false;
        }
        if (order.getUserId() != userId) {
            System.out.println(error("  无权操作他人订单"));
            return false;
        }
        String status = order.getOrderStatus();
        if (!"PENDING".equals(status) && !"CONFIRMED".equals(status)) {
            System.out.println(error("  当前状态不允许取消（服务已开始或已结束）"));
            return false;
        }
        LocalDateTime start = SlotTime.start(order.getAppointDate(), order.getTimeSlot());
        if (start != null && !LocalDateTime.now().isBefore(start)) {
            System.out.println(error("  服务已到开始时间，如需取消请联系门店"));
            return false;
        }
        // 条件更新：把期望的原状态写进 WHERE，并发下两个请求只有一个能改成功
        return updateStatus(orderId, status, "CANCELLED", "  订单已取消");
    }

    /** 技师查看待服务预约（已接单，含改造前的历史待接单） */
    public void listPendingOrders(int techId) {
        List<AppointOrder> orders = dataStore.getOrdersByTechIdAndStatuses(
                techId, List.of("PENDING", "CONFIRMED"));
        if (orders.isEmpty()) {
            System.out.println(warn("  暂无待服务预约"));
            return;
        }
        blankLine();
        System.out.println(title("待服务预约"));
        cardDivider();
        for (AppointOrder o : orders) {
            printOrderDetail(o);
            smallDivider();
        }
    }

    /**
     * 技师开始服务（已接单 → 服务中），同时记下「顾客已到店」的签到时间。
     *
     * 签到与开工合并成一个动作，是刻意的：让技师点两次按钮一定会有人漏点第二次，
     * 而漏点签到的后果（被判定爽约、不结算）不该由一次漏点承担。
     * checkin_time 是到点判「按时完工」还是判「爽约」的唯一依据。
     */
    public boolean startOrder(int techId, int orderId) {
        AppointOrder order = dataStore.getAppointOrderById(orderId);
        if (order == null) {
            System.out.println(error("  订单不存在"));
            return false;
        }
        if (order.getTechId() != techId) {
            System.out.println(error("  该订单不属于您"));
            return false;
        }
        String status = order.getOrderStatus();
        if (!"CONFIRMED".equals(status) && !"PENDING".equals(status)) {
            System.out.println(error("  只能开始已接单状态的订单"));
            return false;
        }
        // 先按 CONFIRMED 条件更新；历史 PENDING 单再试一次
        if (dataStore.updateOrderStatusIfCurrent(orderId, status, "IN_SERVICE") == 0) {
            System.out.println(error("  订单状态已被其他操作改变，请刷新后重试"));
            return false;
        }
        // 状态改成 IN_SERVICE 之后才写签到：签到带状态条件，已取消/已爽约的单写不进去
        boolean firstCheckin = dataStore.markCheckin(orderId, LocalDateTime.now().format(FMT)) > 0;
        System.out.println(success("  顾客已到店签到" + (firstCheckin ? "并" : "（此前已签到），") + "开始服务"));
        return true;
    }

    /** 兼容旧接口名：接单即开始服务（新流程里下单时已自动接单） */
    public boolean acceptOrder(int techId, int orderId) {
        return startOrder(techId, orderId);
    }

    /**
     * 技师标记服务完成（服务中 → 已完成），同步结算并写流水
     *
     * 提前完工也走这里：不等预约时段结束，技师点了完成就按项目价收款。
     */
    public boolean completeOrder(int techId, int orderId) {
        AppointOrder order = dataStore.getAppointOrderById(orderId);
        if (order == null) {
            System.out.println(error("  订单不存在"));
            return false;
        }
        if (order.getTechId() != techId) {
            System.out.println(error("  该订单不属于您"));
            return false;
        }
        if (!"IN_SERVICE".equals(order.getOrderStatus())) {
            System.out.println(error("  只能完成服务中状态的订单"));
            return false;
        }
        return finishAndSettle(order, "技师完工");
    }

    /**
     * 完工 + 结算 + 入账
     *
     * 顺序很关键：
     *   1) 条件更新 IN_SERVICE → COMPLETED，抢到「结算权」的那一次才继续往下走，
     *      并发下不会出现两张流水、两次扣款；
     *   2) 发起支付（当前为模拟渠道，真实渠道即在这里下单/确认）；
     *   3) 标记订单已支付、写服务流水（流水有 order_id 唯一索引兜底）。
     * 第 2 步失败时订单已是 COMPLETED 但 UNPAID，由定时任务的补偿扫描重试，
     * 不会出现「钱收了单没完成」或「单完成了永远不结账」。
     */
    private boolean finishAndSettle(AppointOrder order, String reason) {
        int orderId = order.getOrderId();
        int affected = dataStore.updateOrderStatusIfCurrent(orderId, "IN_SERVICE", "COMPLETED");
        if (affected == 0) {
            System.out.println(error("  订单状态已被其他操作改变，请刷新后重试"));
            return false;
        }
        order.setOrderStatus("COMPLETED");
        // 能走到「完工」就说明顾客确实到店了：即便前面漏点签到，这里补上，
        // 避免订单已结算却有「未签到」的痕迹，影响对账与事后追溯
        if (!order.isCheckedIn()) {
            dataStore.markCheckin(orderId, LocalDateTime.now().format(FMT));
            order.setCheckinTime(LocalDateTime.now().format(FMT));
        }

        ServiceItem item = dataStore.getServiceItemById(order.getItemId());
        double price = item != null ? item.getPrice() : 0;

        settle(order, price, reason);
        return true;
    }

    /**
     * 收款 + 记流水，幂等。
     *
     * 支付失败只记日志、不抛异常：订单已经完成，钱的事由补偿任务继续跟。
     * 返回 true 表示本次确实把钱记上了。
     */
    private boolean settle(AppointOrder order, double price, String reason) {
        int orderId = order.getOrderId();
        String tradeNo = paymentService.charge(orderId, price);
        if (tradeNo == null) {
            System.out.println(error("  [支付] 订单 " + orderId + " 扣款失败，已转入待补偿队列"));
            return false;
        }
        boolean firstPay = paymentService.markPaid(orderId, price);
        dataStore.addServiceLogIfAbsent(new ServiceLog(0, orderId,
                LocalDateTime.now().format(FMT), price));
        order.setPaymentStatus("PAID");
        order.setPayAmount(price);
        System.out.println(success("  " + reason + "：订单 " + orderId + " 已完成并支付 "
                + highlight(price + "元") + "，交易号 " + tradeNo + (firstPay ? "" : "（此前已支付）")));
        return true;
    }

    /**
     * 带原状态条件的更新：只有库里状态仍等于 from 时才改成 to。
     *
     * 返回 false 表示状态已被别的请求改掉，调用方要据此返回失败。
     * 之前这里只是打印一行日志然后 return，接口层无从判断成败，一律回 success:true，
     * 于是「对已完成的订单再接单」也会得到一个成功响应，但数据根本没变。
     */
    private boolean updateStatus(int orderId, String from, String to, String doneMsg) {
        int affected = dataStore.updateOrderStatusIfCurrent(orderId, from, to);
        if (affected == 0) {
            System.out.println(error("  订单状态已被其他操作改变，请刷新后重试"));
            return false;
        }
        System.out.println(success(doneMsg));
        return true;
    }

    /** 技师查看个人历史服务台账 */
    public void listTechHistory(int techId) {
        List<AppointOrder> orders = dataStore.getOrdersByTechId(techId);
        if (orders.isEmpty()) {
            System.out.println(warn("  暂无服务记录"));
            return;
        }
        blankLine();
        System.out.println(title("历史服务台账"));
        cardDivider();
        for (AppointOrder o : orders) {
            printOrderDetail(o);
            smallDivider();
        }
    }

    // ==================== 管理员操作 ====================

    /** 管理员查看所有订单 */
    public void listAllOrders() {
        List<AppointOrder> orders = dataStore.getAllAppointOrders();
        if (orders.isEmpty()) {
            System.out.println(warn("  暂无订单数据"));
            return;
        }
        blankLine();
        System.out.println(title("全部订单列表"));
        cardDivider();
        for (AppointOrder o : orders) {
            printOrderDetail(o);
            smallDivider();
        }
    }

    /** 管理员手动修改订单状态 */
    public void updateOrderStatus(int orderId, String newStatus) {
        AppointOrder order = dataStore.getAppointOrderById(orderId);
        if (order == null) {
            System.out.println(error("  订单不存在"));
            return;
        }
        if (!isValidStatus(newStatus)) {
            System.out.println(error("  无效状态，可选: PENDING/IN_SERVICE/COMPLETED/CANCELLED"));
            return;
        }
        String oldStatus = order.getOrderStatus();
        order.setOrderStatus(newStatus);
        dataStore.updateAppointOrder(order);
        System.out.println(success("  订单状态已从 " + statusTag(oldStatus) + " 修改为 " + statusTag(newStatus)));
    }

    /** 按条件筛选订单 */
    public void filterOrders(Integer userId, Integer techId, String status) {
        List<AppointOrder> orders = dataStore.getAllAppointOrders();
        if (userId != null) {
            orders.removeIf(o -> o.getUserId() != userId);
        }
        if (techId != null) {
            orders.removeIf(o -> o.getTechId() != techId);
        }
        if (status != null && !status.isEmpty()) {
            orders.removeIf(o -> !o.getOrderStatus().equals(status));
        }
        if (orders.isEmpty()) {
            System.out.println(warn("  无符合条件的订单"));
            return;
        }
        blankLine();
        System.out.println(title("筛选结果"));
        cardDivider();
        for (AppointOrder o : orders) {
            printOrderDetail(o);
            smallDivider();
        }
    }

    // ==================== 工具方法 ====================

    private void printOrderDetail(AppointOrder o) {
        User user = dataStore.getUserById(o.getUserId());
        Technician tech = dataStore.getTechnicianById(o.getTechId());
        ServiceItem item = dataStore.getServiceItemById(o.getItemId());
        String userName = user != null ? user.getRealName() : "未知";
        String techName = "未知";
        if (tech != null) {
            User techUser = dataStore.getUserById(tech.getUserId());
            techName = techUser != null ? techUser.getRealName() : "未知";
        }
        String itemName = item != null ? item.getItemName() : "未知";
        System.out.println(listItem("订单ID:" + highlight(String.valueOf(o.getOrderId()))
                + "  宠主:" + userName + "  技师:" + techName + "  项目:" + itemName
                + "  日期:" + o.getAppointDate() + "  时段:" + o.getTimeSlot()
                + "  状态:" + statusTag(o.getOrderStatus())));
    }

    private boolean isValidStatus(String status) {
        return "PENDING".equals(status) || "CONFIRMED".equals(status)
                || "IN_SERVICE".equals(status) || "COMPLETED".equals(status)
                || "CANCELLED".equals(status) || "NO_SHOW".equals(status);
    }

    /**
     * 自动流转（定时任务与列表接口共用）
     *
     * 规则：
     *   PENDING（改造前的历史单）未到期      → CONFIRMED，自动接单
     *   PENDING 已过结束时间                → CANCELLED，视为错过
     *   CONFIRMED 到开始时间                → IN_SERVICE（仅改状态，不代替技师签到）
     *   CONFIRMED 已过结束时间              → 已签到：IN_SERVICE → COMPLETED 并结算
     *                                        未签到：NO_SHOW，不扣款、不计流水
     *   IN_SERVICE 已过结束时间             → COMPLETED + 自动支付 + 写流水
     *
     * 「到点自动完工扣款」成立的前提是顾客真的来了。以前只要时段过完就扣钱，
     * 顾客爽约时技师白等一小时、顾客还被扣款，双方都会投诉；
     * 所以这里用 checkin_time 做分水岭：没有签到记录的单一律判爽约，不动资金。
     *
     * 每个迁移都用「条件更新」，多实例同时扫、或与技师手动操作撞上，
     * 也只有一个能改成功，不会重复扣款或重复记流水。
     */
    public void autoAdvanceOrders() {
        LocalDateTime now = LocalDateTime.now();

        for (AppointOrder order : dataStore.getAllAppointOrders()) {
            String status = order.getOrderStatus();
            if (!"PENDING".equals(status) && !"CONFIRMED".equals(status)
                    && !"IN_SERVICE".equals(status)) {
                continue;
            }
            LocalDateTime start = SlotTime.start(order.getAppointDate(), order.getTimeSlot());
            LocalDateTime end = SlotTime.end(order.getAppointDate(), order.getTimeSlot());
            if (start == null || end == null) {
                // 时段文本不合法，跳过，不能让一条脏数据把整轮扫描带崩
                continue;
            }
            int orderId = order.getOrderId();

            if ("PENDING".equals(status)) {
                if (!now.isBefore(end)) {
                    if (dataStore.updateOrderStatusIfCurrent(orderId, "PENDING", "CANCELLED") > 0) {
                        System.out.println("[自动流转] 订单 " + orderId + " 历史待接单已过时段，关闭");
                    }
                } else if (dataStore.updateOrderStatusIfCurrent(orderId, "PENDING", "CONFIRMED") > 0) {
                    System.out.println("[自动流转] 订单 " + orderId + " 历史待接单已自动接单");
                }
                continue;
            }

            if ("CONFIRMED".equals(status)) {
                if (!now.isBefore(end)) {
                    // 时段结束，但技师从头到尾没确认顾客到场：判爽约，不收款
                    if (!order.isCheckedIn()) {
                        if (dataStore.updateOrderStatusIfCurrent(orderId, "CONFIRMED", "NO_SHOW") > 0) {
                            System.out.println("[自动流转] 订单 " + orderId
                                    + " 时段结束仍无到店签到，判定爽约（不扣款、不计流水）");
                        }
                        continue;
                    }
                    // 已签到却没开工：补一次迁移，再走正常结算
                    if (dataStore.updateOrderStatusIfCurrent(orderId, "CONFIRMED", "IN_SERVICE") == 0) {
                        continue;
                    }
                    order.setOrderStatus("IN_SERVICE");
                    finishAndSettle(order, "[自动流转] 时段结束自动完工");
                } else if (!now.isBefore(start)
                        && dataStore.updateOrderStatusIfCurrent(orderId, "CONFIRMED", "IN_SERVICE") > 0) {
                    order.setOrderStatus("IN_SERVICE");
                    System.out.println("[自动流转] 订单 " + orderId + " 到达开始时间，自动进入服务中");
                }
                continue;
            }

            // IN_SERVICE：技师已确认到场（或已开工），到点按完成结算
            if (!now.isBefore(end)) {
                finishAndSettle(order, "[自动流转] 时段结束自动完工");
            }
        }

        retryUnpaidCompleted();
    }

    /**
     * 管理员标记订单完工（后台手动干预用）
     *
     * 走与自动结算同一条路径，保证「后台点完成」也会产生支付记录与流水，
     * 否则营收统计里会少掉这些单。
     *
     * 也是「爽约」的申诉出口：顾客其实来了、技师忘了点开始服务，
     * 管理员把 NO_SHOW 改成已完成即可补结算。
     */
    public boolean adminComplete(int orderId) {
        AppointOrder order = dataStore.getAppointOrderById(orderId);
        if (order == null) {
            return false;
        }
        String status = order.getOrderStatus();
        if ("CANCELLED".equals(status)) {
            return false;
        }
        if ("COMPLETED".equals(status)) {
            // 已完成但没付：补结算一次，已付则原样返回成功
            if (!order.isPaid()) {
                ServiceItem item = dataStore.getServiceItemById(order.getItemId());
                settle(order, item != null ? item.getPrice() : 0, "管理员补结算");
            }
            return true;
        }
        if (!"IN_SERVICE".equals(status)) {
            if (dataStore.updateOrderStatusIfCurrent(orderId, status, "IN_SERVICE") == 0) {
                return false;
            }
            order.setOrderStatus("IN_SERVICE");
        }
        return finishAndSettle(order, "NO_SHOW".equals(status) ? "管理员改判到场并结算" : "管理员标记完工");
    }

    /** 兼容旧调用名 */
    public void autoUpdateExpiredOrders() {
        autoAdvanceOrders();
    }

    /**
     * 补偿：已完工但仍未支付的订单，重试一次结算。
     * 支付渠道抖动、进程在「完工」与「收款」之间被杀，都会留下这种单。
     */
    private void retryUnpaidCompleted() {
        for (AppointOrder order : dataStore.getUnpaidCompletedOrders()) {
            ServiceItem item = dataStore.getServiceItemById(order.getItemId());
            double price = item != null ? item.getPrice() : 0;
            settle(order, price, "[补偿] 完工未支付补结算");
        }
    }

    public static String getStatusName(String status) {
        switch (status) {
            case "PENDING": return "待接单";
            case "CONFIRMED": return "已接单";
            case "IN_SERVICE": return "服务中";
            case "COMPLETED": return "已完成";
            case "CANCELLED": return "已取消";
            case "NO_SHOW": return "爽约未到店";
            default: return "未知";
        }
    }
}
