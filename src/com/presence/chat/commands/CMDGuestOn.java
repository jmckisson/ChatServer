package com.presence.chat.commands;

import com.presence.chat.*;

import static com.presence.chat.ANSIColor.*;

/**
 * Toggles whether unauthenticated users may join the server as guests.
 */
public class CMDGuestOn implements Command {

	public String help() {
		return "Toggle guest access (allows users without accounts to join as guests)";
	}

	public String usage() {
		return String.format(ChatServer.sUsageString, "gueston");
	}

	public boolean execute(ChatClient sender, String[] args) {
		boolean current = ChatPrefs.guestEnabled();
		ChatPrefs.setGuestEnabled(!current);

		String state = !current ? "enabled" : "disabled";
		ChatServer.echo(String.format("%s[%s%s%s] Guest access %s by %s%s%s",
			RED, WHT, ChatPrefs.getName(), RED, state, WHT, sender.getName(), RED));

		return true;
	}
}
