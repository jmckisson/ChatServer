//
//  ChatProtocolDecoder.java
//  ChatServer
//
//  Created by John McKisson on 1/6/10.
//  Copyright 2010 Jefferson Lab. All rights reserved.
//
package com.presence.chat.socket;

import java.nio.charset.Charset;
import java.util.*;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;

import com.presence.chat.protocol.ChatCommand;


public class ChatProtocolDecoder extends ByteToMessageDecoder {

	private final String charsetName;
	private final Charset charset;
	
	private byte currentCommand;

	public ChatProtocolDecoder() {
		this(Charset.defaultCharset());
	}
	
	public ChatProtocolDecoder(Charset charset) {
		if (charset == null) {
			throw new NullPointerException("charset");
		}
		this.charset = charset;
		charsetName = charset.name();
	}

	@Override
	protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) throws Exception {

		DecodedMsg decMsg = new DecodedMsg();

		//Grab command byte
		byte cmd = in.readByte();

		ChatCommand chatCmd = ChatCommand.getCommand(cmd);

		decMsg.setCmd(chatCmd);
		ByteBuf strBuf = in.readBytes(in.readableBytes());

		String decodedStr = strBuf.toString(charset);

		decMsg.setMessage(decodedStr);

		out.add(decMsg);
	}

}
