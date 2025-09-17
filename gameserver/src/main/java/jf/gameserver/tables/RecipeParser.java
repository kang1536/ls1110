package jf.gameserver.tables;

import java.io.IOException;
import jf.commons.util.Rnd;
import java.io.Reader;
import java.io.BufferedReader;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;

public class RecipeParser
{
    public static List<RecipeGroup> parseFile(final String filePath) throws IOException 
	{
        final List<RecipeGroup> recipeGroups = new ArrayList<RecipeGroup>();
        RecipeGroup currentGroup = null;
        final BufferedReader br = new BufferedReader(new FileReader(filePath));
        String line;
        while ((line = br.readLine()) != null) 
		{
            if (line.trim().isEmpty()) 
			{
                if (currentGroup == null || currentGroup.getItems().isEmpty()) 
				{
                    continue;
                }
                recipeGroups.add(currentGroup);
                currentGroup = null;
            }
            else 
			{
                final String[] parts = line.split(" ");
                final int recipe = Integer.parseInt(parts[0].split("=")[1]);
                final int item = Integer.parseInt(parts[1].split("=")[1]);
                final String rndCont = parts[2].split("=")[1];
                final String[] strArray = rndCont.split(",");
                final int[] intArray = new int[strArray.length];
                for (int i = 0; i < strArray.length; i++) 
				{
                    intArray[i] = Integer.parseInt(strArray[i]);
                }
                int count;
                if (intArray.length == 1) 
				{
                    count = Rnd.get(intArray[0], intArray[0]);
                }
                else 
				{
                    count = Rnd.get(intArray[0], intArray[1]);
                }
                final String name = parts[3].split("=")[1];
                final RecipeItem itemObj = new RecipeItem(recipe, item, count, name);
                if (currentGroup == null) 
				{
                    currentGroup = new RecipeGroup();
                }
                currentGroup.addItem(itemObj);
            }
        }
        if (currentGroup != null && !currentGroup.getItems().isEmpty()) 
		{
            recipeGroups.add(currentGroup);
        }
        br.close();
        return recipeGroups;
    }
}
