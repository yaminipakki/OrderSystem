package com.example.ecommerce.order.dto;

import java.util.List;

public class OrderHistoryResponse {

    private final String customerId;
    private final int offset;
    private final int limit;
    private final int returnedCount;
    private final long totalMatched;
    private final boolean hasMore;
    private final List<OrderResponse> orders;

    public OrderHistoryResponse(String customerId,
                               int offset,
                               int limit,
                               int returnedCount,
                               long totalMatched,
                               boolean hasMore,
                               List<OrderResponse> orders) {
        this.customerId = customerId;
        this.offset = offset;
        this.limit = limit;
        this.returnedCount = returnedCount;
        this.totalMatched = totalMatched;
        this.hasMore = hasMore;
        this.orders = orders;
    }

    public String getCustomerId() { return customerId; }
    public int getOffset() { return offset; }
    public int getLimit() { return limit; }
    public int getReturnedCount() { return returnedCount; }
    public long getTotalMatched() { return totalMatched; }
    public boolean getHasMore() { return hasMore; }
    public List<OrderResponse> getOrders() { return orders; }
}
