package jf.gameserver.data;

import org.w3c.dom.NodeList;
import org.w3c.dom.Document;
import javax.xml.parsers.DocumentBuilder;
import org.w3c.dom.Element;
import java.util.Random;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class XmlReader
{
    public static List<Integer> readXmlFile(String filePath) 
	{
        List<Integer> result = new ArrayList<Integer>();
        try 
		{
            File inputFile = new File(filePath);
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(inputFile);
            doc.getDocumentElement().normalize();
            NodeList nodeList = doc.getElementsByTagName("item");
            Random random = new Random();
            int randomIndex = random.nextInt(nodeList.getLength());
            for (int i = 0; i < nodeList.getLength(); i++) 
			{
                if (i == randomIndex) 
				{
                    final Element element = (Element)nodeList.item(i);
                    final int itemId = Integer.parseInt(element.getAttribute("id"));
                    if (itemId != 57) 
					{
                        int count = Integer.parseInt(element.getAttribute("count"));
                        result.add(itemId);
                        result.add(count);
                        break;
                    }
                }
            }
        }
        catch (Exception e) 
		{
            e.printStackTrace();
        }
        return result;
    }
}
