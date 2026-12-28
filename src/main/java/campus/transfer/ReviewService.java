package campus.transfer;

import campus.common.BusinessException;
import campus.common.Transactions;
import campus.user.SqliteUserDAO;
import campus.user.User;
import campus.user.UserDAO;
import campus.user.UserService;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * 评价业务。只有已完成的流转可以评价，双方各评价一次，
 * 保存评价和更新被评价人信用分在同一事务中完成。
 *
 * 信用分规则（见 docs/03-模块与接口.md）：
 * 评分 5 加 2 分，4 加 1 分，3 分不变，2 减 2 分，1 减 5 分，
 * 结果限制在 0 到 100。
 */
public class ReviewService {

    private final Connection connection;
    private final ReviewDAO reviewDAO;
    private final TradeDAO tradeDAO;
    private final UserDAO userDAO;

    public ReviewService(Connection connection) {
        this.connection = connection;
        this.reviewDAO = new SqliteReviewDAO(connection);
        this.tradeDAO = new SqliteTradeDAO(connection);
        this.userDAO = new SqliteUserDAO(connection);
    }

    /**
     * 提交互评。评分必须是 1 到 5 的整数，评价者必须是流转双方之一，
     * 且对同一条流转只能评价一次。
     */
    public Review addComment(long reviewerId, long tradeId, int rating, String content) {
        if (rating < 1 || rating > 5) {
            throw new BusinessException("评分必须是 1 到 5 的整数");
        }
        try {
            Trade trade = tradeDAO.findById(tradeId);
            if (trade == null) {
                throw new BusinessException("流转记录不存在");
            }
            if (!Trade.STATUS_COMPLETED.equals(trade.getStatus())) {
                throw new BusinessException("流转还未完成，不能评价");
            }
            long revieweeId;
            if (trade.getInitiatorId().equals(reviewerId)) {
                revieweeId = trade.getOwnerId();
            } else if (trade.getOwnerId().equals(reviewerId)) {
                revieweeId = trade.getInitiatorId();
            } else {
                throw new BusinessException("只有流转双方可以评价");
            }
            for (Review existing : reviewDAO.findByTradeId(tradeId)) {
                if (existing.getReviewerId().equals(reviewerId)) {
                    throw new BusinessException("已经评价过这条流转了");
                }
            }
            return Transactions.run(connection, () -> {
                Review review = new Review();
                review.setTradeId(tradeId);
                review.setReviewerId(reviewerId);
                review.setRevieweeId(revieweeId);
                review.setRating(rating);
                review.setContent(content);
                reviewDAO.insert(review);

                User reviewee = userDAO.findById(revieweeId);
                int newScore = UserService.clampCredit(reviewee.getCreditScore() + creditDelta(rating));
                userDAO.updateCreditScore(revieweeId, newScore);
                return review;
            });
        } catch (SQLException e) {
            throw new BusinessException("提交评价失败，请稍后重试", e);
        }
    }

    /**
     * 判断某用户是否已经评价过该流转，供界面决定显示「评价」还是「已评价」。
     */
    public boolean hasReviewed(long reviewerId, long tradeId) {
        try {
            for (Review review : reviewDAO.findByTradeId(tradeId)) {
                if (review.getReviewerId().equals(reviewerId)) {
                    return true;
                }
            }
            return false;
        } catch (SQLException e) {
            throw new BusinessException("查询评价失败", e);
        }
    }

    /**
     * 查询某条流转下的全部评价。
     */
    public List<Review> getCommentByTransferId(long tradeId) {
        try {
            return reviewDAO.findByTradeId(tradeId);
        } catch (SQLException e) {
            throw new BusinessException("查询评价失败", e);
        }
    }

    /**
     * 查询某用户收到的评价，最近的排在前面，用于信用页展示口碑。
     */
    public List<Review> listReceivedReviews(long revieweeId) {
        try {
            return reviewDAO.findByRevieweeId(revieweeId);
        } catch (SQLException e) {
            throw new BusinessException("查询评价失败", e);
        }
    }

    /**
     * 评分换算信用分增减：5 加 2，4 加 1，3 不变，2 减 2，1 减 5。
     */
    public static int creditDelta(int rating) {
        switch (rating) {
            case 5:
                return 2;
            case 4:
                return 1;
            case 3:
                return 0;
            case 2:
                return -2;
            case 1:
                return -5;
            default:
                throw new BusinessException("评分必须是 1 到 5 的整数");
        }
    }
}
