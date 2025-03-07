//
//  ChatCommand.java
//  ChatServer
//
//  Created by John McKisson on 1/8/10.
//  Copyright 2010 Jefferson Lab. All rights reserved.
//
package com.presence.chat.protocol;

public enum ChatCommand {
    NAME_CHANGE(1),
    TEXT_ALL(4),
    TEXT_ONE(5),
    VERSION(19),
    PING_REQUEST(26),
    PING_RESPONSE(27),
    SNOOP(30),
    SNOOP_DATA(31),
    SNOOP_COLOR(32),
    SIDE_CHANNEL(40),
    END(255);

    public static ChatCommand getCommand(byte cmd) {

        return switch (cmd) {
            case 1 -> NAME_CHANGE;
            case 4 -> TEXT_ALL;
            case 5 -> TEXT_ONE;
            case 19 -> VERSION;
            case 26 -> PING_REQUEST;
            case 27 -> PING_RESPONSE;
            case 30 -> SNOOP;
            case 31 -> SNOOP_DATA;
            case 32 -> SNOOP_COLOR;
            case 40 -> SIDE_CHANNEL;
            default -> END;
        };

    }

    private final byte cmd;

    ChatCommand(int cmd) {
        this.cmd = (byte)cmd;
    }

    public byte commandByte() {
        return cmd;
    }
}
