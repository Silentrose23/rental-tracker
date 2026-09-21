package com.koodnairobi.rentaltracker.transport;

import java.util.List;

/**
 * Splits a list into fixed-size pages so the console UI can show "next" and
 * "previous" only when those pages actually exist. Every numbered list in
 * the app (inventory, rentable items, active rentals) is paged this way.
 */
public class Pager<T> {

    private static final int PAGE_SIZE = 5;

    private final List<T> items;
    private int pageIndex = 0;

    public Pager(List<T> items) {
        this.items = items;
    }

    public List<T> currentPage() {
        int from = pageIndex * PAGE_SIZE;
        int to = Math.min(from + PAGE_SIZE, items.size());
        if (from >= items.size()) {
            return List.of();
        }
        return items.subList(from, to);
    }

    public boolean hasNext() {
        return (pageIndex + 1) * PAGE_SIZE < items.size();
    }

    public boolean hasPrevious() {
        return pageIndex > 0;
    }

    public void next() {
        if (hasNext()) {
            pageIndex++;
        }
    }

    public void previous() {
        if (hasPrevious()) {
            pageIndex--;
        }
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }
}
