package campus.gui.panel;

import campus.common.Session;
import campus.gui.DataChangeBus;
import campus.gui.DataChangeListener;
import campus.gui.Services;
import campus.gui.UiTheme;
import campus.gui.component.BrandMark;
import campus.gui.component.RoundedPanel;
import campus.gui.component.Shell;
import campus.transfer.Review;
import campus.user.User;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.List;

/**
 * 信用与评价：信用分、等级和收到的评价记录。
 */
public class CreditPanel extends JPanel implements DataChangeListener {

    private final JLabel score = new JLabel("100");
    private final JLabel level = new JLabel("信用极好");
    private final ScoreBar bar = new ScoreBar();
    private final JPanel reviewList = new JPanel();
    private final JPanel reviewBody = new JPanel(new java.awt.CardLayout());
    private final JLabel reviewCount = Shell.meta(" ");

    public CreditPanel() {
        setLayout(new BorderLayout(0, 16));
        setOpaque(false);
        add(scoreCard(), BorderLayout.NORTH);
        add(reviewCard(), BorderLayout.CENTER);
        DataChangeBus.get().add(this);
        reload();
    }

    private JPanel scoreCard() {
        RoundedPanel card = Shell.paper(24);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(Shell.h2("信用与评价"), BorderLayout.WEST);
        head.add(Shell.meta("按时完成流转、获得好评会提升信用分"), BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(28, 0));
        body.setOpaque(false);
        body.setBorder(UiTheme.pad(18, 0, 0, 0));

        JPanel numberBox = new JPanel(new BorderLayout());
        numberBox.setOpaque(false);
        score.setFont(UiTheme.font(Font.BOLD, 46));
        score.setForeground(UiTheme.PRIMARY);
        numberBox.add(score, BorderLayout.WEST);
        JLabel unit = Shell.meta("分");
        unit.setBorder(UiTheme.pad(0, 8, 0, 0));
        numberBox.add(unit, BorderLayout.CENTER);
        body.add(numberBox, BorderLayout.WEST);

        JPanel middle = new JPanel(new GridLayout(3, 1, 0, 6));
        middle.setOpaque(false);
        level.setFont(UiTheme.font(Font.BOLD, UiTheme.SECTION));
        level.setForeground(UiTheme.INK);
        middle.add(level);
        middle.add(bar);
        middle.add(Shell.meta("满分 100，低于 60 分会影响他人对你的信任"));
        body.add(middle, BorderLayout.CENTER);

        JPanel rules = new JPanel(new GridLayout(3, 1, 0, 4));
        rules.setOpaque(false);
        rules.setBorder(UiTheme.pad(0, 0, 0, 0));
        rules.add(Shell.meta("5 星 +2 · 4 星 +1"));
        rules.add(Shell.meta("3 星 不变 · 2 星 -2"));
        rules.add(Shell.meta("1 星 -5，最低 0 分"));
        body.add(rules, BorderLayout.EAST);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JPanel reviewCard() {
        RoundedPanel card = Shell.paper(24);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.setBorder(UiTheme.pad(0, 0, 12, 0));
        head.add(Shell.h3("收到的评价"), BorderLayout.WEST);
        head.add(reviewCount, BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);
        reviewList.setOpaque(false);
        reviewList.setLayout(new BoxLayout(reviewList, BoxLayout.Y_AXIS));
        reviewBody.setOpaque(false);
        reviewBody.add(Shell.empty("还没有收到评价", "完成一次流转后，对方可以给你留下评价"), "empty");
        reviewBody.add(Shell.scrollPaper(reviewList), "list");
        card.add(reviewBody, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void onDataChanged(String event) {
        reload();
    }

    private void reload() {
        User sessionUser = Session.getInstance().currentUser();
        if (sessionUser == null) {
            return;
        }
        User user = Services.get().users().getUserById(sessionUser.getId());
        int value = user.getCreditScore() == null ? 0 : user.getCreditScore();
        score.setText(String.valueOf(value));
        level.setText(levelName(value));
        bar.setValue(value);
        fillReviews(user.getId());
    }

    private void fillReviews(long userId) {
        reviewList.removeAll();
        try {
            List<Review> reviews = Services.get().reviews().listReceivedReviews(userId);
            reviewCount.setText("共 " + reviews.size() + " 条");
            if (reviews.isEmpty()) {
                ((java.awt.CardLayout) reviewBody.getLayout()).show(reviewBody, "empty");
            } else {
                ((java.awt.CardLayout) reviewBody.getLayout()).show(reviewBody, "list");
            }
            for (Review review : reviews) {
                reviewList.add(row(review));
            }
        } catch (RuntimeException ex) {
            reviewCount.setText(" ");
            reviewList.add(Shell.meta("评价加载失败，请稍后重试"));
        }
        reviewList.revalidate();
        reviewList.repaint();
    }

    private JPanel row(Review review) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.LINE),
                UiTheme.pad(12, 0, 12, 0)));
        User reviewer = Services.get().users().getUserById(review.getReviewerId());
        BrandMark avatar = new BrandMark(36);
        avatar.setText(Shell.firstChar(reviewer.getDisplayName()));
        JPanel avatarBox = new JPanel(new BorderLayout());
        avatarBox.setOpaque(false);
        avatarBox.setPreferredSize(new Dimension(36, 36));
        avatarBox.add(avatar, BorderLayout.NORTH);
        row.add(avatarBox, BorderLayout.WEST);

