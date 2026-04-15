//
//  ChatHandshake.java
//  ChatServer
//
//  Created by John McKisson on 1/7/10.
//  Copyright 2010 Jefferson Lab. All rights reserved.
//
package com.presence.chat.socket;

import java.net.SocketAddress;
import java.util.logging.*;

import io.netty.buffer.*;
import io.netty.channel.*;

import io.netty.handler.codec.DelimiterBasedFrameDecoder;

import com.presence.chat.ChatClient;
import com.presence.chat.ChatServer;
import com.presence.chat.protocol.*;

import static com.presence.chat.protocol.ChatCommand.*;


public class ChatHandshake extends SimpleChannelInboundHandler<String> {
	
	@Override
	public void channelActive(ChannelHandlerContext ctx) throws Exception {

		SocketAddress sockAddr = ctx.channel().remoteAddress();

		String addrStr = sockAddr.toString();
		String ip = addrStr.substring(1, addrStr.lastIndexOf(':'));

		//Now check this IP against the ban list
		//Also check if its been site banned
		String siteIP = ip.substring(0, ip.lastIndexOf('.') + 1) + "*";

		if (ChatServer.banList().contains(siteIP) || ChatServer.banList().contains(ip)) {
			Logger.getGlobal().warning("Attempted login from BANNED IP: " + ip);

			//Just disconnect the socket
			ctx.channel().close();
		}

	}
	
	
	@Override
	public void channelRead0(ChannelHandlerContext ctx, String str) {
		
		ChannelPipeline pipeline = ctx.pipeline();
				
		String[] nameAndIP = null;
		
		if (str.contains(":")) {
			String[] result = str.split(":", 2);
			
			if (result[0].equals("CHAT")) {
						
				//Insert MudMaster protocol handler into the pipeline
				pipeline.replace("decoder", "protocol", new ChatProtocolDecoder());
				
				nameAndIP = result[1].split("\n");
				
			} else if (result[0].equals("ZCHAT")) {
			
				//Insert ZChat protocol handler into the pipeline
			
			} else {
				Logger.getGlobal().info("Unknown Incoming Chat Protocol!");
				Logger.getGlobal().info(str);

				return;
			}
			
			ByteBuf endOfCommand = Unpooled.buffer(1);
			endOfCommand.writeByte(END.commandByte());
			
			pipeline.addBefore("protocol", "framer", new DelimiterBasedFrameDecoder(32000, true, endOfCommand));
			
			if (nameAndIP == null) {
				nameAndIP = new String[2];
				nameAndIP[0] = "Woops";
				nameAndIP[1] = "Something broke";
			}
			
			//Logger.getGlobal().info(nameAndIP[0] + " connected from " + ctx.channel().remoteAddress());
			String[] finalNameAndIP = nameAndIP;
			Logger.getGlobal().info(() -> finalNameAndIP[0] + " connected from " + ctx.channel().remoteAddress());
			
			ChatClient client = new ChatClient(nameAndIP[0], nameAndIP[1]);

			pipeline.replace("handshake", "client", client);

			client.setSocket(ctx.channel());

			ChatProtocol protocol = new MudMasterProtocol(client);

			client.setProtocol(protocol);

			protocol.sendConnectResponse();
			protocol.sendVersion();

			client.checkAuth();
			
		} else {
			//Non-CHAT protocol (e.g. raw Telnet) — not supported; close the connection
			Logger.getGlobal().info("Non-CHAT connection rejected (no ':' prefix): " + str);
			ctx.channel().close();
		}
		
	}
	
	@Override
	public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
		Logger.getLogger("global").log(Level.WARNING, "Unexpected downstream exception", cause);
		ctx.close();
		
		cause.printStackTrace();

	}
}
