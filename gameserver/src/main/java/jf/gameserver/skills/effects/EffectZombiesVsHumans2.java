package jf.gameserver.skills.effects;

import java.util.concurrent.ScheduledFuture;

import jf.commons.threading.RunnableImpl;
import jf.gameserver.ThreadPoolManager;
import jf.gameserver.ai.CtrlIntention;
import jf.gameserver.cache.Msg;
import jf.gameserver.geodata.GeoEngine;
import jf.gameserver.model.Effect;
import jf.gameserver.model.Player;
import jf.gameserver.model.Skill;
import jf.gameserver.model.entity.events.impl.SiegeEvent;
import jf.gameserver.model.instances.SummonInstance;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.stats.Env;
import jf.gameserver.tables.SkillTable;
import jf.gameserver.utils.PositionUtils;

/**
 * @author PaInKiLlEr
 */
public final class EffectZombiesVsHumans2 extends Effect
{
	public static final double FEAR_RANGE = 900;
	private static ScheduledFuture<?> _zaraghenieTask;

	public EffectZombiesVsHumans2(Env env, EffectTemplate template)
	{
		super(env, template);
	}

	@Override
	public boolean checkCondition()
	{
		if(_effected.isFearImmune())
		{
			getEffector().sendPacket(SystemMsg.THAT_IS_AN_INCORRECT_TARGET);
			return false;
		}

		// Fear нельзя наложить на осадных саммонов
		Player player = _effected.getPlayer();
		if(player != null)
		{
			SiegeEvent<?, ?> siegeEvent = player.getEvent(SiegeEvent.class);
			if(_effected.isSummon() && siegeEvent != null && siegeEvent.containsSiegeSummon((SummonInstance) _effected))
			{
				getEffector().sendPacket(SystemMsg.THAT_IS_AN_INCORRECT_TARGET);
				return false;
			}
		}

		if(_effected.isInZonePeace())
		{
			getEffector().sendPacket(Msg.YOU_MAY_NOT_ATTACK_IN_A_PEACEFUL_ZONE);
			return false;
		}

		return super.checkCondition();
	}

	@Override
	public void onStart()
	{
		Player target = (Player) getEffected();
		if(target.getTransformation() == 303)
			return;

		super.onStart();

		if( !_effected.startFear())
		{
			_effected.abortAttack(true, true);
			_effected.abortCast(true, true);
			_effected.stopMove();
		}

		_zaraghenieTask = ThreadPoolManager.getInstance().schedule(new ZaraghenieTask(), 180000);

		onActionTime();
	}

	@Override
	public void onExit()
	{
		super.onExit();
		_effected.stopFear();
		_effected.getAI().setIntention(CtrlIntention.AI_INTENTION_ACTIVE);
		if(_zaraghenieTask != null)
		{
			_zaraghenieTask.cancel(false);
			_zaraghenieTask = null;
		}
	}

	@Override
	public boolean onActionTime()
	{
		final double angle = Math.toRadians(PositionUtils.calculateAngleFrom(_effector, _effected));
		final int oldX = _effected.getX();
		final int oldY = _effected.getY();
		final int x = oldX + (int) (FEAR_RANGE * Math.cos(angle));
		final int y = oldY + (int) (FEAR_RANGE * Math.sin(angle));
		_effected.setRunning();
		_effected.moveToLocation(GeoEngine.moveCheck(oldX, oldY, _effected.getZ(), x, y, _effected.getGeoIndex()), 0, false);
		return true;
	}

	public class ZaraghenieTask extends RunnableImpl
	{
		@Override
		public void runImpl()
		{
			Player target = (Player) getEffected();
			if(target.getTransformation() != 21435 && target.getTransformation() != 22512 && target.getTransformation() != 22513)
			{
				removeAllSkills(target);
				Skill revengeSkill = SkillTable.getInstance().getInfo(6611, 1);
				revengeSkill.getEffects(target, target, false, false);
			}
			else if(target.getTransformation() == 21435)
			{
				removeAllSkills(target);
				Skill revengeSkill = SkillTable.getInstance().getInfo(6612, 1);
				revengeSkill.getEffects(target, target, false, false);
			}
			else if(target.getTransformation() == 22512)
			{
				removeAllSkills(target);
				Skill revengeSkill = SkillTable.getInstance().getInfo(6613, 1);
				revengeSkill.getEffects(target, target, false, false);
			}
		}
	}

	public static void removeAllSkills(Player player)
	{
		player.getEffectList().stopEffect(6600);
		player.getEffectList().stopEffect(6601);
		player.getEffectList().stopEffect(6602);
		player.getEffectList().stopEffect(6603);
		player.getEffectList().stopEffect(6604);
		player.getEffectList().stopEffect(6605);
		player.getEffectList().stopEffect(6606);
		player.getEffectList().stopEffect(6607);
		player.getEffectList().stopEffect(6608);
		player.getEffectList().stopEffect(6609);
		player.getEffectList().stopEffect(6610);
		player.getEffectList().stopEffect(6611);
		player.getEffectList().stopEffect(6612);
		player.getEffectList().stopEffect(6613);
	}
}