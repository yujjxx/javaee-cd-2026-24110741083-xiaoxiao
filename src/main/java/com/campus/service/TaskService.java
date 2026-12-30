package com.campus.service;

import com.campus.bean.OrderInfo;
import com.campus.bean.Task;
import com.campus.dao.OrderDao;
import com.campus.dao.TaskDao;
import com.campus.util.DBManager;

import java.sql.Connection;
import java.sql.SQLException;

public class TaskService {

    private final TaskDao taskDao = new TaskDao();
    private final OrderDao orderDao = new OrderDao();

    public Task publish(Task task) {
        if (task.getPublisherId() == null || task.getReward() == null) {
            throw new IllegalArgumentException("发布者ID和跑腿费必填");
        }
        task.setStatus("PENDING");
        taskDao.insert(task);
        return task;
    }

    /**
     * 接单事务：在同一条数据库连接上完成「校验任务 → 条件更新状态 → 生成结算订单」，
     * 任一步失败立即回滚，保证任务状态与订单记录原子一致。
     */
    public boolean accept(Integer taskId, Integer takerId) {
        Connection conn = null;
        try {
            conn = DBManager.getConnection();
            conn.setAutoCommit(false);

            Task task = taskDao.findById(conn, taskId);
            if (task == null) throw new IllegalStateException("任务不存在");
            if (!"PENDING".equals(task.getStatus())) throw new IllegalStateException("任务当前不可接单");
            if (task.getPublisherId().equals(takerId)) throw new IllegalStateException("不能接自己发布的任务");

            int updated = taskDao.updateStatus(conn, taskId, "ACCEPTED", takerId);
            if (updated <= 0) throw new IllegalStateException("接单失败，任务可能已被接走");

            OrderInfo order = new OrderInfo();
            order.setTaskId(taskId);
            order.setPublisherId(task.getPublisherId());
            order.setTakerId(takerId);
            order.setAmount(task.getReward());
            order.setStatus("UNPAID");
            if (orderDao.insert(conn, order) <= 0) throw new IllegalStateException("生成结算订单失败");

            conn.commit();
            return true;
        } catch (Exception e) {
            rollbackQuietly(conn);
            e.printStackTrace();
            return false;
        } finally {
            closeTransaction(conn);
        }
    }

    /** 完成任务：仅 ACCEPTED 可流转至 COMPLETED，条件更新由 DAO 保证状态机约束 */
    public boolean finish(Integer taskId) {
        return taskDao.finishTask(taskId) > 0;
    }

    /** 取消任务：仅 PENDING 且操作者为发布者可取消 */
    public boolean cancel(Integer taskId, Integer operatorId) {
        Connection conn = null;
        try {
            conn = DBManager.getConnection();
            conn.setAutoCommit(false);

            Task task = taskDao.findById(conn, taskId);
            if (task == null || !task.getPublisherId().equals(operatorId)) {
                throw new IllegalStateException("无权取消该任务");
            }
            if (taskDao.cancelTask(conn, taskId) <= 0) {
                throw new IllegalStateException("任务已被接单，不能取消");
            }

            conn.commit();
            return true;
        } catch (Exception e) {
            rollbackQuietly(conn);
            e.printStackTrace();
            return false;
        } finally {
            closeTransaction(conn);
        }
    }

    static void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try { conn.rollback(); } catch (SQLException ignored) {}
        }
    }

    static void closeTransaction(Connection conn) {
        if (conn != null) {
            try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
            try { conn.close(); } catch (SQLException ignored) {}
        }
    }
}
