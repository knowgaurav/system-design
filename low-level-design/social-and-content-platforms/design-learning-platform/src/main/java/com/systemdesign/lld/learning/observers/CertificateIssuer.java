package com.systemdesign.lld.learning.observers;

import com.systemdesign.lld.learning.entities.Enrollment;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class CertificateIssuer implements ProgressObserver {
    private final Set<Enrollment> awarded = ConcurrentHashMap.newKeySet();

    public void completed(String s, String c) {
        awarded.add(new Enrollment(s, c));
    }

    public boolean issued(Enrollment e) {
        return awarded.contains(e);
    }
}
