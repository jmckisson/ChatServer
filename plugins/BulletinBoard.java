//
//  BulletinBoard.java
//  ChatServer
//
//  Created by John McKisson on 4/3/08.
//  Copyright 2008 __MyCompanyName__. All rights reserved.
//

import java.io.*;
import java.util.logging.*;
import java.util.*;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

import com.presence.chat.*;
import com.presence.chat.commands.Command;
import com.presence.chat.plugin.*;

import com.thoughtworks.xstream.*;

import static com.presence.chat.ANSIColor.*;

public class BulletinBoard implements ChatPlugin {

	static final Pattern postPattern = Pattern.compile("^\"([0-9A-Za-z!?,#*()@&/ ]+)\" (.*)", Pattern.DOTALL);

	static final String FILEPATH = "board.xml";

	@Override
    public void register() {
		PluginManager.allowTypes(BoardEntry.class, java.util.Vector.class);

		XStream xs = PluginManager.getXStream();

		xs.alias("entry", BoardEntry.class);

		xs.useAttributeFor(BoardEntry.class, "author");
		xs.useAttributeFor(BoardEntry.class, "date");

		//add global commands read/post/remove etc
		ChatServer.addCommand("post", new CMDPost(), 1);
		ChatServer.addCommand("read", new CMDRead(), 1);
		ChatServer.addCommand("remove", new CMDRemove(), 1);

		loadEntries();
	}

	@Override
    public String name() {
		return "Bulletin Board";
	}

	static List<BoardEntry> entries;

	static final String HEADER = String.format("%s                              %s BULLETIN BOARD\n" +
	                                           "%s[ %s# %s][   %sDate   %s][       %sAuthor%s][%sSubject                                                            %s]\n" +
	                                           "%s ---  ----------  -------------  -------------------------------------------------------------------%s",
	                                           WHT, ChatPrefs.getName().toUpperCase(), BLU, WHT, BLU, WHT, BLU, WHT,
	                                           BLU, WHT, BLU, WHT, RED);


	/**
	 * Deserialize the bulletin board
	 */
	private static void loadEntries() {

		try {
			@SuppressWarnings("unchecked")
			List<BoardEntry> loaded = (List<BoardEntry>) PluginManager.loadRecords(FILEPATH);
			entries = loaded != null ? loaded : new ArrayList<>();

		} catch (IOException e) {
			e.printStackTrace();
		}

		Logger.getGlobal().info("Bulletin Board loaded");
	}


	/**
	 * Serialize the bulletin board entries
	 */
	private static void saveEntries() {

		try {
			PluginManager.saveRecords(FILEPATH, entries);
		} catch (IOException e) {
			e.printStackTrace();
		}

		Logger.getGlobal().info("Bulletin Board saved");
	}

	/**
	 * Add an entry to the top of the board.
	 * @param entry Entry to be added.
	 */
	public static void addEntry(BoardEntry entry) {
		entries.add(0, entry);
	}

	/**
	 * Get the index number of a BoardEntry on the board.
	 * @param entry Specified entry.
	 * @return Index of the entry.
	 */
	public static int indexOf(BoardEntry entry) {
		return entries.indexOf(entry);
	}


	public static String getHeader() {
		return HEADER;
	}

	static void showBoard(ChatClient sender) {
		StringBuilder strB = new StringBuilder("\n");
		strB.append(getHeader());
		strB.append('\n');

        for (BoardEntry entry : entries) {
            strB.append(entry.getHeader());
			strB.append('\n');
        }

		sender.sendChat(strB.toString());
	}

	static class CMDPost implements Command {
        private static final Pattern ANSI_STRIP = Pattern.compile("\u001b\\[[0-9;]+m");

        @Override
        public String help() {
			return "Post a message to the Bulletin Board";
		}

		@Override
        public String usage() {
			return String.format(ChatServer.sUsageString, "post \"title\" message");
		}

		@Override
        public boolean execute(ChatClient sender, String[] args) {
			if (args.length < 2) {    //Command has no arguments, just list the board entries to the client
				sender.sendChat(usage());
				showBoard(sender);
				return true;
			}

			//Strip ansi if level < 3
			if (sender.getAccount().getLevel() < 3)
				args[1] = ANSI_STRIP.matcher(args[1]).replaceAll("");

			Matcher matcher = postPattern.matcher(args[1]);

			String subject = null;
			String content = null;

			if (matcher.find()) {
				subject = matcher.group(1);
				content = matcher.group(2);

			} else {
				sender.sendChat("Invalid Syntax");
				sender.sendChat(usage());
			}

			if (subject != null && content != null) {
				BoardEntry entry = new BoardEntry(sender, subject, content);
				addEntry(entry);
				saveEntries();

				ChatServer.echo(String.format("%s[%s%s%s] %s%s%s posts a note on the board",
				                              RED, WHT, ChatPrefs.getName(), RED, WHT, sender.getName(), RED));
			}

			return true;
		}
	}

	static class CMDRead implements Command {
		@Override
        public String help() {
			return "Read a message on the Bulletin Board";
		}

		@Override
        public String usage() {
			return String.format(ChatServer.sUsageString, "read [#]");
		}

		//args[1] is the argument after the actual command
		@Override
        public boolean execute(ChatClient sender, String[] args) {
			if (args.length < 2) {    //Command has no arguments, just list the board entries to the client
				showBoard(sender);
				return true;
			}

			//TODO: if not a number, argument is a keyword
			int idx = 0;
			try {
				idx = Integer.parseInt(args[1]) - 1;
			} catch (NumberFormatException e) {
				sender.sendChat(usage());
			}

			if (idx >= 0 && idx < entries.size()) {
				BoardEntry entry = entries.get(idx);

				StringBuilder strBuf = new StringBuilder(getHeader() + '\n');

				strBuf.append(entry.getHeader() + '\n');
				strBuf.append(NRM + '\n' + entry.getContent() + '\n');

				sender.sendChat(strBuf.toString());

			} else {
				sender.sendChat("There is no post at that index!");
			}
			return true;
		}

	}

	static class CMDRemove implements Command {
		@Override
        public String help() {
			return "Remove a message from the Bulletin Board";
		}

		@Override
        public String usage() {
			return String.format(ChatServer.sUsageString, "remove [#]");
		}

		@Override
        public boolean execute(ChatClient sender, String[] args) {
			//We can remove someones post if we are the author, or if we're level 5

			if (args.length < 2) {    //Command has no arguments, just list the board entries to the client
				sender.sendChat(usage());
				showBoard(sender);
				return true;
			}

			int idx = 0;
			try {
				idx = Integer.parseInt(args[1]) - 1;
			} catch (NumberFormatException e) {
				sender.sendChat("Invalid Syntax");
				sender.sendChat(usage());
			}

			if (idx >= 0 && idx < entries.size()) {
				BoardEntry entry = entries.get(idx);

				ChatAccount senderAccount = sender.getAccount();

				if (senderAccount.getName().equals(entry.getAuthor()) || senderAccount.getLevel() == 5) {
					entries.remove(entry);
					saveEntries();

					ChatServer.echo(String.format("%s[%s%s%s] %s%s%s removes a note from the board",
					                              RED, WHT, ChatPrefs.getName(), RED, WHT, sender.getName(), RED));

				} else {
					sender.sendChat("You are not allowed to do that!");
				}

			} else {
				sender.sendChat("There is no post at that index!");
			}
			return true;
		}
	}

}
