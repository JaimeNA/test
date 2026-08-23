package ar.edu.itba.paw.model;

import java.util.Collections;
import java.util.List;

public class Page<T> {

    public static final int DEFAULT_PAGE_SIZE = 12;
    public static final int MIN_PAGE_SIZE = 6;
    public static final int MAX_PAGE_SIZE = 48;

    private final List<T> items;
    private final int page;
    private final int pageSize;
    private final int totalItems;

    public Page(List<T> items, int page, int pageSize, int totalItems) {
        this.items = Collections.unmodifiableList(items);
        this.page = page;
        this.pageSize = pageSize;
        this.totalItems = totalItems;
    }

    public List<T> getItems() { return items; }
    public int getPage() { return page; }
    public int getPageSize() { return pageSize; }
    public int getTotalItems() { return totalItems; }

    public int getTotalPages() {
        return (int) Math.ceil((double) totalItems / pageSize);
    }

    public boolean isHasNext() {
        return page < getTotalPages();
    }

    public boolean isHasPrevious() {
        return page > 1;
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }
}
