package campus.gui;

import campus.item.Item;
import campus.transfer.Trade;
import campus.user.User;

public final class Labels {

    public static String itemStatus(String status) {
        if (Item.STATUS_AVAILABLE.equals(status)) {
            return "在架";
        }
        if (Item.STATUS_RESERVED.equals(status)) {
            return "流转中";
        }
        if (Item.STATUS_COMPLETED.equals(status)) {
            return "已完成";
        }
        if (Item.STATUS_OFFLINE.equals(status)) {
            return "已下架";
        }
        return status == null ? "" : status;
    }

    public static String tradeType(String type) {
        if (Item.TRADE_SALE.equals(type)) {
            return "出售";
        }
        if (Item.TRADE_EXCHANGE.equals(type)) {
            return "交换";
        }
        if (Item.TRADE_FREE.equals(type)) {
            return "赠送";
        }
        return type == null ? "" : type;
    }

    public static String tradeTypeCode(String label) {
        if ("出售".equals(label)) {
            return Item.TRADE_SALE;
        }
        if ("交换".equals(label)) {
            return Item.TRADE_EXCHANGE;
        }
        if ("赠送".equals(label)) {
            return Item.TRADE_FREE;
        }
        return Item.TRADE_SALE;
    }

    public static String tradeStatus(String status) {
        if (Trade.STATUS_PENDING.equals(status)) {
            return "待处理";
        }
        if (Trade.STATUS_ACCEPTED.equals(status)) {
            return "已接受";
        }
        if (Trade.STATUS_REJECTED.equals(status)) {
            return "已拒绝";
        }
        if (Trade.STATUS_COMPLETED.equals(status)) {
            return "已完成";
        }
        if (Trade.STATUS_CANCELLED.equals(status)) {
            return "已取消";
        }
        return status == null ? "" : status;
    }

    public static String role(String role) {
        return User.ROLE_ADMIN.equals(role) ? "管理员" : "学生";
    }

    public static String accountStatus(String status) {
        if (User.STATUS_DISABLED.equals(status)) {
            return "已禁用";
        }
        return "正常";
    }

    public static String price(Double value) {
        if (value == null || value == 0) {
            return "面议 / 免费";
        }
        if (value == Math.rint(value)) {
            return "¥" + value.intValue();
        }
        return String.format("¥%.2f", value);
    }

    public static String carbon(double value) {
        return String.format("%.1f kg", value);
    }

    private Labels() {
    }
}
