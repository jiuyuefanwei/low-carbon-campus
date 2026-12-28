package campus.gui;

import java.util.ArrayList;
import java.util.List;

public final class DataChangeBus {

    public static final String ITEMS = "items";
    public static final String TRADES = "trades";
    public static final String STATS = "stats";
    public static final String USERS = "users";
    /** 所有数据都可能有变化，只通知一次，避免同一次操作触发四轮刷新。 */
    public static final String ALL = "all";

    private static final DataChangeBus INSTANCE = new DataChangeBus();

    private final List<DataChangeListener> listeners = new ArrayList<DataChangeListener>();

    private DataChangeBus() {
    }

    public static DataChangeBus get() {
        return INSTANCE;
    }

    public synchronized void add(DataChangeListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public synchronized void remove(DataChangeListener listener) {
        listeners.remove(listener);
    }

    public synchronized void clear() {
        listeners.clear();
    }

    public void fire(String event) {
        List<DataChangeListener> snapshot;
        synchronized (this) {
            snapshot = new ArrayList<DataChangeListener>(listeners);
        }
        for (DataChangeListener listener : snapshot) {
            listener.onDataChanged(event);
        }
    }

    public void fireAll() {
        fire(ALL);
    }
}
