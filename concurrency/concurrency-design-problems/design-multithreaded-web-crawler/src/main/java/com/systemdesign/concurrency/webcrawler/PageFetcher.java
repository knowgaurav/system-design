package com.systemdesign.concurrency.webcrawler;

import java.net.URI;
import java.util.List;

@FunctionalInterface
public interface PageFetcher {
    List<URI> links(URI url) throws Exception;
}
