//
//  ChatRoom.java
//  ChatServer
//
//  Created by John McKisson on 3/31/08.
//  Copyright 2008 __MyCompanyName__. All rights reserved.
//
package com.presence.chat;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.logging.*;

import com.presence.chat.event.NotificationEvent;
import com.presence.chat.log.*;

import static com.presence.chat.ANSIColor.*;

public class ChatRoom {
    String name;
    String password;
    boolean destroyable;
    boolean silent;
    int minLevel = 0;

    ChatLog log;

    private final List<ChatClient> people;
    private final List<ChatClient> listeners;

    public ChatRoom(String roomName, String password, int minLevel) {
        name = roomName;
        this.password = password;
        this.minLevel = minLevel;

        log = new ChatLog(roomName);

        destroyable = true;
        silent = false;

        people = new ArrayList<ChatClient>();
        listeners = new ArrayList<ChatClient>();

        if (!name.equals("main")) {
            String lvlStr = minLevel > 0 ? String.format(" (minLvl %s%d%s)", YEL, minLevel, RED) : "";

            ChatServer.getRoom("main").echo(String.format("%s[%s%s%s] Room [%s] has been created%s",
                                                          RED, WHT, ChatPrefs.getName(), RED, name, lvlStr), null);
        }

        ChatServer.getStats().rooms++;

        //RoomCreate hook
        ChatServer.getNotificationCenter().post(new NotificationEvent("RoomCreate", getName()));
    }

    public ChatLog getLog() {
        return log;
    }

    public List<ChatClient> getListeners() {
        return listeners;
    }

    public boolean isDestroyable() {
        return destroyable;
    }

    public void setDestroyable(boolean val) {
        destroyable = val;
    }

    public boolean isSilent() {
        return silent;
    }

    public void setSilent(boolean val) {
        silent = val;
    }

    public String getName() {
        return name;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String str) {
        password = str;
    }

    public List<ChatClient> getPeople() {
        return people;
    }

    public int getMinLevel() {
        return minLevel;
    }

    public void setMinLevel(int min) {
        minLevel = min;
    }


    /**
     * Adds a person to a room.  This also sends a notification to the room that the person has joined,
     * and a notification to the person letting them know they have joined the room.
     * @param person Person joining the room
     */
    public void addPerson(ChatClient person, boolean echo) {

        if (this.equals(person.getRoom())) {
            //Person is already in the room!
            Logger.getGlobal().warning(String.format("addPerson: %s is already in room [%s]!\n", person.getName(), name));
            return;
        }

        synchronized (listeners) {
            //Remove them from listen list if they were listening to this channel
            if (listeners.contains(person))
                listeners.remove(person);
        }

        //Notify the room that a new person has joined
        if (echo)
            echo(String.format("%s[%s%s%s][%s%s%s] %s%s%s has joined the room", RED, WHT, ChatPrefs.getName(), RED, YEL, name, RED, WHT, person.getName(), RED), null);

        //Notify person
        person.sendChat(String.format("%s[%s%s%s] You have joined room [%s%s%s]", RED, WHT, ChatPrefs.getName(), RED, WHT, name, RED));

        Logger.getGlobal().info(String.format("%s joined room %s", person.getName(), name));

        //Add dude to this room
        synchronized (people) {
            people.add(person);
        }

        //RoomJoin hook
        ChatServer.getNotificationCenter().post(new NotificationEvent("RoomJoin", person.getName() + ":" + getName()));

    }


    /*
     * Removes person from this room and sets their room to null
     */
    public void removePerson(ChatClient person) {

        ChatRoom oldRoom = person.getRoom();

        if (oldRoom == null) {
            Logger.getGlobal().warning(String.format("ChatRoom[%s]:: removePerson: %s is not in the room!\n" , name, person.getName()));
            return;
        }

        synchronized (people) {
            people.remove(person);
        }

        //RoomLeave hook
        ChatServer.getNotificationCenter().post(new NotificationEvent("RoomLeave", person.getName() + ":" + getName()));

        //This needs to act on the users previous room
        if (destroyable && people.isEmpty()) {
            //Notify people in main room that this room has been destroyed

            String msg = String.format("Room [%s%s%s] has been destroyed", YEL, name, RED);

            ChatServer.getRoom("main").echo(ChatServer.sHeader + msg, null);

            Logger.getGlobal().info(msg);

            ChatServer.getRooms().remove(name);
            synchronized (listeners) {
                listeners.clear();
            }

            //RoomDestroy hook
            ChatServer.getNotificationCenter().post(new NotificationEvent("RoomDestroy", getName()));
        }

        String msg = String.format("[%s%s%s] %s%s%s has left the room", YEL, name, RED, WHT, person.getName(), RED);

        //Notify the room that a person has left
        echo(ChatServer.sHeader + msg, null);

        Logger.getGlobal().info(msg);

        //System.out.printf("ChatRoom[%s]:: addPerson: %s leaves!\n", name, person.getName());
    }

