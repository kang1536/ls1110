package jf.gameserver;

import java.util.Base64;
import java.time.format.DateTimeFormatter;
import java.time.LocalTime;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public class L2stringGBK
{
    public static String EncodingConverter(final String string) 
	{
        final Charset utf8 = StandardCharsets.UTF_8;
        final Charset gbk = Charset.forName("GBK");
        final byte[] utf8Bytes = utf8.encode(string).array();
        final String gbkString = new String(utf8Bytes, gbk);
        return gbkString;
    }
    
    public static void logInfo(final String string) 
	{
        final LocalTime currentTime = LocalTime.now();
        final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm:ss");
        final String formattedTime = currentTime.format(formatter);
        System.out.println("[" + formattedTime + "]  INFO " + string);
    }
    
    public static void logWarning(final String string)
	{
        final LocalTime currentTime = LocalTime.now();
        final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm:ss");
        final String formattedTime = currentTime.format(formatter);
        System.out.println("[" + formattedTime + "]  WARN " + string);
    }
    
    public static void testMsg(final String string) 
	{
        final LocalTime currentTime = LocalTime.now();
        final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm:ss");
        final String formattedTime = currentTime.format(formatter);
        System.out.println("[" + formattedTime + "]  TEST " + string);
    }
    
    public static String prints(final String encodedText) 
	{
        final byte[] decodedBytes = Base64.getDecoder().decode(encodedText);
        return new String(decodedBytes);
    }
}
