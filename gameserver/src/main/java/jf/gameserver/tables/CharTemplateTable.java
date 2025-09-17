package jf.gameserver.tables;

import jf.gameserver.model.base.ClassId;
import jf.gameserver.model.SubClass;
import jf.gameserver.model.Player;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@SuppressWarnings( { "nls", "unqualified-field-access", "boxing" })
public class CharTemplateTable
{
	private static final Logger _log = LoggerFactory.getLogger(CharTemplateTable.class);

	private static CharTemplateTable _instance;

	public static CharTemplateTable getInstance()
	{
		return _instance;
	}
	
    public static final String[] charClasses = {"战士", "斗士", "剑斗士", "佣兵", "骑士",
		"圣骑士", "暗骑士", "盗贼", "宝藏猎人", "鹰眼", "法师", "巫师", "术士",
		"死灵法师", "法魔", "牧师", "主教", "先知", "精灵战士", "精灵骑士", "圣殿骑士",
		"剑术诗人", "精灵巡守", "大地行者", "银月游侠", "精灵法师", "精灵巫师", "咒术诗人",
		"元素使", "神使", "长老", "黑暗战士", "沼泽骑士", "席琳骑士",
		"剑刃舞者", "暗杀者", "深渊行者", "暗影游侠", "黑暗法师", "黑暗巫师",
		"狂咒术士", "暗影召唤士", "席琳神使", "席琳长老", "半兽人战士", "半兽人突击者", "破坏者",
		"半兽人武者", "暴君", "半兽人法师", "半兽人巫医", "霸主", "战狂", "矮人战士", "收集者",
		"赏金猎人", "工匠", "战争工匠", "dummyEntry1", "dummyEntry2", "dummyEntry3", "dummyEntry4",
		"dummyEntry5", "dummyEntry6", "dummyEntry7", "dummyEntry8", "dummyEntry9", "dummyEntry10", "dummyEntry11",
		"dummyEntry12", "dummyEntry13", "dummyEntry14", "dummyEntry15", "dummyEntry16", "dummyEntry17", "dummyEntry18",
		"dummyEntry19", "dummyEntry20", "dummyEntry21", "dummyEntry22", "dummyEntry23", "dummyEntry24", "dummyEntry25",
		"dummyEntry26", "dummyEntry27", "dummyEntry28", "dummyEntry29", "dummyEntry30", "角斗士", "勇士",
		"神骑士", "死亡骑士", "神射手", "冒险家", "大法师", "灵魂捕获者", "秘术之王", "红衣主教",
		"大祭司", "伊娃圣骑士", "吟游剑士", "风骑士", "月光守护者", "神圣诗人", "元素大师",
		"伊娃圣徒", "席琳圣骑士", "幽灵舞者", "幽灵猎人", "幽灵守护者", "暴风狂啸者",
		"幽灵大师", "席琳圣徒", "巨人", "武道家", "统治者", "毁灭使者", "探索者",
		"巨匠", "dummyEntry31", "dummyEntry32", "dummyEntry33", "dummyEntry34", "暗天使战士", "暗天使战士",
		"突袭护卫", "狙击护卫", "狂战士", "破魂者", "破魂者", "战弩手", "末日使者",
		"灵魂猎人", "灵魂猎人", "幻术师", "巡守", "审判者"};

    public static String getClassNameById(int classId)
	{
		return charClasses[classId];
	}

	public static int getClassIdByName(String className)
	{
		int currId = 1;
		for(String name : charClasses)
		{
			if(name.equalsIgnoreCase(className))
			{
				break;
			}
			currId++;
		}
		return currId;
	}	

	public static String getFullClassName(int classId)
	{
		final SubClass Class = new SubClass();
		Class.setClassId(classId);
		return getClassNameById(classId);
	}		
}
