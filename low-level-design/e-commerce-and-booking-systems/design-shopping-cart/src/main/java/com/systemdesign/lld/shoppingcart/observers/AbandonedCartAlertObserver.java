package com.systemdesign.lld.shoppingcart;

class AbandonedCartAlertObserver implements CartObserver {
    private volatile long lastActivityTime;

    AbandonedCartAlertObserver() {
        this.lastActivityTime = System.currentTimeMillis();
    }

    @Override
    public void onItemAdded(Cart cart, CartItem item) {
        lastActivityTime = System.currentTimeMillis();
    }

    @Override
    public void onItemRemoved(Cart cart, CartItem item) {
        lastActivityTime = System.currentTimeMillis();
    }

    @Override
    public void onCartCheckedOut(Cart cart) {

        lastActivityTime = System.currentTimeMillis();
    }

    long getLastActivityTime() { return lastActivityTime; }
}