        JPanel text = new JPanel(new GridLayout(2, 1, 0, 4));
        text.setOpaque(false);
        JPanel line = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        line.setOpaque(false);
        JLabel name = new JLabel(reviewer.getDisplayName());
        name.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        name.setForeground(UiTheme.INK);
        line.add(name);
        line.add(stars(review.getRating()));
        line.add(Shell.meta(review.getCreatedAt() == null ? "" : review.getCreatedAt()));
        text.add(line);
        String content = review.getContent() == null || review.getContent().trim().isEmpty()
                ? "对方没有留下文字评价" : review.getContent().trim();
        JLabel body = new JLabel(content);
        body.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        body.setForeground(review.getContent() == null || review.getContent().trim().isEmpty()
                ? UiTheme.MUTED : UiTheme.INK);
        text.add(body);
        row.add(text, BorderLayout.CENTER);
        row.setPreferredSize(new Dimension(600, 72));
        row.setMinimumSize(new Dimension(400, 72));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 72));
        return row;
    }

    private JLabel stars(Integer rating) {
        int value = rating == null ? 0 : rating;
        StringBuilder text = new StringBuilder();
        for (int i = 1; i <= 5; i++) {
            text.append(i <= value ? "★" : "☆");
        }
        JLabel label = new JLabel(text.toString());
        label.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        label.setForeground(value >= 4 ? UiTheme.TAG_GOLD_FG : (value >= 3 ? UiTheme.MUTED : UiTheme.DANGER));
        return label;
    }

    private String levelName(int value) {
        if (value >= 90) {
            return "信用极好";
        }
        if (value >= 75) {
            return "信用良好";
        }
        if (value >= 60) {
            return "信用一般";
        }
        return "信用待提升";
    }

    /**
     * 细圆角信用分进度条。
     */
    private static final class ScoreBar extends JPanel {
        private int value = 100;

        private ScoreBar() {
            setOpaque(false);
            setPreferredSize(new Dimension(260, 10));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 10));
        }

        private void setValue(int value) {
            this.value = Math.max(0, Math.min(100, value));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UiTheme.TINT);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
            g2.setColor(new Color(0x46B065));
            int width = (int) Math.round(getWidth() * value / 100.0);
            if (width > 0) {
                g2.fillRoundRect(0, 0, Math.max(6, width), getHeight(), 6, 6);
            }
            g2.dispose();
        }
    }
}