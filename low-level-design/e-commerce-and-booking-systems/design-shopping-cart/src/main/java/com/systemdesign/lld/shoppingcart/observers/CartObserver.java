package com.systemdesign.lld.shoppingcart;

interface CartObserver {
    void onItemAdded(Cart cart, CartItem item);
    void onItemRemoved(Cart cart, CartItem item);
    void onCartCheckedOut(Cart cart);
}
