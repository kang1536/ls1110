package jf.gameserver.tables;

public class RecipeItem
{
    private int recipe;
    private int item;
    private int count;
    private String name;
    
    public RecipeItem(final int recipe, final int item, final int count, final String name) 
	{
        this.recipe = recipe;
        this.item = item;
        this.count = count;
        this.name = name;
    }
    
    public int getRecipe() 
	{
        return recipe;
    }
    
    public void setRecipe(final int recipe) 
	{
        this.recipe = recipe;
    }
    
    public int getItem() 
	{
        return item;
    }
    
    public void setItem(final int item) 
	{
        this.item = item;
    }
    
    public int getCount() 
	{
        return count;
    }
    
    public void setCount(final int count) 
	{
        this.count = count;
    }
    
    public String getName() 
	{
        return name;
    }
    
    public void setName(final String name) 
	{
        this.name = name;
    }
    
    @Override
    public String toString() 
	{
        return "RecipeItem{recipe=" + recipe + ", item=" + item + ", count=" + count + ", name='" + name + '\'' + '}';
    }
}
