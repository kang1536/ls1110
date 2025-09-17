package jf.gameserver.utils;

import jf.gameserver.Config;

import jf.commons.text.PrintfFormat;
import jf.gameserver.Config;
import jf.gameserver.model.Creature;
import jf.gameserver.model.GameObject;
import jf.gameserver.model.Player;
import jf.gameserver.model.items.ItemInstance;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Timestamp;
import java.util.Date;
import java.io.File;
import java.io.FileWriter;

public class Log
{
	//NEW
	private static File getCharFolder(String folderName)
	{
		return new File(Config.DATAPACK_ROOT, "log/chars/" + folderName);
	}

	private static final Logger _logGame = LoggerFactory.getLogger("game");
	private static final Logger _logChat = LoggerFactory.getLogger("chat");
	public static final String Create = "Create";
	public static final String Delete = "Delete";
	public static final String Drop = "Drop";
	private static final Logger _logDebug = LoggerFactory.getLogger("debug");

	public static void add(PrintfFormat fmt, Object[] o, String cat)
	{
		add(fmt.sprintf(o), cat);
	}

	public static void add(String fmt, Object[] o, String cat)
	{
		add(new PrintfFormat(fmt).sprintf(o), cat);
	}

	public static void add(String text, String cat, Player player)
	{
		StringBuilder output = new StringBuilder();

		output.append(cat);
		if (player != null)
		{
			output.append(' ');
			output.append(player);
		}
		output.append(' ');
		output.append(text);

		_logGame.info(output.toString());
	}

	public static void add(String text, String cat)
	{
		add(text, cat, null);
	}	
	
	private static File getCharFileByEvent(File dir, String fileName)
	{
		return new File(Config.DATAPACK_ROOT, "log/chars/" + dir + "/" + fileName + ".txt");
	}

	public static void LogEvent(String name, String IP, String event, String... args)
	{
		if(Config.DISABLE_LOGGING)
			return;
		File dir = getCharFolder(name);

		if(dir == null || !dir.exists())
			if(new File("./log/chars/" + name + "/").mkdir())
				dir = getCharFolder(name);
			//else
				//System.out.println(getClass().getSimpleName() + ": Something is wrong, dir did not created for player " + name + ", IP: " + IP + ", event " + event);

		File file = getCharFileByEvent(dir, event);	
		if(file == null || !file.exists())
		{
			try
			{
				file = new File(dir, ""+event+".txt");
				file.createNewFile();
			}
			catch(Exception e)
			{
			//
			}			
		}

		StringBuilder output = new StringBuilder();
		java.util.Date date= new java.util.Date();		
		output.append(new Timestamp(date.getTime()));	
		output.append(":");
		output.append("Player: ");
		output.append(name);
		output.append(" ");
		output.append(IP);
		for(String elements : args)
		{
			output.append(" ");
			output.append(elements);
		}
		try
		{		
			FileWriter writer = new FileWriter(file, true);
			writer.write(output.toString() + "\n");
			writer.close();		
		}
		catch(Exception e)
		{
		//
		}		
	}

	public static void LogChat(String type, String player, String target, String text) {
		if (!Config.LOG_CHAT) {
			return;
		}

		StringBuilder output = new StringBuilder();
		output.append(type);
		output.append(' ');
		output.append('[');
		output.append(player);
		if (target != null) {
			output.append(" -> ");
			output.append(target);
		}
		output.append(']');
		output.append(' ');
		output.append(text);

		_logChat.info(output.toString());
	}
	
	public static void debug(String text) 
	{
		_logDebug.debug(text);
	}

	public static void debug(String text, Throwable t) 
	{
		_logDebug.debug(text, t);
	}
}