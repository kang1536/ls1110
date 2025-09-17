package jf.gameserver.data;

import java.io.IOException;
import java.io.Reader;
import java.io.BufferedReader;
import java.io.FileReader;
import java.util.HashMap;
import java.util.Map;

public class RecipeLoader
{
    private final Map<Integer, RecipeInfo> recipeMap = new HashMap<Integer, RecipeInfo>();
    
    public RecipeLoader() 
	{
        loadRecipes();
    }
    
    private void loadRecipes() 
	{
        try (final BufferedReader reader = new BufferedReader(new FileReader("data\\string\\itemname\\recipesName.list"))) 
		{
            String line;
            while ((line = reader.readLine()) != null) 
			{
                final String[] parts = line.split(" ");
                if (parts.length >= 4) 
				{
                    try 
					{
                        final int recipe = Integer.parseInt(parts[0].split("=")[1]);
                        final int item = Integer.parseInt(parts[1].split("=")[1]);
                        final String name = parts[3].split("=")[1];
                        if (name == null || name.isEmpty()) 
						{
                            continue;
                        }
                        recipeMap.put(recipe, new RecipeInfo(item, name));
                    }
                    catch (ArrayIndexOutOfBoundsException e) 
					{
                        System.err.println("Skipping invalid line: " + line);
                    }
                }
                else 
				{
                    System.err.println("Skipping invalid line: " + line);
                }
            }
        }
        catch (IOException e2) 
		{
            throw new RuntimeException(e2);
        }
    }
    
    public Object[] getNameAndItemId(int recipe) 
	{
        final RecipeInfo recipeInfo = this.recipeMap.get(recipe);
        if (recipeInfo != null) 
		{
            return new Object[] { recipeInfo.name, recipeInfo.item };
        }
        return new Object[] { "Not Found", -1 };
    }
    
    public static class RecipeInfo
    {
        int item;
        String name;
        
        RecipeInfo(int item, String name) 
		{
            this.item = item;
            this.name = name;
        }
    }
}
