package com.presence.chat.commands;

import com.presence.chat.*;

public class CMDWriteLog implements Command {

	public String help() {
		return "Write room log to file";
	}

	public String usage() {
		return "";
	}

	public boolean execute(ChatClient sender, String[] args) {
		sender.sendChat("Log export is not yet implemented.");
		return true;
	}
}
