package com.systemdesign.lld.cricinfo;

interface MatchFormatStrategy {
    int getTotalInnings();
    int getTotalOvers();
    String getFormatName();
}