    public void addListener(ChatClient person, boolean echo) {
        if (this.equals(person.getRoom())) {
            //Person is already in the room!
            Logger.getGlobal().warning(String.format("addListener: %s is already in room [%s]!\n", person.getName(), name));
            return;
        }

        //Notify the room that a new person is listening
        if (echo)
            echo(String.format("%s[%s%s%s] %s%s%s is now listening to this room", RED, WHT, ChatPrefs.getName(), RED, WHT, person.getName(), RED), null);

        //Notify person
        person.sendChat(String.format("%s[%s%s%s] You are now listening to room [%s%s%s]", RED, WHT, ChatPrefs.getName(), RED, WHT, name, RED));

        Logger.getGlobal().info(String.format("%s listens to room %s", person.getName(), name));

        //Add dude to this room
        synchronized (listeners) {
            listeners.add(person);
        }
    }

    public void removeListener(ChatClient person, boolean echo) {
        ChatRoom oldRoom = person.getRoom();

        if (oldRoom == null) {
            Logger.getGlobal().warning(String.format("ChatRoom[%s]:: removeListener: %s is not listening to the room!\n" , name, person.getName()));
            return;
        }

        //Notify person
        person.sendChat(String.format("%s[%s%s%s] You are no longer listening to room [%s%s%s]", RED, WHT, ChatPrefs.getName(), RED, WHT, name, RED));

        synchronized (listeners) {
            listeners.remove(person);
        }

        //Notify the room that a person has left
        if (echo)
            echo(String.format("%s[%s%s%s] %s%s%s stops listening to this room", RED, WHT, ChatPrefs.getName(), RED, WHT, person.getName(), RED), null);
    }


    /**
     * Echo a message to everyone in the room
     * @param msg Message
     */
    public void echo(String msg, ChatClient from) {
        echo(msg, from, null);
    }

    /**
     * Echo a message to everyone in the room, except excluded client
     * @param msg Message
     * @param exclude Client to be excluded from the echo list
     */
    public void echo(String msg, ChatClient from, ChatClient exclude) {

        //Check silent status, if room is silent only people level 3 and above may speak
        if (silent && (from == null || from.getAccount().getLevel() < 3)) {
            if (from != null)
                from.sendChat("This room has been silenced!");
            return;
        }

        //Logger.getLogger("global").info("sending to room: " + name+ "  log: " + Logger.getLogger(name));
        Logger.getLogger(name).info(msg);

        ChatAccount ac = (from != null ? from.getAccount() : null);
        String accountName = (ac != null ? ac.getName() : ChatPrefs.getName());

        String hookMsg = accountName + ":" + name + ":" + ANSIColor.strip(msg);

        //Probably need to add carriage returns back in
        //msg = "\n" + msg;

        Iterator<ChatClient> it;
        synchronized (people) {
            it = people.iterator();

            while (it.hasNext()) {
                ChatClient client = it.next();

                if (exclude == client)
                    continue;

                //If the client has the sending account in their gag list, dont send them anything
                if (ac != null && client.getAccount().hasGagged(accountName))
                    continue;

                client.sendChatAll(msg);
            }
        }

        synchronized (listeners) {
            it = listeners.iterator();

            while (it.hasNext()) {
                ChatClient client = it.next();

                if (exclude == client)
                    continue;

                //If the client has the sending account in their gag list, dont send them anything
                if (ac != null && client.getAccount().hasGagged(ac.getName()))
                    continue;

                client.sendChatAll(String.format("%s[%s%s%s] %s", RED, YEL, name, RED, msg));
                //client.sendChatAll(msg);
            }
        }

        //ChatAll hook
        ChatServer.getNotificationCenter().post(new NotificationEvent("ChatAll", hookMsg));
    }

    public void sendSideChannel(String channel, String msg, ChatClient from, ChatClient exclude) {

        // FINE: clients such as VFrames send side channel data every few seconds
        Logger.getGlobal().fine(() -> String.format("SideChannel <%s> %s", channel, msg));

        ChatAccount ac = from != null ? from.getAccount() : null;
        String accountName = ac != null ? ac.getName() : ChatPrefs.getName();

        String hookMsg = accountName + ':' + name + ':' + strip(msg);

        Iterator<ChatClient> it;
        synchronized (people) {
            it = people.iterator();

            while (it.hasNext()) {
                ChatClient client = it.next();

                if (exclude == client)
                    continue;

                //If the client has the sending account in their gag list, dont send them anything
                if (ac != null && client.getAccount().hasGagged(accountName))
                    continue;

                client.sendSideChannel(channel, msg);
            }
        }

        synchronized (listeners) {
            it = listeners.iterator();

            while (it.hasNext()) {
                ChatClient client = it.next();

                if (exclude == client)
                    continue;

                //If the client has the sending account in their gag list, don't send them anything
                if (ac != null && client.getAccount().hasGagged(ac.getName()))
                    continue;

                client.sendSideChannel(channel, msg);
            }
        }

        //SideChannel hook
        ChatServer.getNotificationCenter().post(new NotificationEvent("SideChannel", hookMsg));
    }


    public boolean equals(ChatRoom room) {
        if (room == null)
            return false;

        return name.equalsIgnoreCase(room.getName().toLowerCase());
    }
}
