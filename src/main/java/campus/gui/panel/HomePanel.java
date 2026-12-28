package campus.gui.panel;

import campus.gui.DataChangeBus;
import campus.gui.DataChangeListener;
import campus.gui.MainFrame;
import campus.gui.Services;
import campus.gui.Ui;
import campus.gui.UiTheme;
import campus.gui.component.CardGrid;
import campus.gui.component.LineIcon;
import campus.gui.component.LinkButton;
import campus.gui.component.RoundedPanel;
import campus.gui.component.Shell;
import campus.item.Category;
import campus.item.Item;
import campus.item.ItemQuery;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;

/**
 * 设计稿「闲置」首页：主色横幅、五类入口、最近发布卡片。
 */
public class HomePanel extends JPanel implements DataChangeListener {

    private final MainFrame frame;
    private final CardGrid grid;
    private final JPanel categoryRow = new JPanel(new GridLayout(1, 0, 12, 0));

    public HomePanel(MainFrame frame) {
        this.frame = frame;
        setLayout(new BorderLayout(0, 24));
        setOpaque(false);
        grid = new CardGrid(4, new CardGrid.ItemHandler() {
            @Override
            public void open(Item item) {
                frame.openDetail(item);
            }
        });
        add(hero(), BorderLayout.NORTH);
        JPanel south = new JPanel(new BorderLayout(0, 12));
        south.setOpaque(false);
        south.add(categories(), BorderLayout.NORTH);
        south.add(recent(), BorderLayout.CENTER);
        add(south, BorderLayout.CENTER);
        DataChangeBus.get().add(this);
        reload();
    }

    private RoundedPanel hero() {
        RoundedPanel hero = new RoundedPanel(UiTheme.PRIMARY, UiTheme.RADIUS);
        hero.setLayout(new BorderLayout());
        hero.setBorder(UiTheme.pad(36, 44, 36, 44));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("把闲置留在校园里循环");
        title.setFont(UiTheme.font(Font.BOLD, 32));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(LEFT_ALIGNMENT);
        JLabel sub = new JLabel("书籍教材、电子产品、生活用品、体育用品");
        sub.setFont(UiTheme.font(Font.PLAIN, 16));
        sub.setForeground(new Color(255, 255, 255, 205));
        sub.setAlignmentX(LEFT_ALIGNMENT);
        text.add(title);
        text.add(Box.createVerticalStrut(12));
        text.add(sub);

        JPanel wrap = new JPanel(new GridBagLayout());
        wrap.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        wrap.add(text, c);
        hero.add(wrap, BorderLayout.CENTER);
        return hero;
    }

    private RoundedPanel categories() {
        RoundedPanel card = Shell.paper(16);
        categoryRow.setOpaque(false);
        fillCategories();
        card.add(categoryRow, BorderLayout.CENTER);
        return card;
    }

    private void fillCategories() {
        categoryRow.removeAll();
        for (Category category : Services.get().items().listActiveCategories()) {
            categoryRow.add(new CategoryChip(category));
        }
        if (categoryRow.getComponentCount() == 0) {
            categoryRow.add(Shell.meta("暂无启用中的类别"));
        }
        categoryRow.revalidate();
        categoryRow.repaint();
    }

    /**
     * 分类入口：16px 线性图标 + 名称，白底细描边，悬停浅绿底。
     */
    private final class CategoryChip extends JPanel {
        private final Category category;
        private final LineIcon icon;
        private boolean hover;

        private CategoryChip(Category category) {
            this.category = category;
            this.icon = new LineIcon(LineIcon.Kind.of(category.getName()), UiTheme.PRIMARY);
            setOpaque(false);
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(0, 44));
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseEntered(java.awt.event.MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(java.awt.event.MouseEvent e) {
                    hover = false;
                    repaint();
                }

                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    frame.goBrowse(CategoryChip.this.category.getId(), null);
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(hover ? UiTheme.HOVER : UiTheme.PAPER);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            g2.setColor(UiTheme.CARD_BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);

            String name = category.getName();
            g2.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
            java.awt.FontMetrics fm = g2.getFontMetrics();
            int textWidth = fm.stringWidth(name);
            int total = 16 + 8 + textWidth;
            int startX = Math.max(12, (getWidth() - total) / 2);
            icon.paintIcon(this, g2, startX, (getHeight() - 16) / 2);
            g2.setColor(UiTheme.INK);
            g2.drawString(name, startX + 24, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    private JPanel recent() {
        JPanel block = new JPanel(new BorderLayout(0, 12));
        block.setOpaque(false);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(Shell.h3("最近发布"), BorderLayout.WEST);
        LinkButton more = new LinkButton("查看更多");
        more.setPreferredSize(new Dimension(88, 36));
        more.addActionListener(e -> frame.goBrowse(null, null));
        head.add(more, BorderLayout.EAST);
        block.add(head, BorderLayout.NORTH);
        block.add(grid, BorderLayout.CENTER);
        return block;
    }

    @Override
    public void onDataChanged(String event) {
        reload();
    }

    private void reload() {
        try {
            fillCategories();
            ItemQuery query = new ItemQuery();
            query.setStatus(Item.STATUS_AVAILABLE);
            List<Item> all = Services.get().items().searchItem(query);
            List<Item> recent = new ArrayList<Item>();
            int limit = Math.min(4, all.size());
            for (int i = 0; i < limit; i++) {
                recent.add(all.get(i));
            }
            grid.showItems(recent);
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
        }
    }
}
