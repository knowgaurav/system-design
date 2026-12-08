package com.systemdesign.lld.chess;

import com.systemdesign.lld.chess.extensions.ChessSession;

import java.time.Duration;

public final class ChessGameDemo {
    public static void main(String[] args) throws Exception {
        var session = new ChessSession(Duration.ofMinutes(5), () -> 0L);
        session.play("e2e4");
        session.play("c7c5");
        session.undo();
        System.out.println("After undo = " + session.lastMove());
        session.redo();
        System.out.println("After redo = " + session.lastMove());
    }
}
