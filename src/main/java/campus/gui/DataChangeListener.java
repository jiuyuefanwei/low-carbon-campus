package campus.gui;

/**
 * 发布、成交、下架、评价完成后通知各界面自行刷新。
 */
public interface DataChangeListener {

    void onDataChanged(String event);
}
