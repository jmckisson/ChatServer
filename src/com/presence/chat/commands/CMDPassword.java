//
//  CMDPassword.java
//  ChatServer
//
//  Created by John McKisson on 4/14/08.
//  Copyright 2008 __MyCompanyName__. All rights reserved.
//
package com.presence.chat.commands;

import at.favre.lib.crypto.bcrypt.BCrypt;
import com.presence.chat.*;
import com.presence.chat.TemporaryChatAccount;

public class CMDPassword implements Command {

	public String help() {
		return "Change your password";
	}
	
	public String usage() {
		return String.format(ChatServer.sUsageString, "chpw <password>");
	}


	public boolean execute(ChatClient sender, String[] args) {

		if (sender.getAccount() instanceof TemporaryChatAccount) {
			sender.serverChat("Guests cannot change passwords.");
			return true;
		}

		if (args.length < 2) {
			sender.serverChat(usage());
			return true;
		}
		
		//Ok set the new password
		//sender.getAccount().setPassword(JCrypt.crypt("", args[1]));

		char[] pwChars = args[1].toCharArray();

		// Offload BCrypt hashing off the event loop
		ChatClient.getBCryptPool().execute(() -> {
			String bcryptHashString = BCrypt.withDefaults().hashToString(12, pwChars);

			sender.getSocket().eventLoop().execute(() -> {
				sender.getAccount().setPassword(bcryptHashString);

				AccountManager.saveAccounts();

				sender.serverChat("Ok, your new password has been set");
			});
		});

		return true;
	}

}
