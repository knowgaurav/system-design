package com.systemdesign.lld.chess.models;

public record Move(String from, String to, char promotion) {
    public static Move parse(String notation) {
        if (!notation.matches("[a-h][1-8][a-h][1-8][qrbn]?")) {
            throw new IllegalArgumentException("Invalid move");
        }
        return new Move(
                notation.substring(0, 2),
                notation.substring(2, 4),
                notation.length() == 5 ? Character.toUpperCase(notation.charAt(4)) : 'Q');
    }
}
