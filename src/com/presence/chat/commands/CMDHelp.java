//
//  CMDHelp.java
//  ChatServer
//
//  Created by John McKisson on 4/2/08.
//  Copyright 2008 __MyCompanyName__. All rights reserved.
//
package com.presence.chat.commands;

import java.util.Map;

import com.presence.chat.*;

public class CMDHelp implements Command {

	@Override
    public boolean execute(ChatClient sender, String[] args) {

		if (args.length < 2) {

			StringBuilder[] cmds = new StringBuilder[6];

			for (int i = 0; i < 6; i++) {
                cmds[i] = new StringBuilder(String.format("%nLevel %d:%n", i));
            }

			for (Map.Entry<String, CommandEntry> entry : ChatServer.getCommands().entrySet()) {
				CommandEntry cmdEntry = entry.getValue();

				cmds[cmdEntry.level].append(String.format("%10s  -  %s%n", entry.getKey(), cmdEntry.cmd.help()));
			}

			int level = sender.getAccount().getLevel();

			StringBuilder strBuf = new StringBuilder(String.format("%s%n", ChatServer.VERSION));


			for (int i = 0; i < 6 && level >= i; i++) {
                strBuf.append(cmds[i]);
            }

			sender.sendChat(strBuf.toString());

			return true;
		}

		CommandEntry cmdEntry = ChatServer.getCommand(args[1]);

		if (cmdEntry == null) {
			sender.serverChat(String.format("You idiot!  There is no <%s> command!", args[1]));
			return true;
		}

		sender.sendChat(cmdEntry.cmd.help());

		return true;
	}


	@Override
    public String usage() {
		return String.format(ChatServer.sUsageString, "help <command>");
	}


	@Override
    public String help() {
		return "Display help information for commands";
	}
}
