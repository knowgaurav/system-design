package com.systemdesign.lld.cricinfo;

class ODIFormatStrategy implements MatchFormatStrategy {
    @Override
    public int getTotalInnings() { return 2; }

    @Override
    public int getTotalOvers() { return 50; }

    @Override
    public String getFormatName() { return "ODI"; }
}

class TestFormatStrategy implements MatchFormatStrategy {
    @Override
    public int getTotalInnings() { return 4; }

    @Override
    public int getTotalOvers() { return Integer.MAX_VALUE; }

    @Override
    public String getFormatName() { return "Test"; }
}
