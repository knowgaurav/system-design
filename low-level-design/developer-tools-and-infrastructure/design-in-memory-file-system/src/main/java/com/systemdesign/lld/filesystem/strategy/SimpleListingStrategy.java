package com.systemdesign.lld.filesystem;

class SimpleListingStrategy implements ListingStrategy {
    @Override
    public void list(Directory directory) {
        directory.getChildren().keySet().forEach(name -> System.out.print(name + "  "));
        System.out.println();
    }
}
