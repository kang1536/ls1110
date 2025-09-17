package jf.gameserver.skills.skillclasses;

import java.util.Calendar;
import java.util.List;

import jf.gameserver.data.xml.holder.MissionLevelRewardsHolder;
import jf.gameserver.model.actor.instances.player.MissionLevelReward;
import jf.gameserver.model.Creature;
import jf.gameserver.model.Player;
import jf.gameserver.model.Skill;
import jf.gameserver.templates.dailymissions.MissionLevelRewardTemplate;
import jf.gameserver.templates.item.data.MissionLevelRewardData;
import jf.gameserver.templates.StatsSet;


public class QuestPointsAdd extends Skill
{
	public QuestPointsAdd(StatsSet set)
	{
		super(set);
	}

	@Override
	public void useSkill(Creature activeChar, List<Creature> targets)
	{
		int points = (int) _power;

		for(Creature target : targets)
		{
			if(target.isPlayer())
			{
				Player player = target.getPlayer();
		    	MissionLevelReward info = player.getPlayer().getMissionLevelReward();
		    	int month = Calendar.getInstance().get(Calendar.MONTH) + 1;
		    	MissionLevelRewardTemplate template = MissionLevelRewardsHolder.getInstance().getRewardsInfo(month);
		    	MissionLevelRewardData data = template.getRewards().get(info.getLevel());

		    	player.getPlayer().getMissionLevelReward().setPoints(points);
		    	System.out.println("add points: " + points);

		    	if (data.getValue() <= player.getPlayer().getMissionLevelReward().getPoints())
		    	{
		    		player.getPlayer().getMissionLevelReward().setPoints(player.getPlayer().getMissionLevelReward().getPoints() - data.getValue());
		    		player.getPlayer().getMissionLevelReward().setLevel(player.getPlayer().getMissionLevelReward().getLevel() + 1);
		    	}

		    	player.getPlayer().getMissionLevelReward().store();
		        player.sendMessage("玩家获得[" + points + "]任务点数.");		
			}
			useInstantEffects(activeChar, target, false);
			getEffects(activeChar, target, getActivateRate() > 0, false);
		}

		if(isSSPossible())
			activeChar.unChargeShots(isMagic());
	}
}