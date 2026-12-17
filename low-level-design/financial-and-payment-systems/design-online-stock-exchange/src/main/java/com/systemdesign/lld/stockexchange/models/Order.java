package com.systemdesign.lld.stockexchange;

class Order {
    private final String orderId;
    private final User user;
    private final Stock stock;
    private final OrderType type;
    private final TransactionType transactionType;
    private final int quantity;
    private final double price;
    private OrderStatus status;
    private int filledQuantity;
    private OrderState currentState;
    private final ExecutionStrategy executionStrategy;

    public Order(String orderId, User user, Stock stock, OrderType type, TransactionType transactionType,
                 int quantity, double price, ExecutionStrategy strategy) {
        this.orderId = orderId;
        this.user = user;
        this.stock = stock;
        this.type = type;
        this.transactionType = transactionType;
        this.quantity = quantity;
        this.price = price;
        this.executionStrategy = strategy;
        this.currentState = new OpenState();
        this.status = OrderStatus.OPEN;
        this.filledQuantity = 0;
    }

    public void cancel() {
        currentState.cancel(this);
    }

    public String getOrderId() { return orderId; }
    public User getUser() { return user; }
    public Stock getStock() { return stock; }
    public OrderType getType() { return type; }
    public TransactionType getTransactionType() { return transactionType; }
    public int getQuantity() { return quantity; }
    public int getRemainingQuantity() { return quantity - filledQuantity; }
    public double getPrice() { return price; }
    public OrderStatus getStatus() { return status; }
    public ExecutionStrategy getExecutionStrategy() { return executionStrategy; }

    public void setState(OrderState state) {
        this.currentState = state;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
        notifyUser();
    }

    public void addFilledQuantity(int quantityTraded) {
        this.filledQuantity += quantityTraded;
    }

    private void notifyUser() {
        user.orderStatusUpdate(this);
    }
}
