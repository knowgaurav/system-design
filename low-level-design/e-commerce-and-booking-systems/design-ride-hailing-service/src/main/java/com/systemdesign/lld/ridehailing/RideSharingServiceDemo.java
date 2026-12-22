package com.systemdesign.lld.ridehailing;

import com.systemdesign.lld.ridehailing.models.Location;

public final class RideSharingServiceDemo {
    public static void main(String[] args) throws Exception {
        var service = new RideSharingService();
        var a = new Location(1, 2);
        var b = new Location(2, 2);
        service.online("D", a);
        var first = service.pool("A", a, b);
        service.pool("B", a, b);
        System.out.println(
                "Shared fare = "
                        + service.share(first.id(), "A")
                        + " + "
                        + service.share(first.id(), "B"));
    }
}
