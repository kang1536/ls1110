package jf.gameserver.data.xml.holder;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.xml.parsers.DocumentBuilderFactory;

import jf.gameserver.Config;
import jf.gameserver.model.Player;
import jf.gameserver.model.Skill;
import jf.gameserver.model.Servitor;
import jf.gameserver.tables.SkillTable;
import jf.gameserver.tables.PetSkillsTable;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Node;

/**
 * @author kang1536
 */
public class PetSkillHolder
{
	private static final Logger _log = LoggerFactory.getLogger(PetSkillHolder.class);
	private static PetSkillHolder _instance;
	
	private final Map<Integer, Map<Long, Skill>> _skillTrees;
	
	public static PetSkillHolder getInstance()
	{
		if(_instance == null)
			_instance = new PetSkillHolder();
		return _instance;
	}	
	
	public static void reload()
	{
		_instance = new PetSkillHolder();
	}
	
	private PetSkillHolder()
	{
		_skillTrees = new HashMap<Integer, Map<Long, Skill>>();

		try
		{
			File filelists = new File(Config.DATAPACK_ROOT, "data/pet/PetSkills.xml");
			DocumentBuilderFactory factory1 = DocumentBuilderFactory.newInstance();
			factory1.setValidating(false);
			factory1.setIgnoringComments(true);
			Document doc1 = factory1.newDocumentBuilder().parse(filelists);

			for(Node n1 = doc1.getFirstChild(); n1 != null; n1 = n1.getNextSibling())
            {				
	    		if ("list".equalsIgnoreCase(n1.getNodeName()))
	    		{
		     		for (Node d = n1.getFirstChild(); d != null; d = d.getNextSibling())
		    		{
			    		if ("skill".equalsIgnoreCase(d.getNodeName()))
			    		{
				    		final int npcId = Integer.parseInt(d.getAttributes().getNamedItem("npcId").getNodeValue());
				    		final int skillId = Integer.parseInt(d.getAttributes().getNamedItem("skillId").getNodeValue());
				    		final int skillLevel = Integer.parseInt(d.getAttributes().getNamedItem("skillLevel").getNodeValue());
							//final int actionId = Integer.parseInt(d.getAttributes().getNamedItem("actionId").getNodeValue());
				    		Map<Long, Skill> skillTree = _skillTrees.get(npcId);
				    		if (skillTree == null)
				    		{
				    			skillTree = new HashMap<>();
				    			_skillTrees.put(npcId, skillTree);
				    		}
							
							Skill sk = SkillTable.getInstance().getInfo(skillId, skillLevel);
						
					    	if (SkillTable.getInstance().getInfo(skillId, skillLevel == 0 ? 1 : skillLevel) != null)
					    	{
					    		skillTree.put((long) SkillTable.getSkillHashCode(skillId, skillLevel + 1), sk);
					    	}
					    	else
					    	{
					     		_log.info(getClass().getSimpleName() + ": Could not find skill with id " + skillId + ", level " + skillLevel + " for NPC " + npcId + ".");
				    		}
			    		}
			    	}
			    }
            }
        }
		catch(Exception e)
		{
			_log.warn("PetSkillHolder: PetSkills could not be initialized.");
			_log.error("", e);
		}
    }		
	
	public Skill getAvailableSkill(Servitor pet, int skillId)
	{
		Skill sk = null;
		if (!_skillTrees.containsKey(pet.getNpcId()))
		{
			return sk;
		}
		
		for (Skill Skill : _skillTrees.get(pet.getNpcId()).values())
		{
			if (Skill.getId() != skillId)
			{
				continue;
			}
			int lvl = PetSkillsTable.getInstance().getAvailableLevel(pet, skillId);
			sk = SkillTable.getInstance().getInfo(skillId, lvl);
		}
		return sk;
	}
	
	public List<Skill> getAllSkills(Servitor pet)
	{
		final List<Skill> skills = new ArrayList<>();
		if (!_skillTrees.containsKey(pet.getNpcId()))
		{
			// _log.warn(getClass().getSimpleName() + ": Pet id " + pet.getNpcId() + " does not have any skills assigned.");
			return skills;
		}
		
		for (Skill s : _skillTrees.get(pet.getNpcId()).values())
		{	   
			if (skills.contains(s))
			{
				continue;
			}
			skills.add(s);
		}
		
		return skills;
	}

	
}
