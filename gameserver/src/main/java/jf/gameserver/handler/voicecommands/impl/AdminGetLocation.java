package jf.gameserver.handler.voicecommands.impl;

import java.io.IOException;
import java.io.Writer;
import java.io.BufferedWriter;
import java.io.FileWriter;

import jf.gameserver.utils.Location;
import jf.gameserver.model.Player;
import jf.gameserver.handler.voicecommands.IVoicedCommandHandler;
import jf.gameserver.scripts.Functions;

public class AdminGetLocation extends Functions implements IVoicedCommandHandler
{
    private final String[] _commandList = new String[] 
	{ 
	    "gloc", 
		"坐标", 
		"清空坐标" 
	};
    
    @Override
    public String[] getVoicedCommandList() 
	{
        return _commandList;
    }
    
    @Override
    public boolean useVoicedCommand(final String command, final Player activeChar, final String target) 
	{
        if (command.equals("gloc") || command.equals("坐标")) 
		{
            final Location loc = activeChar.getLoc();
            final String strLoc = loc.x + "," + loc.y + "," + loc.z;
            activeChar.sendMessage("当前坐标：" + strLoc);
            LocFileWriter(strLoc);
        }
        if (command.equals("清空坐标")) 
		{
            LocClearFile();
            return true;
        }
        return false;
    }
    
    private void LocFileWriter(final String strLoc) 
	{
        final String filePath = "data\\getLocation\\Location.txt";
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath, true))) 
		{
            writer.write(strLoc + "\n");
            writer.flush();
            System.out.println("内容已成功追加到文件末尾。");
        }
        catch (IOException e) 
		{
            System.out.println("写入文件时发生错误。");
        }
    }
    
    private void LocClearFile() 
	{
        final String filePath = "dumps\\locdump.txt";
        try 
		{
            final FileWriter writer = new FileWriter(filePath, false);
            final Throwable t = null;
            if (writer != null) 
			{
                if (t != null) 
				{
                    try 
					{
                        writer.close();
                    }
                    catch (Throwable exception) 
					{
                        t.addSuppressed(exception);
                    }
                }
                else 
				{
                    writer.close();
                }
            }
        }
        catch (IOException e) 
		{
            System.out.println("清空文件时发生错误。");
        }
        System.out.println("文件内容已清空。");
    }
}
