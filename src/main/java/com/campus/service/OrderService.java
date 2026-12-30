package com.campus.service;

import com.campus.bean.OrderInfo;
import com.campus.bean.User;
import com.campus.dao.OrderDao;
import com.campus.dao.UserDao;
import com.campus.util.DBManager;

import java.math.BigDecimal;
import java.sql.Connection;

public class OrderService {

    private final OrderDao orderDao = new OrderDao();
    private final UserDao userDao = new UserDao();

    /**
     * 支付事务：在同一条数据库连接上用 SELECT ... FOR UPDATE 锁定订单行，
     * 依次完成「校验 → 扣付款方余额 → 加收款方余额 → 置订单 PAID」，
     * 任一步失败整体回滚，保证余额与订单状态原子一致，并阻断并发重复支付。
     */
    public boolean pay(Integer orderId, Integer operatorId) {
        Connection conn = null;
        try {
            conn = DBManager.getConnection();
            conn.setAutoCommit(false);

            OrderInfo order = orderDao.findByOrderIdForUpdate(conn, orderId);
            if (order == null) throw new IllegalStateException("订单不存在");
            if (!order.getPublisherId().equals(operatorId)) throw new IllegalStateException("无权支付");
            if (!"UNPAID".equals(order.getStatus())) throw new IllegalStateException("订单状态异常，可能已支付");

            User payer = userDao.findById(conn, operatorId);
            if (payer == null || payer.getBalance() == null
                    || payer.getBalance().compareTo(order.getAmount()) < 0) {
                throw new IllegalStateException("余额不足，请先充值");
            }

            BigDecimal amount = order.getAmount();
            if (userDao.updateBalance(conn, operatorId, amount.negate()) <= 0) {
                throw new IllegalStateException("扣款失败");
            }
            if (userDao.updateBalance(conn, order.getTakerId(), amount) <= 0) {
                throw new IllegalStateException("收款方入账失败");
            }
            if (orderDao.markPaid(conn, order.getId()) <= 0) {
                throw new IllegalStateException("订单状态更新失败");
            }

            conn.commit();
            return true;
        } catch (Exception e) {
            TaskService.rollbackQuietly(conn);
            e.printStackTrace();
            return false;
        } finally {
            TaskService.closeTransaction(conn);
        }
    }
}
