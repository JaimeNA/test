package ar.edu.itba.paw.model.dto;

import java.util.Collections;
import java.util.List;

public class PageDTO<T> {

    public static final int DEFAULT_PAGE_SIZE = 12;

    /** The largest page a client may ask for: without a cap, one request could fetch a whole table. */
    public static final int MAX_PAGE_SIZE = 50;

    private final List<T> items;
    private final int page;
    private final int pageSize;
    private final int totalItems;

    public PageDTO(List<T> items, int page, int pageSize, int totalItems) {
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

    /** A page past the first with nothing in it: the listing shrank since the link was made. */
    public boolean isOutOfRange() {
        return page > 1 && items.isEmpty();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }
}
