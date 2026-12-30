package com.campus.dao;

import com.campus.bean.OrderInfo;
import com.campus.util.DBManager;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class OrderDao {

    public int insert(OrderInfo order) {
        try (Connection conn = DBManager.getConnection()) {
            return insert(conn, order);
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        }
    }

    /** 在调用方提供的事务连接上插入订单，不负责开关连接 */
    public int insert(Connection conn, OrderInfo order) throws SQLException {
        String sql = "INSERT INTO order_info(task_id,publisher_id,taker_id,amount,status) VALUES(?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, order.getTaskId());
            ps.setInt(2, order.getPublisherId());
            ps.setInt(3, order.getTakerId());
            ps.setBigDecimal(4, order.getAmount());
            ps.setString(5, order.getStatus() == null ? "UNPAID" : order.getStatus());
            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) order.setId(rs.getInt(1));
                }
            }
            return rows;
        }
    }

    public OrderInfo findByTaskId(Integer taskId) {
        try (Connection conn = DBManager.getConnection()) {
            return findByTaskId(conn, taskId);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public OrderInfo findByTaskId(Connection conn, Integer taskId) throws SQLException {
        String sql = "SELECT o.*, t.title AS task_title, u1.nickname AS publisher_name, u2.nickname AS taker_name " +
                "FROM order_info o LEFT JOIN task t ON o.task_id = t.id " +
                "LEFT JOIN user u1 ON o.publisher_id = u1.id " +
                "LEFT JOIN user u2 ON o.taker_id = u2.id WHERE o.task_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, taskId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        }
        return null;
    }

    /** 按订单主键查询，避免支付时全表扫描 */
    public OrderInfo findByOrderId(Connection conn, Integer id) throws SQLException {
        String sql = "SELECT o.*, t.title AS task_title, u1.nickname AS publisher_name, u2.nickname AS taker_name " +
                "FROM order_info o LEFT JOIN task t ON o.task_id = t.id " +
                "LEFT JOIN user u1 ON o.publisher_id = u1.id " +
                "LEFT JOIN user u2 ON o.taker_id = u2.id WHERE o.id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        }
        return null;
    }

    public List<OrderInfo> findByPublisher(Integer publisherId) {
        return findBy("publisher_id", publisherId);
    }

    public List<OrderInfo> findByTaker(Integer takerId) {
        return findBy("taker_id", takerId);
    }

    public List<OrderInfo> findAll() {
        String sql = "SELECT o.*, t.title AS task_title, u1.nickname AS publisher_name, u2.nickname AS taker_name " +
                "FROM order_info o LEFT JOIN task t ON o.task_id = t.id " +
                "LEFT JOIN user u1 ON o.publisher_id = u1.id " +
                "LEFT JOIN user u2 ON o.taker_id = u2.id ORDER BY o.create_time DESC";
        return query(sql);
    }

    /** 按订单主键查询并加排他行锁，用于支付事务中防止并发重复支付 */
    public OrderInfo findByOrderIdForUpdate(Connection conn, Integer id) throws SQLException {
        String sql = "SELECT o.*, t.title AS task_title, u1.nickname AS publisher_name, u2.nickname AS taker_name " +
                "FROM order_info o LEFT JOIN task t ON o.task_id = t.id " +
                "LEFT JOIN user u1 ON o.publisher_id = u1.id " +
                "LEFT JOIN user u2 ON o.taker_id = u2.id WHERE o.id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        }
        return null;
    }

    public int markPaid(Integer id) {
        try (Connection conn = DBManager.getConnection()) {
            return markPaid(conn, id);
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        }
    }

    /** 条件更新：仅 UNPAID 订单可置 PAID，防止并发重复支付 */
    public int markPaid(Connection conn, Integer id) throws SQLException {
        String sql = "UPDATE order_info SET status = 'PAID', pay_time = NOW() WHERE id = ? AND status = 'UNPAID'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate();
        }
    }

    public int refund(Integer id) {
        String sql = "UPDATE order_info SET status = 'REFUNDED' WHERE id = ? AND status = 'PAID'";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        }
    }

    private List<OrderInfo> findBy(String column, Integer value) {
        String sql = "SELECT o.*, t.title AS task_title, u1.nickname AS publisher_name, u2.nickname AS taker_name " +
                "FROM order_info o LEFT JOIN task t ON o.task_id = t.id " +
                "LEFT JOIN user u1 ON o.publisher_id = u1.id " +
                "LEFT JOIN user u2 ON o.taker_id = u2.id WHERE o." + column + " = ? ORDER BY o.create_time DESC";
        List<OrderInfo> list = new ArrayList<>();
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    private List<OrderInfo> query(String sql) {
        List<OrderInfo> list = new ArrayList<>();
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    private OrderInfo map(ResultSet rs) throws SQLException {
        OrderInfo o = new OrderInfo();
        o.setId(rs.getInt("id"));
        o.setTaskId(rs.getInt("task_id"));
        o.setPublisherId(rs.getInt("publisher_id"));
        o.setTakerId(rs.getInt("taker_id"));
        o.setAmount(rs.getBigDecimal("amount"));
        o.setStatus(rs.getString("status"));
        Timestamp pt = rs.getTimestamp("pay_time");
        if (pt != null) o.setPayTime(pt.toLocalDateTime());
        Timestamp ct = rs.getTimestamp("create_time");
        if (ct != null) o.setCreateTime(ct.toLocalDateTime());
        o.setTaskTitle(rs.getString("task_title"));
        o.setPublisherName(rs.getString("publisher_name"));
        o.setTakerName(rs.getString("taker_name"));
        return o;
    }
}

