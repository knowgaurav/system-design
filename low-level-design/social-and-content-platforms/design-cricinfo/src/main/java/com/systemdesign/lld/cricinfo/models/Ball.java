package com.systemdesign.lld.cricinfo.models;

import com.systemdesign.lld.cricinfo.enums.ExtraType;
import com.systemdesign.lld.cricinfo.enums.WicketType;

public record Ball(int runs, boolean legal, boolean wicket) {
    public Ball {
        if (runs < 0 || runs > 6 || (!legal && runs == 0)) {
            throw new IllegalArgumentException("Invalid delivery");
        }
    }

    public static Ball of(int runs, ExtraType extra, Wicket dismissal) {
        boolean legal = extra == ExtraType.NONE || extra == ExtraType.BYE;
        if (!legal && dismissal != null && dismissal.type() != WicketType.RUN_OUT) {
            throw new IllegalArgumentException("Invalid dismissal");
        }
        return new Ball(runs, legal, dismissal != null);
    }
}
