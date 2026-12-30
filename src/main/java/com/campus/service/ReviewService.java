package com.campus.service;

import com.campus.bean.Review;
import com.campus.dao.ReviewDao;
import com.campus.dao.UserDao;
import com.campus.util.DBManager;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;

public class ReviewService {

    private final ReviewDao reviewDao = new ReviewDao();
    private final UserDao userDao = new UserDao();

    /** 评价事务：在同一连接上完成去重校验、插入评价与信用分重算 */
    public boolean submit(Review review) {
        Connection conn = null;
        try {
            conn = DBManager.getConnection();
            conn.setAutoCommit(false);

            if (reviewDao.findByTaskId(conn, review.getTaskId()) != null) {
                throw new IllegalStateException("该任务已评价");
            }
            if (reviewDao.insert(conn, review) <= 0) {
                throw new IllegalStateException("评价写入失败");
            }

            List<Review> all = reviewDao.findByReviewee(conn, review.getRevieweeId());
            long count = all.size();
            BigDecimal total = BigDecimal.ZERO;
            for (Review r : all) total = total.add(new BigDecimal(r.getScore()));
            BigDecimal avg = total.divide(new BigDecimal(count), 2, BigDecimal.ROUND_HALF_UP);
            if (userDao.updateRating(conn, review.getRevieweeId(), avg) <= 0) {
                throw new IllegalStateException("信用分更新失败");
            }

            conn.commit();
            return true;
        } catch (IllegalStateException e) {
            TaskService.rollbackQuietly(conn);
            throw e;
        } catch (Exception e) {
            TaskService.rollbackQuietly(conn);
            e.printStackTrace();
            return false;
        } finally {
            TaskService.closeTransaction(conn);
        }
    }
}
