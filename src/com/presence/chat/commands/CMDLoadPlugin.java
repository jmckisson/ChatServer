//
//  CMDLoadPlugin.java
//  ChatServer
//
//  Created by John McKisson on 11/30/10.
//  Copyright 2010 Jefferson Lab. All rights reserved.
//
package com.presence.chat.commands;

import java.util.regex.Pattern;
import com.presence.chat.*;

public class CMDLoadPlugin implements Command {

	private static final Pattern VALID_PLUGIN_NAME = Pattern.compile("^[A-Za-z0-9_/]+$");
	private static final int MAX_PLUGIN_NAME_LENGTH = 128;

	public String help() {
		return "Load a Plugin";
	}

	public String usage() {
		return String.format(ChatServer.USAGE_STRING, "load <plugin>");
	}

	public boolean execute(ChatClient sender, String[] args) {
		if (args.length < 2) {
			sender.serverChat(usage());
			return true;
		}

		String pName = args[1];

		if (pName.length() > MAX_PLUGIN_NAME_LENGTH || !VALID_PLUGIN_NAME.matcher(pName).matches()) {
			sender.serverChat("Invalid plugin name.");
			return true;
		}

		String plugins = ChatPrefs.getPref("Plugins", "");

		if (!plugins.contains(pName)) {
			ChatServer.getServer().loadPlugin(pName);
		}

		return true;
	}

}

