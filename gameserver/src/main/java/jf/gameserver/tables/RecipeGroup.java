package jf.gameserver.tables;

import java.util.ArrayList;
import java.util.List;

public class RecipeGroup
{
    private List<RecipeItem> items = new ArrayList<RecipeItem>();
    
    
    public void addItem(final RecipeItem item) 
	{
        items.add(item);
    }
    
    public void removeItem(final RecipeItem item) 
	{
        items.remove(item);
    }
    
    public List<RecipeItem> getItems() 
	{
        return items;
    }
    
    @Override
    public String toString() 
	{
        return "RecipeGroup{items=" + items + '}';
    }
}
