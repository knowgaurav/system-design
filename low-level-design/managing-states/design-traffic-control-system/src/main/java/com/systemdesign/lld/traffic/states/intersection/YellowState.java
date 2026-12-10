package com.systemdesign.lld.traffic;

interface IntersectionState {
    void handle(IntersectionController context) throws InterruptedException;
}
