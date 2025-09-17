package jf.gameserver.data;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jf.gameserver.utils.Location;

public class BuffereReaderFile 
{
    public static List<Integer> findItemDescription(String filePath) 
	{
        List<Integer> items = new ArrayList<>();
        try 
		{
            BufferedReader reader = new BufferedReader(new FileReader(filePath));
            while (true) 
			{
                String line = reader.readLine();
                if (line == null) 
				{
                    break;
                }
                String line2 = line.trim();
                if (!line2.isEmpty() && !line2.startsWith("#")) 
				{
                    items.add(Integer.valueOf(line2));
                }
            }
            if (reader != null) 
			{
                if (0 != 0) 
				{
                    reader.close();
                } 
				else 
				{
                    reader.close();
                }
            }
            return items;
        } 
		catch (IOException e)
		{
            System.err.println("Error reading file: " + e.getMessage());
            return null;
        }
    }

    public static List<Location> findLocations(String filePath) 
	{
        List<Location> Locations = new ArrayList<>();
        try 
		{
            BufferedReader reader = new BufferedReader(new FileReader(filePath));
            while (true) 
			{
                String line = reader.readLine();
                if (line == null) 
				{
                    break;
                }
                String line2 = line.trim();
                if (!line2.isEmpty() && !line2.startsWith("#")) 
				{
                    String[] s = line2.split(",");
                    Locations.add(new Location(Integer.parseInt(s[0]), Integer.parseInt(s[1]), Integer.parseInt(s[2])));
                }
            }
            if (reader != null) 
			{
                if (0 != 0) 
				{
                    reader.close();
                } 
				else 
				{
                    reader.close();
                }
            }
            return Locations;
        } 
		catch (IOException e) 
		{
            System.err.println("Error reading file: " + e.getMessage());
            return null;
        }
    }

    public static List<List<Integer>> readFileAndExtractValues(String filePath) 
	{
        List<List<Integer>> resultLists = new ArrayList<List<Integer>>();
        try 
		{
            BufferedReader reader = new BufferedReader(new FileReader(filePath));
            while (true) 
			{
                String line = reader.readLine();
                if (line == null) 
				{
                    break;
                } 
				else if (!line.startsWith("#") && !line.trim().isEmpty()) 
				{
                    Pattern pattern = Pattern.compile("id=(\\d+).*count=(\\d+)");
                    Matcher matcher = pattern.matcher(line);
                    if (matcher.find()) 
					{
                        int idValue = Integer.parseInt(matcher.group(1));
                        int countValue = Integer.parseInt(matcher.group(2));
                        List<Integer> resultList = new ArrayList<>();
                        resultList.add(Integer.valueOf(idValue));
                        resultList.add(Integer.valueOf(countValue));
                        resultLists.add(resultList);
                    }
                }
            }
            if (reader != null) 
			{
                if (0 != 0) 
				{
                    reader.close();
                } 
				else 
				{
                    reader.close();
                }
            }
        } 
		catch (IOException e) 
		{
            e.printStackTrace();
        }
        return resultLists;
    }
}
