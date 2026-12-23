package com.systemdesign.lld.urlshortener.observer;

import com.systemdesign.lld.urlshortener.extensions.Click;

@FunctionalInterface
public interface Observer {
    void onEvent(Click event);
}
