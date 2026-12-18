package com.systemdesign.lld.shoppingcart;

class Customer {
    private final String id;
    private final String name;
    private final String email;

    Customer(String id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }

    String getId() { return id; }
    String getName() { return name; }
    String getEmail() { return email; }
}
