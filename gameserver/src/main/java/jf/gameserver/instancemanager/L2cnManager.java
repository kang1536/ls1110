package jf.gameserver.instancemanager;

import java.util.ArrayList;
import java.util.List;

import jf.commons.util.Rnd;
import jf.gameserver.Config;
import jf.gameserver.data.xml.holder.NpcHolder;
import jf.gameserver.L2stringGBK;
import jf.gameserver.model.base.ClassId;
import jf.gameserver.model.base.Race;
import jf.gameserver.model.instances.NpcInstance;
import jf.gameserver.model.Player;
import jf.gameserver.model.SimpleSpawner;
import jf.gameserver.model.Skill;
import jf.gameserver.tables.SkillTable;
import jf.gameserver.templates.npc.NpcTemplate;
import jf.gameserver.utils.Location;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class L2cnManager 
{
    private static final Logger _log = LoggerFactory.getLogger(L2cnManager.class);
    private static L2cnManager _instance;
	

    public static L2cnManager getInstance() 
	{
        if (_instance == null) 
		{
            L2stringGBK.logInfo("l2cn自定义管理加载成功.");
            _instance = new L2cnManager();
        }
        return _instance;
    }

    public Skill getRaceSkill(Player player) 
	{
        int race = player.getRace().ordinal();
        Skill skill = null;
        switch (race) 
		{
            case 0:
                skill = SkillTable.getInstance().getInfo(1901, 1);
                player.addSkill(skill);
                skill = SkillTable.getInstance().getInfo(1902, 1);
                player.addSkill(skill);
                skill = SkillTable.getInstance().getInfo(1903, 1);
                player.addSkill(skill);
                skill = SkillTable.getInstance().getInfo(1904, 1);
                player.addSkill(skill);
                break;
            case 1:
                skill = SkillTable.getInstance().getInfo(1905, 1);
                player.addSkill(skill);
                skill = SkillTable.getInstance().getInfo(1906, 1);
                player.addSkill(skill);
                skill = SkillTable.getInstance().getInfo(1907, 1);
                player.addSkill(skill);
                skill = SkillTable.getInstance().getInfo(1908, 1);
                player.addSkill(skill);
                break;
            case 2:
                skill = SkillTable.getInstance().getInfo(1909, 1);
                player.addSkill(skill);
                skill = SkillTable.getInstance().getInfo(1910, 1);
                player.addSkill(skill);
                skill = SkillTable.getInstance().getInfo(1911, 1);
                player.addSkill(skill);
                skill = SkillTable.getInstance().getInfo(1912, 1);
                player.addSkill(skill);
                skill = SkillTable.getInstance().getInfo(1913, 1);
                player.addSkill(skill);
                break;
            case 3:
                skill = SkillTable.getInstance().getInfo(1914, 1);
                player.addSkill(skill);
                skill = SkillTable.getInstance().getInfo(1915, 1);
                player.addSkill(skill);
                skill = SkillTable.getInstance().getInfo(1916, 1);
                player.addSkill(skill);
                skill = SkillTable.getInstance().getInfo(1917, 1);
                player.addSkill(skill);
                break;
            case 4:
                skill = SkillTable.getInstance().getInfo(1919, 1);
                player.addSkill(skill);
                skill = SkillTable.getInstance().getInfo(1920, 1);
                player.addSkill(skill);
                skill = SkillTable.getInstance().getInfo(1921, 1);
                player.addSkill(skill);
                skill = SkillTable.getInstance().getInfo(1922, 1);
                player.addSkill(skill);
                break;
            case 5:
                skill = SkillTable.getInstance().getInfo(1923, 1);
                player.addSkill(skill);
                skill = SkillTable.getInstance().getInfo(1924, 1);
                player.addSkill(skill);
                skill = SkillTable.getInstance().getInfo(1925, 1);
                player.addSkill(skill);
                skill = SkillTable.getInstance().getInfo(1926, 1);
                player.addSkill(skill);
                skill = SkillTable.getInstance().getInfo(1954, 1);
                player.addSkill(skill);				
                break;
        }
        player.updateStats();
        return null;
    }
	
    public Skill getAuraSkill(Player player) 
	{
        ClassId nclassId = player.getClassId();
        Skill skill = null;
        if (nclassId.isWinSummoner())
		{
            skill = SkillTable.getInstance().getInfo(1937, 1);
            player.addSkill(skill);
		}
		else if (nclassId.isAeoreHealer())
		{
            skill = SkillTable.getInstance().getInfo(1939, 1);
            player.addSkill(skill);
		}
		else if (nclassId.isSigelKnight())
		{
            skill = SkillTable.getInstance().getInfo(1927, 1);
            player.addSkill(skill);
		}
		else if (nclassId.isTyrrWarrior())
		{
            skill = SkillTable.getInstance().getInfo(1929, 1);
            player.addSkill(skill);
		}
		else if (nclassId.isOthellRogue())
		{
            skill = SkillTable.getInstance().getInfo(1931, 1);
            player.addSkill(skill);
		}
		else if (nclassId.isYulArcher())
		{
            skill = SkillTable.getInstance().getInfo(1933, 1);
            player.addSkill(skill);
		}
		else if (nclassId.isFeohWizard())
		{
            skill = SkillTable.getInstance().getInfo(1935, 1);
            player.addSkill(skill);
		}	
        player.updateStats();
        return null;
    }		
	
    public Skill getRecallSkill(Player player) 
	{	
	    Skill skill = SkillTable.getInstance().getInfo(1955, Config.RECALL_SKILL_LVL);
		player.addSkill(skill);
		player.updateStats();
        return null;
	}
	
    public Skill getmagicAddSkill(Player player) 
	{	
        Skill skill = null;
        if (player.getLevel() >= 40 && player.getClassLevel() == 2 && (!player.getClassId().isOfRace(Race.ORC) && player.isMageClass()))
		{
            skill = SkillTable.getInstance().getInfo(13405, 1);
            player.addSkill(skill);
		}
		
		if (player.getLevel() >= 76 && player.getClassLevel() == 3 && (!player.getClassId().isOfRace(Race.ORC) && player.isMageClass()))
		{
            skill = SkillTable.getInstance().getInfo(13405, 2);
            player.addSkill(skill);
		}
		player.updateStats();
        return null;
	}	
}
